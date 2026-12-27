package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.util.AppIconManager
import com.example.SmilesleepApplication
import com.example.data.LoopMode
import com.example.data.TrackEntity
import com.example.data.encodeMixerLevels
import com.example.util.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SmilesleepPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val ambientEngine = AmbientSynthEngine()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    private var positionTickerJob: Job? = null
    private var timerJob: Job? = null

    private var timerEndElapsedMs: Long = 0L
    private var timerTotalMs: Long = 0L
    private var fadeOutSeconds: Int = 60
    private var sessionStartedAtMs: Long = 0L
    private var queueTracks: List<TrackEntity> = emptyList()
    private var currentQueueIndex: Int = -1
    private var currentTrack: TrackEntity? = null
    private var isAmbientEnabledAndPlaying: Boolean = false
    private var masterMusicVolume: Float = 0.85f
    private var currentFadeGain: Float = 1.0f

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.CONTENT_TYPE_MUSIC)
            .build()

        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttrs, true) // automatic focus pause/duck
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exo.repeatMode = Player.REPEAT_MODE_ONE
        exo.volume = masterMusicVolume
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying && sessionStartedAtMs == 0L) {
                    sessionStartedAtMs = System.currentTimeMillis()
                }
                syncBridgeAndForeground()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = exo.currentMediaItemIndex
                if (idx in queueTracks.indices) {
                    currentQueueIndex = idx
                    currentTrack = queueTracks[idx]
                    PlaybackBridge.update { it.copy(activeTrack = currentTrack, durationMs = exo.duration.coerceAtLeast(0L)) }
                }
                updateForegroundNotification()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !isAmbientEnabledAndPlaying) {
                    syncBridgeAndForeground()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                PlaybackBridge.update {
                    it.copy(
                        isMusicPlaying = false,
                        errorMessage = "Could not play audio: ${error.localizedMessage ?: "Unsupported or offline source"}",
                    )
                }
                syncBridgeAndForeground()
            }
        })

        player = exo
        mediaSession = MediaSession.Builder(this, exo)
            .setSessionActivity(openAppPendingIntent())
            .build()

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Smilesleep::PlaybackWakeLock").apply {
            setReferenceCounted(false)
        }
        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Smilesleep::WifiLock").apply {
            setReferenceCounted(false)
        }

        PlaybackBridge.commandHandler = { command -> handleCommand(command) }
        startPositionTicker()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_TOGGLE -> handleCommand(PlaybackCommand.TogglePlayPause)
            ACTION_STOP -> handleCommand(PlaybackCommand.StopAll)
            ACTION_ENSURE_FOREGROUND -> promoteToForeground()
        }
        return START_STICKY
    }

    private fun handleCommand(command: PlaybackCommand) {
        when (command) {
            is PlaybackCommand.PlayTrack -> playTrack(command.track, command.queue)
            PlaybackCommand.TogglePlayPause -> togglePlayPause()
            PlaybackCommand.ClosePlayer -> stopEverything(logSession = false, clearTrack = true)
            PlaybackCommand.CompleteSleep -> stopEverything(logSession = true, clearTrack = true)
            PlaybackCommand.StopAll -> stopEverything(logSession = false, clearTrack = false)
            PlaybackCommand.NextTrack -> {
                player?.let { exo ->
                    if (exo.hasNextMediaItem()) exo.seekToNextMediaItem()
                    else if (queueTracks.isNotEmpty()) exo.seekTo(0, 0L)
                }
            }
            PlaybackCommand.PreviousTrack -> {
                player?.let { exo ->
                    if (exo.currentPosition > 3500L) exo.seekTo(0L)
                    else if (exo.hasPreviousMediaItem()) exo.seekToPreviousMediaItem()
                    else if (queueTracks.isNotEmpty()) exo.seekTo(queueTracks.lastIndex, 0L)
                }
            }
            is PlaybackCommand.SeekTo -> player?.seekTo(command.positionMs.coerceAtLeast(0L))
            is PlaybackCommand.SetLoopMode -> applyLoopMode(command.mode)
            is PlaybackCommand.SetAmbientLevels -> applyAmbientLevels(command.levels, command.autoStart)
            is PlaybackCommand.SetMusicVolume -> {
                masterMusicVolume = command.volume.coerceIn(0f, 1f)
                player?.volume = masterMusicVolume * currentFadeGain
                PlaybackBridge.update { it.copy(musicVolume = masterMusicVolume) }
            }
            is PlaybackCommand.SetAmbientVolume -> {
                val vol = command.volume.coerceIn(0f, 1f)
                ambientEngine.setMasterVolume(vol)
                PlaybackBridge.update { it.copy(ambientVolume = vol) }
            }
            is PlaybackCommand.StartSleepTimer -> startSleepTimer(command.minutes, command.fadeOutSeconds, command.autoWake)
            PlaybackCommand.CancelSleepTimer -> cancelSleepTimer()
            PlaybackCommand.ClearError -> PlaybackBridge.update { it.copy(errorMessage = null) }
        }
    }

    private fun playTrack(track: TrackEntity, queue: List<TrackEntity>) {
        val exo = player ?: return
        val filteredQueue = queue.filter { it.isPlayableInApp }
        val hasTarget = filteredQueue.any { it.id == track.id && it.uri == track.uri }
        val playableQueue = when {
            filteredQueue.isEmpty() -> listOf(track)
            hasTarget -> filteredQueue
            else -> listOf(track) + filteredQueue
        }
        val startIdx = playableQueue.indexOfFirst { it.id == track.id && it.uri == track.uri }.coerceAtLeast(0)
        queueTracks = playableQueue
        currentQueueIndex = startIdx
        currentTrack = playableQueue[startIdx]
        currentFadeGain = 1.0f
        PlaybackBridge.update { it.copy(queueTracks = playableQueue, activeTrack = currentTrack) }

        val mediaItems = playableQueue.map { item ->
            val parsedUri = if (item.uri.startsWith("/")) Uri.fromFile(java.io.File(item.uri)) else Uri.parse(item.uri)
            MediaItem.Builder()
                .setMediaId("${item.id}:${item.uri}")
                .setUri(parsedUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(item.artist)
                        .setArtworkUri(item.thumbnailUri?.let { Uri.parse(it) })
                        .build(),
                )
                .build()
        }

        exo.setMediaItems(mediaItems, startIdx, 0L)
        exo.volume = masterMusicVolume
        exo.prepare()
        exo.play()
        if (ambientEngine.hasActiveChannels() && isAmbientEnabledAndPlaying) {
            ambientEngine.setMasterFadeGain(1.0f)
            ambientEngine.startIfNeeded()
        }
        sessionStartedAtMs = System.currentTimeMillis()
        if (track.id in 1L..999_999L) {
            serviceScope.launch(Dispatchers.IO) {
                (application as? SmilesleepApplication)?.repository?.markTrackPlayed(track.id)
            }
        }
        promoteToForeground()
        syncBridgeAndForeground()
    }

    private fun togglePlayPause() {
        val exo = player
        val anyPlaying = (exo?.isPlaying == true) || (isAmbientEnabledAndPlaying && ambientEngine.hasActiveChannels())
        if (anyPlaying) {
            exo?.pause()
            isAmbientEnabledAndPlaying = false
            ambientEngine.setPaused(true)
            releaseLocks()
            syncBridgeAndForeground()
        } else {
            currentFadeGain = 1.0f
            ambientEngine.setMasterFadeGain(1.0f)
            exo?.volume = masterMusicVolume

            var startedSomething = false
            if (currentTrack != null && exo != null && exo.mediaItemCount > 0) {
                if (exo.playbackState == Player.STATE_ENDED) exo.seekTo(0L)
                exo.play()
                startedSomething = true
            }
            if (ambientEngine.hasActiveChannels()) {
                isAmbientEnabledAndPlaying = true
                ambientEngine.startIfNeeded()
                startedSomething = true
            }
            if (!startedSomething) {
                // Default soothing rain + brown noise so Play Now always works instantly!
                val defaultMix = mapOf("rain" to 0.65f, "brown" to 0.28f)
                ambientEngine.setChannelLevels(defaultMix)
                isAmbientEnabledAndPlaying = true
                ambientEngine.startIfNeeded()
                PlaybackBridge.update { it.copy(activeAmbientLevels = defaultMix) }
            }
            sessionStartedAtMs = System.currentTimeMillis()
            promoteToForeground()
            syncBridgeAndForeground()
        }
    }

    private fun applyAmbientLevels(levels: Map<String, Float>, autoStart: Boolean) {
        val cleaned = levels.filterValues { it > 0.01f }
        ambientEngine.setChannelLevels(cleaned)
        serviceScope.launch(Dispatchers.IO) {
            (application as? SmilesleepApplication)?.repository?.setLastMixerJson(encodeMixerLevels(cleaned))
        }
        if (cleaned.isEmpty()) {
            isAmbientEnabledAndPlaying = false
            ambientEngine.stop()
        } else if (autoStart) {
            currentFadeGain = 1.0f
            ambientEngine.setMasterFadeGain(1.0f)
            isAmbientEnabledAndPlaying = true
            ambientEngine.startIfNeeded()
            if (sessionStartedAtMs == 0L) sessionStartedAtMs = System.currentTimeMillis()
            promoteToForeground()
        }
        PlaybackBridge.update { it.copy(activeAmbientLevels = cleaned) }
        syncBridgeAndForeground()
    }

    private fun applyLoopMode(mode: LoopMode) {
        player?.repeatMode = when (mode) {
            LoopMode.ONE -> Player.REPEAT_MODE_ONE
            LoopMode.ALL -> Player.REPEAT_MODE_ALL
            LoopMode.OFF -> Player.REPEAT_MODE_OFF
        }
        PlaybackBridge.update { it.copy(loopMode = mode) }
    }

    private fun startSleepTimer(minutes: Int, fadeSec: Int, autoWake: Boolean) {
        timerJob?.cancel()
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        fadeOutSeconds = fadeSec.coerceIn(5, 300)
        timerTotalMs = minutes * 60_000L
        timerEndElapsedMs = SystemClock.elapsedRealtime() + timerTotalMs
        currentFadeGain = 1.0f
        PlaybackBridge.update {
            it.copy(
                sleepTimerRemainingMs = timerTotalMs,
                sleepTimerTotalMs = timerTotalMs,
                fadeOutSeconds = fadeOutSeconds,
                isFadingOut = false,
                autoWakeOnTimerEnd = autoWake,
            )
        }

        timerJob = serviceScope.launch {
            while (isActive) {
                val remaining = timerEndElapsedMs - SystemClock.elapsedRealtime()
                if (remaining <= 0L) {
                    PlaybackBridge.update {
                        it.copy(sleepTimerRemainingMs = 0L, isFadingOut = false)
                    }
                    stopEverything(logSession = true)
                    break
                }
                val fadeWindowMs = fadeOutSeconds * 1000L
                val isFading = remaining <= fadeWindowMs
                currentFadeGain = if (isFading) {
                    (remaining.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    1.0f
                }
                player?.volume = masterMusicVolume * currentFadeGain
                ambientEngine.setMasterFadeGain(currentFadeGain)

                PlaybackBridge.update {
                    it.copy(
                        sleepTimerRemainingMs = remaining,
                        isFadingOut = isFading,
                    )
                }
                delay(500L)
            }
        }
    }

    private fun cancelSleepTimer() {
        timerJob?.cancel()
        timerJob = null
        timerEndElapsedMs = 0L
        timerTotalMs = 0L
        currentFadeGain = 1.0f
        player?.volume = masterMusicVolume
        ambientEngine.setMasterFadeGain(1.0f)
        PlaybackBridge.update {
            it.copy(
                sleepTimerRemainingMs = 0L,
                sleepTimerTotalMs = 0L,
                isFadingOut = false,
            )
        }
    }

    private fun stopEverything(logSession: Boolean, clearTrack: Boolean = false) {
        if (logSession && sessionStartedAtMs > 0L) {
            val started = sessionStartedAtMs
            val ended = System.currentTimeMillis()
            val summary = PlaybackBridge.snapshot.value.displayTitle
            serviceScope.launch(Dispatchers.IO) {
                val repo = (application as? SmilesleepApplication)?.repository
                if (repo != null) {
                    repo.logSleepSession(started, ended, summary)
                    val minutes = (((ended - started) / 60_000L).toInt()).coerceAtLeast(1)
                    val p = repo.preferencesFlow.first()
                    com.example.util.SleepActivityMonitor.evaluateLowSleepAlert(
                        context = applicationContext,
                        repository = repo,
                        todayTotalMin = p.todaySleepMinutes(ended),
                        sessionMin = minutes,
                        endedAtMs = ended,
                        lastAlertDate = p.lastLowSleepAlertDate,
                    )
                }
            }
        }
        sessionStartedAtMs = 0L
        cancelSleepTimer()
        player?.pause()
        if (clearTrack) {
            player?.clearMediaItems()
            currentTrack = null
            queueTracks = emptyList()
            currentQueueIndex = -1
        }
        isAmbientEnabledAndPlaying = false
        ambientEngine.stop()
        currentFadeGain = 1.0f
        player?.volume = masterMusicVolume
        releaseLocks()
        if (clearTrack) {
            PlaybackBridge.update {
                it.copy(
                    activeTrack = null,
                    queueTracks = emptyList(),
                    isMusicPlaying = false,
                    isAmbientPlaying = false,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L,
                )
            }
        } else {
            syncBridgeAndForeground()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun syncBridgeAndForeground() {
        val musicPlaying = player?.isPlaying == true
        val ambPlaying = isAmbientEnabledAndPlaying && ambientEngine.hasActiveChannels()
        val anyPlaying = musicPlaying || ambPlaying
        if (anyPlaying) {
            acquireLocks()
            updateForegroundNotification()
        } else {
            releaseLocks()
        }
        PlaybackBridge.update {
            it.copy(
                activeTrack = currentTrack,
                isMusicPlaying = musicPlaying,
                isAmbientPlaying = ambPlaying,
                isPlaying = anyPlaying,
                positionMs = player?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                durationMs = player?.duration?.coerceAtLeast(0L) ?: 0L,
            )
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = serviceScope.launch {
            while (isActive) {
                val exo = player
                if (exo != null && exo.isPlaying) {
                    PlaybackBridge.update {
                        it.copy(
                            positionMs = exo.currentPosition.coerceAtLeast(0L),
                            durationMs = exo.duration.coerceAtLeast(0L),
                        )
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun acquireLocks() {
        runCatching {
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(12 * 60 * 60 * 1000L) // up to 12 hours safety cap
            }
        }
        if (currentTrack?.uri?.startsWith("http") == true) {
            runCatching {
                if (wifiLock?.isHeld == false) wifiLock?.acquire()
            }
        }
    }

    private fun releaseLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
    }

    private fun promoteToForeground() {
        val notif = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
        }
    }

    private fun updateForegroundNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val snap = PlaybackBridge.snapshot.value
        val toggleIntent = Intent(this, SmilesleepPlaybackService::class.java).apply { action = ACTION_TOGGLE }
        val stopIntent = Intent(this, SmilesleepPlaybackService::class.java).apply { action = ACTION_STOP }
        val togglePi = PendingIntent.getService(
            this, 10, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this, 11, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val statusText = when {
            snap.isTimerActive -> "Timer ${FormatUtils.formatTimerCountdown(snap.sleepTimerRemainingMs)} • ${snap.displaySubtitle}"
            snap.isPlaying -> "Playing in background • ${snap.loopMode.label}"
            else -> "Paused • Tap to resume sleep audio"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setLargeIcon(AppIconManager.getActiveIconBitmap(this))
            .setContentTitle("Smilesleep • ${snap.displayTitle}")
            .setContentText(statusText)
            .setContentIntent(openAppPendingIntent())
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (snap.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (snap.isPlaying) "Pause" else "Play",
                togglePi,
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi)
            .build()
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_playback_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.channel_playback_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        PlaybackBridge.commandHandler = null
        timerJob?.cancel()
        positionTickerJob?.cancel()
        ambientEngine.stop()
        releaseLocks()
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "smilesleep_playback"
        const val NOTIFICATION_ID = 1001
        const val ACTION_TOGGLE = "com.example.action.TOGGLE_PLAYBACK"
        const val ACTION_STOP = "com.example.action.STOP_PLAYBACK"
        const val ACTION_ENSURE_FOREGROUND = "com.example.action.ENSURE_FOREGROUND"

        fun startServiceIfNeeded(context: Context) {
            val intent = Intent(context, SmilesleepPlaybackService::class.java).apply {
                action = ACTION_ENSURE_FOREGROUND
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
