package com.example.core

import android.view.KeyEvent

enum class ScreenState {
    MENU,
    STORY,
    PLAYING,
    PAUSED,
    GAME_OVER,
    VICTORY,
    SETTINGS,
    ACHIEVEMENTS,
}

enum class AppLanguage(val code: String, val displayName: String, val localeTag: String) {
    ES("es", "Español", "es-ES"),
    EN("en", "English", "en-US"),
    FR("fr", "Français", "fr-FR"),
    PT("pt", "Português", "pt-BR");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: ES
    }
}

enum class GraphicsQuality(
    val id: String,
    val resolutionScale: Float,
    val particleCount: Int,
    val highDetailLighting: Boolean,
    val enableFog: Boolean,
    val enableRain: Boolean,
) {
    LOW("low", 0.65f, 45, false, false, false),
    MEDIUM("medium", 0.80f, 95, true, true, true),
    HIGH("high", 0.95f, 160, true, true, true),
    ULTRA("ultra", 1.0f, 240, true, true, true);

    companion object {
        fun fromId(id: String): GraphicsQuality = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class Difficulty(
    val id: String,
    val monsterSpeedMult: Float,
    val wakeSpeedMult: Float,
    val scoreMult: Float,
    val hoursPerMinute: Float,
) {
    NORMAL("normal", 1.0f, 1.0f, 1.0f, 5.2f),
    NIGHTMARE("nightmare", 1.28f, 0.86f, 1.5f, 4.6f),
    STORY("story", 0.78f, 1.25f, 0.75f, 6.0f);

    companion object {
        fun fromId(id: String): Difficulty = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class GameAction(val key: String) {
    MOVE_LEFT("left"),
    MOVE_RIGHT("right"),
    MOVE_UP("up"),
    MOVE_DOWN("down"),
    ALERT("alert"),
    STEALTH("stealth"),
    PAUSE("pause"),
}

data class KeyBindings(
    val moveLeft: Int = KeyEvent.KEYCODE_A,
    val moveRight: Int = KeyEvent.KEYCODE_D,
    val moveUp: Int = KeyEvent.KEYCODE_W,
    val moveDown: Int = KeyEvent.KEYCODE_S,
    val alert: Int = KeyEvent.KEYCODE_SPACE,
    val stealth: Int = KeyEvent.KEYCODE_SHIFT_LEFT,
    val pause: Int = KeyEvent.KEYCODE_P,
    val padAlert: Int = KeyEvent.KEYCODE_BUTTON_A,
    val padStealth: Int = KeyEvent.KEYCODE_BUTTON_B,
    val padPause: Int = KeyEvent.KEYCODE_BUTTON_START,
) {
    fun keyCodeFor(action: GameAction): Int = when (action) {
        GameAction.MOVE_LEFT -> moveLeft
        GameAction.MOVE_RIGHT -> moveRight
        GameAction.MOVE_UP -> moveUp
        GameAction.MOVE_DOWN -> moveDown
        GameAction.ALERT -> alert
        GameAction.STEALTH -> stealth
        GameAction.PAUSE -> pause
    }

    fun withKeyCode(action: GameAction, code: Int): KeyBindings = when (action) {
        GameAction.MOVE_LEFT -> copy(moveLeft = code)
        GameAction.MOVE_RIGHT -> copy(moveRight = code)
        GameAction.MOVE_UP -> copy(moveUp = code)
        GameAction.MOVE_DOWN -> copy(moveDown = code)
        GameAction.ALERT -> copy(alert = code)
        GameAction.STEALTH -> copy(stealth = code)
        GameAction.PAUSE -> copy(pause = code)
    }

    companion object {
        fun formatKeyName(code: Int): String = when (code) {
            KeyEvent.KEYCODE_SPACE -> "SPACE"
            KeyEvent.KEYCODE_SHIFT_LEFT -> "SHIFT"
            KeyEvent.KEYCODE_SHIFT_RIGHT -> "R-SHIFT"
            KeyEvent.KEYCODE_DPAD_LEFT -> "←"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "→"
            KeyEvent.KEYCODE_DPAD_UP -> "↑"
            KeyEvent.KEYCODE_DPAD_DOWN -> "↓"
            KeyEvent.KEYCODE_BUTTON_A -> "BTN A"
            KeyEvent.KEYCODE_BUTTON_B -> "BTN B"
            KeyEvent.KEYCODE_BUTTON_X -> "BTN X"
            KeyEvent.KEYCODE_BUTTON_Y -> "BTN Y"
            KeyEvent.KEYCODE_BUTTON_START -> "START"
            KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
            KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
            else -> KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
        }
    }
}

enum class VoiceSpeaker {
    NARRATOR,
    SOMBRA,
    LUIS,
    MONSTRUO,
}

enum class ControlInputMode {
    TOUCH,
    GAMEPAD,
    KEYBOARD_MOUSE,
}

enum class LuisState {
    SLEEPING,
    STIRRING,
    WAKING_LAMP,
    SAFE_LAMP_ON,
    SCARED,
}

enum class MonsterState {
    HIDDEN_HALL,
    BREATHING_OUTSIDE,
    CREEPING_DOOR,
    ENTERING_ROOM,
    APPROACHING_BED,
    RECOILING,
    SLAMMING_DOOR,
    LUNGE_ATTACK,
}

enum class MonsterPattern {
    SLOW_CREEP,
    FEINT_KNOCK,
    DOUBLE_RETURN,
    BREATH_STALK,
    TWILIGHT_RUSH,
}

enum class TutorialStep(val index: Int) {
    MOVE(0),
    ALERT(1),
    STEALTH(2),
    LISTEN(3),
    DONE(4),
}

enum class AchievementId(val key: String) {
    FIRST_ALERT("first_alert"),
    MIDNIGHT("midnight"),
    DAWN_LIGHT("dawn_light"),
    DAY_GUARD("day_guard"),
    FULL_SURVIVAL("full_survival"),
    SHADOW_EARS("shadow_ears"),
    NO_CLOSE_CALL("no_close_call"),
    FEINT_MASTER("feint_master"),
    LAMP_SPEED("lamp_speed"),
    NIGHTMARE_HERO("nightmare_hero"),
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.ES,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val particleMultiplier: Float = 1.0f,
    val autoCamera: Boolean = true,
    val showTouchControls: Boolean = true,
    val masterVolume: Float = 0.85f,
    val ambientVolume: Float = 0.7f,
    val binauralVolume: Float = 0.9f,
    val voiceVolume: Float = 0.85f,
    val subtitlesEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val binauralHeadphonesBoost: Boolean = true,
    val tutorialEnabled: Boolean = true,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val playerAlias: String = "Sombra",
    val keyBindings: KeyBindings = KeyBindings(),
)

data class SavedRun(
    val elapsedHours: Float,
    val score: Int,
    val scaresPrevented: Int,
    val closeCalls: Int,
    val difficulty: Difficulty,
    val shadowEnergy: Float,
    val lampCharge: Float,
    val timestampMs: Long,
)

data class AchievementProgress(
    val id: AchievementId,
    val unlocked: Boolean,
    val unlockedAtMs: Long,
)

data class LeaderboardRecord(
    val id: Long,
    val alias: String,
    val hoursSurvived: Float,
    val scaresPrevented: Int,
    val score: Int,
    val difficulty: Difficulty,
    val survivedFull: Boolean,
    val createdAtMs: Long,
)

data class StoryFrame(
    val index: Int,
    val speaker: VoiceSpeaker,
    val durationSec: Float,
    val camPosX: Float,
    val camPosY: Float,
    val camPosZ: Float,
    val lookAtX: Float,
    val lookAtY: Float,
    val lookAtZ: Float,
    val doorOpen: Float,
    val monsterVisible: Float,
    val shadowWallPos: Float,
    val shadowEmerge: Float,
    val lampLevel: Float,
    val timeOfNight: Float, // 0 = 10PM, 1 = 8PM next day
)

/**
 * Shared thread-safe snapshot written by GameSimulation and read by GL renderer & Compose HUD.
 */
class SceneRenderState {
    // 0.0 = 10:00 PM -> 22.0 = 8:00 PM next day
    @Volatile var elapsedHours: Float = 0f

    // Player: Sombra moves along wall track 0f (near door/left) -> 1f (right beside bed/lamp)
    @Volatile var sombraWallPos: Float = 0.72f
    @Volatile var sombraWallHeight: Float = 0.45f
    @Volatile var sombraEmerge: Float = 0f // 0 = flat on wall, 1 = peeled out alerting Luis
    @Volatile var sombraStealth: Float = 0f // 0 = normal, 1 = sunk deep into dark shadow
    @Volatile var alertRipple: Float = 0f // expanding ghostly ring
    @Volatile var shadowEnergy: Float = 1f

    // Luis
    @Volatile var luisWakeProgress: Float = 0f // 0..1
    @Volatile var luisState: LuisState = LuisState.SLEEPING
    @Volatile var lampPower: Float = 0f // 0 = off, 1 = full bright warm light
    @Volatile var lampFlicker: Float = 0f
    @Volatile var lampCharge: Float = 1f

    // Monstruo
    @Volatile var monsterState: MonsterState = MonsterState.HIDDEN_HALL
    @Volatile var monsterDoorOpen: Float = 0f // 0 closed, 1 wide open
    @Volatile var monsterProgress: Float = 0f // 0 deep in hall, 1 right at bed
    @Volatile var monsterEyeGlow: Float = 0f
    @Volatile var monsterLateral: Float = 0f // slight left/right sway (-1..1)
    @Volatile var monsterAgitation: Float = 0f // 0..1

    // Camera
    @Volatile var cameraYawOffset: Float = 0f
    @Volatile var cameraPitchOffset: Float = 0f
    @Volatile var screenShake: Float = 0f
    @Volatile var dreadVignette: Float = 0f
    @Volatile var flashWhite: Float = 0f

    // Mode flags
    @Volatile var inStoryMode: Boolean = false
    @Volatile var inMenuPreview: Boolean = true
    @Volatile var storyFrameIndex: Int = 0
    @Volatile var storyFrameProgress: Float = 0f

    // Settings
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
    @Volatile var particleMultiplier: Float = 1.0f
    @Volatile var autoCamera: Boolean = true
    @Volatile var binauralPanHint: Float = 0f // -1 left ear, 0 center, 1 right ear
    @Volatile var monsterAudibleLevel: Float = 0f
}

data class HudUiState(
    val elapsedHours: Float = 0f,
    val formattedClock: String = "10:00 PM",
    val dayPhaseLabelKey: String = "phase_night",
    val score: Int = 0,
    val scaresPrevented: Int = 0,
    val closeCalls: Int = 0,
    val shadowEnergy: Float = 1f,
    val lampCharge: Float = 1f,
    val luisWakeProgress: Float = 0f,
    val luisState: LuisState = LuisState.SLEEPING,
    val monsterState: MonsterState = MonsterState.HIDDEN_HALL,
    val monsterDanger: Float = 0f,
    val monsterEarPan: Float = 0f,
    val monsterAgitation: Float = 0f,
    val isAlerting: Boolean = false,
    val isStealthed: Boolean = false,
    val nearBedLamp: Boolean = true,
    val lampOn: Boolean = false,
    val tutorialStep: TutorialStep = TutorialStep.MOVE,
    val activeSubtitle: String? = null,
    val activeSubtitleSpeaker: VoiceSpeaker? = null,
    val newlyUnlockedAchievement: AchievementId? = null,
    val autosavePulseMs: Long = 0L,
    val runResultSurvived: Boolean = false,
    val bestScore: Int = 0,
    val isNewRecord: Boolean = false,
    val dreadVignette: Float = 0f,
    val flashWhite: Float = 0f,
)

fun formatGameClock(elapsedHours: Float): String {
    val clamped = elapsedHours.coerceIn(0f, 22f)
    val totalMinutes = (22 * 60 + (clamped * 60f).toInt()) % (24 * 60)
    val hour24 = totalMinutes / 60
    val minute = totalMinutes % 60
    val suffix = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "%d:%02d %s".format(hour12, minute, suffix)
}
