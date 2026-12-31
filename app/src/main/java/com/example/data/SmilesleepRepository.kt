package com.example.data

import android.net.Uri
import com.example.data.firebase.FirestoreAdminExtrasRepository
import com.example.data.firebase.FirestoreArenaRepository
import com.example.data.firebase.FirestoreExploreRepository
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

class SmilesleepRepository(
    private val db: AppDatabase,
    val preferencesStore: PreferencesStore,
    private val scanner: MediaStoreScanner,
    private val ytService: YouTubeMetadataService,
    private val downloadManager: AudioDownloadManager,
    val cloudExplore: FirestoreExploreRepository,
    val cloudArena: FirestoreArenaRepository,
    val cloudAdminExtras: FirestoreAdminExtrasRepository,
) {
    val tracksFlow: Flow<List<TrackEntity>> = db.trackDao().observeAllTracks()
    val mixPresetsFlow: Flow<List<MixPresetEntity>> = db.mixPresetDao().observeAll()
    val alarmsFlow: Flow<List<AlarmEntity>> = db.alarmDao().observeAll()
    val callRemindersFlow: Flow<List<CallReminderEntity>> = db.callReminderDao().observeAll()
    val sleepLogsFlow: Flow<List<SleepSessionLogEntity>> = db.sleepLogDao().observeRecent()
    val notificationsFlow: Flow<List<AppNotificationEntity>> = db.notificationDao().observeAll()
    val unreadNotificationsCountFlow: Flow<Int> = db.notificationDao().observeUnreadCount()
    val aiTasksFlow: Flow<List<ScheduledAiTaskEntity>> = db.scheduledAiTaskDao().observeAll()
    val aiMessagesFlow: Flow<List<AiChatMessageEntity>> = db.aiChatMessageDao().observeAll()
    val arenaOutboxFlow: Flow<List<ArenaOutboxEntity>> = db.arenaOutboxDao().observeAllPending()
    val preferencesFlow: Flow<UserPreferences> = preferencesStore.preferencesFlow
    val downloadStateFlow: StateFlow<DownloadState> = downloadManager.state
    val smileClawSessionsFlow: Flow<List<SmileClawSessionEntity>> = db.smileClawSessionDao().observeAll()
    val smileClawNotesFlow: Flow<List<SmileClawNoteEntity>> = db.smileClawNoteDao().observeAll()
    val smileClawTasksFlow: Flow<List<SmileClawTaskEntity>> = db.smileClawTaskDao().observeAll()
    val smileClawMemoriesFlow: Flow<List<SmileClawMemoryEntity>> = db.smileClawMemoryDao().observeAll()

    suspend fun getTrackById(id: Long): TrackEntity? = db.trackDao().getById(id)

    data class DeviceScanSummary(
        val scannedCount: Int,
        val newlyAddedCount: Int,
        val updatedCount: Int,
        val errorMessage: String? = null,
    )

    suspend fun scanAndImportDeviceMusic(): Int = scanAndImportDeviceMusicDetailed().scannedCount

    suspend fun scanAndImportDeviceMusicDetailed(): DeviceScanSummary {
        val scanResult = scanner.scanDeviceAudioDetailed()
        if (!scanResult.succeeded) {
            return DeviceScanSummary(
                scannedCount = 0,
                newlyAddedCount = 0,
                updatedCount = 0,
                errorMessage = scanResult.errorMessage ?: "Unable to read audio library",
            )
        }
        var inserted = 0
        var updated = 0
        for (track in scanResult.tracks) {
            val existing = db.trackDao().getByUri(track.uri)
            if (existing == null) {
                db.trackDao().insert(track)
                inserted++
            } else {
                val betterTitle = if (existing.title == "Audio Track" && track.title != "Audio Track") {
                    track.title
                } else {
                    existing.title
                }
                val betterArtist = if (existing.artist == "Device Audio" && track.artist != "Device Audio") {
                    track.artist
                } else {
                    existing.artist
                }
                val betterDuration = if (track.durationMs > 0L) track.durationMs else existing.durationMs
                val betterSize = if (track.fileSizeBytes > 0L) track.fileSizeBytes else existing.fileSizeBytes
                val betterThumb = existing.thumbnailUri ?: track.thumbnailUri
                if (
                    betterTitle != existing.title ||
                    betterArtist != existing.artist ||
                    betterDuration != existing.durationMs ||
                    betterSize != existing.fileSizeBytes ||
                    betterThumb != existing.thumbnailUri
                ) {
                    db.trackDao().update(
                        existing.copy(
                            title = betterTitle,
                            artist = betterArtist,
                            durationMs = betterDuration,
                            fileSizeBytes = betterSize,
                            thumbnailUri = betterThumb,
                        ),
                    )
                    updated++
                }
            }
        }
        return DeviceScanSummary(
            scannedCount = scanResult.tracks.size,
            newlyAddedCount = inserted,
            updatedCount = updated,
            errorMessage = null,
        )
    }

    suspend fun importSafUris(uris: List<Uri>): Int {
        var added = 0
        for (uri in uris) {
            if (db.trackDao().getByUri(uri.toString()) == null) {
                val track = scanner.inspectSafAudioUri(uri)
                db.trackDao().insert(track)
                added++
            }
        }
        return added
    }

    suspend fun fetchYouTubeMetadata(url: String): Result<YouTubeMetadata> =
        ytService.fetchMetadata(url)

    fun isYouTubeUrl(url: String): Boolean = ytService.isYouTubeUrl(url)

    suspend fun saveYouTubeLink(
        metadata: YouTubeMetadata,
        optionalDirectAudioUrl: String? = null,
    ): Long {
        val direct = optionalDirectAudioUrl?.trim().takeUnless { it.isNullOrBlank() }
        val existing = db.trackDao().getByExternalUrl(metadata.watchUrl)
        if (existing != null) {
            val updated = existing.copy(
                title = metadata.title,
                artist = metadata.authorName,
                thumbnailUri = metadata.thumbnailUrl,
                uri = direct ?: metadata.watchUrl,
            )
            db.trackDao().update(updated)
            return existing.id
        }
        return db.trackDao().insert(
            TrackEntity(
                title = metadata.title,
                artist = metadata.authorName,
                sourceType = TrackSourceType.YOUTUBE_LINK.name,
                uri = direct ?: metadata.watchUrl,
                externalUrl = metadata.watchUrl,
                thumbnailUri = metadata.thumbnailUrl,
                addedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun addStreamUrlTrack(url: String, title: String, artist: String = "Direct Audio Stream"): Long {
        val cleanUrl = url.trim()
        val existing = db.trackDao().getByUri(cleanUrl)
        if (existing != null) return existing.id
        val finalTitle = title.trim().ifBlank {
            cleanUrl.substringBefore('?').substringAfterLast('/').substringBeforeLast('.').ifBlank { "Sleep Stream" }
        }
        return db.trackDao().insert(
            TrackEntity(
                title = finalTitle,
                artist = artist.ifBlank { "Direct Audio Stream" },
                sourceType = TrackSourceType.STREAM_URL.name,
                uri = cleanUrl,
                externalUrl = cleanUrl,
                addedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun downloadAndSaveDirectAudio(
        url: String,
        preferredTitle: String,
        thumbnailUrl: String? = null,
    ): Result<TrackEntity> {
        val result = downloadManager.downloadAudio(url, preferredTitle)
        return result.map { downloaded ->
            val entity = TrackEntity(
                title = downloaded.detectedTitle,
                artist = downloaded.detectedArtist,
                sourceType = TrackSourceType.DOWNLOADED_URL.name,
                uri = downloaded.filePath,
                externalUrl = url.trim(),
                thumbnailUri = thumbnailUrl,
                durationMs = downloaded.durationMs,
                fileSizeBytes = downloaded.fileSizeBytes,
                addedAt = System.currentTimeMillis(),
            )
            val id = db.trackDao().insert(entity)
            entity.copy(id = id)
        }
    }

    fun cancelDownload() = downloadManager.cancelActiveDownload()
    fun clearDownloadError() = downloadManager.clearError()
    fun getDownloadStorageBytes(): Long = downloadManager.getDownloadedStorageBytes()

    suspend fun clearDownloadedTracks(): Long {
        val freed = downloadManager.clearAllDownloads()
        db.trackDao().deleteBySourceType(TrackSourceType.DOWNLOADED_URL.name)
        return freed
    }

    suspend fun toggleFavorite(track: TrackEntity): Boolean {
        val currentFav = db.trackDao().getById(track.id)?.isFavorite ?: track.isFavorite
        val nextFav = !currentFav
        db.trackDao().setFavorite(track.id, nextFav)
        return nextFav
    }

    suspend fun markTrackPlayed(id: Long) {
        db.trackDao().markPlayed(id, System.currentTimeMillis())
        preferencesStore.setLastTrackId(id)
    }

    suspend fun deleteTrack(track: TrackEntity) {
        if (track.parsedSource == TrackSourceType.DOWNLOADED_URL) {
            downloadManager.deleteFileIfOwned(track.uri)
        }
        db.trackDao().delete(track)
    }

    suspend fun saveMixPreset(name: String, levels: Map<String, Float>) {
        val clean = name.trim().ifBlank { "Custom Mix" }
        val activeNames = levels.filterValues { it > 0.01f }.keys
            .mapNotNull { AmbientTemplates.byId(it)?.title }
            .joinToString(" + ")
        db.mixPresetDao().insert(
            MixPresetEntity(
                name = clean,
                description = activeNames.ifBlank { "Custom sleep blend" },
                channelLevelsJson = encodeMixerLevels(levels),
            ),
        )
    }

    suspend fun deleteMixPreset(preset: MixPresetEntity) = db.mixPresetDao().delete(preset)

    suspend fun upsertAlarm(alarm: AlarmEntity): Long = db.alarmDao().insert(alarm)
    suspend fun updateAlarm(alarm: AlarmEntity) = db.alarmDao().update(alarm)
    suspend fun setAlarmEnabled(id: Long, enabled: Boolean) = db.alarmDao().setEnabled(id, enabled)
    suspend fun deleteAlarm(alarm: AlarmEntity) = db.alarmDao().delete(alarm)
    suspend fun getEnabledAlarms(): List<AlarmEntity> = db.alarmDao().getEnabledAlarms()
    suspend fun getAllAlarmsOnce(): List<AlarmEntity> = db.alarmDao().getAllOnce()
    suspend fun getAlarmById(id: Long): AlarmEntity? = db.alarmDao().getById(id)
    suspend fun replaceSleepWakeAlarm(alarm: AlarmEntity): Long {
        db.alarmDao().deleteSleepWakeAlarms()
        return db.alarmDao().insert(alarm.copy(isOneShotSleepWake = true))
    }

    fun observeCloudUserAlarms(userId: String) = cloudExplore.observeUserAlarms(userId)
    suspend fun syncAlarmToCloud(alarm: AlarmEntity, challengeJson: String = "") =
        cloudExplore.upsertUserAlarm(alarm, challengeJson)
    suspend fun deleteCloudAlarm(alarm: AlarmEntity) =
        cloudExplore.deleteUserAlarm(alarm)

    suspend fun upsertCallReminder(reminder: CallReminderEntity): Long = db.callReminderDao().insert(reminder)
    suspend fun updateCallReminder(reminder: CallReminderEntity) = db.callReminderDao().update(reminder)
    suspend fun setCallReminderEnabled(id: Long, enabled: Boolean) = db.callReminderDao().setEnabled(id, enabled)
    suspend fun getEnabledCallReminders(): List<CallReminderEntity> = db.callReminderDao().getEnabledReminders()
    suspend fun getCallReminderById(id: Long): CallReminderEntity? = db.callReminderDao().getById(id)
    suspend fun deleteCallReminder(reminder: CallReminderEntity) {
        if (reminder.voiceFilePath.isNotBlank()) {
            runCatching {
                val f = java.io.File(reminder.voiceFilePath)
                if (f.exists()) f.delete()
            }
        }
        db.callReminderDao().delete(reminder)
    }

    suspend fun logSleepSession(startedAt: Long, endedAt: Long, summary: String) {
        val minutes = (((endedAt - startedAt) / 60_000L).toInt()).coerceAtLeast(1)
        db.sleepLogDao().insert(
            SleepSessionLogEntity(
                startedAt = startedAt,
                endedAt = endedAt,
                durationMinutes = minutes,
                sourceSummary = summary,
            ),
        )
        recordSleepWindowMinutes(endedAt, minutes)
    }

    suspend fun setActiveSleepStart(startMs: Long, source: String) =
        preferencesStore.setActiveSleepStart(startMs, source)

    suspend fun markLowSleepAlertDate(dateKey: String) =
        preferencesStore.markLowSleepAlertDate(dateKey)

    suspend fun recordSleepWindowMinutes(endedAtMs: Long, minutes: Int): Pair<Int, Int> {
        val dateKey = todaySleepDateKey(endedAtMs)
        val (todayTotal, avgTotal, dailyJson) = preferencesStore.recordDailySleepMinutes(dateKey, minutes)
        val moodJson = runCatching { preferencesFlow.first().sleepMoodJson }.getOrNull()
        runCatching {
            cloudArena.updateSleepActivityStats(
                todaySleepMinutes = todayTotal,
                avgSleepMinutes = avgTotal,
                dailySleepJson = dailyJson,
                sleepMoodJson = moodJson,
            )
        }
        return todayTotal to avgTotal
    }

    suspend fun syncSleepActivityStatsToCloud(
        todaySleepMinutes: Int,
        avgSleepMinutes: Int,
        dailySleepJson: String? = null,
        sleepMoodJson: String? = null,
    ) = cloudArena.updateSleepActivityStats(
        todaySleepMinutes = todaySleepMinutes,
        avgSleepMinutes = avgSleepMinutes,
        dailySleepJson = dailySleepJson,
        sleepMoodJson = sleepMoodJson,
    )

    suspend fun mergeCloudSleepData(cloudDailyJson: String, cloudMoodJson: String): Pair<String, String> =
        preferencesStore.mergeCloudSleepData(cloudDailyJson, cloudMoodJson)

    suspend fun setActiveAccountScope(uid: String?) =
        preferencesStore.setActiveAccountScope(uid)

    suspend fun setSleepMoodForDate(dateKey: String, moodId: String) {
        val updatedMoodJson = preferencesStore.setSleepMoodForDate(dateKey, moodId)
        val prefsSnap = runCatching { preferencesFlow.first() }.getOrNull()
        if (prefsSnap != null) {
            runCatching {
                cloudArena.updateSleepActivityStats(
                    todaySleepMinutes = prefsSnap.todaySleepMinutes(),
                    avgSleepMinutes = prefsSnap.averageSleepMinutes(),
                    dailySleepJson = prefsSnap.dailySleepJson,
                    sleepMoodJson = updatedMoodJson,
                )
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferencesStore.setThemeMode(mode)

    suspend fun setSkyLanternsJson(json: String) = preferencesStore.setSkyLanternsJson(json)
    suspend fun setDefaultTimerMinutes(min: Int) = preferencesStore.setDefaultTimerMinutes(min)
    suspend fun setDefaultFadeOutSeconds(sec: Int) = preferencesStore.setDefaultFadeOutSeconds(sec)
    suspend fun setLoopMode(mode: LoopMode) = preferencesStore.setLoopMode(mode)
    suspend fun setPauseOnCall(pause: Boolean) = preferencesStore.setPauseOnCall(pause)
    suspend fun setAutoWakeAfterTimer(enabled: Boolean) = preferencesStore.setAutoWakeAfterTimer(enabled)
    suspend fun setMasterMusicVolume(vol: Float) = preferencesStore.setMasterMusicVolume(vol)
    suspend fun setLastMixerJson(json: String) = preferencesStore.setLastMixerJson(json)
    suspend fun setDisplayName(name: String) = preferencesStore.setDisplayName(name)
    suspend fun setWelcomeNotificationSeeded(seeded: Boolean) = preferencesStore.setWelcomeNotificationSeeded(seeded)
    suspend fun setBedtimeReminderEnabled(enabled: Boolean) = preferencesStore.setBedtimeReminderEnabled(enabled)
    suspend fun setBedtimeTime(hour: Int, minute: Int) = preferencesStore.setBedtimeTime(hour, minute)
    suspend fun setFajrReminderEnabled(enabled: Boolean) = preferencesStore.setFajrReminderEnabled(enabled)
    suspend fun setHomeWeatherAnimationEnabled(enabled: Boolean) = preferencesStore.setHomeWeatherAnimationEnabled(enabled)
    suspend fun setAmbientAtmosphereMusicEnabled(enabled: Boolean) = preferencesStore.setAmbientAtmosphereMusicEnabled(enabled)
    suspend fun setPreSleepTasksJson(json: String) = preferencesStore.setPreSleepTasksJson(json)
    suspend fun setSleepModeState(
        active: Boolean,
        sleepType: String,
        startedAtMs: Long,
        targetMinutes: Int,
        alarmId: Long,
        wakeNote: String,
        minimized: Boolean = false,
        backupAlarmIdsCsv: String = "",
        musicVolume: Float = 0.85f,
    ) = preferencesStore.setSleepModeState(
        active = active,
        type = sleepType,
        startedAtMs = startedAtMs,
        targetMinutes = targetMinutes,
        alarmId = alarmId,
        wakeNote = wakeNote,
        minimized = minimized,
        backupAlarmIdsCsv = backupAlarmIdsCsv,
        musicVolume = musicVolume,
    )

    suspend fun setSleepModeMinimized(minimized: Boolean) =
        preferencesStore.setSleepModeMinimized(minimized)

    suspend fun setSleepModeAlarmChain(primaryId: Long, backupIds: List<Long>) =
        preferencesStore.setSleepModeAlarmChain(primaryId, backupIds)

    // --- Notifications ---
    suspend fun insertNotification(notification: AppNotificationEntity): Long =
        db.notificationDao().insert(notification)

    suspend fun markNotificationRead(id: Long) = db.notificationDao().markRead(id)
    suspend fun markAllNotificationsRead() = db.notificationDao().markAllRead()
    suspend fun deleteNotification(notification: AppNotificationEntity) = db.notificationDao().delete(notification)
    suspend fun clearAllNotifications() = db.notificationDao().clearAll()

    // --- Firebase Firestore Explore Catalog & User Favorites ---
    fun observeExploreTracks(): Flow<Result<List<CloudExploreTrack>>> =
        cloudExplore.observeExploreTracks()

    suspend fun fetchExploreTracksOnce(): Result<List<CloudExploreTrack>> =
        cloudExplore.fetchExploreTracksOnce()

    fun observeFavoriteExploreIds(userId: String): Flow<Set<String>> =
        cloudExplore.observeFavoriteIds(userId)

    suspend fun ensureCloudUserProfile(user: FirebaseUser): Result<Unit> =
        cloudExplore.ensureUserProfile(user)

    suspend fun checkIsCloudAdmin(user: FirebaseUser?): Boolean =
        cloudExplore.checkIsAdmin(user)

    suspend fun publishExploreTrack(
        title: String,
        artist: String,
        category: String,
        audioUrl: String,
        thumbnailUrl: String?,
        durationMs: Long,
    ): Result<CloudExploreTrack> = cloudExplore.publishTrack(
        title = title,
        artist = artist,
        category = category,
        audioUrl = audioUrl,
        thumbnailUrl = thumbnailUrl,
        durationMs = durationMs,
    )

    suspend fun deleteExploreTrack(trackId: String): Result<Unit> =
        cloudExplore.deleteTrack(trackId)

    suspend fun toggleExploreFavorite(track: CloudExploreTrack, currentlyFavorite: Boolean): Result<Boolean> =
        cloudExplore.toggleFavorite(track, currentlyFavorite)

    // --- Nightly Sleep Journal Stories ---
    fun observeSleepStories(): Flow<Result<List<SleepStory>>> =
        cloudExplore.observeSleepStories()

    suspend fun publishSleepStory(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        coverImageUrl: String?,
        readMinutes: Int,
    ): Result<SleepStory> = cloudExplore.publishSleepStory(
        title = title,
        subtitle = subtitle,
        body = body,
        category = category,
        authorName = authorName,
        coverImageUrl = coverImageUrl,
        readMinutes = readMinutes,
    )

    suspend fun deleteSleepStory(storyId: String): Result<Unit> =
        cloudExplore.deleteSleepStory(storyId)

    suspend fun submitUserSleepStory(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        moderationStatus: String = "approved",
        moderationReason: String = "",
    ): Result<SleepStory> = cloudExplore.submitUserSleepStory(
        title = title,
        subtitle = subtitle,
        body = body,
        category = category,
        authorName = authorName,
        tags = tags,
        coverImageUrl = coverImageUrl,
        coverImageBase64 = coverImageBase64,
        moderationStatus = moderationStatus,
        moderationReason = moderationReason,
    )

    suspend fun updateUserSleepStory(
        storyId: String,
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        moderationStatus: String = "approved",
        moderationReason: String = "",
    ): Result<SleepStory> = cloudExplore.updateUserSleepStory(
        storyId = storyId,
        title = title,
        subtitle = subtitle,
        body = body,
        category = category,
        authorName = authorName,
        tags = tags,
        coverImageUrl = coverImageUrl,
        coverImageBase64 = coverImageBase64,
        moderationStatus = moderationStatus,
        moderationReason = moderationReason,
    )

    suspend fun updateStoryModeration(
        storyId: String,
        approved: Boolean,
        reason: String,
    ): Result<Unit> = cloudExplore.updateStoryModeration(storyId, approved, reason)

    suspend fun toggleStoryLike(
        storyId: String,
        uid: String,
        currentlyLiked: Boolean,
    ): Result<Unit> = cloudExplore.toggleStoryLike(storyId, uid, currentlyLiked)

    suspend fun toggleStoryDislike(
        storyId: String,
        uid: String,
        currentlyDisliked: Boolean,
    ): Result<Unit> = cloudExplore.toggleStoryDislike(storyId, uid, currentlyDisliked)

    fun observeFollowingUids(userId: String) = cloudExplore.observeFollowingUids(userId)

    suspend fun toggleFollowAuthor(
        targetUid: String,
        targetName: String,
        currentlyFollowing: Boolean,
    ) = cloudExplore.toggleFollowAuthor(targetUid, targetName, currentlyFollowing)

    suspend fun fetchFollowCounts(userId: String) = cloudExplore.fetchFollowCounts(userId)

    suspend fun fetchNotificationMeta(userId: String) = cloudExplore.fetchNotificationMeta(userId)
    suspend fun saveNotificationMeta(userId: String, baselineMs: Long, seenKeys: Set<String>) =
        cloudExplore.saveNotificationMeta(userId, baselineMs, seenKeys)

    suspend fun saveNotificationSyncState(baselineMs: Long, seenKeys: Set<String>) =
        preferencesStore.saveNotificationSyncState(baselineMs, seenKeys)

    suspend fun markNotifKeysSeen(keys: Collection<String>) =
        preferencesStore.markNotifKeysSeen(keys)

    suspend fun setLastSeenStoryMs(ms: Long) = preferencesStore.setLastSeenStoryMs(ms)
    suspend fun toggleBookmarkedStoryId(id: String) = preferencesStore.toggleBookmarkedStoryId(id)
    suspend fun markRecommendationNotified(id: String) = preferencesStore.markRecommendationNotified(id)

    // --- Music / Song / Ringtone Recommendations ---
    fun observeMyRecommendations(userId: String): Flow<Result<List<MusicRecommendation>>> =
        cloudExplore.observeMyRecommendations(userId)

    fun observeAllRecommendations(): Flow<Result<List<MusicRecommendation>>> =
        cloudExplore.observeAllRecommendations()

    suspend fun submitRecommendation(
        title: String,
        kind: String,
        mediaUrl: String?,
        note: String?,
        submittedByName: String,
    ): Result<MusicRecommendation> = cloudExplore.submitRecommendation(
        title = title,
        kind = kind,
        mediaUrl = mediaUrl,
        note = note,
        submittedByName = submittedByName,
    )

    suspend fun reviewRecommendation(
        recId: String,
        status: String,
        adminMessage: String?,
    ): Result<Unit> = cloudExplore.reviewRecommendation(recId, status, adminMessage)

    suspend fun deleteRecommendation(recId: String): Result<Unit> =
        cloudExplore.deleteRecommendation(recId)

    // --- Smilesleep AI Scheduled Tasks & Chat Messages ---
    suspend fun getActiveAiTasks(): List<ScheduledAiTaskEntity> = db.scheduledAiTaskDao().getActiveTasks()
    suspend fun getAiTaskById(id: Long): ScheduledAiTaskEntity? = db.scheduledAiTaskDao().getById(id)
    suspend fun insertAiTask(task: ScheduledAiTaskEntity): Long = db.scheduledAiTaskDao().insert(task)
    suspend fun updateAiTask(task: ScheduledAiTaskEntity) = db.scheduledAiTaskDao().update(task)
    suspend fun deleteAiTask(task: ScheduledAiTaskEntity) = db.scheduledAiTaskDao().delete(task)
    suspend fun updateAiTaskStatus(id: Long, status: String, lastRunAtMs: Long) =
        db.scheduledAiTaskDao().updateStatus(id, status, lastRunAtMs)

    suspend fun insertAiMessage(message: AiChatMessageEntity): Long = db.aiChatMessageDao().insert(message)
    suspend fun clearAiMessages() = db.aiChatMessageDao().clearAll()

    // --- XP, Streaks & Navigation Guides ---
    suspend fun setLastDailyCheckInDay(epochDay: Long) = preferencesStore.setLastDailyCheckInDay(epochDay)
    suspend fun setLastStreakDay(epochDay: Long) = preferencesStore.setLastStreakDay(epochDay)
    suspend fun markStoryXpEarned(storyId: String) = preferencesStore.markStoryXpEarned(storyId)
    suspend fun addUserXpAndStreak(xpDelta: Long, streakDays: Int? = null) =
        preferencesStore.addUserXpAndStreak(xpDelta, streakDays)
    suspend fun setLastKnownLevel(level: Int) = preferencesStore.setLastKnownLevel(level)
    suspend fun setHasSeenNavGuide(seen: Boolean) = preferencesStore.setHasSeenNavGuide(seen)

    // --- Prayer & Adhan Settings ---
    suspend fun setPrayerMasterEnabled(enabled: Boolean) = preferencesStore.setPrayerMasterEnabled(enabled)
    suspend fun setPrayerAdhanEnabledSet(keys: Set<String>) = preferencesStore.setPrayerAdhanEnabledSet(keys)
    suspend fun setPrayerLocation(lat: Double, lon: Double, cityName: String, useAutoLocation: Boolean) =
        preferencesStore.setPrayerLocation(lat, lon, cityName, useAutoLocation)
    suspend fun setPrayerCalcMethod(methodId: String) = preferencesStore.setPrayerCalcMethod(methodId)
    suspend fun setPrayerAsrSchool(schoolId: String) = preferencesStore.setPrayerAsrSchool(schoolId)
    suspend fun setPrayerReciterId(reciterId: String) = preferencesStore.setPrayerReciterId(reciterId)
    suspend fun setPrayerCustomAudio(path: String, title: String) = preferencesStore.setPrayerCustomAudio(path, title)
    suspend fun setPrayerVibrate(vibrate: Boolean) = preferencesStore.setPrayerVibrate(vibrate)
    suspend fun setPrayerPersistentNotifEnabled(enabled: Boolean) =
        preferencesStore.setPrayerPersistentNotifEnabled(enabled)
    suspend fun setPrayerPreReminderEnabled(enabled: Boolean) =
        preferencesStore.setPrayerPreReminderEnabled(enabled)
    suspend fun setPrayerPreReminderMinutes(minutes: Int) =
        preferencesStore.setPrayerPreReminderMinutes(minutes)
    suspend fun setPrayerPreReminderLang(langCode: String) =
        preferencesStore.setPrayerPreReminderLang(langCode)
    suspend fun setAlarmChallengesJson(json: String) =
        preferencesStore.setAlarmChallengesJson(json)
    suspend fun setAlarmForceClosePin(hash: String, salt: String) =
        preferencesStore.setAlarmForceClosePin(hash, salt)

    // --- Bug Reports ("Found a Bug?") ---
    fun observeMyBugReports(userId: String): Flow<Result<List<BugReport>>> =
        cloudExplore.observeMyBugReports(userId)

    fun observeAllBugReports(): Flow<Result<List<BugReport>>> =
        cloudExplore.observeAllBugReports()

    suspend fun submitBugReport(
        title: String,
        category: String,
        importance: String,
        description: String,
        recommendedSolution: String?,
        screenshotBase64: String?,
        submittedByName: String,
    ): Result<BugReport> = cloudExplore.submitBugReport(
        title = title,
        category = category,
        importance = importance,
        description = description,
        recommendedSolution = recommendedSolution,
        screenshotBase64 = screenshotBase64,
        submittedByName = submittedByName,
    )

    suspend fun reviewBugReport(
        reportId: String,
        status: String,
        adminMessage: String?,
    ): Result<Unit> = cloudExplore.reviewBugReport(reportId, status, adminMessage)

    suspend fun deleteBugReport(reportId: String): Result<Unit> =
        cloudExplore.deleteBugReport(reportId)

    suspend fun markBugReportNotified(id: String) = preferencesStore.markBugReportNotified(id)

    // --- Subscription, AI Credits, Theme Palette & Credit Top-Up Orders ---
    fun observeSubscription(userId: String): Flow<Result<UserEntitlement?>> =
        cloudExplore.observeSubscription(userId)

    suspend fun fetchSubscriptionOnce(userId: String): Result<UserEntitlement?> =
        cloudExplore.fetchSubscriptionOnce(userId)

    suspend fun saveLocalEntitlement(entitlement: UserEntitlement) =
        preferencesStore.saveEntitlement(entitlement)

    suspend fun syncEntitlementToCloud(entitlement: UserEntitlement): Result<Unit> =
        cloudExplore.upsertSubscription(entitlement)

    suspend fun setProPaletteId(paletteId: String) =
        preferencesStore.setProPaletteId(paletteId)

    suspend fun markCreditOrderNotified(id: String) =
        preferencesStore.markCreditOrderNotified(id)

    fun observeMyCreditOrders(userId: String): Flow<Result<List<CreditTopUpOrder>>> =
        cloudExplore.observeMyCreditOrders(userId)

    fun observeAllCreditOrders(): Flow<Result<List<CreditTopUpOrder>>> =
        cloudExplore.observeAllCreditOrders()

    suspend fun submitCreditTopUpOrder(
        submittedByName: String,
        countryCode: String,
        paymentMethod: String,
        amountLabel: String,
        transactionRef: String,
    ): Result<CreditTopUpOrder> = cloudExplore.submitCreditTopUpOrder(
        submittedByName = submittedByName,
        countryCode = countryCode,
        paymentMethod = paymentMethod,
        amountLabel = amountLabel,
        transactionRef = transactionRef,
    )

    suspend fun adminApproveCreditOrder(order: CreditTopUpOrder, adminMessage: String?): Result<Int> =
        cloudExplore.adminApproveCreditOrder(order, adminMessage)

    suspend fun adminDeclineCreditOrder(orderId: String, adminMessage: String?): Result<Unit> =
        cloudExplore.adminDeclineCreditOrder(orderId, adminMessage)

    suspend fun deleteCreditOrder(orderId: String): Result<Unit> =
        cloudExplore.deleteCreditOrder(orderId)

    // --- Chat Arena & Offline Message Queue ---
    suspend fun enqueueArenaOutbox(item: ArenaOutboxEntity) = db.arenaOutboxDao().insert(item)
    suspend fun removeArenaOutbox(id: String) = db.arenaOutboxDao().deleteById(id)
    suspend fun clearArenaOutboxForChat(chatId: String) = db.arenaOutboxDao().deleteByChatId(chatId)
    suspend fun getAllArenaOutbox(): List<ArenaOutboxEntity> = db.arenaOutboxDao().getAllPendingOnce()

    suspend fun setArenaWallpaperId(wallpaperId: String) = preferencesStore.setArenaWallpaperId(wallpaperId)
    suspend fun setCustomArenaWallpaperPath(path: String) = preferencesStore.setCustomArenaWallpaperPath(path)
    suspend fun markArenaMsgNotified(msgId: String) = preferencesStore.markArenaMsgNotified(msgId)
    suspend fun setSelectedLoungeCountryCode(countryCode: String) =
        preferencesStore.setSelectedLoungeCountryCode(countryCode)
    suspend fun clearEntitlementForLogout() = preferencesStore.clearEntitlementForLogout()

    fun observeMyArenaProfile(userId: String) = cloudArena.observeMyArenaProfile(userId)
    suspend fun getArenaProfile(userId: String) = cloudArena.getArenaProfile(userId)
    fun observeArenaProfile(userId: String) = cloudArena.observeArenaProfile(userId)
    suspend fun isArenaHandleAvailable(handle: String, myUid: String) = cloudArena.isHandleAvailableForMe(handle, myUid)
    suspend fun saveMyArenaProfile(
        handle: String,
        displayName: String,
        phoneNumber: String,
        birthDate: String,
        bio: String,
        avatarBase64: String?,
        countryCode: String,
        isPro: Boolean,
        proRingStyle: String,
        proAnimStyle: String,
        bubbleTintId: String,
        nameplateId: String? = null,
        nameplateUrl: String? = null,
        profileDesignId: String? = null,
        profileDesignUrl: String? = null,
        avatarDecorationId: String? = null,
        avatarDecorationUrl: String? = null,
        profileEffectId: String? = null,
        profileEffectUrl: String? = null,
    ) = cloudArena.saveMyArenaProfile(
        handleRaw = handle,
        displayName = displayName,
        phoneRaw = phoneNumber,
        birthDate = birthDate,
        bio = bio,
        avatarBase64 = avatarBase64,
        countryCode = countryCode,
        isPro = isPro,
        proRingStyle = proRingStyle,
        proAnimStyle = proAnimStyle,
        bubbleTintId = bubbleTintId,
        nameplateId = nameplateId,
        nameplateUrl = nameplateUrl,
        profileDesignId = profileDesignId,
        profileDesignUrl = profileDesignUrl,
        avatarDecorationId = avatarDecorationId,
        avatarDecorationUrl = avatarDecorationUrl,
        profileEffectId = profileEffectId,
        profileEffectUrl = profileEffectUrl,
    )

    suspend fun findArenaMemberByPhoneOrHandle(query: String) = cloudArena.findMemberByPhoneOrHandle(query)
    fun observeMyArenaContacts(userId: String) = cloudArena.observeMyContacts(userId)
    suspend fun saveArenaContactWithNickname(profile: ArenaUserProfile, nickname: String) =
        cloudArena.saveContactWithNickname(profile, nickname)
    suspend fun deleteArenaContact(contactUid: String) = cloudArena.deleteContact(contactUid)

    fun observeArenaEvents() = cloudArena.observeArenaEvents()
    suspend fun publishArenaEvent(
        title: String,
        subtitle: String,
        category: String,
        rewardLabel: String,
        coverImageUrl: String?,
    ) = cloudArena.publishArenaEvent(title, subtitle, category, rewardLabel, coverImageUrl)
    suspend fun deleteArenaEvent(eventId: String) = cloudArena.deleteArenaEvent(eventId)
    suspend fun deleteArenaEventAndRoom(eventId: String, chatId: String) =
        cloudArena.deleteArenaEventAndRoom(eventId, chatId)
    suspend fun deleteArenaConversation(chatId: String) =
        cloudArena.deleteArenaConversation(chatId)

    fun observeArenaDirectory() = cloudArena.observeArenaDirectory()
    suspend fun upsertArenaDirectory(
        profile: ArenaUserProfile,
        xp: Int = 0,
        level: Int = 1,
        streakDays: Int = 0,
    ) = cloudArena.upsertArenaDirectory(profile, xp, level, streakDays)

    suspend fun updateMyArenaStatus(
        statusEmoji: String,
        statusText: String,
        statusExpiresAtMs: Long,
        statusVisibility: String,
    ) = cloudArena.updateMyArenaStatus(statusEmoji, statusText, statusExpiresAtMs, statusVisibility)

    suspend fun updateMyArenaCosmetics(
        nameplateId: String?,
        nameplateUrl: String?,
        profileDesignId: String?,
        profileDesignUrl: String?,
        avatarDecorationId: String?,
        avatarDecorationUrl: String?,
        profileEffectId: String?,
        profileEffectUrl: String?,
    ) = cloudArena.updateMyArenaCosmetics(
        nameplateId = nameplateId,
        nameplateUrl = nameplateUrl,
        profileDesignId = profileDesignId,
        profileDesignUrl = profileDesignUrl,
        avatarDecorationId = avatarDecorationId,
        avatarDecorationUrl = avatarDecorationUrl,
        profileEffectId = profileEffectId,
        profileEffectUrl = profileEffectUrl,
    )

    suspend fun saveLocalDreamGuardStats(stats: DreamGuardStats) =
        preferencesStore.saveDreamGuardStats(stats)

    suspend fun updateDreamGuardStats(stats: DreamGuardStats) =
        cloudArena.updateDreamGuardStats(stats)

    fun observeHomeBanners() = cloudArena.observeHomeBanners()
    suspend fun publishHomeBanner(
        title: String,
        content: String,
        imageUrl: String,
        buttonText: String,
        actionRoute: String,
    ) = cloudArena.publishHomeBanner(title, content, imageUrl, buttonText, actionRoute)
    suspend fun updateHomeBanner(
        bannerId: String,
        title: String,
        content: String,
        imageUrl: String,
        buttonText: String,
        actionRoute: String,
    ) = cloudArena.updateHomeBanner(bannerId, title, content, imageUrl, buttonText, actionRoute)
    suspend fun deleteHomeBanner(bannerId: String) = cloudArena.deleteHomeBanner(bannerId)

    fun observeAllAdvertisements() = cloudArena.observeAllAdvertisements()
    suspend fun publishAdvertisement(
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        actionRoute: String = "",
        actionLabel: String = "",
    ) = cloudArena.publishAdvertisement(title, description, imageUrl, sourceLabel, colorHex, active, actionRoute, actionLabel)
    suspend fun updateAdvertisement(
        adId: String,
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        actionRoute: String = "",
        actionLabel: String = "",
    ) = cloudArena.updateAdvertisement(adId, title, description, imageUrl, sourceLabel, colorHex, active, actionRoute, actionLabel)
    suspend fun deleteAdvertisement(adId: String) = cloudArena.deleteAdvertisement(adId)
    suspend fun hasUserSubmittedSurvey(uid: String) = cloudArena.hasUserSubmittedSurvey(uid)

    fun observeArenaCosmetics() = cloudArena.observeArenaCosmetics()
    suspend fun publishArenaCosmetic(
        title: String,
        categoryId: String,
        imageUrl: String,
        isProOnly: Boolean,
        sperxPrice: Int = 0,
    ) = cloudArena.publishArenaCosmetic(title, categoryId, imageUrl, isProOnly, sperxPrice)
    suspend fun updateArenaCosmetic(
        itemId: String,
        title: String,
        categoryId: String,
        imageUrl: String,
        isProOnly: Boolean,
        sperxPrice: Int = 0,
    ) = cloudArena.updateArenaCosmetic(itemId, title, categoryId, imageUrl, isProOnly, sperxPrice)
    suspend fun deleteArenaCosmetic(itemId: String) = cloudArena.deleteArenaCosmetic(itemId)
    fun observeOwnedCosmeticIds(userId: String) = cloudArena.observeOwnedCosmeticIds(userId)
    suspend fun markCosmeticOwned(userId: String, itemId: String, title: String, sperxPrice: Int) =
        cloudArena.markCosmeticOwned(userId, itemId, title, sperxPrice)

    suspend fun appendXpHistory(entry: XpHistoryEntry) = preferencesStore.appendXpHistory(entry)
    suspend fun markEventJoined(eventId: String) = preferencesStore.markEventJoined(eventId)

    fun observeMyArenaDmRooms(userId: String) = cloudArena.observeMyDmRooms(userId)
    fun observeGlobalArenaRoom(
        loungeChatId: String = GLOBAL_SLEEP_ARENA_CHAT_ID,
        defaultTitle: String = "Sleep Arena Lounge",
    ) = cloudArena.observeGlobalRoom(loungeChatId, defaultTitle)
    fun observeArenaChatRoom(chatId: String) = cloudArena.observeChatRoom(chatId)
    fun observeArenaMessages(chatId: String, currentUid: String) = cloudArena.observeChatMessages(chatId, currentUid)
    suspend fun markArenaChatRead(chatId: String, timestampMs: Long) = preferencesStore.markArenaChatRead(chatId, timestampMs)

    suspend fun touchArenaPresence() = cloudArena.touchPresence()
    suspend fun setArenaOfflinePresence() = cloudArena.setOfflinePresence()
    suspend fun setArenaTypingState(
        chatId: String,
        isTyping: Boolean,
        memberUids: List<String> = emptyList(),
        roomTitle: String = "Direct Chat",
    ) = cloudArena.setTypingState(chatId, isTyping, memberUids, roomTitle)

    fun observeArenaAnnouncements() = cloudArena.observeAnnouncements()
    suspend fun setArenaLoungeAnnouncement(chatId: String, title: String, body: String, updatedByName: String) =
        cloudArena.setLoungeAnnouncement(chatId, title, body, updatedByName)
    suspend fun deleteArenaLoungeAnnouncement(chatId: String) = cloudArena.deleteLoungeAnnouncement(chatId)

    fun observeArenaBlockedUsers(userId: String) = cloudArena.observeBlockedUsers(userId)
    suspend fun blockArenaUser(targetUid: String, targetName: String) = cloudArena.blockUser(targetUid, targetName)
    suspend fun unblockArenaUser(targetUid: String) = cloudArena.unblockUser(targetUid)

    suspend fun submitArenaSafetyReport(
        reporterName: String,
        targetUid: String,
        targetName: String,
        chatId: String,
        messageId: String,
        messageExcerpt: String,
        reason: String,
        details: String,
    ) = cloudArena.submitSafetyReport(
        reporterName = reporterName,
        targetUid = targetUid,
        targetName = targetName,
        chatId = chatId,
        messageId = messageId,
        messageExcerpt = messageExcerpt,
        reason = reason,
        details = details,
    )

    fun observeArenaSafetyReports() = cloudArena.observeSafetyReports()
    suspend fun deleteArenaSafetyReport(reportId: String) = cloudArena.deleteSafetyReport(reportId)
    suspend fun suspendArenaUser(targetUid: String, reason: String) =
        cloudArena.suspendArenaUser(targetUid, reason)
    suspend fun setLastMentionAllDay(dayKey: String) =
        preferencesStore.setLastMentionAllDay(dayKey)

    // --- Event Group Chats & Shared Dream Quiz Sets ---
    suspend fun joinOrCreateEventChatRoom(event: ArenaEventBanner) = cloudArena.joinOrCreateEventChatRoom(event)
    suspend fun endEventChatRoom(chatId: String) = cloudArena.endEventChatRoom(chatId)
    fun observeEventChatRoom(chatId: String) = cloudArena.observeEventChatRoom(chatId)

    suspend fun fetchLatestUnplayedQuizSet(uid: String) = cloudArena.fetchLatestUnplayedQuizSet(uid)
    suspend fun saveDreamQuizSet(title: String, questions: List<DreamQuizQuestion>) =
        cloudArena.saveDreamQuizSet(title, questions)
    suspend fun markQuizSetPlayed(setId: String, uid: String) = cloudArena.markQuizSetPlayed(setId, uid)

    suspend fun createFriendMemoryDuel(
        chatId: String,
        hostName: String,
        guestUid: String,
        guestName: String,
    ) = cloudArena.createFriendMemoryDuel(chatId, hostName, guestUid, guestName)

    fun observeMyFriendDuels(uid: String) = cloudArena.observeMyFriendDuels(uid)
    suspend fun acceptFriendMemoryDuel(duelId: String, startingUid: String) =
        cloudArena.acceptFriendMemoryDuel(duelId, startingUid)
    suspend fun declineFriendMemoryDuel(duelId: String) = cloudArena.declineFriendMemoryDuel(duelId)
    suspend fun cancelFriendMemoryDuel(duelId: String) = cloudArena.cancelFriendMemoryDuel(duelId)
    suspend fun setFriendDuelPresence(duel: FriendMemoryDuel, active: Boolean) =
        cloudArena.setFriendDuelPresence(duel, active)
    suspend fun remindFriendDuelOpponent(duel: FriendMemoryDuel) =
        cloudArena.remindFriendDuelOpponent(duel)
    suspend fun endFriendDuelAsDraw(duel: FriendMemoryDuel) =
        cloudArena.endFriendDuelAsDraw(duel)
    suspend fun flipFriendDuelCard(duel: FriendMemoryDuel, index: Int) = cloudArena.flipFriendDuelCard(duel, index)
    suspend fun resolveFriendDuelPair(duel: FriendMemoryDuel) = cloudArena.resolveFriendDuelPair(duel)

    // --- Cloud Wallpapers, Admin Access Password & Admin Global Message Moderation ---
    fun observeArenaWallpapers() = cloudArena.observeArenaWallpapers()
    suspend fun publishArenaWallpaper(title: String, imageUrl: String, isProOnly: Boolean) =
        cloudArena.publishArenaWallpaper(title, imageUrl, isProOnly)
    suspend fun updateArenaWallpaper(wallpaperId: String, title: String, imageUrl: String, isProOnly: Boolean) =
        cloudArena.updateArenaWallpaper(wallpaperId, title, imageUrl, isProOnly)
    suspend fun deleteArenaWallpaper(wallpaperId: String) = cloudArena.deleteArenaWallpaper(wallpaperId)

    fun observeAdminSecurityConfig() = cloudArena.observeAdminSecurityConfig()
    suspend fun saveAdminAccessPassword(rawPassword: String) = cloudArena.saveAdminAccessPassword(rawPassword)
    suspend fun clearAdminAccessPassword() = cloudArena.clearAdminAccessPassword()
    suspend fun unlockAdminWithPassword(rawPassword: String) = cloudArena.unlockAdminWithPassword(rawPassword)

    suspend fun adminSearchAllMessages(query: String) = cloudArena.adminSearchAllMessages(query)
    suspend fun adminDeleteAnyMessage(chatId: String, messageId: String) =
        cloudArena.adminDeleteAnyMessage(chatId, messageId)

    // --- Auto-Responder, Home Server & User Feedback Surveys ---
    suspend fun updateMyAutoResponder(enabled: Boolean, message: String, imageUrl: String) =
        cloudArena.updateMyAutoResponder(enabled, message, imageUrl)

    suspend fun updateMyHomeServer(
        countryCode: String,
        joinedAtMs: Long,
        switchTimestamps: List<Long>? = null,
        adsWatched: Int? = null,
    ) = cloudArena.updateMyHomeServer(countryCode, joinedAtMs, switchTimestamps, adsWatched)

    suspend fun updateMyServerSwitchAdsWatched(adsWatched: Int) =
        cloudArena.updateMyServerSwitchAdsWatched(adsWatched)

    suspend fun sendPeerAutoReply(
        chatId: String,
        memberUids: List<String>,
        roomTitle: String,
        peerProfile: ArenaUserProfile,
    ) = cloudArena.sendPeerAutoReply(chatId, memberUids, roomTitle, peerProfile)

    suspend fun submitUserSurvey(
        userName: String,
        userEmail: String,
        countryCode: String,
        rating: String,
        note: String,
        triggerContext: String,
    ) = cloudArena.submitUserSurvey(userName, userEmail, countryCode, rating, note, triggerContext)

    fun observeUserSurveys() = cloudArena.observeUserSurveys()
    suspend fun markSurveyReviewed(surveyId: String, reviewed: Boolean) =
        cloudArena.markSurveyReviewed(surveyId, reviewed)
    suspend fun deleteUserSurvey(surveyId: String) =
        cloudArena.deleteUserSurvey(surveyId)

    // --- Smile Claw Offline Agentic AI (Sessions, Messages, Notes, Scheduled Tasks, Memory) ---
    fun observeSmileClawMessages(sessionId: Long): Flow<List<SmileClawMessageEntity>> =
        db.smileClawMessageDao().observeBySession(sessionId)

    suspend fun getSmileClawMessagesOnce(sessionId: Long): List<SmileClawMessageEntity> =
        db.smileClawMessageDao().getBySessionOnce(sessionId)

    suspend fun getLatestSmileClawSession(): SmileClawSessionEntity? =
        db.smileClawSessionDao().getLatest()

    suspend fun getSmileClawSessionById(id: Long): SmileClawSessionEntity? =
        db.smileClawSessionDao().getById(id)

    suspend fun createSmileClawSession(title: String, modelName: String): Long =
        db.smileClawSessionDao().insert(
            SmileClawSessionEntity(
                title = title.ifBlank { "New Chat" },
                modelName = modelName,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            ),
        )

    suspend fun updateSmileClawSessionTitle(sessionId: Long, title: String) =
        db.smileClawSessionDao().updateTitleAndTime(sessionId, title.take(60), System.currentTimeMillis())

    suspend fun touchSmileClawSession(sessionId: Long) =
        db.smileClawSessionDao().touch(sessionId, System.currentTimeMillis())

    suspend fun deleteSmileClawSession(sessionId: Long) {
        db.smileClawMessageDao().deleteBySession(sessionId)
        db.smileClawSessionDao().deleteById(sessionId)
    }

    suspend fun insertSmileClawMessage(message: SmileClawMessageEntity): Long {
        val id = db.smileClawMessageDao().insert(message)
        db.smileClawSessionDao().touch(message.sessionId, message.createdAt)
        return id
    }

    suspend fun deleteSmileClawMessage(messageId: Long) =
        db.smileClawMessageDao().deleteById(messageId)

    suspend fun upsertSmileClawNote(note: SmileClawNoteEntity): Long =
        db.smileClawNoteDao().insert(note.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteSmileClawNote(noteId: Long) =
        db.smileClawNoteDao().deleteById(noteId)

    suspend fun upsertSmileClawTask(task: SmileClawTaskEntity): Long =
        db.smileClawTaskDao().insert(task)

    suspend fun getSmileClawTaskById(taskId: Long): SmileClawTaskEntity? =
        db.smileClawTaskDao().getById(taskId)

    suspend fun getScheduledSmileClawTasks(): List<SmileClawTaskEntity> =
        db.smileClawTaskDao().getScheduledOnce()

    suspend fun updateSmileClawTaskStatus(taskId: Long, status: String, preview: String? = null) =
        db.smileClawTaskDao().updateStatus(taskId, status, preview)

    suspend fun updateSmileClawTaskWorkId(taskId: Long, workRequestId: String?) =
        db.smileClawTaskDao().updateWorkRequestId(taskId, workRequestId)

    suspend fun deleteSmileClawTask(taskId: Long) =
        db.smileClawTaskDao().deleteById(taskId)

    suspend fun getSmileClawMemoriesOnce(): List<SmileClawMemoryEntity> =
        db.smileClawMemoryDao().getAllOnce()

    suspend fun upsertSmileClawMemory(memory: SmileClawMemoryEntity): Long =
        db.smileClawMemoryDao().insert(memory)

    suspend fun deleteSmileClawMemory(memoryId: Long) =
        db.smileClawMemoryDao().deleteById(memoryId)
}

