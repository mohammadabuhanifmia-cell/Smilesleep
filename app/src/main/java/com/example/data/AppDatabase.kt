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
        ScheduledAiTaskEntity::class,
        AiChatMessageEntity::class,
        ArenaOutboxEntity::class,
        CallReminderEntity::class,
        SmileClawSessionEntity::class,
        SmileClawMessageEntity::class,
        SmileClawNoteEntity::class,
        SmileClawTaskEntity::class,
        SmileClawMemoryEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun mixPresetDao(): MixPresetDao
    abstract fun alarmDao(): AlarmDao
    abstract fun sleepLogDao(): SleepSessionLogDao
    abstract fun notificationDao(): NotificationDao
    abstract fun scheduledAiTaskDao(): ScheduledAiTaskDao
    abstract fun aiChatMessageDao(): AiChatMessageDao
    abstract fun arenaOutboxDao(): ArenaOutboxDao
    abstract fun callReminderDao(): CallReminderDao
    abstract fun smileClawSessionDao(): SmileClawSessionDao
    abstract fun smileClawMessageDao(): SmileClawMessageDao
    abstract fun smileClawNoteDao(): SmileClawNoteDao
    abstract fun smileClawTaskDao(): SmileClawTaskDao
    abstract fun smileClawMemoryDao(): SmileClawMemoryDao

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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_ai_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `actionPayloadJson` TEXT NOT NULL,
                        `scheduledAtMs` INTEGER NOT NULL,
                        `repeatDaily` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `lastRunAtMs` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `reasoning` TEXT,
                        `actionSummary` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `arena_outbox` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `chatId` TEXT NOT NULL,
                        `memberUidsCsv` TEXT NOT NULL,
                        `senderUid` TEXT NOT NULL,
                        `senderName` TEXT NOT NULL,
                        `senderHandle` TEXT NOT NULL,
                        `senderAvatarBase64` TEXT,
                        `senderIsPro` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `messageType` TEXT NOT NULL,
                        `replyToId` TEXT,
                        `replyToText` TEXT,
                        `replyToSenderName` TEXT,
                        `challengeTitle` TEXT,
                        `challengeReward` TEXT,
                        `challengeStatus` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `call_reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `callerName` TEXT NOT NULL,
                        `scheduledDateMillis` INTEGER NOT NULL,
                        `hour` INTEGER NOT NULL,
                        `minute` INTEGER NOT NULL,
                        `repeatDaysMask` INTEGER NOT NULL,
                        `contentType` TEXT NOT NULL,
                        `messageText` TEXT NOT NULL,
                        `voiceFilePath` TEXT NOT NULL,
                        `voiceDurationSec` INTEGER NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `arena_outbox` ADD COLUMN `voiceBase64` TEXT")
                db.execSQL("ALTER TABLE `arena_outbox` ADD COLUMN `voiceDurationSec` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `arena_outbox` ADD COLUMN `stickerUrl` TEXT")
                db.execSQL("ALTER TABLE `arena_outbox` ADD COLUMN `mediaBase64` TEXT")
                db.execSQL("ALTER TABLE `arena_outbox` ADD COLUMN `mediaName` TEXT")
                db.execSQL("ALTER TABLE `arena_outbox` ADD COLUMN `mediaMime` TEXT")
                db.execSQL("ALTER TABLE `arena_outbox` ADD COLUMN `mediaSizeBytes` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smile_claw_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `modelName` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smile_claw_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sessionId` INTEGER NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `reasoning` TEXT,
                        `toolSummaryJson` TEXT,
                        `metricsText` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smile_claw_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smile_claw_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `prompt` TEXT NOT NULL,
                        `isoDatetime` TEXT NOT NULL,
                        `scheduledAtMs` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `workRequestId` TEXT,
                        `lastResultPreview` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smile_claw_memories` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fact` TEXT NOT NULL,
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
