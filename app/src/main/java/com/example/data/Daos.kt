package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY lastPlayedAt DESC, addedAt DESC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TrackEntity?

    @Query("SELECT * FROM tracks WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE externalUrl = :url LIMIT 1")
    suspend fun getByExternalUrl(url: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(track: TrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tracks: List<TrackEntity>)

    @Update
    suspend fun update(track: TrackEntity)

    @Delete
    suspend fun delete(track: TrackEntity)

    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE tracks SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun markPlayed(id: Long, timestamp: Long)

    @Query("DELETE FROM tracks WHERE sourceType = :sourceType")
    suspend fun deleteBySourceType(sourceType: String)
}

@Dao
interface MixPresetDao {
    @Query("SELECT * FROM mix_presets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MixPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: MixPresetEntity): Long

    @Delete
    suspend fun delete(preset: MixPresetEntity)
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    suspend fun getAllOnce(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE enabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alarm: AlarmEntity): Long

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Delete
    suspend fun delete(alarm: AlarmEntity)

    @Query("UPDATE alarms SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM alarms WHERE isOneShotSleepWake = 1")
    suspend fun deleteSleepWakeAlarms()
}

@Dao
interface CallReminderDao {
    @Query("SELECT * FROM call_reminders ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<CallReminderEntity>>

    @Query("SELECT * FROM call_reminders WHERE enabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabledReminders(): List<CallReminderEntity>

    @Query("SELECT * FROM call_reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CallReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: CallReminderEntity): Long

    @Update
    suspend fun update(reminder: CallReminderEntity)

    @Delete
    suspend fun delete(reminder: CallReminderEntity)

    @Query("UPDATE call_reminders SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)
}

@Dao
interface SleepSessionLogDao {
    @Query("SELECT * FROM sleep_logs ORDER BY endedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<SleepSessionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: SleepSessionLogEntity): Long
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT 60")
    fun observeAll(): Flow<List<AppNotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0 AND type NOT IN ('FAJR', 'PRAYER', 'PRAYER_ADHAN', 'SILENT')")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: AppNotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Delete
    suspend fun delete(notification: AppNotificationEntity)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}

@Dao
interface ScheduledAiTaskDao {
    @Query("SELECT * FROM scheduled_ai_tasks ORDER BY CASE WHEN status = 'ACTIVE' THEN 0 ELSE 1 END, scheduledAtMs ASC")
    fun observeAll(): Flow<List<ScheduledAiTaskEntity>>

    @Query("SELECT * FROM scheduled_ai_tasks WHERE status = 'ACTIVE' ORDER BY scheduledAtMs ASC")
    suspend fun getActiveTasks(): List<ScheduledAiTaskEntity>

    @Query("SELECT * FROM scheduled_ai_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScheduledAiTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ScheduledAiTaskEntity): Long

    @Update
    suspend fun update(task: ScheduledAiTaskEntity)

    @Delete
    suspend fun delete(task: ScheduledAiTaskEntity)

    @Query("UPDATE scheduled_ai_tasks SET status = :status, lastRunAtMs = :lastRunAtMs WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, lastRunAtMs: Long)
}

@Dao
interface AiChatMessageDao {
    @Query("SELECT * FROM ai_chat_messages ORDER BY createdAt ASC, id ASC LIMIT 120")
    fun observeAll(): Flow<List<AiChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiChatMessageEntity): Long

    @Query("DELETE FROM ai_chat_messages")
    suspend fun clearAll()
}

@Dao
interface ArenaOutboxDao {
    @Query("SELECT * FROM arena_outbox ORDER BY createdAt ASC")
    fun observeAllPending(): Flow<List<ArenaOutboxEntity>>

    @Query("SELECT * FROM arena_outbox ORDER BY createdAt ASC")
    suspend fun getAllPendingOnce(): List<ArenaOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ArenaOutboxEntity)

    @Query("DELETE FROM arena_outbox WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM arena_outbox WHERE chatId = :chatId")
    suspend fun deleteByChatId(chatId: String)

    @Query("DELETE FROM arena_outbox")
    suspend fun clearAll()
}

@Dao
interface SmileClawSessionDao {
    @Query("SELECT * FROM smile_claw_sessions ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<SmileClawSessionEntity>>

    @Query("SELECT * FROM smile_claw_sessions ORDER BY updatedAt DESC, id DESC LIMIT 1")
    suspend fun getLatest(): SmileClawSessionEntity?

    @Query("SELECT * FROM smile_claw_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SmileClawSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SmileClawSessionEntity): Long

    @Update
    suspend fun update(session: SmileClawSessionEntity)

    @Query("UPDATE smile_claw_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitleAndTime(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE smile_claw_sessions SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: Long, updatedAt: Long)

    @Query("DELETE FROM smile_claw_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SmileClawMessageDao {
    @Query("SELECT * FROM smile_claw_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeBySession(sessionId: Long): Flow<List<SmileClawMessageEntity>>

    @Query("SELECT * FROM smile_claw_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    suspend fun getBySessionOnce(sessionId: Long): List<SmileClawMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: SmileClawMessageEntity): Long

    @Update
    suspend fun update(message: SmileClawMessageEntity)

    @Query("DELETE FROM smile_claw_messages WHERE sessionId = :sessionId")
    suspend fun deleteBySession(sessionId: Long)

    @Query("DELETE FROM smile_claw_messages WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SmileClawNoteDao {
    @Query("SELECT * FROM smile_claw_notes ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<SmileClawNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: SmileClawNoteEntity): Long

    @Update
    suspend fun update(note: SmileClawNoteEntity)

    @Delete
    suspend fun delete(note: SmileClawNoteEntity)

    @Query("DELETE FROM smile_claw_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SmileClawTaskDao {
    @Query("SELECT * FROM smile_claw_tasks ORDER BY CASE WHEN status = 'SCHEDULED' THEN 0 ELSE 1 END, scheduledAtMs ASC, id DESC")
    fun observeAll(): Flow<List<SmileClawTaskEntity>>

    @Query("SELECT * FROM smile_claw_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SmileClawTaskEntity?

    @Query("SELECT * FROM smile_claw_tasks WHERE status = 'SCHEDULED' ORDER BY scheduledAtMs ASC")
    suspend fun getScheduledOnce(): List<SmileClawTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: SmileClawTaskEntity): Long

    @Update
    suspend fun update(task: SmileClawTaskEntity)

    @Query("UPDATE smile_claw_tasks SET status = :status, lastResultPreview = :preview WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, preview: String?)

    @Query("UPDATE smile_claw_tasks SET workRequestId = :workRequestId WHERE id = :id")
    suspend fun updateWorkRequestId(id: Long, workRequestId: String?)

    @Query("DELETE FROM smile_claw_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SmileClawMemoryDao {
    @Query("SELECT * FROM smile_claw_memories ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<SmileClawMemoryEntity>>

    @Query("SELECT * FROM smile_claw_memories ORDER BY createdAt ASC, id ASC")
    suspend fun getAllOnce(): List<SmileClawMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memory: SmileClawMemoryEntity): Long

    @Update
    suspend fun update(memory: SmileClawMemoryEntity)

    @Query("DELETE FROM smile_claw_memories WHERE id = :id")
    suspend fun deleteById(id: Long)
}


