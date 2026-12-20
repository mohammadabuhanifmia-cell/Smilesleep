package com.example.ui

import android.app.Application
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmilesleepApplication
import com.example.alarm.AlarmRingingService
import com.example.alarm.AlarmScheduler
import com.example.audio.PlaybackBridge
import com.example.audio.PlaybackCommand
import com.example.audio.PlaybackSnapshot
import com.example.audio.SmilesleepPlaybackService
import android.media.MediaMetadataRetriever
import com.example.alarm.ReminderScheduler
import com.example.data.AlarmEntity
import com.example.data.AppNotificationEntity
import com.example.data.CloudExploreTrack
import com.example.data.DownloadState
import com.example.data.LoopMode
import com.example.data.MixPresetEntity
import com.example.data.NotificationTarget
import com.example.data.STARTER_SLEEP_STORIES
import com.example.data.SleepSessionLogEntity
import com.example.data.SleepStory
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import com.example.data.UserPreferences
import com.example.data.YouTubeMetadata
import com.example.data.decodeMixerLevels
import com.example.data.firebase.CloudCatalogStats
import com.example.data.firebase.GoogleAuthHelper
import com.example.ui.theme.ThemeMode
import com.example.util.PermissionHelper
import com.example.util.PermissionStatusSummary
import com.example.util.PrayerTimeCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class RingtoneOption(
    val uri: String,
    val title: String,
    val category: String,
)

data class YouTubeFetchUiState(
    val isLoading: Boolean = false,
    val preview: YouTubeMetadata? = null,
    val error: String? = null,
)

data class ExploreUiState(
    val isLoading: Boolean = true,
    val tracks: List<CloudExploreTrack> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val stats: CloudCatalogStats = CloudCatalogStats(),
    val error: String? = null,
)

data class AdminUploadUiState(
    val isPublishing: Boolean = false,
    val statusText: String = "",
    val error: String? = null,
    val publishedTrack: CloudExploreTrack? = null,
)

data class AdminStoryUiState(
    val isPublishing: Boolean = false,
    val statusText: String = "",
    val error: String? = null,
    val publishedStory: SleepStory? = null,
)

class SmilesleepViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SmilesleepApplication
    private val repo = app.repository

    val tracks: StateFlow<List<TrackEntity>> = repo.tracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mixPresets: StateFlow<List<MixPresetEntity>> = repo.mixPresetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<AlarmEntity>> = repo.alarmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sleepLogs: StateFlow<List<SleepSessionLogEntity>> = repo.sleepLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = repo.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = repo.unreadNotificationsCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val preferences: StateFlow<UserPreferences> = repo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val playback: StateFlow<PlaybackSnapshot> = PlaybackBridge.snapshot
    val downloadState: StateFlow<DownloadState> = repo.downloadStateFlow

    private val _permissions = MutableStateFlow(PermissionHelper.checkSummary(app))
    val permissions: StateFlow<PermissionStatusSummary> = _permissions.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _ytState = MutableStateFlow(YouTubeFetchUiState())
    val ytState: StateFlow<YouTubeFetchUiState> = _ytState.asStateFlow()

    private val _exploreState = MutableStateFlow(
        ExploreUiState(
            isLoading = false,
            stats = CloudCatalogStats(databaseId = repo.cloudExplore.databaseId),
        ),
    )
    val exploreState: StateFlow<ExploreUiState> = _exploreState.asStateFlow()

    private val _cloudStories = MutableStateFlow<List<SleepStory>>(emptyList())
    val cloudStories: StateFlow<List<SleepStory>> = _cloudStories.asStateFlow()

    private val _allStories = MutableStateFlow<List<SleepStory>>(STARTER_SLEEP_STORIES)
    val allStories: StateFlow<List<SleepStory>> = _allStories.asStateFlow()

    private val _isAdminUser = MutableStateFlow(false)
    val isAdminUser: StateFlow<Boolean> = _isAdminUser.asStateFlow()

    private val _adminUploadState = MutableStateFlow(AdminUploadUiState())
    val adminUploadState: StateFlow<AdminUploadUiState> = _adminUploadState.asStateFlow()

    private val _adminStoryState = MutableStateFlow(AdminStoryUiState())
    val adminStoryState: StateFlow<AdminStoryUiState> = _adminStoryState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _downloadedBytes = MutableStateFlow(repo.getDownloadStorageBytes())
    val downloadedBytes: StateFlow<Long> = _downloadedBytes.asStateFlow()

    private val _isScanningDevice = MutableStateFlow(false)
    val isScanningDevice: StateFlow<Boolean> = _isScanningDevice.asStateFlow()

    private var exploreListenerJob: Job? = null
    private var favoritesListenerJob: Job? = null
    private var storiesListenerJob: Job? = null
    private var activeCloudUid: String? = null

    init {
        viewModelScope.launch {
            ReminderScheduler.ensureChannel(app)
            val initialPrefs = repo.preferencesFlow.first()

            // Seed the welcoming notification on first app launch
            if (!initialPrefs.welcomeNotificationSeeded) {
                val welcomeTitle = "Welcome to Smilesleep"
                val welcomeBody = "Enable permissions in Settings to enjoy uninterrupted screen-off sleep audio, full phone music search, and exact wake-up alarms."
                repo.insertNotification(
                    AppNotificationEntity(
                        title = welcomeTitle,
                        body = welcomeBody,
                        type = "WELCOME",
                        targetScreen = NotificationTarget.SETTINGS.name,
                        isRead = false,
                    ),
                )
                repo.setWelcomeNotificationSeeded(true)
                ReminderScheduler.postSystemNotification(
                    context = app,
                    notificationId = ReminderScheduler.NOTIF_ID_WELCOME,
                    title = welcomeTitle,
                    body = welcomeBody,
                    target = NotificationTarget.SETTINGS,
                )
            }

            // Ensure daily Bedtime (10 PM) and local Fajr reminders stay scheduled
            ReminderScheduler.scheduleBedtimeReminder(
                app,
                enabled = initialPrefs.bedtimeReminderEnabled,
                hour = initialPrefs.bedtimeHour,
                minute = initialPrefs.bedtimeMinute,
            )
            ReminderScheduler.scheduleFajrReminder(
                app,
                enabled = initialPrefs.fajrReminderEnabled,
            )
        }

        viewModelScope.launch {
            preferences.collect { prefs ->
                val snap = PlaybackBridge.snapshot.value
                if (!snap.isPlaying && snap.activeAmbientLevels.isEmpty()) {
                    val decoded = decodeMixerLevels(prefs.lastMixerJson)
                    if (decoded.isNotEmpty()) {
                        PlaybackBridge.update { it.copy(activeAmbientLevels = decoded, loopMode = prefs.loopMode, musicVolume = prefs.masterMusicVolume, fadeOutSeconds = prefs.defaultFadeOutSeconds) }
                    }
                }
            }
        }

        attachCloudListenersIfSignedIn()
    }

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.checkSummary(app)
        _downloadedBytes.value = repo.getDownloadStorageBytes()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun ensureServiceAndRun(command: PlaybackCommand) {
        if (PlaybackBridge.commandHandler == null) {
            SmilesleepPlaybackService.startServiceIfNeeded(app)
            viewModelScope.launch {
                repeat(20) {
                    if (PlaybackBridge.commandHandler != null) {
                        PlaybackBridge.dispatch(command)
                        return@launch
                    }
                    kotlinx.coroutines.delay(80L)
                }
                PlaybackBridge.dispatch(command)
            }
        } else {
            PlaybackBridge.dispatch(command)
        }
    }

    fun playTrack(track: TrackEntity) {
        if (!track.isPlayableInApp && track.externalUrl != null) {
            openExternalUrl(track.externalUrl)
            return
        }
        val queue = tracks.value.filter { it.isPlayableInApp }
        ensureServiceAndRun(PlaybackCommand.PlayTrack(track, queue))
    }

    fun togglePlayPause() {
        val snap = playback.value
        if (!snap.isPlaying && snap.activeTrack == null && snap.activeAmbientLevels.isEmpty()) {
            val savedMix = decodeMixerLevels(preferences.value.lastMixerJson)
                .ifEmpty { mapOf("rain" to 0.65f, "brown" to 0.25f) }
            ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(savedMix, autoStart = true))
        } else {
            ensureServiceAndRun(PlaybackCommand.TogglePlayPause)
        }
    }

    fun stopAllPlayback() {
        ensureServiceAndRun(PlaybackCommand.ClosePlayer)
    }

    fun closePlayer() {
        ensureServiceAndRun(PlaybackCommand.ClosePlayer)
    }

    fun completeSleepSession() {
        val snap = playback.value
        val wasActive = snap.isPlaying || snap.activeTrack != null || snap.activeAmbientLevels.isNotEmpty()
        ensureServiceAndRun(PlaybackCommand.CompleteSleep)
        if (wasActive) {
            showMessage("Sleep completed & saved to your log")
        } else {
            showMessage("Start sleep audio first to record a session")
        }
    }

    fun seekTo(positionMs: Long) {
        ensureServiceAndRun(PlaybackCommand.SeekTo(positionMs))
    }

    fun nextTrack() {
        ensureServiceAndRun(PlaybackCommand.NextTrack)
    }

    fun previousTrack() {
        ensureServiceAndRun(PlaybackCommand.PreviousTrack)
    }

    fun cycleLoopMode() {
        val next = when (playback.value.loopMode) {
            LoopMode.ONE -> LoopMode.ALL
            LoopMode.ALL -> LoopMode.OFF
            LoopMode.OFF -> LoopMode.ONE
        }
        setLoopMode(next)
    }

    fun setLoopMode(mode: LoopMode) {
        ensureServiceAndRun(PlaybackCommand.SetLoopMode(mode))
        viewModelScope.launch { repo.setLoopMode(mode) }
    }

    fun setAmbientLevel(soundId: String, level: Float) {
        val current = playback.value.activeAmbientLevels.toMutableMap()
        if (level <= 0.01f) {
            current.remove(soundId)
        } else {
            current[soundId] = level.coerceIn(0f, 1f)
        }
        ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(current, autoStart = level > 0.01f))
    }

    fun toggleAmbientSound(soundId: String, defaultLevel: Float) {
        val current = playback.value.activeAmbientLevels.toMutableMap()
        if (current.containsKey(soundId)) {
            current.remove(soundId)
            ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(current, autoStart = current.isNotEmpty() && playback.value.isAmbientPlaying))
        } else {
            current[soundId] = defaultLevel
            ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(current, autoStart = true))
        }
    }

    fun applyMixPreset(preset: MixPresetEntity) {
        val levels = decodeMixerLevels(preset.channelLevelsJson)
        ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(levels, autoStart = true))
        showMessage("Playing ${preset.name}")
    }

    fun saveCurrentMixPreset(name: String) {
        val levels = playback.value.activeAmbientLevels
        if (levels.isEmpty()) {
            showMessage("Turn on at least one sleep sound first.")
            return
        }
        viewModelScope.launch {
            repo.saveMixPreset(name, levels)
            showMessage("Saved preset \"$name\"")
        }
    }

    fun deleteMixPreset(preset: MixPresetEntity) {
        viewModelScope.launch { repo.deleteMixPreset(preset) }
    }

    fun clearAllAmbient() {
        ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(emptyMap(), autoStart = false))
    }

    fun setMusicVolume(volume: Float) {
        ensureServiceAndRun(PlaybackCommand.SetMusicVolume(volume))
        viewModelScope.launch { repo.setMasterMusicVolume(volume) }
    }

    fun startSleepTimer(minutes: Int, fadeOutSeconds: Int, autoWakeAfterEnd: Boolean) {
        ensureServiceAndRun(PlaybackCommand.StartSleepTimer(minutes, fadeOutSeconds, autoWakeAfterEnd))
        viewModelScope.launch {
            repo.setDefaultTimerMinutes(if (minutes > 0) minutes else preferences.value.defaultTimerMinutes)
            repo.setDefaultFadeOutSeconds(fadeOutSeconds)
            repo.setAutoWakeAfterTimer(autoWakeAfterEnd)
            if (minutes > 0 && autoWakeAfterEnd) {
                val wakeCal = Calendar.getInstance().apply {
                    add(Calendar.MINUTE, minutes)
                }
                val alarm = AlarmEntity(
                    label = "Sleep Timer Wake-Up",
                    hour = wakeCal.get(Calendar.HOUR_OF_DAY),
                    minute = wakeCal.get(Calendar.MINUTE),
                    repeatDaysMask = 0,
                    enabled = true,
                    ringtoneUri = "chime:sunrise",
                    ringtoneTitle = "Gentle Sunrise Chime",
                    fadeInSeconds = 30,
                    snoozeMinutes = 9,
                    vibrate = true,
                    isOneShotSleepWake = true,
                )
                val id = repo.replaceSleepWakeAlarm(alarm)
                AlarmScheduler.scheduleAlarm(app, alarm.copy(id = id))
                showMessage("Timer set for $minutes min • Wake alarm armed")
            } else if (minutes > 0) {
                showMessage("Sleep timer started ($minutes min)")
            } else {
                showMessage("Sleep timer off (looping)")
            }
        }
    }

    fun cancelSleepTimer() {
        ensureServiceAndRun(PlaybackCommand.CancelSleepTimer)
        showMessage("Sleep timer canceled")
    }

    fun scanDeviceMusic() {
        if (!PermissionHelper.hasAudioPermission(app)) {
            showMessage("Grant audio access to scan songs on your phone.")
            return
        }
        viewModelScope.launch {
            _isScanningDevice.value = true
            val count = repo.scanAndImportDeviceMusic()
            _isScanningDevice.value = false
            showMessage(if (count > 0) "Synced $count audio files from your device" else "No audio files found on device")
        }
    }

    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            uris.forEach { uri ->
                runCatching {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            val added = repo.importSafUris(uris)
            showMessage(if (added > 0) "Imported $added audio file(s)" else "Selected file(s) already in library")
        }
    }

    fun lookupYouTubeUrl(url: String) {
        viewModelScope.launch {
            _ytState.value = YouTubeFetchUiState(isLoading = true)
            val result = repo.fetchYouTubeMetadata(url)
            result.onSuccess { meta ->
                _ytState.value = YouTubeFetchUiState(preview = meta)
            }.onFailure { err ->
                _ytState.value = YouTubeFetchUiState(error = err.message ?: "Failed to load YouTube link")
            }
        }
    }

    fun clearYouTubePreview() {
        _ytState.value = YouTubeFetchUiState()
    }

    fun saveYouTubeBookmark(metadata: YouTubeMetadata, optionalDirectAudioUrl: String?) {
        viewModelScope.launch {
            repo.saveYouTubeLink(metadata, optionalDirectAudioUrl)
            _ytState.value = YouTubeFetchUiState()
            showMessage("Saved \"${metadata.title}\"")
        }
    }

    fun addStreamAudio(url: String, title: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) {
            showMessage("Enter a valid https:// audio URL")
            return
        }
        viewModelScope.launch {
            repo.addStreamUrlTrack(clean, title)
            showMessage("Added stream link to library")
        }
    }

    fun downloadDirectAudio(url: String, title: String, thumbnailUrl: String? = null) {
        viewModelScope.launch {
            val result = repo.downloadAndSaveDirectAudio(url, title, thumbnailUrl)
            _downloadedBytes.value = repo.getDownloadStorageBytes()
            result.onSuccess { saved ->
                showMessage("Downloaded \"${saved.title}\" for offline sleep")
            }.onFailure { err ->
                showMessage(err.message ?: "Download failed")
            }
        }
    }

    fun cancelDownload() {
        repo.cancelDownload()
    }

    fun clearDownloadError() {
        repo.clearDownloadError()
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            val freed = repo.clearDownloadedTracks()
            _downloadedBytes.value = repo.getDownloadStorageBytes()
            showMessage("Cleared ${com.example.util.FormatUtils.formatBytes(freed)} of offline downloads")
        }
    }

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch { repo.toggleFavorite(track) }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            if (playback.value.activeTrack?.id == track.id) {
                stopAllPlayback()
            }
            repo.deleteTrack(track)
            _downloadedBytes.value = repo.getDownloadStorageBytes()
            showMessage("Removed \"${track.title}\"")
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        }.onFailure {
            showMessage("Could not open link on this device")
        }
    }

    // --- Alarms ---
    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val savedId = if (alarm.id == 0L) {
                repo.upsertAlarm(alarm)
            } else {
                repo.updateAlarm(alarm)
                alarm.id
            }
            val finalAlarm = alarm.copy(id = savedId)
            val triggerAt = AlarmScheduler.scheduleAlarm(app, finalAlarm)
            if (finalAlarm.enabled && triggerAt != null) {
                val until = com.example.util.FormatUtils.timeUntilMillisText(triggerAt)
                showMessage("Alarm set • $until")
            } else {
                showMessage("Alarm saved")
            }
        }
    }

    fun toggleAlarmEnabled(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repo.setAlarmEnabled(alarm.id, enabled)
            if (enabled) {
                val triggerAt = AlarmScheduler.scheduleAlarm(app, alarm.copy(enabled = true))
                val until = triggerAt?.let { com.example.util.FormatUtils.timeUntilMillisText(it) } ?: ""
                showMessage("Alarm enabled $until".trim())
            } else {
                AlarmScheduler.cancelAlarm(app, alarm.id)
                showMessage("Alarm turned off")
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(app, alarm.id)
            repo.deleteAlarm(alarm)
            showMessage("Alarm deleted")
        }
    }

    fun testAlarmRingNow(alarm: AlarmEntity) {
        val intent = Intent(app, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, alarm.label.ifBlank { "Test Alarm" })
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 5)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, alarm.snoozeMinutes)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, alarm.vibrate)
        }
        androidx.core.content.ContextCompat.startForegroundService(app, intent)
    }

    fun loadAvailableRingtones(): List<RingtoneOption> {
        val options = mutableListOf(
            RingtoneOption("chime:sunrise", "Gentle Sunrise Chime", "Built-in"),
            RingtoneOption("chime:bell", "Crystal Bell Arpeggio", "Built-in"),
            RingtoneOption("chime:marimba", "Soft Warm Marimba", "Built-in"),
        )
        runCatching {
            val mgr = RingtoneManager(app).apply {
                setType(RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE)
            }
            val cursor = mgr.cursor
            var count = 0
            while (cursor.moveToNext() && count < 18) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: continue
                val uri = mgr.getRingtoneUri(cursor.position)?.toString() ?: continue
                options.add(RingtoneOption(uri, title, "System"))
                count++
            }
        }
        tracks.value.filter {
            it.parsedSource == TrackSourceType.LOCAL_MEDIASTORE ||
                it.parsedSource == TrackSourceType.IMPORTED_SAF ||
                it.parsedSource == TrackSourceType.DOWNLOADED_URL
        }.take(10).forEach { track ->
            val uriStr = if (track.uri.startsWith("/")) Uri.fromFile(java.io.File(track.uri)).toString() else track.uri
            options.add(RingtoneOption(uriStr, track.title, "Your Music"))
        }
        return options
    }

    // --- Settings ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    fun setDefaultTimerMinutes(min: Int) {
        viewModelScope.launch { repo.setDefaultTimerMinutes(min) }
    }

    fun setDefaultFadeOutSeconds(sec: Int) {
        viewModelScope.launch { repo.setDefaultFadeOutSeconds(sec) }
    }

    fun setPauseOnCall(pause: Boolean) {
        viewModelScope.launch { repo.setPauseOnCall(pause) }
    }

    fun setAutoWakeAfterTimer(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoWakeAfterTimer(enabled) }
    }

    fun setDisplayName(name: String) {
        viewModelScope.launch { repo.setDisplayName(name) }
    }

    fun setBedtimeReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setBedtimeReminderEnabled(enabled)
            val prefs = preferences.value
            ReminderScheduler.scheduleBedtimeReminder(app, enabled, prefs.bedtimeHour, prefs.bedtimeMinute)
            showMessage(
                if (enabled) "Bedtime reminder set for ${com.example.util.FormatUtils.formatAlarmTime(prefs.bedtimeHour, prefs.bedtimeMinute)}"
                else "Bedtime reminder turned off",
            )
        }
    }

    fun setBedtimeTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repo.setBedtimeTime(hour, minute)
            if (preferences.value.bedtimeReminderEnabled) {
                ReminderScheduler.scheduleBedtimeReminder(app, true, hour, minute)
            }
            showMessage("Bedtime reminder updated to ${com.example.util.FormatUtils.formatAlarmTime(hour, minute)}")
        }
    }

    fun setFajrReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setFajrReminderEnabled(enabled)
            ReminderScheduler.scheduleFajrReminder(app, enabled)
            if (enabled) {
                val next = PrayerTimeCalculator.computeNextFajr()
                showMessage("Fajr reminder set for ${com.example.util.FormatUtils.formatAlarmTime(next.hour, next.minute)}")
            } else {
                showMessage("Fajr reminder turned off")
            }
        }
    }

    // --- Notifications Center ---
    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repo.markAllNotificationsRead() }
    }

    fun deleteNotification(notification: AppNotificationEntity) {
        viewModelScope.launch { repo.deleteNotification(notification) }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repo.clearAllNotifications()
            showMessage("Notifications cleared")
        }
    }

    // --- Firebase Firestore Cloud Sync (Explore, Favorites & Admin Studio) ---
    fun attachCloudListenersIfSignedIn() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            detachCloudListeners()
            return
        }
        if (activeCloudUid == user.uid && exploreListenerJob?.isActive == true) {
            return
        }
        detachCloudListeners()
        activeCloudUid = user.uid

        viewModelScope.launch {
            repo.ensureCloudUserProfile(user)
            val adminFlag = repo.checkIsCloudAdmin(user)
            _isAdminUser.value = adminFlag || GoogleAuthHelper.isPrimaryAdmin(user)
        }

        _exploreState.value = _exploreState.value.copy(
            isLoading = true,
            error = null,
            stats = CloudCatalogStats(
                trackCount = _exploreState.value.tracks.size,
                databaseId = repo.cloudExplore.databaseId,
            ),
        )

        exploreListenerJob = viewModelScope.launch {
            repo.observeExploreTracks().collect { result ->
                result.onSuccess { list ->
                    _exploreState.value = _exploreState.value.copy(
                        isLoading = false,
                        tracks = list,
                        stats = CloudCatalogStats(
                            trackCount = list.size,
                            databaseId = repo.cloudExplore.databaseId,
                            isConnected = true,
                        ),
                        error = null,
                    )
                }.onFailure { err ->
                    _exploreState.value = _exploreState.value.copy(
                        isLoading = false,
                        error = err.message ?: "Could not load Explore songs.",
                        stats = _exploreState.value.stats.copy(isConnected = false),
                    )
                }
            }
        }

        favoritesListenerJob = viewModelScope.launch {
            repo.observeFavoriteExploreIds(user.uid).collect { favIds ->
                _exploreState.value = _exploreState.value.copy(favoriteIds = favIds)
            }
        }

        storiesListenerJob = viewModelScope.launch {
            repo.observeSleepStories().collect { result ->
                result.onSuccess { remoteList ->
                    _cloudStories.value = remoteList
                    _allStories.value = remoteList + STARTER_SLEEP_STORIES
                    _exploreState.value = _exploreState.value.copy(
                        stats = _exploreState.value.stats.copy(storyCount = remoteList.size),
                    )
                    // Notify listeners automatically whenever a brand new Nightly post arrives
                    val latest = remoteList.maxByOrNull { it.createdAt }
                    if (latest != null) {
                        val lastSeen = repo.preferencesFlow.first().lastSeenStoryMs
                        if (lastSeen == 0L) {
                            repo.setLastSeenStoryMs(latest.createdAt)
                        } else if (latest.createdAt > lastSeen) {
                            repo.setLastSeenStoryMs(latest.createdAt)
                            val nTitle = "New Nightly Read: ${latest.title}"
                            val nBody = latest.subtitle.ifBlank { "${latest.category} • Tap to read now." }
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = nTitle,
                                    body = nBody,
                                    type = "NIGHTLY_NEW",
                                    targetScreen = NotificationTarget.NIGHTLY.name,
                                ),
                            )
                            ReminderScheduler.postSystemNotification(
                                context = app,
                                notificationId = 8300 + (latest.id.hashCode() and 0xFF),
                                title = nTitle,
                                body = nBody,
                                target = NotificationTarget.NIGHTLY,
                            )
                        }
                    }
                }
            }
        }
    }

    fun detachCloudListeners() {
        exploreListenerJob?.cancel()
        favoritesListenerJob?.cancel()
        storiesListenerJob?.cancel()
        exploreListenerJob = null
        favoritesListenerJob = null
        storiesListenerJob = null
        activeCloudUid = null
        _isAdminUser.value = false
        _cloudStories.value = emptyList()
        _allStories.value = STARTER_SLEEP_STORIES
        _exploreState.value = ExploreUiState(
            isLoading = false,
            stats = CloudCatalogStats(databaseId = repo.cloudExplore.databaseId),
        )
    }

    fun toggleStoryBookmark(story: SleepStory) {
        viewModelScope.launch {
            repo.toggleBookmarkedStoryId(story.id)
        }
    }

    fun clearAdminStoryState() {
        _adminStoryState.value = AdminStoryUiState()
    }

    fun adminPublishStory(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        coverImageUrl: String?,
        readMinutes: Int,
    ) {
        viewModelScope.launch {
            _adminStoryState.value = AdminStoryUiState(
                isPublishing = true,
                statusText = "Publishing Nightly read…",
            )
            val result = try {
                repo.publishSleepStory(
                    title = title,
                    subtitle = subtitle,
                    body = body,
                    category = category,
                    authorName = authorName,
                    coverImageUrl = coverImageUrl,
                    readMinutes = readMinutes,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            result.onSuccess { published ->
                _adminStoryState.value = AdminStoryUiState(
                    isPublishing = false,
                    statusText = "Published & notified listeners!",
                    publishedStory = published,
                )
                showMessage("Published \"${published.title}\" to Nightly")
            }.onFailure { err ->
                _adminStoryState.value = AdminStoryUiState(
                    isPublishing = false,
                    error = err.message ?: "Could not publish story.",
                )
            }
        }
    }

    fun adminDeleteStory(story: SleepStory) {
        if (story.isBundledStarter) {
            showMessage("Starter guides are built into the app.")
            return
        }
        viewModelScope.launch {
            val res = repo.deleteSleepStory(story.id)
            res.onSuccess {
                showMessage("Removed \"${story.title}\" from Nightly")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not delete story")
            }
        }
    }

    fun refreshExploreTracks() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            _exploreState.value = _exploreState.value.copy(
                isLoading = false,
                error = "Please sign in with Google to view Explore songs.",
            )
            return
        }
        viewModelScope.launch {
            _exploreState.value = _exploreState.value.copy(isLoading = true, error = null)
            val result = repo.fetchExploreTracksOnce()
            result.onSuccess { list ->
                _exploreState.value = _exploreState.value.copy(
                    isLoading = false,
                    tracks = list,
                    stats = CloudCatalogStats(
                        trackCount = list.size,
                        databaseId = repo.cloudExplore.databaseId,
                        isConnected = true,
                    ),
                    error = null,
                )
            }.onFailure { err ->
                _exploreState.value = _exploreState.value.copy(
                    isLoading = false,
                    error = err.message ?: "Could not refresh Explore songs.",
                )
            }
        }
    }

    fun playExploreTrack(track: CloudExploreTrack) {
        val entity = track.toPlayableTrackEntity()
        val queue = _exploreState.value.tracks.map { it.toPlayableTrackEntity() }
        ensureServiceAndRun(PlaybackCommand.PlayTrack(entity, queue))
    }

    fun downloadExploreTrackOffline(track: CloudExploreTrack) {
        downloadDirectAudio(
            url = track.audioUrl,
            title = track.title,
            thumbnailUrl = track.thumbnailUrl,
        )
    }

    fun toggleExploreFavorite(track: CloudExploreTrack) {
        val currentlyFav = track.id in _exploreState.value.favoriteIds
        viewModelScope.launch {
            val res = repo.toggleExploreFavorite(track, currentlyFav)
            res.onSuccess { nowFav ->
                showMessage(
                    if (nowFav) "Saved \"${track.title}\" to favorites"
                    else "Removed \"${track.title}\" from favorites",
                )
            }.onFailure { err ->
                showMessage(err.message ?: "Could not update favorite")
            }
        }
    }

    // --- Admin Studio (Firestore Explore Catalog Management) ---
    fun clearAdminUploadState() {
        _adminUploadState.value = AdminUploadUiState()
    }

    fun adminPublishTrack(
        title: String,
        artist: String,
        category: String,
        audioUrl: String,
        thumbnailUrl: String?,
        durationMinutes: Int = 0,
    ) {
        viewModelScope.launch {
            _adminUploadState.value = AdminUploadUiState(
                isPublishing = true,
                statusText = "Publishing track to Smilesleep Cloud…",
            )
            val durationMs = durationMinutes.coerceAtLeast(0).toLong() * 60_000L
            val result = try {
                repo.publishExploreTrack(
                    title = title,
                    artist = artist,
                    category = category,
                    audioUrl = audioUrl,
                    thumbnailUrl = thumbnailUrl,
                    durationMs = durationMs,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            result.onSuccess { published ->
                _adminUploadState.value = AdminUploadUiState(
                    isPublishing = false,
                    statusText = "Published to Explore!",
                    publishedTrack = published,
                )
                repo.insertNotification(
                    AppNotificationEntity(
                        title = "New in Explore: ${published.title}",
                        body = "${published.artist} • Ready to play in ${published.category}.",
                        type = "EXPLORE_NEW",
                        targetScreen = NotificationTarget.EXPLORE.name,
                    ),
                )
                showMessage("Published \"${published.title}\" to Explore")
            }.onFailure { err ->
                _adminUploadState.value = AdminUploadUiState(
                    isPublishing = false,
                    error = err.message ?: "Could not publish track.",
                )
            }
        }
    }

    fun adminDeleteExploreTrack(track: CloudExploreTrack) {
        viewModelScope.launch {
            val res = repo.deleteExploreTrack(track.id)
            res.onSuccess {
                showMessage("Removed \"${track.title}\" from Explore")
            }.onFailure { err ->
                showMessage(err.message ?: "Delete failed")
            }
        }
    }

    fun nextEnabledAlarm(): AlarmEntity? {
        val enabled = alarms.value.filter { it.enabled }
        return enabled.minByOrNull { AlarmScheduler.computeNextTriggerMillis(it) }
    }

    fun clearPlaybackError() {
        ensureServiceAndRun(PlaybackCommand.ClearError)
    }
}
