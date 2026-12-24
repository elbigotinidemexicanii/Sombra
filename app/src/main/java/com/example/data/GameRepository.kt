package com.example.data

import com.example.core.AchievementId
import com.example.core.AchievementProgress
import com.example.core.AppLanguage
import com.example.core.Difficulty
import com.example.core.GraphicsQuality
import com.example.core.KeyBindings
import com.example.core.LeaderboardRecord
import com.example.core.SavedRun
import com.example.core.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val db: SombraDatabase) {

    val settings: Flow<UserSettings> = db.settingsDao().observeSettings().map { e ->
        e?.toDomain() ?: UserSettings()
    }

    val autoSave: Flow<SavedRun?> = db.autoSaveDao().observeAutoSave().map { e ->
        e?.let {
            SavedRun(
                elapsedHours = it.elapsedHours,
                score = it.score,
                scaresPrevented = it.scaresPrevented,
                closeCalls = it.closeCalls,
                difficulty = Difficulty.fromId(it.difficultyId),
                shadowEnergy = it.shadowEnergy,
                lampCharge = it.lampCharge,
                timestampMs = it.timestampMs,
            )
        }
    }

    val achievements: Flow<List<AchievementProgress>> = db.achievementDao().observeAll().map { rows ->
        val map = rows.associateBy { it.idKey }
        AchievementId.entries.map { id ->
            val row = map[id.key]
            AchievementProgress(
                id = id,
                unlocked = row?.unlocked == true,
                unlockedAtMs = row?.unlockedAtMs ?: 0L,
            )
        }
    }

    val leaderboard: Flow<List<LeaderboardRecord>> = db.leaderboardDao().observeTopScores().map { rows ->
        rows.map {
            LeaderboardRecord(
                id = it.id,
                alias = it.alias,
                hoursSurvived = it.hoursSurvived,
                scaresPrevented = it.scaresPrevented,
                score = it.score,
                difficulty = Difficulty.fromId(it.difficultyId),
                survivedFull = it.survivedFull,
                createdAtMs = it.createdAtMs,
            )
        }
    }

    suspend fun saveSettings(settings: UserSettings) {
        db.settingsDao().saveSettings(settings.toEntity())
    }

    suspend fun saveRun(run: SavedRun) {
        db.autoSaveDao().saveRun(
            AutoSaveEntity(
                id = 1,
                elapsedHours = run.elapsedHours,
                score = run.score,
                scaresPrevented = run.scaresPrevented,
                closeCalls = run.closeCalls,
                difficultyId = run.difficulty.id,
                shadowEnergy = run.shadowEnergy,
                lampCharge = run.lampCharge,
                timestampMs = run.timestampMs,
            )
        )
    }

    suspend fun clearAutoSave() {
        db.autoSaveDao().clearSave()
    }

    suspend fun unlockAchievement(id: AchievementId) {
        db.achievementDao().upsert(
            AchievementEntity(
                idKey = id.key,
                unlocked = true,
                unlockedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun recordLeaderboardScore(
        alias: String,
        hoursSurvived: Float,
        scaresPrevented: Int,
        score: Int,
        difficulty: Difficulty,
        survivedFull: Boolean,
    ) {
        if (score <= 0 && hoursSurvived < 0.25f) return
        db.leaderboardDao().insertScore(
            LeaderboardEntity(
                alias = alias.trim().ifEmpty { "Sombra" }.take(18),
                hoursSurvived = hoursSurvived,
                scaresPrevented = scaresPrevented,
                score = score,
                difficultyId = difficulty.id,
                survivedFull = survivedFull,
                createdAtMs = System.currentTimeMillis(),
            )
        )
    }

    private fun SettingsEntity.toDomain(): UserSettings = UserSettings(
        language = AppLanguage.fromCode(languageCode),
        graphicsQuality = GraphicsQuality.fromId(graphicsQualityId),
        particleMultiplier = particleMultiplier.coerceIn(0.25f, 1.5f),
        autoCamera = autoCamera,
        showTouchControls = showTouchControls,
        masterVolume = masterVolume.coerceIn(0f, 1f),
        ambientVolume = ambientVolume.coerceIn(0f, 1f),
        binauralVolume = binauralVolume.coerceIn(0f, 1f),
        voiceVolume = voiceVolume.coerceIn(0f, 1f),
        subtitlesEnabled = subtitlesEnabled,
        voiceEnabled = voiceEnabled,
        binauralHeadphonesBoost = binauralHeadphonesBoost,
        tutorialEnabled = tutorialEnabled,
        difficulty = Difficulty.fromId(difficultyId),
        playerAlias = playerAlias.ifBlank { "Sombra" },
        keyBindings = KeyBindings(
            moveLeft = keyMoveLeft,
            moveRight = keyMoveRight,
            moveUp = keyMoveUp,
            moveDown = keyMoveDown,
            alert = keyAlert,
            stealth = keyStealth,
            pause = keyPause,
            padAlert = padAlert,
            padStealth = padStealth,
            padPause = padPause,
        ),
    )

    private fun UserSettings.toEntity(): SettingsEntity = SettingsEntity(
        id = 1,
        languageCode = language.code,
        graphicsQualityId = graphicsQuality.id,
        particleMultiplier = particleMultiplier,
        autoCamera = autoCamera,
        showTouchControls = showTouchControls,
        masterVolume = masterVolume,
        ambientVolume = ambientVolume,
        binauralVolume = binauralVolume,
        voiceVolume = voiceVolume,
        subtitlesEnabled = subtitlesEnabled,
        voiceEnabled = voiceEnabled,
        binauralHeadphonesBoost = binauralHeadphonesBoost,
        tutorialEnabled = tutorialEnabled,
        difficultyId = difficulty.id,
        playerAlias = playerAlias,
        keyMoveLeft = keyBindings.moveLeft,
        keyMoveRight = keyBindings.moveRight,
        keyMoveUp = keyBindings.moveUp,
        keyMoveDown = keyBindings.moveDown,
        keyAlert = keyBindings.alert,
        keyStealth = keyBindings.stealth,
        keyPause = keyBindings.pause,
        padAlert = keyBindings.padAlert,
        padStealth = keyBindings.padStealth,
        padPause = keyBindings.padPause,
    )
}
