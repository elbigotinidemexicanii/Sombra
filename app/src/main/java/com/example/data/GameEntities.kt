package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val languageCode: String = "es",
    val graphicsQualityId: String = "medium",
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
    val difficultyId: String = "normal",
    val playerAlias: String = "Sombra",
    val keyMoveLeft: Int = android.view.KeyEvent.KEYCODE_A,
    val keyMoveRight: Int = android.view.KeyEvent.KEYCODE_D,
    val keyMoveUp: Int = android.view.KeyEvent.KEYCODE_W,
    val keyMoveDown: Int = android.view.KeyEvent.KEYCODE_S,
    val keyAlert: Int = android.view.KeyEvent.KEYCODE_SPACE,
    val keyStealth: Int = android.view.KeyEvent.KEYCODE_SHIFT_LEFT,
    val keyPause: Int = android.view.KeyEvent.KEYCODE_P,
    val padAlert: Int = android.view.KeyEvent.KEYCODE_BUTTON_A,
    val padStealth: Int = android.view.KeyEvent.KEYCODE_BUTTON_B,
    val padPause: Int = android.view.KeyEvent.KEYCODE_BUTTON_START,
)

@Entity(tableName = "autosave")
data class AutoSaveEntity(
    @PrimaryKey val id: Int = 1,
    val elapsedHours: Float,
    val score: Int,
    val scaresPrevented: Int,
    val closeCalls: Int,
    val difficultyId: String,
    val shadowEnergy: Float,
    val lampCharge: Float,
    val timestampMs: Long,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val idKey: String,
    val unlocked: Boolean,
    val unlockedAtMs: Long,
)

@Entity(tableName = "leaderboard")
data class LeaderboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alias: String,
    val hoursSurvived: Float,
    val scaresPrevented: Int,
    val score: Int,
    val difficultyId: String,
    val survivedFull: Boolean,
    val createdAtMs: Long,
)
