package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TrackEntity::class,
        MixPresetEntity::class,
        AlarmEntity::class,
        SleepSessionLogEntity::class,
        AppNotificationEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun mixPresetDao(): MixPresetDao
    abstract fun alarmDao(): AlarmDao
    abstract fun sleepLogDao(): SleepSessionLogDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smilesleep.db",
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    seedDefaults(database)
                                }
                            }
                        }
                    })
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notifications` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `targetScreen` TEXT NOT NULL,
                        `isRead` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private suspend fun seedDefaults(db: AppDatabase) {
            val presets = listOf(
                MixPresetEntity(
                    name = "Cozy Rainstorm",
                    description = "Gentle rain layered with warm distant rumble",
                    channelLevelsJson = """{"rain":0.72,"storm":0.35,"brown":0.22}""",
                ),
                MixPresetEntity(
                    name = "Ocean & Fan",
                    description = "Steady bedroom fan blended with soft waves",
                    channelLevelsJson = """{"ocean":0.62,"fan":0.42}""",
                ),
                MixPresetEntity(
                    name = "Deep Focus Blanket",
                    description = "Low velvety brown noise with soft pink hiss",
                    channelLevelsJson = """{"brown":0.75,"pink":0.28}""",
                ),
                MixPresetEntity(
                    name = "Cabin Hearth",
                    description = "Warm fireplace crackle with light night rain",
                    channelLevelsJson = """{"fireplace":0.68,"rain":0.36}""",
                ),
            )
            presets.forEach { db.mixPresetDao().insert(it) }
        }
    }
}
