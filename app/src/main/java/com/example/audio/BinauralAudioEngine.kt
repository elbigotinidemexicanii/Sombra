package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.core.MonsterState
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin offline stereo binaural audio engine using AudioTrack PCM streaming.
 * Uses interaural level differences (ILD) + short interaural delay buffers (ITD)
 * so footsteps, breathing, creaks, and whispers sit realistically in 3D space.
 */
class BinauralAudioEngine {

    private val sampleRate = 22050
    private val blockSize = 512

    @Volatile private var running = false
    @Volatile private var paused = false
    private var thread: Thread? = null

    // Mix levels
    @Volatile var masterVolume = 0.85f
    @Volatile var ambientVolume = 0.70f
    @Volatile var binauralVolume = 0.90f
    @Volatile var binauralBoost = true

    // Live simulation parameters
    @Volatile var dayFactor = 0f // 0 night, 1 bright day
    @Volatile var monsterState = MonsterState.HIDDEN_HALL
    @Volatile var monsterProgress = 0f // 0..1
    @Volatile var monsterDanger = 0f // 0..1
    @Volatile var monsterPan = -0.35f // -1 left ear, +1 right ear
    @Volatile var lampOn = false
    @Volatile var sombraMoving = 0f
    @Volatile var sombraStealth = 0f
    @Volatile var inGameplay = false

    private sealed class OneShot {
        class DoorCreak(val pan: Float) : OneShot()
        class DoorSlam(val pan: Float) : OneShot()
        class LampClick(val turnOn: Boolean) : OneShot()
        class ShadowAlert(val pan: Float) : OneShot()
        data object JumpScare : OneShot()
        data object DawnChime : OneShot()
        data object AchievementPing : OneShot()
        class Footstep(val pan: Float, val proximity: Float) : OneShot()
    }

    private data class ActiveVoice(
        val type: Int,
        var age: Float = 0f,
        val duration: Float,
        val pan: Float,
        val gain: Float,
        var phase: Float = 0f,
    )

    private val events = ConcurrentLinkedQueue<OneShot>()
    private val activeVoices = mutableListOf<ActiveVoice>()

    // Simple delay lines for binaural ITD (~12 samples max at 22050 Hz ≈ 0.54ms)
    private val itdLen = 16
    private val delayL = FloatArray(itdLen)
    private val delayR = FloatArray(itdLen)
    private var delayIdx = 0

    // Synthesis state
    private var lpNoiseA = 0f
    private var lpNoiseB = 0f
    private var breathPhase = 0.0
    private var windPhase = 0.0
    private var heartTimer = 0f
    private var heartPhase = 0f
    private var heartSubBeat = false
    private var clockTimer = 0f
    private var clockFlip = false
    private var birdTimer = 2.5f
    private var birdAge = 99f
    private var birdFreq = 2600f
    private var humPhase = 0.0
    private var rng = Random(42)

    fun start() {
        if (running) return
        running = true
        thread = Thread({ runAudioLoop() }, "SombraBinauralAudio").apply {
            priority = Thread.MAX_PRIORITY - 1
            isDaemon = true
            start()
        }
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun stop() {
        running = false
        thread?.interrupt()
        try {
            thread?.join(300)
        } catch (_: InterruptedException) {
        }
        thread = null
    }

    fun triggerDoorCreak(pan: Float = monsterPan) {
        events.offer(OneShot.DoorCreak(pan.coerceIn(-1f, 1f)))
    }

    fun triggerDoorSlam(pan: Float = monsterPan) {
        events.offer(OneShot.DoorSlam(pan.coerceIn(-1f, 1f)))
    }

    fun triggerLampClick(turnOn: Boolean) {
        events.offer(OneShot.LampClick(turnOn))
    }

    fun triggerShadowAlert(pan: Float = 0.45f) {
        events.offer(OneShot.ShadowAlert(pan.coerceIn(-1f, 1f)))
    }

    fun triggerFootstep(pan: Float = monsterPan, proximity: Float = monsterProgress) {
        events.offer(OneShot.Footstep(pan.coerceIn(-1f, 1f), proximity.coerceIn(0.1f, 1f)))
    }

    fun triggerJumpScare() {
        events.offer(OneShot.JumpScare)
    }

    fun triggerDawnChime() {
        events.offer(OneShot.DawnChime)
    }

    fun triggerAchievementPing() {
        events.offer(OneShot.AchievementPing)
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(blockSize * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running = false
            return
        }

        val pcm = ShortArray(blockSize * 2)
        val dt = 1f / sampleRate

        try {
            track.play()
            while (running) {
                if (paused) {
                    Thread.sleep(40)
                    continue
                }
                drainEvents()

                val master = masterVolume.coerceIn(0f, 1f)
                val ambGain = ambientVolume.coerceIn(0f, 1f) * master
                val binGain = binauralVolume.coerceIn(0f, 1f) * master * (if (binauralBoost) 1.25f else 0.9f)
                val mPan = monsterPan.coerceIn(-1f, 1f)
                val mDanger = monsterDanger.coerceIn(0f, 1f)
                val day = dayFactor.coerceIn(0f, 1f)
                val breathIntensity = when (monsterState) {
                    MonsterState.BREATHING_OUTSIDE -> 0.55f
                    MonsterState.CREEPING_DOOR -> 0.72f
                    MonsterState.ENTERING_ROOM -> 0.88f
                    MonsterState.APPROACHING_BED -> 1.0f
                    MonsterState.RECOILING -> 0.35f
                    else -> 0.08f
                }

                for (i in 0 until blockSize) {
                    val white = rng.nextFloat() * 2f - 1f
                    lpNoiseA += 0.055f * (white - lpNoiseA)
                    lpNoiseB += 0.012f * (white - lpNoiseB)

                    var left = 0f
                    var right = 0f

                    // 1. Night wind / rain ambience transitioning to warm day room tone
                    windPhase += 0.14 * dt
                    val windSwell = 0.6f + 0.4f * sin(windPhase * 2.0 * PI).toFloat()
                    val rainBand = (lpNoiseA - lpNoiseB) * (1f - day * 0.75f)
                    val rumble = lpNoiseB * (0.28f - day * 0.12f)
                    val ambL = (rainBand * 0.08f * windSwell + rumble * 0.25f) * ambGain
                    val ambR = (rainBand * 0.075f * (1.2f - windSwell * 0.5f) + rumble * 0.25f) * ambGain
                    left += ambL
                    right += ambR

                    // 2. Soft morning birdsong chirp during day hours
                    if (day > 0.35f && inGameplay) {
                        birdTimer -= dt
                        if (birdTimer <= 0f) {
                            birdTimer = 3.2f + rng.nextFloat() * 4.5f
                            birdAge = 0f
                            birdFreq = 2200f + rng.nextFloat() * 900f
                        }
                        if (birdAge < 0.26f) {
                            birdAge += dt
                            val env = sin((birdAge / 0.26f) * PI).toFloat()
                            val chirp = sin(birdAge * birdFreq * 2f * PI.toFloat() * (1f + birdAge * 0.8f))
                            val sig = chirp * env * 0.032f * day * ambGain
                            left += sig * 0.8f
                            right += sig * 0.3f
                        }
                    }

                    // 3. Bedside clock gentle tick-tock panned slightly right
                    if (inGameplay) {
                        clockTimer += dt
                        if (clockTimer >= 1.0f) {
                            clockTimer -= 1.0f
                            clockFlip = !clockFlip
                        }
                        if (clockTimer < 0.025f) {
                            val env = exp(-clockTimer * 180f)
                            val f = if (clockFlip) 1450f else 1120f
                            val tick = sin(clockTimer * f * 2f * PI.toFloat()) * env * 0.038f * ambGain
                            left += tick * 0.28f
                            right += tick * 0.85f
                        }
                    }

                    // 4. Warm incandescent lamp hum when turned on
                    if (lampOn) {
                        humPhase += 120.0 * dt
                        val hum = sin(humPhase * 2.0 * PI).toFloat() * 0.018f * ambGain
                        left += hum * 0.55f
                        right += hum * 0.90f
                    }

                    // 5. Shadow wall-glide subtle whisper
                    val slideAmt = sombraMoving * (1f - sombraStealth * 0.5f)
                    if (slideAmt > 0.05f) {
                        val w = (lpNoiseA - lpNoiseB) * slideAmt * 0.09f * binGain
                        left += w * 0.7f
                        right += w * 0.9f
                    }

                    // 6. Monster binaural breathing (panned with ILD + ITD!)
                    if (inGameplay && breathIntensity > 0.1f) {
                        val rate = 0.28 + mDanger * 0.34
                        breathPhase += rate * dt
                        if (breathPhase >= 1.0) breathPhase -= 1.0
                        val bp = breathPhase.toFloat()
                        val env = when {
                            bp < 0.38f -> sin(bp / 0.38f * PI.toFloat()) * 0.85f // inhale
                            bp < 0.48f -> 0.05f
                            bp < 0.92f -> sin((bp - 0.48f) / 0.44f * PI.toFloat()) * 1.0f // heavy exhale
                            else -> 0.0f
                        }
                        val rasp = (lpNoiseA * 0.65f + white * 0.10f) * env * breathIntensity * 0.24f * binGain
                        val (bl, br) = spatializeBinaural(rasp, mPan, itdl = true)
                        left += bl
                        right += br
                    }

                    // 7. Dynamic Heartbeat as danger escalates
                    if (inGameplay && mDanger > 0.22f) {
                        val bpm = 58f + mDanger * 78f
                        val interval = 60f / bpm
                        heartTimer += dt
                        if (!heartSubBeat && heartTimer >= interval) {
                            heartTimer = 0f
                            heartPhase = 0f
                            heartSubBeat = true
                        } else if (heartSubBeat && heartTimer >= 0.17f) {
                            heartPhase = 0f
                            heartSubBeat = false
                        }
                        if (heartPhase < 0.16f) {
                            heartPhase += dt
                            val env = exp(-heartPhase * 28f)
                            val f = if (heartSubBeat) 58f else 48f
                            val thump = sin(heartPhase * f * 2f * PI.toFloat()) * env * (mDanger - 0.15f) * 0.34f * binGain
                            left += thump * 0.92f
                            right += thump * 0.92f
                        }
                    }

                    // 8. Mix one-shot sound effects
                    if (activeVoices.isNotEmpty()) {
                        var vIdx = activeVoices.size - 1
                        while (vIdx >= 0) {
                            val v = activeVoices[vIdx]
                            v.age += dt
                            if (v.age >= v.duration) {
                                activeVoices.removeAt(vIdx)
                            } else {
                                val t = v.age / v.duration
                                val sig = synthVoice(v, t, dt, white, lpNoiseA) * v.gain * binGain
                                val panAngle = (v.pan + 1f) * 0.25f * PI.toFloat()
                                left += sig * cos(panAngle)
                                right += sig * sin(panAngle)
                            }
                            vIdx--
                        }
                    }

                    // Soft clip limiter to prevent distortion or clicks
                    val outL = softLimit(left)
                    val outR = softLimit(right)
                    pcm[i * 2] = (outL * 32000f).toInt().toShort()
                    pcm[i * 2 + 1] = (outR * 32000f).toInt().toShort()
                }

                track.write(pcm, 0, pcm.size)
            }
        } catch (_: InterruptedException) {
        } catch (_: Throwable) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun spatializeBinaural(sample: Float, pan: Float, itdl: Boolean): Pair<Float, Float> {
        delayL[delayIdx] = sample
        delayR[delayIdx] = sample
        val maxDelay = if (binauralBoost) 12 else 7
        val delaySamples = (abs(pan) * maxDelay).toInt().coerceIn(0, itdLen - 1)
        val idxDelayed = (delayIdx - delaySamples + itdLen) % itdLen
        delayIdx = (delayIdx + 1) % itdLen

        val norm = (pan + 1f) * 0.5f // 0 = far left, 1 = far right
        val gL = sqrt((1f - norm).coerceIn(0.08f, 1f))
        val gR = sqrt(norm.coerceIn(0.08f, 1f))
        return if (!itdl) {
            (sample * gL) to (sample * gR)
        } else if (pan < 0f) {
            (sample * gL) to (delayR[idxDelayed] * gR)
        } else {
            (delayL[idxDelayed] * gL) to (sample * gR)
        }
    }

    private fun synthVoice(v: ActiveVoice, t: Float, dt: Float, white: Float, lp: Float): Float {
        return when (v.type) {
            VOICE_DOOR_CREAK -> {
                val env = sin(t * PI.toFloat())
                val f = 215f + 135f * sin(t * 9f) + t * 80f
                v.phase += f * dt
                val scrape = sin(v.phase * 2f * PI.toFloat()) * 0.5f +
                    sin(v.phase * 4.02f * PI.toFloat()) * 0.3f +
                    (white * 0.14f)
                scrape * env * 0.24f
            }
            VOICE_DOOR_SLAM -> {
                val env = exp(-t * 8.5f)
                val body = sin(v.age * (92f - t * 48f) * 2f * PI.toFloat()) * env
                val woodCrack = lp * exp(-t * 16f) * 1.4f
                (body * 0.65f + woodCrack * 0.55f)
            }
            VOICE_FOOTSTEP -> {
                val env = exp(-t * 11f)
                val thud = sin(v.age * (68f - t * 30f) * 2f * PI.toFloat()) * env
                val creak = lp * exp(-t * 14f) * 0.8f
                (thud * 0.7f + creak * 0.55f)
            }
            VOICE_LAMP_CLICK -> {
                val env = exp(-t * 36f)
                val click = (white * 0.5f + sin(v.age * 2100f * 2f * PI.toFloat()) * 0.5f) * env
                val chime = sin(v.age * 520f * 2f * PI.toFloat()) * exp(-t * 6f) * 0.25f
                click * 0.4f + chime
            }
            VOICE_SHADOW_ALERT -> {
                val env = sin(t * PI.toFloat())
                val f = 320f + t * 240f
                v.phase += f * dt
                val shimmer = sin(v.phase * 2f * PI.toFloat()) * 0.22f + (white - lp) * 0.35f
                shimmer * env * 0.26f
            }
            VOICE_JUMPSCARE -> {
                val env = exp(-t * 2.1f)
                v.phase += (115f + sin(t * 42f) * 45f) * dt
                val brass = sin(v.phase * 2f * PI.toFloat()) * 0.5f +
                    sin(v.phase * 3.1f * PI.toFloat()) * 0.4f +
                    white * 0.35f
                brass * env * 0.55f
            }
            VOICE_DAWN_CHIME -> {
                val env = exp(-t * 2.6f)
                val f1 = sin(v.age * 523.25f * 2f * PI.toFloat())
                val f2 = sin(v.age * 659.25f * 2f * PI.toFloat())
                val f3 = sin(v.age * 783.99f * 2f * PI.toFloat())
                (f1 * 0.4f + f2 * 0.35f + f3 * 0.3f) * env * 0.25f
            }
            VOICE_ACHIEVEMENT -> {
                val f = if (t < 0.4f) 587.3f else 880f
                val env = exp(-t * 4.5f)
                sin(v.age * f * 2f * PI.toFloat()) * env * 0.24f
            }
            else -> 0f
        }
    }

    private fun drainEvents() {
        while (true) {
            val ev = events.poll() ?: break
            when (ev) {
                is OneShot.DoorCreak -> activeVoices.add(ActiveVoice(VOICE_DOOR_CREAK, duration = 0.85f, pan = ev.pan, gain = 0.85f))
                is OneShot.DoorSlam -> activeVoices.add(ActiveVoice(VOICE_DOOR_SLAM, duration = 0.55f, pan = ev.pan, gain = 1.0f))
                is OneShot.Footstep -> activeVoices.add(ActiveVoice(VOICE_FOOTSTEP, duration = 0.28f, pan = ev.pan, gain = 0.45f + ev.proximity * 0.65f))
                is OneShot.LampClick -> activeVoices.add(ActiveVoice(VOICE_LAMP_CLICK, duration = 0.22f, pan = 0.45f, gain = if (ev.turnOn) 0.9f else 0.55f))
                is OneShot.ShadowAlert -> activeVoices.add(ActiveVoice(VOICE_SHADOW_ALERT, duration = 0.42f, pan = ev.pan, gain = 0.72f))
                OneShot.JumpScare -> activeVoices.add(ActiveVoice(VOICE_JUMPSCARE, duration = 1.35f, pan = 0f, gain = 1.15f))
                OneShot.DawnChime -> activeVoices.add(ActiveVoice(VOICE_DAWN_CHIME, duration = 1.6f, pan = 0f, gain = 0.85f))
                OneShot.AchievementPing -> activeVoices.add(ActiveVoice(VOICE_ACHIEVEMENT, duration = 0.45f, pan = 0f, gain = 0.7f))
            }
            // Keep polyphony tight on low-end CPUs
            while (activeVoices.size > 10) activeVoices.removeAt(0)
        }
    }

    private fun softLimit(x: Float): Float {
        return when {
            x > 0.9f -> 0.9f + (x - 0.9f) / (1f + abs(x - 0.9f) * 8f) * 0.1f
            x < -0.9f -> -0.9f + (x + 0.9f) / (1f + abs(x + 0.9f) * 8f) * 0.1f
            else -> x
        }.coerceIn(-0.98f, 0.98f)
    }

    private companion object {
        const val VOICE_DOOR_CREAK = 1
        const val VOICE_DOOR_SLAM = 2
        const val VOICE_FOOTSTEP = 3
        const val VOICE_LAMP_CLICK = 4
        const val VOICE_SHADOW_ALERT = 5
        const val VOICE_JUMPSCARE = 6
        const val VOICE_DAWN_CHIME = 7
        const val VOICE_ACHIEVEMENT = 8
    }
}
