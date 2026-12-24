package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SettingsEntity::class,
        AutoSaveEntity::class,
        AchievementEntity::class,
        LeaderboardEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SombraDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun autoSaveDao(): AutoSaveDao
    abstract fun achievementDao(): AchievementDao
    abstract fun leaderboardDao(): LeaderboardDao

    companion object {
        @Volatile private var instance: SombraDatabase? = null

        fun getInstance(context: Context): SombraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SombraDatabase::class.java,
                    "sombra_offline.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
