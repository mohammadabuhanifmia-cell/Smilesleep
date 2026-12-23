package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.example.alarm.ReminderScheduler
import com.example.data.AppNotificationEntity
import com.example.data.HEALTHY_MIN_SLEEP_MINUTES
import com.example.data.NotificationTarget
import com.example.data.SmilesleepRepository
import com.example.data.todaySleepDateKey
import com.example.audio.PlaybackBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar

/**
 * Lightweight, Play-policy-compliant sleep activity tracker using screen lock/unlock
 * events + playback/timer state to estimate overnight & nap sleep automatically without
 * any special usage-access permissions.
 */
object SleepActivityMonitor {
    private const val NOTIF_ID_LOW_SLEEP = 8199
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    @Volatile
    private var registered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val appCtx = context.applicationContext
            val repo = (appCtx as? com.example.SmilesleepApplication)?.repository ?: return
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    scope.launch { onScreenOff(repo) }
                }
                Intent.ACTION_USER_PRESENT -> {
                    scope.launch { finalizeActiveWindow(appCtx, repo) }
                }
            }
        }
    }

    fun register(context: Context) {
        if (registered) return
        synchronized(this) {
            if (registered) return
            val appCtx = context.applicationContext
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appCtx.registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                appCtx.registerReceiver(screenReceiver, filter)
            }
            registered = true
        }
    }

    fun onForegroundResume(context: Context, repository: SmilesleepRepository) {
        scope.launch { finalizeActiveWindow(context.applicationContext, repository) }
    }

    private suspend fun onScreenOff(repository: SmilesleepRepository) {
        mutex.withLock {
            val prefs = repository.preferencesFlow.first()
            if (prefs.activeSleepStartMs <= 0L) {
                val src = if (PlaybackBridge.snapshot.value.isPlaying) {
                    "Sleep Audio + Screen Off"
                } else {
                    "Overnight Screen Rest"
                }
                repository.setActiveSleepStart(System.currentTimeMillis(), src)
            }
        }
    }

    private suspend fun finalizeActiveWindow(context: Context, repository: SmilesleepRepository) {
        mutex.withLock {
            val prefs = repository.preferencesFlow.first()
            val startMs = prefs.activeSleepStartMs
            if (startMs <= 0L) return
            val nowMs = System.currentTimeMillis()
            repository.setActiveSleepStart(0L, "")

            val elapsedMin = ((nowMs - startMs) / 60_000L).toInt()
            if (elapsedMin < 20) return

            val startHour = Calendar.getInstance().apply { timeInMillis = startMs }.get(Calendar.HOUR_OF_DAY)
            val isNightWindow = startHour >= 20 || startHour <= 8
            val qualifiesAsSleep = if (isNightWindow) elapsedMin in 20..840 else elapsedMin in 45..600
            if (!qualifiesAsSleep) return

            val source = prefs.activeSleepSource.ifBlank { "Overnight Screen Rest" }
            repository.logSleepSession(startMs, nowMs, source)

            val updatedToday = (prefs.todaySleepMinutes(nowMs) + elapsedMin).coerceIn(0, 1440)
            evaluateLowSleepAlert(
                context = context,
                repository = repository,
                todayTotalMin = updatedToday,
                sessionMin = elapsedMin,
                endedAtMs = nowMs,
                lastAlertDate = prefs.lastLowSleepAlertDate,
            )
        }
    }

    suspend fun evaluateLowSleepAlert(
        context: Context,
        repository: SmilesleepRepository,
        todayTotalMin: Int,
        sessionMin: Int,
        endedAtMs: Long = System.currentTimeMillis(),
        lastAlertDate: String? = null,
    ) {
        val currentAlertDate = lastAlertDate ?: repository.preferencesFlow.first().lastLowSleepAlertDate
        val todayKey = todaySleepDateKey(endedAtMs)
        val wakeHour = Calendar.getInstance().apply { timeInMillis = endedAtMs }.get(Calendar.HOUR_OF_DAY)
        val shouldWarn = (wakeHour in 5..15 || sessionMin >= 90) &&
            todayTotalMin in 20 until HEALTHY_MIN_SLEEP_MINUTES &&
            currentAlertDate != todayKey
        if (!shouldWarn) return

        repository.markLowSleepAlertDate(todayKey)
        val readable = FormatUtils.formatMinutesReadable(todayTotalMin)
        val title = "Low Sleep Alert • $readable logged"
        val body = "You slept under 6 hours today ($readable). Consider winding down 30 minutes earlier tonight to stay rested."
        runCatching {
            repository.insertNotification(
                AppNotificationEntity(
                    title = title,
                    body = body,
                    type = "BEDTIME",
                    targetScreen = NotificationTarget.SLEEP_ANALYTICS.name,
                ),
            )
            ReminderScheduler.postSystemNotification(
                context = context,
                notificationId = NOTIF_ID_LOW_SLEEP,
                title = title,
                body = body,
                target = NotificationTarget.SLEEP_ANALYTICS,
            )
        }
    }
}
