package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.SmilesleepApplication
import com.example.data.NotificationTarget
import com.example.util.AppIconManager
import com.example.util.PermissionHelper
import com.example.util.PrayerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class PrayerPreReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? SmilesleepApplication
        val repo = app?.repository

        when (action) {
            ACTION_CLOSE_STATUS_NOTIF -> {
                PrayerStatusNotificationManager.cancel(context)
                if (repo != null) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            repo.setPrayerPersistentNotifEnabled(false)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            ACTION_REFRESH_STATUS_NOTIF -> {
                if (repo != null) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val prefs = repo.preferencesFlow.first()
                            PrayerStatusNotificationManager.sync(context, prefs)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            ACTION_PRE_PRAYER_TTS -> {
                val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY).orEmpty()
                val prayer = PrayerName.fromKey(prayerKey) ?: return
                val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 15)
                val locationLabel = intent.getStringExtra(EXTRA_LOCATION_LABEL).orEmpty()
                val langPref = intent.getStringExtra(EXTRA_LANG_PREF).orEmpty().ifBlank { "bn" }

                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Smilesleep::PrePrayerTtsLock")?.apply {
                    setReferenceCounted(false)
                    acquire(25_000L)
                }

                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val prefs = repo?.preferencesFlow?.first()
                        val effectiveMins = prefs?.prayerPreReminderMinutes ?: minutesBefore
                        val effectiveLang = prefs?.prayerPreReminderLang ?: langPref
                        val effectiveLoc = prefs?.prayerCityName?.takeIf { it.isNotBlank() } ?: locationLabel

                        val content = PrayerPreReminderHelper.buildContent(
                            prayer = prayer,
                            minutesBefore = effectiveMins,
                            preferredLangCode = effectiveLang,
                            locationLabel = effectiveLoc,
                        )
                        postPreReminderNotification(context, prayer, content)
                        speakWithTts(context.applicationContext, content)

                        if (prefs != null) {
                            PrayerAdhanScheduler.syncAll(context, prefs)
                        }
                    } finally {
                        runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun postPreReminderNotification(
        context: Context,
        prayer: PrayerName,
        content: PreReminderContent,
    ) {
        ensurePreReminderChannel(context)
        if (!PermissionHelper.hasNotificationsPermission(context)) return

        val openPi = PendingIntent.getActivity(
            context,
            9220 + prayer.ordinal,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ReminderScheduler.EXTRA_OPEN_TARGET, NotificationTarget.PRAYER_ADHAN.name)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_PRE_REMINDER_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setLargeIcon(AppIconManager.getActiveIconBitmap(context))
            .setContentTitle(content.title)
            .setContentText(content.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_BASE + prayer.ordinal, notif)
        }
    }

    companion object {
        const val CHANNEL_PRE_REMINDER_ID = "smilesleep_prayer_pre_reminder"
        const val NOTIF_ID_BASE = 9210
        const val ACTION_CLOSE_STATUS_NOTIF = "com.example.action.CLOSE_PRAYER_STATUS_NOTIF"
        const val ACTION_REFRESH_STATUS_NOTIF = "com.example.action.REFRESH_PRAYER_STATUS_NOTIF"
        const val ACTION_PRE_PRAYER_TTS = "com.example.action.PRE_PRAYER_TTS"
        const val EXTRA_PRAYER_KEY = "extra_pre_prayer_key"
        const val EXTRA_MINUTES_BEFORE = "extra_pre_prayer_minutes"
        const val EXTRA_LOCATION_LABEL = "extra_pre_prayer_location"
        const val EXTRA_LANG_PREF = "extra_pre_prayer_lang"

        fun ensurePreReminderChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_PRE_REMINDER_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_PRE_REMINDER_ID,
                        "Pre-Prayer Voice Alerts",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Spoken reminders before each prayer time."
                        enableVibration(true)
                    }
                    nm.createNotificationChannel(ch)
                }
            }
        }

        suspend fun speakWithTts(context: Context, content: PreReminderContent) {
            var tts: TextToSpeech? = null
            var finished = false
            runCatching {
                val ready = kotlinx.coroutines.CompletableDeferred<Int>()
                tts = TextToSpeech(context.applicationContext) { status ->
                    if (!ready.isCompleted) ready.complete(status)
                }
                val initStatus = kotlinx.coroutines.withTimeoutOrNull(4_500L) { ready.await() }
                if (initStatus != TextToSpeech.SUCCESS) {
                    return@runCatching
                }
                val engine = tts ?: return@runCatching
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                val langResult = engine.setLanguage(content.ttsLocale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    // Try plain language code fallback (e.g. "bn") or device default
                    val fallbackRes = engine.setLanguage(Locale(content.languageCode))
                    if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }
                }
                engine.setSpeechRate(0.95f)
                val done = kotlinx.coroutines.CompletableDeferred<Unit>()
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (!done.isCompleted) done.complete(Unit)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (!done.isCompleted) done.complete(Unit)
                    }
                })
                engine.speak(
                    content.message,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "pre_prayer_${System.currentTimeMillis()}",
                )
                kotlinx.coroutines.withTimeoutOrNull(14_000L) { done.await() }
                finished = true
            }
            if (!finished) delay(300L)
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
        }
    }
}
