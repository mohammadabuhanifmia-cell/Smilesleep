package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.SmilesleepApplication
import com.example.audio.PlaybackBridge
import com.example.audio.PlaybackCommand
import com.example.util.AppIconManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class ActiveRingingAlarmInfo(
    val alarmId: Long,
    val label: String,
    val isPrayerAdhan: Boolean,
    val isAiReminder: Boolean,
    val isCallReminder: Boolean,
    val hasChallenge: Boolean,
)

class AlarmRingingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var chimeJob: Job? = null
    private var fadeJob: Job? = null
    private var autoCloseJob: Job? = null
    private var maxRingTimeoutJob: Job? = null
    private var chimeTrack: AudioTrack? = null
    private var isTempMutedForMic: Boolean = false
    private var currentHasChallenge: Boolean = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null

    private var currentAlarmId: Long = -1L
    private var currentLabel: String = "Wake Up"
    private var currentRingtoneUri: String = "chime:sunrise"
    private var currentFadeSec: Int = 0
    private var currentAlarmVolumePercent: Int = 90
    private var currentSnoozeMin: Int = 9
    private var currentVibrate: Boolean = false
    private var currentIsAiReminder: Boolean = false
    private var currentReminderBody: String = ""
    private var currentIsPrayerAdhan: Boolean = false
    private var currentPrayerKey: String = ""
    private var currentPrayerTimeText: String = ""
    private var currentPrayerLocation: String = ""
    private var currentPrayerHijri: String = ""
    private var currentReciterName: String = ""
    private var currentIsCallReminder: Boolean = false
    private var currentCallReminderId: Long = -1L
    private var currentCallContentType: String = "TEXT"
    private var currentCallMessageText: String = ""
    private var currentCallVoicePath: String = ""
    private var currentCallVoiceSec: Int = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Smilesleep::AlarmWakeLock").apply {
            setReferenceCounted(false)
        }
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_RINGING -> {
                if (currentAlarmId > 0L && !currentIsPrayerAdhan && !currentIsAiReminder && !currentIsCallReminder) {
                    val appCtx = applicationContext
                    val repo = (appCtx as? SmilesleepApplication)?.repository
                    if (repo != null) {
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO).launch {
                            com.example.util.SleepActivityMonitor.finalizeSleepModeIfActive(
                                context = appCtx,
                                repository = repo,
                                endedByAlarm = true,
                            )
                        }
                    }
                }
                stopRingingAndSelf()
                return START_NOT_STICKY
            }
            ACTION_ANSWER_CALL_REMINDER -> {
                stopAudioOnly()
                abandonAlarmAudioFocus()
                return START_NOT_STICKY
            }
            ACTION_TEMP_MUTE_RINGING -> {
                isTempMutedForMic = true
                runCatching { mediaPlayer?.setVolume(0f, 0f) }
                runCatching { chimeTrack?.setVolume(0f) }
                runCatching { vibrator?.cancel() }
                return START_NOT_STICKY
            }
            ACTION_TEMP_UNMUTE_RINGING -> {
                isTempMutedForMic = false
                val targetGain = (currentAlarmVolumePercent / 100f).coerceIn(0.25f, 1f)
                runCatching { mediaPlayer?.setVolume(targetGain, targetGain) }
                runCatching { chimeTrack?.setVolume(targetGain) }
                runCatching { vibrator?.cancel() }
                return START_NOT_STICKY
            }
            ACTION_SNOOZE_RINGING -> {
                AlarmScheduler.scheduleSnooze(
                    context = this,
                    alarmId = currentAlarmId,
                    label = currentLabel,
                    ringtoneUri = currentRingtoneUri,
                    fadeInSeconds = currentFadeSec,
                    snoozeMinutes = currentSnoozeMin,
                    vibrate = currentVibrate,
                    isAiReminder = currentIsAiReminder,
                    reminderBody = currentReminderBody,
                    isPrayerAdhan = currentIsPrayerAdhan,
                    prayerKey = currentPrayerKey,
                    prayerTimeText = currentPrayerTimeText,
                    prayerLocation = currentPrayerLocation,
                    prayerHijri = currentPrayerHijri,
                    reciterName = currentReciterName,
                )
                stopRingingAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                runCatching { vibrator?.cancel() }
                currentAlarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
                currentLabel = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Wake Up"
                currentRingtoneUri = intent?.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: "chime:sunrise"
                currentFadeSec = intent?.getIntExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 0) ?: 0
                currentSnoozeMin = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 9) ?: 9
                currentVibrate = false
                currentIsAiReminder = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, false) ?: false
                currentReminderBody = intent?.getStringExtra(AlarmScheduler.EXTRA_REMINDER_BODY).orEmpty()
                currentIsPrayerAdhan = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, false) ?: false
                currentPrayerKey = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY).orEmpty()
                currentPrayerTimeText = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT).orEmpty()
                currentPrayerLocation = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION).orEmpty()
                currentPrayerHijri = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI).orEmpty()
                currentReciterName = intent?.getStringExtra(AlarmScheduler.EXTRA_RECITER_NAME).orEmpty()
                currentIsCallReminder = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_CALL_REMINDER, false) ?: false
                currentCallReminderId = intent?.getLongExtra(AlarmScheduler.EXTRA_CALL_REMINDER_ID, -1L) ?: -1L
                currentCallContentType = intent?.getStringExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE) ?: "TEXT"
                currentCallMessageText = intent?.getStringExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT).orEmpty()
                currentCallVoicePath = intent?.getStringExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH).orEmpty()
                currentCallVoiceSec = intent?.getIntExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, 0) ?: 0

                // Immediately stop sleep audio & grab exclusive alarm audio focus
                PlaybackBridge.dispatch(PlaybackCommand.StopAll)
                requestAlarmAudioFocus()
                isTempMutedForMic = false
                currentHasChallenge = false
                publishActiveState()

                // Check whether this wake-up alarm has an active wake-up mission
                if (currentAlarmId > 0L && !currentIsPrayerAdhan && !currentIsAiReminder && !currentIsCallReminder) {
                    scope.launch(Dispatchers.IO) {
                        val repo = (applicationContext as? SmilesleepApplication)?.repository
                        val prefs = runCatching { repo?.preferencesFlow?.first() }.getOrNull()
                        val cfg = prefs?.let { AlarmChallengeCodec.configForAlarm(it.alarmChallengesJson, currentAlarmId) }
                        if (cfg?.hasActiveMission == true) {
                            currentHasChallenge = true
                            publishActiveState()
                            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            runCatching { nm.notify(NOTIF_ID, buildNotification()) }
                        }
                    }
                }

                wakeLock?.acquire(5 * 60 * 1000L)
                val notifId = when {
                    currentIsCallReminder -> NOTIF_ID_CALL_REMINDER
                    currentIsPrayerAdhan -> NOTIF_ID_PRAYER_ADHAN
                    currentIsAiReminder -> NOTIF_ID_AI_REMINDER
                    else -> NOTIF_ID
                }
                val notif = buildNotification()
                val fgOk = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(notifId, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
                    } else {
                        startForeground(notifId, notif)
                    }
                    true
                }.getOrDefault(false)
                if (!fgOk) {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    runCatching { nm.notify(notifId, notif) }
                }

                // Load saved in-app alarm volume and ensure STREAM_ALARM is clearly audible before starting sound
                scope.launch {
                    val repo = (applicationContext as? SmilesleepApplication)?.repository
                    val savedVol = runCatching { repo?.preferencesFlow?.first()?.alarmVolumePercent }.getOrNull() ?: 90
                    currentAlarmVolumePercent = savedVol.coerceIn(15, 100)
                    applySystemAlarmVolume(currentAlarmVolumePercent)
                    startAlarmSound()
                }
                runCatching { vibrator?.cancel() }
                if (currentIsPrayerAdhan) schedulePrayerAutoClose(maxDurationMs = 95_000L)
                scheduleMaxRingSafetyTimeout()

                // Ensure ringing activity comes to front
                runCatching {
                    startActivity(buildRingingActivityIntent())
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun applySystemAlarmVolume(percent: Int) {
        val am = audioManager ?: return
        runCatching {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            if (max > 0) {
                val target = ((max * percent) / 100f).toInt().coerceIn(1, max)
                am.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
            }
        }
    }

    private fun startAlarmSound() {
        stopAudioOnly()
        if (currentRingtoneUri.startsWith("chime:")) {
            startBuiltInChime(currentRingtoneUri)
            return
        }

        val uri = runCatching { Uri.parse(currentRingtoneUri) }
            .getOrNull() ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val started = runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(
                            if (currentIsPrayerAdhan) AudioAttributes.CONTENT_TYPE_MUSIC
                            else AudioAttributes.CONTENT_TYPE_SONIFICATION,
                        )
                        .build(),
                )
                setDataSource(this@AlarmRingingService, uri)
                isLooping = !currentIsPrayerAdhan
                val targetGain = (currentAlarmVolumePercent / 100f).coerceIn(0.25f, 1f)
                val initVol = if (currentIsPrayerAdhan) targetGain else if (currentFadeSec > 0) (targetGain * 0.45f) else targetGain
                setVolume(initVol, initVol)
                setOnPreparedListener { player ->
                    if (mediaPlayer === player) {
                        runCatching {
                            player.start()
                            if (currentIsPrayerAdhan) {
                                // Stop gracefully around half the Adhan duration (capped at 95s)
                                val halfMs = if (player.duration > 30_000) {
                                    (player.duration / 2L).coerceIn(45_000L, 95_000L)
                                } else {
                                    90_000L
                                }
                                schedulePrayerAutoClose(maxDurationMs = halfMs)
                            } else {
                                startVolumeRamp { vol ->
                                    if (!isTempMutedForMic) {
                                        runCatching { player.setVolume(vol, vol) }
                                    }
                                }
                            }
                        }.onFailure {
                            startBuiltInChime("chime:bell")
                        }
                    } else {
                        runCatching { player.release() }
                    }
                }
                setOnCompletionListener {
                    if (currentIsPrayerAdhan) {
                        sendBroadcast(Intent(ACTION_PRAYER_AUTO_CLOSED).setPackage(packageName))
                        stopRingingAndSelf()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (mediaPlayer != null) {
                        mediaPlayer = null
                        startBuiltInChime("chime:bell")
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
            true
        }.getOrDefault(false)

        if (!started) {
            startBuiltInChime("chime:sunrise")
        }
    }

    private fun startBuiltInChime(chimeKey: String) {
        val sampleRate = 22050
        val notes = when (chimeKey) {
            "chime:bell" -> listOf(523.25, 659.25, 783.99, 1046.5)
            "chime:marimba" -> listOf(392.0, 493.88, 587.33, 783.99, 587.33)
            else -> listOf(440.0, 554.37, 659.25, 880.0) // sunrise major triad
        }
        chimeJob = scope.launch(Dispatchers.Default) {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                    .also { it.play(); chimeTrack = it }
            }.getOrNull() ?: return@launch

            val noteSamples = (sampleRate * 0.55).toInt()
            val pcm = ShortArray(noteSamples)
            var step = 0
            while (isActive) {
                val freq = notes[step % notes.size]
                val elapsedRatio = if (currentFadeSec > 0) {
                    (0.45f + 0.55f * ((step * 0.55f) / currentFadeSec.toFloat()).coerceIn(0f, 1f))
                } else 1.0f
                val targetGain = (currentAlarmVolumePercent / 100f).coerceIn(0.25f, 1f)
                for (i in 0 until noteSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = (1.0 - exp(-t * 45.0)) * exp(-t * 4.5)
                    val tone = sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * freq * 2.0 * t) * 0.2
                    pcm[i] = (tone * env * elapsedRatio * targetGain * 28000.0).toInt().toShort()
                }
                runCatching { track.write(pcm, 0, noteSamples) }
                step++
                if (step % notes.size == 0) delay(900L)
            }
        }
    }

    private fun startVolumeRamp(apply: (Float) -> Unit) {
        val targetGain = (currentAlarmVolumePercent / 100f).coerceIn(0.25f, 1f)
        if (currentFadeSec <= 0) {
            apply(targetGain)
            return
        }
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val steps = 16
            val stepDelay = (currentFadeSec * 1000L / steps).coerceAtLeast(100L)
            for (i in 1..steps) {
                apply(targetGain * (0.45f + 0.55f * (i.toFloat() / steps)))
                delay(stepDelay)
            }
        }
    }

    private fun publishActiveState() {
        _activeAlarmState.value = ActiveRingingAlarmInfo(
            alarmId = currentAlarmId,
            label = currentLabel,
            isPrayerAdhan = currentIsPrayerAdhan,
            isAiReminder = currentIsAiReminder,
            isCallReminder = currentIsCallReminder,
            hasChallenge = currentHasChallenge,
        )
    }

    private fun scheduleMaxRingSafetyTimeout() {
        maxRingTimeoutJob?.cancel()
        maxRingTimeoutJob = scope.launch {
            delay(3L * 60L * 1000L)
            stopRingingAndSelf()
        }
    }

    private fun startVibration() {
        val pattern = longArrayOf(0, 600, 400, 600, 800)
        runCatching { vibrator?.cancel() }
        runCatching {
            val effect = VibrationEffect.createWaveform(pattern, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator?.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                vibrator?.vibrate(effect, audioAttrs)
            }
        }
    }

    private fun schedulePrayerAutoClose(maxDurationMs: Long) {
        autoCloseJob?.cancel()
        autoCloseJob = scope.launch {
            val fadeOutMs = 4_000L
            val waitBeforeFade = (maxDurationMs - fadeOutMs).coerceAtLeast(10_000L)
            delay(waitBeforeFade)
            val steps = 16
            val stepDelay = fadeOutMs / steps
            for (i in steps downTo 0) {
                val vol = i.toFloat() / steps.toFloat()
                runCatching { mediaPlayer?.setVolume(vol, vol) }
                runCatching { chimeTrack?.setVolume(vol) }
                delay(stepDelay)
            }
            sendBroadcast(Intent(ACTION_PRAYER_AUTO_CLOSED).setPackage(packageName))
            stopRingingAndSelf()
        }
    }

    private fun stopAudioOnly() {
        runCatching { vibrator?.cancel() }
        autoCloseJob?.cancel()
        fadeJob?.cancel()
        chimeJob?.cancel()
        chimeTrack?.let {
            runCatching { it.pause(); it.flush(); it.release() }
        }
        chimeTrack = null
        mediaPlayer?.let {
            runCatching { if (it.isPlaying) it.stop(); it.release() }
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
    }

    private fun requestAlarmAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setOnAudioFocusChangeListener { }
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            }
        }
    }

    private fun abandonAlarmAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun stopRingingAndSelf() {
        maxRingTimeoutJob?.cancel()
        maxRingTimeoutJob = null
        _activeAlarmState.value = null
        stopAudioOnly()
        abandonAlarmAudioFocus()
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching {
            nm?.cancel(NOTIF_ID)
            nm?.cancel(NOTIF_ID_AI_REMINDER)
            nm?.cancel(NOTIF_ID_PRAYER_ADHAN)
            nm?.cancel(NOTIF_ID_CALL_REMINDER)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildRingingActivityIntent(autoAnswerCall: Boolean = false): Intent {
        return Intent(this, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, currentAlarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, currentLabel)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, currentSnoozeMin)
            putExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, currentIsAiReminder)
            if (currentReminderBody.isNotBlank()) {
                putExtra(AlarmScheduler.EXTRA_REMINDER_BODY, currentReminderBody)
            }
            putExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, currentIsPrayerAdhan)
            if (currentPrayerKey.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_KEY, currentPrayerKey)
            if (currentPrayerTimeText.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT, currentPrayerTimeText)
            if (currentPrayerLocation.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION, currentPrayerLocation)
            if (currentPrayerHijri.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI, currentPrayerHijri)
            if (currentReciterName.isNotBlank()) putExtra(AlarmScheduler.EXTRA_RECITER_NAME, currentReciterName)
            putExtra(AlarmScheduler.EXTRA_IS_CALL_REMINDER, currentIsCallReminder)
            putExtra(AlarmScheduler.EXTRA_CALL_REMINDER_ID, currentCallReminderId)
            putExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE, currentCallContentType)
            if (currentCallMessageText.isNotBlank()) putExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT, currentCallMessageText)
            if (currentCallVoicePath.isNotBlank()) putExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH, currentCallVoicePath)
            putExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, currentCallVoiceSec)
            putExtra(EXTRA_AUTO_ANSWER_CALL, autoAnswerCall)
        }
    }

    private fun buildNotification(): Notification {
        val reqOffset = when {
            currentIsCallReminder -> 300
            currentIsPrayerAdhan -> 200
            currentIsAiReminder -> 100
            else -> 0
        }
        val fullScreenPi = PendingIntent.getActivity(
            this, 501 + reqOffset, buildRingingActivityIntent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this, 502 + reqOffset,
            Intent(this, AlarmRingingService::class.java).apply { action = ACTION_STOP_RINGING },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val activeIcon = AppIconManager.getActiveIconBitmap(this)
        if (currentIsCallReminder) {
            val answerPi = PendingIntent.getActivity(
                this, 504 + reqOffset, buildRingingActivityIntent(autoAnswerCall = true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            return NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_smilesleep)
                .apply { if (activeIcon != null) setLargeIcon(activeIcon) }
                .setContentTitle("Incoming Call • $currentLabel")
                .setContentText(
                    if (currentCallContentType == "VOICE") "Tap Answer to hear your voice reminder"
                    else currentCallMessageText.ifBlank { "Tap Answer to hear your call reminder" },
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setOngoing(true)
                .setAutoCancel(false)
                .setFullScreenIntent(fullScreenPi, true)
                .setContentIntent(fullScreenPi)
                .addAction(android.R.drawable.sym_action_call, "Answer", answerPi)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", stopPi)
                .build()
        }

        val snoozePi = PendingIntent.getService(
            this, 503 + reqOffset,
            Intent(this, AlarmRingingService::class.java).apply { action = ACTION_SNOOZE_RINGING },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = when {
            currentIsPrayerAdhan -> "Adhan • $currentLabel"
            currentIsAiReminder -> "Smilesleep AI Notice • $currentLabel"
            else -> "Smilesleep Alarm • $currentLabel"
        }
        val body = when {
            currentIsPrayerAdhan -> "${currentPrayerTimeText.ifBlank { "Prayer time" }} • ${currentReciterName.ifBlank { "Adhan" }}"
            currentIsAiReminder && currentReminderBody.isNotBlank() -> currentReminderBody
            currentHasChallenge -> "Tap to complete your wake-up mission"
            else -> "Tap to stop or snooze for $currentSnoozeMin min"
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .apply { if (activeIcon != null) setLargeIcon(activeIcon) }
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)

        if (currentIsPrayerAdhan) {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Turn Off", stopPi)
        } else if (currentHasChallenge) {
            builder.addAction(android.R.drawable.ic_lock_idle_alarm, "Open Mission", fullScreenPi)
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Turn Off", stopPi)
        } else {
            builder.addAction(
                android.R.drawable.ic_media_pause,
                if (currentIsAiReminder) "Remind ${currentSnoozeMin}m" else "Snooze",
                snoozePi,
            )
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                if (currentIsAiReminder) "Dismiss" else "Turn Off",
                stopPi,
            )
        }
        return builder.build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_alarm_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = getString(R.string.channel_alarm_desc)
                setBypassDnd(true)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        maxRingTimeoutJob?.cancel()
        _activeAlarmState.value = null
        stopAudioOnly()
        abandonAlarmAudioFocus()
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "smilesleep_alarms_v2"
        const val NOTIF_ID = 2001
        const val NOTIF_ID_AI_REMINDER = 2002
        const val NOTIF_ID_PRAYER_ADHAN = 2003
        const val NOTIF_ID_CALL_REMINDER = 2004
        const val ACTION_START_RINGING = "com.example.action.START_ALARM_RINGING"
        const val ACTION_STOP_RINGING = "com.example.action.STOP_ALARM_RINGING"
        const val ACTION_SNOOZE_RINGING = "com.example.action.SNOOZE_ALARM_RINGING"
        const val ACTION_ANSWER_CALL_REMINDER = "com.example.action.ANSWER_CALL_REMINDER"
        const val ACTION_TEMP_MUTE_RINGING = "com.example.action.TEMP_MUTE_RINGING"
        const val ACTION_TEMP_UNMUTE_RINGING = "com.example.action.TEMP_UNMUTE_RINGING"
        const val ACTION_PRAYER_AUTO_CLOSED = "com.example.action.PRAYER_AUTO_CLOSED"
        const val EXTRA_AUTO_ANSWER_CALL = "extra_auto_answer_call"

        private val _activeAlarmState = MutableStateFlow<ActiveRingingAlarmInfo?>(null)
        val activeAlarmState: StateFlow<ActiveRingingAlarmInfo?> = _activeAlarmState.asStateFlow()

        fun cancelSystemVibration(context: Context) {
            runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vib?.cancel()
            }
        }

        fun stopRinging(context: Context) {
            cancelSystemVibration(context)
            _activeAlarmState.value = null
            runCatching {
                context.startService(
                    Intent(context, AlarmRingingService::class.java).apply {
                        action = ACTION_STOP_RINGING
                    },
                )
            }
        }
    }
}
