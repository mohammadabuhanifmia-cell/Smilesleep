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

    /**
     * Returns true when [timeMs] is inside the allowed overnight sleep window:
     * 9:00 PM (21:00) through 3:00 PM (15:00) the next day.
     * Hours from 3:00 PM to 8:59 PM (15:00–20:59) are strictly excluded.
     */
    fun isInsideSleepWindow(timeMs: Long = System.currentTimeMillis()): Boolean {
        val hour = Calendar.getInstance().apply { timeInMillis = timeMs }.get(Calendar.HOUR_OF_DAY)
        return hour >= 21 || hour < 15
    }

    /**
     * Computes exact overlap minutes between [startMs, endMs] and the allowed sleep windows
     * ([21:00, next day 15:00]). Any minutes between 15:00 and 20:59 are strictly ignored.
     */
    fun computeAllowedSleepOverlapMinutes(startMs: Long, endMs: Long): Pair<Long, Int> {
        if (endMs <= startMs) return 0L to 0
        val cappedEnd = minOf(endMs, startMs + 24L * 60L * 60L * 1000L)
        var totalOverlapMs = 0L
        var firstOverlapStart = 0L

        // Evaluate candidate overnight windows anchored at day-1, day, day+1
        val anchor = Calendar.getInstance().apply {
            timeInMillis = startMs
            set(Calendar.HOUR_OF_DAY, 21)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -1)
        }
        repeat(3) {
            val winStart = anchor.timeInMillis
            val winEnd = winStart + 18L * 60L * 60L * 1000L // 21:00 -> next day 15:00 = 18 hours
            val ovStart = maxOf(startMs, winStart)
            val ovEnd = minOf(cappedEnd, winEnd)
            if (ovEnd > ovStart) {
                if (firstOverlapStart == 0L) firstOverlapStart = ovStart
                totalOverlapMs += (ovEnd - ovStart)
            }
            anchor.add(Calendar.DAY_OF_YEAR, 1)
        }
        val overlapMin = (totalOverlapMs / 60_000L).toInt().coerceIn(0, 1080)
        return firstOverlapStart to overlapMin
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

            // Clip strictly to 9:00 PM – 3:00 PM; 3:00 PM – 8:59 PM is never counted.
            val (clippedStartMs, validSleepMin) = computeAllowedSleepOverlapMinutes(startMs, nowMs)
            if (validSleepMin < 20 || validSleepMin > 840) return

            val effectiveStartMs = if (clippedStartMs > 0L) clippedStartMs else startMs
            val effectiveEndMs = (effectiveStartMs + validSleepMin * 60_000L).coerceAtMost(nowMs)
            val source = prefs.activeSleepSource.ifBlank { "Overnight Screen Rest" }
            repository.logSleepSession(effectiveStartMs, effectiveEndMs, "$source (9 PM–3 PM)")

            val updatedToday = (prefs.todaySleepMinutes(nowMs) + validSleepMin).coerceIn(0, 1440)
            evaluateLowSleepAlert(
                context = context,
                repository = repository,
                todayTotalMin = updatedToday,
                sessionMin = validSleepMin,
                endedAtMs = effectiveEndMs,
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

    private const val NOTIF_ID_SLEEP_SUMMARY = 8201

    suspend fun finalizeSleepModeIfActive(
        context: Context,
        repository: SmilesleepRepository,
        endedByAlarm: Boolean,
    ): String? {
        return mutex.withLock {
            val prefs = repository.preferencesFlow.first()
            if (!prefs.sleepModeActive || prefs.sleepModeStartedAtMs <= 0L) return@withLock null
            val startMs = prefs.sleepModeStartedAtMs
            val nowMs = System.currentTimeMillis()
            val sleepType = prefs.sleepModeType
            val alarmId = prefs.sleepModeAlarmId
            val backupAlarmIds = prefs.sleepModeBackupAlarmIdsCsv
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .filter { it > 0L }
            val allChainIds = (listOfNotNull(alarmId.takeIf { it > 0L }) + backupAlarmIds).distinct()
            val wakeNote = prefs.sleepModeWakeNote.trim()

            // Cancel ongoing Sleep Mode Status bar shortcut immediately
            ReminderScheduler.cancelSleepModeOngoingNotification(context)

            // Clear persistent Sleep Mode flags first
            repository.setSleepModeState(
                active = false,
                sleepType = sleepType,
                startedAtMs = 0L,
                targetMinutes = prefs.sleepModeTargetMinutes,
                alarmId = 0L,
                wakeNote = "",
                minimized = false,
                backupAlarmIdsCsv = "",
                musicVolume = prefs.sleepModeMusicVolume,
            )
            if (prefs.activeSleepStartMs > 0L) {
                repository.setActiveSleepStart(0L, "")
            }

            // Cancel remaining one-shot sleep-mode alarms (both on manual early Wake Up OR after user dismisses a ringing alarm)
            allChainIds.forEach { chainAlarmId ->
                val alarm = runCatching { repository.getAlarmById(chainAlarmId) }.getOrNull()
                if (alarm != null && (!endedByAlarm || alarm.isOneShotSleepWake)) {
                    if (alarm.isOneShotSleepWake) {
                        runCatching {
                            com.example.alarm.AlarmScheduler.cancelAlarm(context, alarm.id)
                            repository.setAlarmEnabled(alarm.id, false)
                            repository.syncAlarmToCloud(alarm.copy(enabled = false))
                        }
                    }
                }
            }

            val rawMinutes = ((nowMs - startMs) / 60_000L).toInt().coerceIn(1, 960)
            val loggedMinutes = if (sleepType == "NAP") {
                // Nap started in Sleep Mode ALWAYS counts real duration regardless of 9 PM - 3 PM window
                repository.logSleepSession(startMs, nowMs, "Nap Sleep")
                rawMinutes
            } else {
                // Main Sleep respects the 9:00 PM - 3:00 PM overnight window
                val (clippedStartMs, validSleepMin) = computeAllowedSleepOverlapMinutes(startMs, nowMs)
                if (validSleepMin >= 1) {
                    val effStart = if (clippedStartMs > 0L) clippedStartMs else startMs
                    val effEnd = (effStart + validSleepMin * 60_000L).coerceAtMost(nowMs)
                    repository.logSleepSession(effStart, effEnd, "Main Sleep (9 PM–3 PM)")
                    val updatedToday = (prefs.todaySleepMinutes(nowMs) + validSleepMin).coerceIn(0, 1440)
                    evaluateLowSleepAlert(
                        context = context,
                        repository = repository,
                        todayTotalMin = updatedToday,
                        sessionMin = validSleepMin,
                        endedAtMs = effEnd,
                        lastAlertDate = prefs.lastLowSleepAlertDate,
                    )
                }
                rawMinutes
            }

            val readableDuration = FormatUtils.formatMinutesReadable(loggedMinutes)
            val kindLabel = if (sleepType == "NAP") "Nap" else "Sleep"
            val title = "Good Morning • $kindLabel ($readableDuration)"
            val body = buildString {
                append("You rested for $readableDuration.")
                if (wakeNote.isNotBlank()) {
                    append("\nWake Note: $wakeNote")
                }
            }
            postSleepSummaryNotification(
                context = context,
                repository = repository,
                title = title,
                body = body,
            )
            title
        }
    }

    suspend fun postSleepSummaryNotification(
        context: Context,
        repository: SmilesleepRepository,
        title: String,
        body: String,
    ) {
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
                notificationId = NOTIF_ID_SLEEP_SUMMARY,
                title = title,
                body = body,
                target = NotificationTarget.SLEEP_ANALYTICS,
            )
        }
    }
}

