package com.example.game

import com.example.core.AchievementId
import com.example.core.Difficulty
import com.example.core.LuisState
import com.example.core.MonsterPattern
import com.example.core.MonsterState
import com.example.core.SavedRun
import com.example.core.SceneRenderState
import com.example.core.TutorialStep
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

interface SimulationEvents {
    fun onDoorCreak(pan: Float)
    fun onDoorSlam(pan: Float)
    fun onFootstep(pan: Float, proximity: Float)
    fun onShadowAlert(pan: Float)
    fun onLampClick(turnOn: Boolean)
    fun onJumpScare()
    fun onDawnChime()
    fun onAutoSave(run: SavedRun)
    fun onAchievement(id: AchievementId)
    fun onVoiceLine(kind: VoiceEventKind)
    fun onGameOver(survived: Boolean, elapsedHours: Float, score: Int, scaresPrevented: Int, closeCalls: Int)
}

enum class VoiceEventKind {
    MONSTER_NEAR,
    WAKE_WARNING,
    LAMP_SUCCESS,
    DAWN_RELIEF,
    DUSK_FINAL,
}

class GameSimulation(
    val scene: SceneRenderState,
    private val events: SimulationEvents,
) {
    private val rng = Random(System.currentTimeMillis())

    var active = false
    var difficulty: Difficulty = Difficulty.NORMAL

    // Run metrics
    var elapsedHours = 0f
    var score = 0
    var scaresPrevented = 0
    var closeCalls = 0
    var feintsSurvived = 0
    var currentHourBucket = 0
    var dawnAnnounced = false
    var duskAnnounced = false
    var firstAlertDone = false
    var timeSinceDoorOpened = 0f
    var energyEverZeroed = false
    var tutorialStep = TutorialStep.MOVE

    // Player inputs (-1..1)
    var moveX = 0f
    var moveY = 0f
    var alertHeld = false
    var stealthHeld = false
    var lookYawDelta = 0f
    var lookPitchDelta = 0f

    // Internal timers
    private var monsterTimer = 3.2f
    private var currentPattern = MonsterPattern.SLOW_CREEP
    private var feintDidRetreat = false
    private var footstepTimer = 0f
    private var alertCooldown = 0f
    private var lampOnTimer = 0f
    private var scoreTick = 0f
    private var rippleTimer = 0f
    private var gameOverDelay = 0f
    private var pendingEnd = false
    private var totalMoveDist = 0f
    private var stealthHoldAccum = 0f
    private var alertHoldAccum = 0f
    private var monsterWarningSpoken = false

    fun resetNewRun(diff: Difficulty, enableTutorial: Boolean) {
        difficulty = diff
        elapsedHours = 0f
        score = 0
        scaresPrevented = 0
        closeCalls = 0
        feintsSurvived = 0
        currentHourBucket = 0
        dawnAnnounced = false
        duskAnnounced = false
        firstAlertDone = false
        energyEverZeroed = false
        timeSinceDoorOpened = 0f
        pendingEnd = false
        gameOverDelay = 0f
        monsterWarningSpoken = false
        tutorialStep = if (enableTutorial) TutorialStep.MOVE else TutorialStep.DONE
        totalMoveDist = 0f
        stealthHoldAccum = 0f
        alertHoldAccum = 0f

        scene.elapsedHours = 0f
        scene.sombraWallPos = 0.72f
        scene.sombraWallHeight = 0.45f
        scene.sombraEmerge = 0f
        scene.sombraStealth = 0f
        scene.alertRipple = 0f
        scene.shadowEnergy = 1f
        scene.luisWakeProgress = 0f
        scene.luisState = LuisState.SLEEPING
        scene.lampPower = 0f
        scene.lampCharge = 1f
        scene.monsterState = MonsterState.HIDDEN_HALL
        scene.monsterDoorOpen = 0f
        scene.monsterProgress = 0f
        scene.monsterAgitation = 0f
        scene.screenShake = 0f
        scene.dreadVignette = 0f
        scene.flashWhite = 0f
        scene.inMenuPreview = false
        scene.inStoryMode = false

        monsterTimer = 4.2f
        currentPattern = MonsterPattern.SLOW_CREEP
        feintDidRetreat = false
        active = true
    }

    fun restoreFromSave(save: SavedRun) {
        resetNewRun(save.difficulty, enableTutorial = false)
        elapsedHours = save.elapsedHours.coerceIn(0f, 21.8f)
        score = save.score
        scaresPrevented = save.scaresPrevented
        closeCalls = save.closeCalls
        currentHourBucket = elapsedHours.toInt()
        scene.elapsedHours = elapsedHours
        scene.shadowEnergy = save.shadowEnergy.coerceIn(0.25f, 1f)
        scene.lampCharge = save.lampCharge.coerceIn(0.3f, 1f)
        dawnAnnounced = elapsedHours >= 8f
        duskAnnounced = elapsedHours >= 19f
        monsterTimer = 3.6f
    }

    fun buildSaveSnapshot(): SavedRun = SavedRun(
        elapsedHours = elapsedHours,
        score = score,
        scaresPrevented = scaresPrevented,
        closeCalls = closeCalls,
        difficulty = difficulty,
        shadowEnergy = scene.shadowEnergy,
        lampCharge = scene.lampCharge,
        timestampMs = System.currentTimeMillis(),
    )

    fun step(dtRaw: Float) {
        if (!active) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        if (pendingEnd) {
            gameOverDelay -= dt
            scene.screenShake = (scene.screenShake - dt * 1.4f).coerceAtLeast(0f)
            if (gameOverDelay <= 0f) {
                active = false
                events.onGameOver(
                    survived = false,
                    elapsedHours = elapsedHours,
                    score = score,
                    scaresPrevented = scaresPrevented,
                    closeCalls = closeCalls,
                )
            }
            return
        }

        // Advance game clock: 10:00 PM (0.0) -> 8:00 PM next day (22.0)
        elapsedHours += (difficulty.hoursPerMinute / 60f) * dt
        scene.elapsedHours = elapsedHours

        // Subtle continuous survival scoring
        scoreTick += dt
        if (scoreTick >= 1.0f) {
            scoreTick -= 1.0f
            score += (12 * difficulty.scoreMult).toInt()
        }

        // Hourly milestone autosaves & achievements
        val bucket = elapsedHours.toInt()
        if (bucket > currentHourBucket) {
            currentHourBucket = bucket
            if (elapsedHours < 22f) {
                events.onAutoSave(buildSaveSnapshot())
            }
            if (bucket == 2) events.onAchievement(AchievementId.MIDNIGHT)
            if (bucket == 8) {
                events.onAchievement(AchievementId.DAWN_LIGHT)
                if (closeCalls == 0) events.onAchievement(AchievementId.NO_CLOSE_CALL)
            }
            if (bucket == 14) events.onAchievement(AchievementId.DAY_GUARD)
        }

        if (!dawnAnnounced && elapsedHours >= 8f) {
            dawnAnnounced = true
            events.onDawnChime()
            events.onVoiceLine(VoiceEventKind.DAWN_RELIEF)
        }
        if (!duskAnnounced && elapsedHours >= 19.5f) {
            duskAnnounced = true
            events.onVoiceLine(VoiceEventKind.DUSK_FINAL)
        }

        // Victory at 8:00 PM (22 elapsed hours)!
        if (elapsedHours >= 22f) {
            elapsedHours = 22f
            scene.elapsedHours = 22f
            scene.monsterState = MonsterState.HIDDEN_HALL
            scene.monsterDoorOpen = 0f
            scene.monsterProgress = 0f
            scene.lampPower = 1f
            score += (1500 * difficulty.scoreMult).toInt()
            events.onDawnChime()
            events.onAchievement(AchievementId.FULL_SURVIVAL)
            if (difficulty == Difficulty.NIGHTMARE) events.onAchievement(AchievementId.NIGHTMARE_HERO)
            active = false
            events.onGameOver(
                survived = true,
                elapsedHours = 22f,
                score = score,
                scaresPrevented = scaresPrevented,
                closeCalls = closeCalls,
            )
            return
        }

        updatePlayer(dt)
        updateLuisAndLamp(dt)
        updateMonsterAI(dt)
        updateFeedbackAndCamera(dt)
    }

    private fun updatePlayer(dt: Float) {
        val prevPos = scene.sombraWallPos
        val moveSpeed = if (stealthHeld) 0.42f else 0.78f
        scene.sombraWallPos = (scene.sombraWallPos + moveX * moveSpeed * dt).coerceIn(0f, 1f)
        scene.sombraWallHeight = (scene.sombraWallHeight + moveY * 0.65f * dt).coerceIn(0.15f, 0.85f)
        val moved = abs(scene.sombraWallPos - prevPos)
        totalMoveDist += moved

        if (tutorialStep == TutorialStep.MOVE && totalMoveDist > 0.22f) {
            tutorialStep = TutorialStep.ALERT
        }

        // Smooth camera manual look offsets
        scene.cameraYawOffset = (scene.cameraYawOffset + lookYawDelta).coerceIn(-0.45f, 0.45f)
        scene.cameraPitchOffset = (scene.cameraPitchOffset + lookPitchDelta).coerceIn(-0.28f, 0.28f)
        lookYawDelta *= 0.75f
        lookPitchDelta *= 0.75f

        // Stealth mode restores energy fast and hides from Monster's gaze
        val wantsStealth = stealthHeld && !alertHeld
        scene.sombraStealth = lerpToward(scene.sombraStealth, if (wantsStealth) 1f else 0f, dt * 6.5f)
        if (wantsStealth) {
            scene.shadowEnergy = (scene.shadowEnergy + dt * 0.34f).coerceAtMost(1f)
            stealthHoldAccum += dt
            if (tutorialStep == TutorialStep.STEALTH && stealthHoldAccum > 0.6f) {
                tutorialStep = TutorialStep.LISTEN
            }
        } else {
            scene.shadowEnergy = (scene.shadowEnergy + dt * 0.10f).coerceAtMost(1f)
        }

        // Alert / Emerge action
        val canAlert = alertHeld && !wantsStealth && scene.shadowEnergy > 0.04f && scene.luisState != LuisState.SAFE_LAMP_ON
        if (canAlert) {
            scene.sombraEmerge = lerpToward(scene.sombraEmerge, 1f, dt * 7.5f)
            scene.shadowEnergy = (scene.shadowEnergy - dt * 0.25f).coerceAtLeast(0f)
            if (scene.shadowEnergy <= 0.01f) energyEverZeroed = true
            alertHoldAccum += dt
            if (tutorialStep == TutorialStep.ALERT && alertHoldAccum > 0.55f) {
                tutorialStep = TutorialStep.STEALTH
            }

            // Emit periodic alert ripple + binaural whisper
            alertCooldown -= dt
            if (alertCooldown <= 0f) {
                alertCooldown = 0.68f
                rippleTimer = 0.01f
                val pan = (scene.sombraWallPos - 0.3f).coerceIn(-0.8f, 0.85f)
                events.onShadowAlert(pan)
            }

            // Waking effectiveness is highest right next to Luis's bed & lamp (track > 0.45)
            val distFromBed = abs(scene.sombraWallPos - 0.82f)
            val proximityBonus = (1.15f - distFromBed * 1.35f).coerceIn(0.22f, 1.15f)
            val wakeGain = 0.48f * proximityBonus * difficulty.wakeSpeedMult * dt
            scene.luisWakeProgress = (scene.luisWakeProgress + wakeGain).coerceAtMost(1f)

            // Slight risk: alerting loudly right near the doorway while Monster listens agitates it!
            if (scene.sombraWallPos < 0.38f && scene.monsterState == MonsterState.BREATHING_OUTSIDE) {
                scene.monsterAgitation = (scene.monsterAgitation + dt * 0.32f).coerceAtMost(1f)
            }
        } else {
            scene.sombraEmerge = lerpToward(scene.sombraEmerge, 0f, dt * 5.2f)
            alertCooldown = (alertCooldown - dt).coerceAtLeast(0f)
        }

        // Update ripple expansion
        if (rippleTimer > 0f) {
            rippleTimer += dt * 1.75f
            if (rippleTimer >= 1f) {
                rippleTimer = 0f
                scene.alertRipple = 0f
            } else {
                scene.alertRipple = rippleTimer
            }
        }
    }

    private fun updateLuisAndLamp(dt: Float) {
        when (scene.luisState) {
            LuisState.SLEEPING -> {
                scene.lampPower = lerpToward(scene.lampPower, 0f, dt * 3.5f)
                scene.lampCharge = (scene.lampCharge + dt * 0.12f).coerceAtMost(1f)
                if (scene.luisWakeProgress > 0.18f) {
                    scene.luisState = LuisState.STIRRING
                } else {
                    scene.luisWakeProgress = (scene.luisWakeProgress - dt * 0.18f).coerceAtLeast(0f)
                }
            }
            LuisState.STIRRING -> {
                if (!alertHeld) {
                    scene.luisWakeProgress = (scene.luisWakeProgress - dt * 0.14f).coerceAtLeast(0f)
                }
                if (scene.luisWakeProgress >= 0.98f) {
                    triggerLampOn()
                } else if (scene.luisWakeProgress <= 0.08f) {
                    scene.luisState = LuisState.SLEEPING
                }
            }
            LuisState.WAKING_LAMP -> {
                scene.lampPower = lerpToward(scene.lampPower, 1f, dt * 9f)
                scene.luisState = LuisState.SAFE_LAMP_ON
            }
            LuisState.SAFE_LAMP_ON -> {
                scene.lampPower = lerpToward(scene.lampPower, 1f, dt * 8f)
                scene.lampFlicker = sin(System.nanoTime() * 0.00000002f) * 0.12f
                lampOnTimer -= dt
                if (lampOnTimer <= 0f) {
                    scene.luisState = LuisState.SLEEPING
                    scene.luisWakeProgress = 0f
                    events.onLampClick(turnOn = false)
                }
            }
            LuisState.SCARED -> {
                scene.lampPower = lerpToward(scene.lampPower, 0f, dt * 6f)
            }
        }
    }

    private fun triggerLampOn() {
        scene.luisState = LuisState.SAFE_LAMP_ON
        lampOnTimer = 3.2f
        scene.lampCharge = (scene.lampCharge - 0.12f).coerceAtLeast(0.2f)
        scene.flashWhite = 0.55f
        events.onLampClick(turnOn = true)

        if (!firstAlertDone) {
            firstAlertDone = true
            events.onAchievement(AchievementId.FIRST_ALERT)
        }

        // Did the lamp repel an active Monster threat?
        val threatening = scene.monsterState == MonsterState.CREEPING_DOOR ||
            scene.monsterState == MonsterState.ENTERING_ROOM ||
            scene.monsterState == MonsterState.APPROACHING_BED ||
            scene.monsterState == MonsterState.BREATHING_OUTSIDE
        if (threatening) {
            if (scene.monsterProgress > 0.72f) {
                closeCalls++
            }
            if (timeSinceDoorOpened < 3.0f && scene.monsterDoorOpen > 0.2f) {
                events.onAchievement(AchievementId.LAMP_SPEED)
            }
            scaresPrevented++
            score += (260 * difficulty.scoreMult).toInt()
            if (scaresPrevented >= 5) events.onAchievement(AchievementId.SHADOW_EARS)
            scene.monsterState = MonsterState.RECOILING
            scene.screenShake = 0.45f
            monsterTimer = 1.0f
            events.onVoiceLine(VoiceEventKind.LAMP_SUCCESS)
        } else {
            // Friendly reassurance even if turned on early
            score += (35 * difficulty.scoreMult).toInt()
        }
    }

    private fun updateMonsterAI(dt: Float) {
        // Compute spatial binaural pan of doorway (-1.25, -3.6) relative to camera look
        val doorPan = (-0.42f - scene.cameraYawOffset * 0.9f + scene.monsterLateral * 0.18f).coerceIn(-0.92f, 0.92f)
        scene.binauralPanHint = doorPan

        // Escalate speed slightly as night deepens (peak tension around 3-5 AM and 6-8 PM dusk)
        val nightIntensity = when {
            elapsedHours < 6f -> 1.0f + elapsedHours * 0.05f
            elapsedHours < 16f -> 0.88f // daytime shadow stalker slightly gentler
            else -> 1.15f + (elapsedHours - 16f) * 0.06f
        } * difficulty.monsterSpeedMult * (1f + scene.monsterAgitation * 0.35f)

        val lampIsActive = scene.luisState == LuisState.SAFE_LAMP_ON || scene.luisState == LuisState.WAKING_LAMP

        when (scene.monsterState) {
            MonsterState.HIDDEN_HALL -> {
                scene.monsterDoorOpen = lerpToward(scene.monsterDoorOpen, 0f, dt * 3f)
                scene.monsterProgress = lerpToward(scene.monsterProgress, 0f, dt * 3f)
                scene.monsterAgitation = (scene.monsterAgitation - dt * 0.18f).coerceAtLeast(0f)
                monsterTimer -= dt * nightIntensity
                if (monsterTimer <= 0f) {
                    currentPattern = pickNextPattern()
                    feintDidRetreat = false
                    monsterWarningSpoken = false
                    scene.monsterState = MonsterState.BREATHING_OUTSIDE
                    monsterTimer = when (currentPattern) {
                        MonsterPattern.TWILIGHT_RUSH -> 1.6f
                        MonsterPattern.FEINT_KNOCK -> 2.8f
                        else -> 3.0f
                    }
                    events.onFootstep(doorPan, 0.32f)
                }
            }
            MonsterState.BREATHING_OUTSIDE -> {
                scene.monsterDoorOpen = lerpToward(scene.monsterDoorOpen, 0.08f, dt * 0.6f)
                if (!monsterWarningSpoken) {
                    monsterWarningSpoken = true
                    if (scaresPrevented <= 1) {
                        events.onVoiceLine(VoiceEventKind.MONSTER_NEAR)
                    }
                }
                footstepTimer -= dt
                if (footstepTimer <= 0f) {
                    footstepTimer = 1.45f
                    events.onFootstep(doorPan + (rng.nextFloat() - 0.5f) * 0.15f, 0.45f)
                }
                monsterTimer -= dt * nightIntensity
                if (lampIsActive) {
                    scene.monsterState = MonsterState.SLAMMING_DOOR
                    monsterTimer = 0.8f
                    events.onDoorSlam(doorPan)
                } else if (monsterTimer <= 0f) {
                    scene.monsterState = MonsterState.CREEPING_DOOR
                    timeSinceDoorOpened = 0f
                    events.onDoorCreak(doorPan)
                }
            }
            MonsterState.CREEPING_DOOR -> {
                timeSinceDoorOpened += dt
                scene.monsterDoorOpen = lerpToward(scene.monsterDoorOpen, 0.88f, dt * 0.34f * nightIntensity)
                scene.monsterProgress = lerpToward(scene.monsterProgress, 0.28f, dt * 0.16f * nightIntensity)
                scene.monsterLateral = sin(timeSinceDoorOpened * 1.4f) * 0.25f

                // Feint pattern peeks in then retreats!
                if (currentPattern == MonsterPattern.FEINT_KNOCK && !feintDidRetreat && scene.monsterDoorOpen > 0.55f) {
                    feintDidRetreat = true
                    feintsSurvived++
                    if (feintsSurvived >= 3 && !energyEverZeroed) {
                        events.onAchievement(AchievementId.FEINT_MASTER)
                    }
                    scene.monsterState = MonsterState.SLAMMING_DOOR
                    events.onDoorSlam(doorPan)
                    monsterTimer = 0.9f
                    return
                }

                if (lampIsActive) {
                    scene.monsterState = MonsterState.RECOILING
                    monsterTimer = 0.9f
                    return
                }

                if (scene.monsterDoorOpen > 0.78f) {
                    scene.monsterState = MonsterState.ENTERING_ROOM
                    if (scaresPrevented == 0 && scene.luisWakeProgress < 0.2f) {
                        events.onVoiceLine(VoiceEventKind.WAKE_WARNING)
                    }
                }
            }
            MonsterState.ENTERING_ROOM -> {
                timeSinceDoorOpened += dt
                scene.monsterDoorOpen = lerpToward(scene.monsterDoorOpen, 1.0f, dt * 1.2f)
                scene.monsterProgress += dt * 0.115f * nightIntensity
                footstepTimer -= dt
                if (footstepTimer <= 0f) {
                    footstepTimer = (0.95f - scene.monsterProgress * 0.35f).coerceAtLeast(0.45f)
                    events.onFootstep(doorPan + scene.monsterProgress * 0.22f, 0.55f + scene.monsterProgress * 0.4f)
                }
                if (lampIsActive) {
                    scene.monsterState = MonsterState.RECOILING
                    monsterTimer = 0.85f
                    return
                }
                if (scene.monsterProgress >= 0.58f) {
                    scene.monsterState = MonsterState.APPROACHING_BED
                }
            }
            MonsterState.APPROACHING_BED -> {
                timeSinceDoorOpened += dt
                scene.monsterProgress += dt * 0.128f * nightIntensity
                scene.monsterLateral = sin(timeSinceDoorOpened * 2.4f) * 0.16f
                footstepTimer -= dt
                if (footstepTimer <= 0f) {
                    footstepTimer = 0.52f
                    events.onFootstep(doorPan + 0.32f, 0.92f)
                }
                if (lampIsActive) {
                    scene.monsterState = MonsterState.RECOILING
                    monsterTimer = 0.85f
                    return
                }
                if (scene.monsterProgress >= 1.0f) {
                    // Caught Luis!
                    scene.monsterState = MonsterState.LUNGE_ATTACK
                    scene.luisState = LuisState.SCARED
                    scene.screenShake = 1.0f
                    scene.dreadVignette = 1.0f
                    events.onJumpScare()
                    pendingEnd = true
                    gameOverDelay = 1.15f
                }
            }
            MonsterState.RECOILING -> {
                scene.monsterProgress = lerpToward(scene.monsterProgress, 0f, dt * 1.45f)
                monsterTimer -= dt
                if (monsterTimer <= 0f || scene.monsterProgress <= 0.05f) {
                    scene.monsterState = MonsterState.SLAMMING_DOOR
                    events.onDoorSlam(doorPan)
                    monsterTimer = 0.6f
                }
            }
            MonsterState.SLAMMING_DOOR -> {
                scene.monsterDoorOpen = lerpToward(scene.monsterDoorOpen, 0f, dt * 4.5f)
                scene.monsterProgress = lerpToward(scene.monsterProgress, 0f, dt * 2.8f)
                monsterTimer -= dt
                if (monsterTimer <= 0f && scene.monsterDoorOpen < 0.03f) {
                    scene.monsterState = MonsterState.HIDDEN_HALL
                    scene.monsterDoorOpen = 0f
                    monsterTimer = if (currentPattern == MonsterPattern.DOUBLE_RETURN && !feintDidRetreat) {
                        feintDidRetreat = true
                        2.1f
                    } else {
                        (4.2f + rng.nextFloat() * 4.0f) / nightIntensity.coerceAtLeast(0.7f)
                    }
                }
            }
            MonsterState.LUNGE_ATTACK -> Unit
        }

        scene.monsterAudibleLevel = when (scene.monsterState) {
            MonsterState.HIDDEN_HALL -> 0f
            MonsterState.BREATHING_OUTSIDE -> 0.42f
            MonsterState.CREEPING_DOOR -> 0.65f
            MonsterState.ENTERING_ROOM -> 0.82f
            MonsterState.APPROACHING_BED -> 1.0f
            MonsterState.RECOILING -> 0.5f
            else -> 0.25f
        }
    }

    private fun pickNextPattern(): MonsterPattern {
        val roll = rng.nextFloat()
        return when {
            elapsedHours >= 18f && roll < 0.38f -> MonsterPattern.TWILIGHT_RUSH
            roll < 0.28f -> MonsterPattern.SLOW_CREEP
            roll < 0.52f -> MonsterPattern.FEINT_KNOCK
            roll < 0.76f -> MonsterPattern.DOUBLE_RETURN
            else -> MonsterPattern.BREATH_STALK
        }
    }

    private fun updateFeedbackAndCamera(dt: Float) {
        val targetVignette = when (scene.monsterState) {
            MonsterState.APPROACHING_BED -> 0.75f + scene.monsterProgress * 0.25f
            MonsterState.ENTERING_ROOM -> 0.42f + scene.monsterProgress * 0.25f
            MonsterState.CREEPING_DOOR -> 0.22f
            MonsterState.BREATHING_OUTSIDE -> 0.14f
            else -> 0.05f
        }
        scene.dreadVignette = lerpToward(scene.dreadVignette, targetVignette, dt * 3f)
        scene.screenShake = (scene.screenShake - dt * 1.8f).coerceAtLeast(0f)
        scene.flashWhite = (scene.flashWhite - dt * 2.2f).coerceAtLeast(0f)
    }

    private fun lerpToward(current: Float, target: Float, step: Float): Float {
        return when {
            current < target -> (current + step).coerceAtMost(target)
            current > target -> (current - step).coerceAtLeast(target)
            else -> target
        }
    }
}
