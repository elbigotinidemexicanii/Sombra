package com.example

import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.GameStrings
import com.example.core.ScreenState
import com.example.ui.GameViewModel
import com.example.ui.components.SombraGameSurface
import com.example.ui.screens.AchievementsLeaderboardOverlay
import com.example.ui.screens.EndRunOverlay
import com.example.ui.screens.GameHudOverlay
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.SettingsOverlay
import com.example.ui.screens.StoryCinematicOverlay
import com.example.ui.theme.SombraTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Keep screen awake during suspenseful night guard gameplay & hide bars cleanly
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            SombraTheme {
                SombraAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onHostResume()
    }

    override fun onPause() {
        viewModel.onHostPause()
        super.onPause()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val isGamepad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (event.repeatCount == 0 && viewModel.handleKeyDown(keyCode, isGamepad)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (viewModel.handleKeyUp(keyCode)) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (viewModel.handleGenericMotion(event)) {
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}

@Composable
private fun SombraAppRoot(viewModel: GameViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val autoSave by viewModel.autoSave.collectAsStateWithLifecycle()
    val hud by viewModel.hud.collectAsStateWithLifecycle()
    val storyIndex by viewModel.storyIndex.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val inputMode by viewModel.inputMode.collectAsStateWithLifecycle()
    val gamepadConnected by viewModel.gamepadConnected.collectAsStateWithLifecycle()
    val rebindingAction by viewModel.rebindingAction.collectAsStateWithLifecycle()

    var achievementsTab by remember { mutableIntStateOf(0) }
    val strings = remember(settings.language) { GameStrings.get(settings.language) }

    // Safe back navigation for every secondary overlay/state
    BackHandler(enabled = screen != ScreenState.MENU) {
        when (screen) {
            ScreenState.PLAYING -> viewModel.pauseGame()
            ScreenState.PAUSED -> viewModel.resumeGame()
            ScreenState.SETTINGS, ScreenState.ACHIEVEMENTS -> viewModel.closeOverlay()
            ScreenState.STORY -> viewModel.skipStory()
            ScreenState.GAME_OVER, ScreenState.VICTORY -> viewModel.returnToMenu()
            ScreenState.MENU -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Keep the OpenGL ES 3D bedroom engine mounted behind gameplay & story cinematics
        if (screen == ScreenState.STORY || screen == ScreenState.PLAYING || screen == ScreenState.PAUSED || screen == ScreenState.SETTINGS) {
            SombraGameSurface(
                scene = viewModel.scene,
                graphicsQuality = settings.graphicsQuality,
                allowLookDrag = screen == ScreenState.PLAYING,
                onCameraDrag = viewModel::onCameraLookDrag,
                modifier = Modifier.fillMaxSize(),
            )
        }

        when (screen) {
            ScreenState.MENU -> {
                MainMenuScreen(
                    strings = strings,
                    savedRun = autoSave,
                    gamepadConnected = gamepadConnected,
                    onPlayNew = { viewModel.startNewGame(playIntroStory = false) },
                    onContinue = viewModel::continueSavedGame,
                    onOpenStory = viewModel::openStory,
                    onOpenAchievements = {
                        achievementsTab = 0
                        viewModel.openAchievements()
                    },
                    onOpenLeaderboard = {
                        achievementsTab = 1
                        viewModel.openAchievements()
                    },
                    onOpenSettings = viewModel::openSettings,
                )
            }
            ScreenState.STORY -> {
                StoryCinematicOverlay(
                    strings = strings,
                    frameIndex = storyIndex,
                    subtitlesEnabled = settings.subtitlesEnabled,
                    onSkip = viewModel::skipStory,
                )
            }
            ScreenState.PLAYING -> {
                GameHudOverlay(
                    strings = strings,
                    hud = hud,
                    showTouchControls = settings.showTouchControls,
                    subtitlesEnabled = settings.subtitlesEnabled,
                    inputMode = inputMode,
                    dreadVignette = hud.dreadVignette,
                    flashWhite = hud.flashWhite,
                    onTouchMove = viewModel::onTouchMove,
                    onTouchAlert = viewModel::onTouchAlert,
                    onTouchStealth = viewModel::onTouchStealth,
                    onPause = viewModel::pauseGame,
                    onDismissTutorial = viewModel::advanceTutorial,
                )
            }
            ScreenState.PAUSED -> {
                PauseOverlay(
                    strings = strings,
                    onResume = viewModel::resumeGame,
                    onSettings = viewModel::openSettings,
                    onMenu = viewModel::returnToMenu,
                )
            }
            ScreenState.SETTINGS -> {
                SettingsOverlay(
                    strings = strings,
                    settings = settings,
                    rebindingAction = rebindingAction,
                    onUpdate = viewModel::updateSettings,
                    onStartRebind = viewModel::startRebinding,
                    onResetBindings = viewModel::resetKeyBindings,
                    onClose = viewModel::closeOverlay,
                )
            }
            ScreenState.ACHIEVEMENTS -> {
                AchievementsLeaderboardOverlay(
                    strings = strings,
                    initialTab = achievementsTab,
                    achievements = achievements,
                    leaderboard = leaderboard,
                    playerAlias = settings.playerAlias,
                    onAliasChange = { alias -> viewModel.updateSettings { it.copy(playerAlias = alias) } },
                    onClose = viewModel::closeOverlay,
                )
            }
            ScreenState.GAME_OVER -> {
                EndRunOverlay(
                    strings = strings,
                    hud = hud,
                    victory = false,
                    onRetry = { viewModel.startNewGame(playIntroStory = false) },
                    onMenu = viewModel::returnToMenu,
                )
            }
            ScreenState.VICTORY -> {
                EndRunOverlay(
                    strings = strings,
                    hud = hud,
                    victory = true,
                    onRetry = { viewModel.startNewGame(playIntroStory = false) },
                    onMenu = viewModel::returnToMenu,
                )
            }
        }
    }
}
