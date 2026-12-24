package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.BinauralAudioEngine
import com.example.audio.VoiceNarrator
import com.example.core.AchievementId
import com.example.core.AchievementProgress
import com.example.core.AppLanguage
import com.example.core.ControlInputMode
import com.example.core.Difficulty
import com.example.core.GameAction
import com.example.core.GameStrings
import com.example.core.GraphicsQuality
import com.example.core.HudUiState
import com.example.core.KeyBindings
import com.example.core.LeaderboardRecord
import com.example.core.MonsterState
import com.example.core.SavedRun
import com.example.core.SceneRenderState
import com.example.core.ScreenState
import com.example.core.TutorialStep
import com.example.core.UserSettings
import com.example.core.VoiceSpeaker
import com.example.core.formatGameClock
import com.example.data.GameRepository
import com.example.data.SombraDatabase
import com.example.game.GameSimulation
import com.example.game.SimulationEvents
import com.example.game.StoryScript
import com.example.game.VoiceEventKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class GameViewModel(application: Application) : AndroidViewModel(application), SimulationEvents {

    private val repo = GameRepository(SombraDatabase.getInstance(application))
    val audio = BinauralAudioEngine()
    private val narrator = VoiceNarrator(application)
    val scene = SceneRenderState()
    private val sim = GameSimulation(scene, this)

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    val settings: StateFlow<UserSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val autoSave: StateFlow<SavedRun?> = repo.autoSave
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val achievements: StateFlow<List<AchievementProgress>> = repo.achievements
        .stateIn(viewModelScope, SharingStarted.Eagerly, AchievementId.entries.map { AchievementProgress(it, false, 0L) })

    val leaderboard: StateFlow<List<LeaderboardRecord>> = repo.leaderboard
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _screen = MutableStateFlow(ScreenState.MENU)
    val screen: StateFlow<ScreenState> = _screen.asStateFlow()

    private val _previousOverlayParent = MutableStateFlow(ScreenState.MENU)

    private val _hud = MutableStateFlow(HudUiState())
    val hud: StateFlow<HudUiState> = _hud.asStateFlow()

    private val _storyIndex = MutableStateFlow(0)
    val storyIndex: StateFlow<Int> = _storyIndex.asStateFlow()

    private val _inputMode = MutableStateFlow(ControlInputMode.TOUCH)
    val inputMode: StateFlow<ControlInputMode> = _inputMode.asStateFlow()

    private val _gamepadConnected = MutableStateFlow(false)
    val gamepadConnected: StateFlow<Boolean> = _gamepadConnected.asStateFlow()

    private val _rebindingAction = MutableStateFlow<GameAction?>(null)
    val rebindingAction: StateFlow<GameAction?> = _rebindingAction.asStateFlow()

    private var loopJob: Job? = null
    private var storyJob: Job? = null
    private var subtitleJob: Job? = null
    private var achievementToastJob: Job? = null

    private var kbLeft = false
    private var kbRight = false
    private var kbUp = false
    private var kbDown = false
    private var padX = 0f
    private var padY = 0f
    private var touchX = 0f
    private var touchY = 0f

    init {
        audio.start()
        refreshGamepadDetection()

        viewModelScope.launch {
            settings.collect { s ->
                applySettingsToEngines(s)
            }
        }
        startSimulationTicker()
    }

    private fun applySettingsToEngines(s: UserSettings) {
        scene.graphicsQuality = s.graphicsQuality
        scene.particleMultiplier = s.particleMultiplier
        scene.autoCamera = s.autoCamera

        audio.masterVolume = s.masterVolume
        audio.ambientVolume = s.ambientVolume
        audio.binauralVolume = s.binauralVolume
        audio.binauralBoost = s.binauralHeadphonesBoost

        narrator.enabled = s.voiceEnabled
        narrator.volume = s.voiceVolume * s.masterVolume
        narrator.setLanguage(s.language)
    }

    fun refreshGamepadDetection() {
        val ids = InputDevice.getDeviceIds()
        val hasPad = ids.any { id ->
            val dev = InputDevice.getDevice(id) ?: return@any false
            val src = dev.sources
            (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        }
        _gamepadConnected.value = hasPad
        if (hasPad) _inputMode.value = ControlInputMode.GAMEPAD
    }

    private fun startSimulationTicker() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000.0f).coerceIn(0.004f, 0.05f)
                lastNs = now

                val currentScreen = _screen.value
                audio.inGameplay = currentScreen == ScreenState.PLAYING
                audio.dayFactor = when {
                    scene.elapsedHours < 6.5f -> 0f
                    scene.elapsedHours < 9.5f -> (scene.elapsedHours - 6.5f) / 3f
                    scene.elapsedHours < 17.5f -> 1f
                    else -> (1f - (scene.elapsedHours - 17.5f) / 4.5f * 0.7f).coerceAtLeast(0.3f)
                }

                if (currentScreen == ScreenState.PLAYING) {
                    val mx = (touchX + padX + (if (kbRight) 1f else 0f) - (if (kbLeft) 1f else 0f)).coerceIn(-1f, 1f)
                    val my = (touchY + padY + (if (kbUp) 1f else 0f) - (if (kbDown) 1f else 0f)).coerceIn(-1f, 1f)
                    sim.moveX = mx
                    sim.moveY = my
                    sim.step(dt)

                    // Update binaural engine live spatial cues
                    audio.monsterState = scene.monsterState
                    audio.monsterProgress = scene.monsterProgress
                    audio.monsterDanger = scene.monsterAudibleLevel
                    audio.monsterPan = scene.binauralPanHint
                    audio.lampOn = scene.lampPower > 0.5f
                    audio.sombraMoving = abs(mx)
                    audio.sombraStealth = scene.sombraStealth

                    val phaseKey = when {
                        scene.elapsedHours < 2f -> "phase_night"
                        scene.elapsedHours < 6.5f -> "phase_midnight"
                        scene.elapsedHours < 9.5f -> "phase_dawn"
                        scene.elapsedHours < 18.5f -> "phase_day"
                        else -> "phase_dusk"
                    }

                    _hud.update { prev ->
                        prev.copy(
                            elapsedHours = scene.elapsedHours,
                            formattedClock = formatGameClock(scene.elapsedHours),
                            dayPhaseLabelKey = phaseKey,
                            score = sim.score,
                            scaresPrevented = sim.scaresPrevented,
                            closeCalls = sim.closeCalls,
                            shadowEnergy = scene.shadowEnergy,
                            lampCharge = scene.lampCharge,
                            luisWakeProgress = scene.luisWakeProgress,
                            luisState = scene.luisState,
                            monsterState = scene.monsterState,
                            monsterDanger = scene.monsterAudibleLevel,
                            monsterEarPan = scene.binauralPanHint,
                            monsterAgitation = scene.monsterAgitation,
                            isAlerting = sim.alertHeld,
                            isStealthed = sim.stealthHeld,
                            nearBedLamp = scene.sombraWallPos >= 0.45f,
                            lampOn = scene.lampPower > 0.5f,
                            tutorialStep = sim.tutorialStep,
                            dreadVignette = scene.dreadVignette,
                            flashWhite = scene.flashWhite,
                        )
                    }
                }
                delay(16L)
            }
        }
    }

    // --- Navigation ---
    fun startNewGame(playIntroStory: Boolean = false) {
        narrator.stop()
        if (playIntroStory) {
            openStory()
            return
        }
        val s = settings.value
        _hud.value = HudUiState(bestScore = leaderboard.value.firstOrNull()?.score ?: 0)
        sim.resetNewRun(s.difficulty, s.tutorialEnabled)
        _screen.value = ScreenState.PLAYING
        audio.setPaused(false)
    }

    fun continueSavedGame() {
        val saved = autoSave.value ?: return startNewGame(false)
        narrator.stop()
        _hud.value = HudUiState(
            elapsedHours = saved.elapsedHours,
            formattedClock = formatGameClock(saved.elapsedHours),
            score = saved.score,
            scaresPrevented = saved.scaresPrevented,
            closeCalls = saved.closeCalls,
            bestScore = leaderboard.value.firstOrNull()?.score ?: 0,
        )
        sim.restoreFromSave(saved)
        _screen.value = ScreenState.PLAYING
        audio.setPaused(false)
    }

    fun openStory() {
        storyJob?.cancel()
        narrator.stop()
        scene.inMenuPreview = false
        scene.inStoryMode = true
        _storyIndex.value = 0
        _screen.value = ScreenState.STORY

        val langStrings = GameStrings.get(settings.value.language)
        storyJob = viewModelScope.launch {
            for (frame in StoryScript.frames) {
                _storyIndex.value = frame.index
                scene.storyFrameIndex = frame.index
                val pair = langStrings.storyLines.getOrNull(frame.index)
                if (pair != null) {
                    showSubtitle(pair.second, pair.first, (frame.durationSec * 1000f).toLong())
                    narrator.speak(pair.second, pair.first)
                }
                delay((frame.durationSec * 1000f).toLong())
            }
            finishStoryIntoGame()
        }
    }

    fun skipStory() {
        storyJob?.cancel()
        narrator.stop()
        finishStoryIntoGame()
    }

    private fun finishStoryIntoGame() {
        scene.inStoryMode = false
        _hud.update { it.copy(activeSubtitle = null, activeSubtitleSpeaker = null) }
        startNewGame(playIntroStory = false)
    }

    fun pauseGame() {
        if (_screen.value == ScreenState.PLAYING) {
            sim.active = false
            saveProgressNow()
            _screen.value = ScreenState.PAUSED
        }
    }

    fun resumeGame() {
        if (_screen.value == ScreenState.PAUSED) {
            sim.active = true
            _screen.value = ScreenState.PLAYING
        }
    }

    fun returnToMenu() {
        storyJob?.cancel()
        narrator.stop()
        if (_screen.value == ScreenState.PLAYING || _screen.value == ScreenState.PAUSED) {
            saveProgressNow()
        }
        sim.active = false
        scene.inStoryMode = false
        scene.inMenuPreview = true
        scene.lampPower = 0.25f
        scene.monsterDoorOpen = 0.14f
        scene.monsterProgress = 0f
        scene.monsterState = MonsterState.HIDDEN_HALL
        _screen.value = ScreenState.MENU
        _hud.update { it.copy(activeSubtitle = null, activeSubtitleSpeaker = null) }
    }

    fun openSettings() {
        if (_screen.value != ScreenState.SETTINGS) {
            _previousOverlayParent.value = _screen.value
            if (_screen.value == ScreenState.PLAYING) sim.active = false
            _screen.value = ScreenState.SETTINGS
        }
    }

    fun openAchievements() {
        if (_screen.value != ScreenState.ACHIEVEMENTS) {
            _previousOverlayParent.value = _screen.value
            _screen.value = ScreenState.ACHIEVEMENTS
        }
    }

    fun closeOverlay() {
        _rebindingAction.value = null
        val target = _previousOverlayParent.value
        _screen.value = target
        if (target == ScreenState.PLAYING) {
            sim.active = true
        }
    }

    fun advanceTutorial() {
        sim.tutorialStep = TutorialStep.DONE
        _hud.update { it.copy(tutorialStep = TutorialStep.DONE) }
        updateSettings { it.copy(tutorialEnabled = false) }
    }

    private fun saveProgressNow() {
        if (sim.elapsedHours >= 0.08f && sim.elapsedHours < 22f) {
            viewModelScope.launch {
                repo.saveRun(sim.buildSaveSnapshot())
            }
        }
    }

    // --- Settings updates ---
    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val next = transform(settings.value)
        viewModelScope.launch {
            repo.saveSettings(next)
        }
    }

    fun startRebinding(action: GameAction?) {
        _rebindingAction.value = action
    }

    fun resetKeyBindings() {
        updateSettings { it.copy(keyBindings = KeyBindings()) }
        _rebindingAction.value = null
    }

    // --- Input Handling (Touch, Keyboard, Mouse, Gamepad) ---
    fun onTouchMove(dx: Float, dy: Float) {
        _inputMode.value = ControlInputMode.TOUCH
        touchX = dx.coerceIn(-1f, 1f)
        touchY = dy.coerceIn(-1f, 1f)
    }

    fun onTouchAlert(held: Boolean) {
        _inputMode.value = ControlInputMode.TOUCH
        sim.alertHeld = held
    }

    fun onTouchStealth(held: Boolean) {
        _inputMode.value = ControlInputMode.TOUCH
        sim.stealthHeld = held
    }

    fun onCameraLookDrag(deltaX: Float, deltaY: Float) {
        sim.lookYawDelta = (sim.lookYawDelta + deltaX * 0.0028f).coerceIn(-0.15f, 0.15f)
        sim.lookPitchDelta = (sim.lookPitchDelta - deltaY * 0.0022f).coerceIn(-0.12f, 0.12f)
    }

    fun handleKeyDown(keyCode: Int, isGamepad: Boolean): Boolean {
        val rebind = _rebindingAction.value
        if (rebind != null) {
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                _rebindingAction.value = null
                return true
            }
            updateSettings { s ->
                s.copy(keyBindings = s.keyBindings.withKeyCode(rebind, keyCode))
            }
            _rebindingAction.value = null
            return true
        }

        _inputMode.value = if (isGamepad) ControlInputMode.GAMEPAD else ControlInputMode.KEYBOARD_MOUSE
        if (isGamepad) _gamepadConnected.value = true

        val binds = settings.value.keyBindings
        if (keyCode == binds.pause || keyCode == binds.padPause || keyCode == KeyEvent.KEYCODE_ESCAPE) {
            return when (_screen.value) {
                ScreenState.PLAYING -> { pauseGame(); true }
                ScreenState.PAUSED -> { resumeGame(); true }
                ScreenState.STORY -> { skipStory(); true }
                ScreenState.SETTINGS, ScreenState.ACHIEVEMENTS -> { closeOverlay(); true }
                else -> false
            }
        }

        if (_screen.value != ScreenState.PLAYING) return false

        when (keyCode) {
            binds.moveLeft, KeyEvent.KEYCODE_DPAD_LEFT -> { kbLeft = true; return true }
            binds.moveRight, KeyEvent.KEYCODE_DPAD_RIGHT -> { kbRight = true; return true }
            binds.moveUp, KeyEvent.KEYCODE_DPAD_UP -> { kbUp = true; return true }
            binds.moveDown, KeyEvent.KEYCODE_DPAD_DOWN -> { kbDown = true; return true }
            binds.alert, binds.padAlert, KeyEvent.KEYCODE_ENTER -> { sim.alertHeld = true; return true }
            binds.stealth, binds.padStealth, KeyEvent.KEYCODE_C -> { sim.stealthHeld = true; return true }
        }
        return false
    }

    fun handleKeyUp(keyCode: Int): Boolean {
        val binds = settings.value.keyBindings
        when (keyCode) {
            binds.moveLeft, KeyEvent.KEYCODE_DPAD_LEFT -> { kbLeft = false; return true }
            binds.moveRight, KeyEvent.KEYCODE_DPAD_RIGHT -> { kbRight = false; return true }
            binds.moveUp, KeyEvent.KEYCODE_DPAD_UP -> { kbUp = false; return true }
            binds.moveDown, KeyEvent.KEYCODE_DPAD_DOWN -> { kbDown = false; return true }
            binds.alert, binds.padAlert, KeyEvent.KEYCODE_ENTER -> { sim.alertHeld = false; return true }
            binds.stealth, binds.padStealth, KeyEvent.KEYCODE_C -> { sim.stealthHeld = false; return true }
        }
        return false
    }

    fun handleGenericMotion(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK &&
            (event.source and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD
        ) {
            return false
        }
        _inputMode.value = ControlInputMode.GAMEPAD
        _gamepadConnected.value = true

        val lx = deadZone(event.getAxisValue(MotionEvent.AXIS_X))
        val ly = deadZone(event.getAxisValue(MotionEvent.AXIS_Y))
        val rx = deadZone(event.getAxisValue(MotionEvent.AXIS_Z))
        val ry = deadZone(event.getAxisValue(MotionEvent.AXIS_RZ))
        val hatX = deadZone(event.getAxisValue(MotionEvent.AXIS_HAT_X))
        val hatY = deadZone(event.getAxisValue(MotionEvent.AXIS_HAT_Y))

        padX = if (abs(hatX) > 0.1f) hatX else lx
        padY = if (abs(hatY) > 0.1f) -hatY else -ly
        if (abs(rx) > 0.05f || abs(ry) > 0.05f) {
            sim.lookYawDelta = rx * 0.05f
            sim.lookPitchDelta = -ry * 0.035f
        }
        val rTrig = event.getAxisValue(MotionEvent.AXIS_RTRIGGER)
        val lTrig = event.getAxisValue(MotionEvent.AXIS_LTRIGGER)
        if (rTrig > 0.45f) sim.alertHeld = true
        else if (lTrig > 0.45f) sim.stealthHeld = true
        return true
    }

    private fun deadZone(v: Float): Float = if (abs(v) < 0.16f) 0f else v

    // --- SimulationEvents Callbacks ---
    override fun onDoorCreak(pan: Float) {
        audio.triggerDoorCreak(pan)
        vibrate(45L, 90)
    }

    override fun onDoorSlam(pan: Float) {
        audio.triggerDoorSlam(pan)
        vibrate(95L, 190)
    }

    override fun onFootstep(pan: Float, proximity: Float) {
        audio.triggerFootstep(pan, proximity)
    }

    override fun onShadowAlert(pan: Float) {
        audio.triggerShadowAlert(pan)
        vibrate(24L, 70)
    }

    override fun onLampClick(turnOn: Boolean) {
        audio.triggerLampClick(turnOn)
        if (turnOn) vibrate(60L, 140)
    }

    override fun onJumpScare() {
        audio.triggerJumpScare()
        vibrate(320L, 255)
    }

    override fun onDawnChime() {
        audio.triggerDawnChime()
    }

    override fun onAutoSave(run: SavedRun) {
        viewModelScope.launch {
            repo.saveRun(run)
            _hud.update { it.copy(autosavePulseMs = System.currentTimeMillis()) }
        }
    }

    override fun onAchievement(id: AchievementId) {
        val current = achievements.value.firstOrNull { it.id == id }
        if (current?.unlocked == true) return
        viewModelScope.launch {
            repo.unlockAchievement(id)
            audio.triggerAchievementPing()
            achievementToastJob?.cancel()
            achievementToastJob = launch {
                _hud.update { it.copy(newlyUnlockedAchievement = id) }
                delay(3200L)
                _hud.update { it.copy(newlyUnlockedAchievement = null) }
            }
        }
    }

    override fun onVoiceLine(kind: VoiceEventKind) {
        val st = GameStrings.get(settings.value.language)
        val (speaker, line) = when (kind) {
            VoiceEventKind.MONSTER_NEAR -> VoiceSpeaker.SOMBRA to st.voiceMonsterNear
            VoiceEventKind.WAKE_WARNING -> VoiceSpeaker.SOMBRA to st.voiceWakeWarning
            VoiceEventKind.LAMP_SUCCESS -> VoiceSpeaker.LUIS to st.voiceLampSuccess
            VoiceEventKind.DAWN_RELIEF -> VoiceSpeaker.NARRATOR to st.voiceDawnRelief
            VoiceEventKind.DUSK_FINAL -> VoiceSpeaker.NARRATOR to st.voiceDuskFinal
        }
        showSubtitle(line, speaker, 3400L)
        narrator.speak(line, speaker)
    }

    override fun onGameOver(
        survived: Boolean,
        elapsedHours: Float,
        score: Int,
        scaresPrevented: Int,
        closeCalls: Int,
    ) {
        val prevBest = leaderboard.value.firstOrNull()?.score ?: 0
        viewModelScope.launch {
            repo.clearAutoSave()
            repo.recordLeaderboardScore(
                alias = settings.value.playerAlias,
                hoursSurvived = elapsedHours,
                scaresPrevented = scaresPrevented,
                score = score,
                difficulty = settings.value.difficulty,
                survivedFull = survived,
            )
        }
        _hud.update {
            it.copy(
                elapsedHours = elapsedHours,
                formattedClock = formatGameClock(elapsedHours),
                score = score,
                scaresPrevented = scaresPrevented,
                closeCalls = closeCalls,
                runResultSurvived = survived,
                bestScore = maxOf(prevBest, score),
                isNewRecord = score > prevBest && score > 0,
            )
        }
        _screen.value = if (survived) ScreenState.VICTORY else ScreenState.GAME_OVER
    }

    private fun showSubtitle(text: String, speaker: VoiceSpeaker, durationMs: Long) {
        if (!settings.value.subtitlesEnabled) return
        subtitleJob?.cancel()
        subtitleJob = viewModelScope.launch {
            _hud.update { it.copy(activeSubtitle = text, activeSubtitleSpeaker = speaker) }
            delay(durationMs)
            _hud.update { it.copy(activeSubtitle = null, activeSubtitleSpeaker = null) }
        }
    }

    private fun vibrate(ms: Long, amplitude: Int) {
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }

    fun onHostPause() {
        audio.setPaused(true)
        if (_screen.value == ScreenState.PLAYING) {
            pauseGame()
        }
    }

    fun onHostResume() {
        audio.setPaused(false)
        refreshGamepadDetection()
    }

    override fun onCleared() {
        super.onCleared()
        loopJob?.cancel()
        storyJob?.cancel()
        audio.stop()
        narrator.shutdown()
    }
}
