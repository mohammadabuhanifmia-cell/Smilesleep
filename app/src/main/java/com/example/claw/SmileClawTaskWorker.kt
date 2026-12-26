package com.example.claw

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.SmilesleepApplication
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import com.example.data.SmileClawTaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Exact offline AlarmManager receiver for Smile Claw scheduled tasks.
 * Fires on time (including 1-minute reminders) even when offline, Doze-idle, or app is closed.
 */
class SmileClawTaskReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val taskId = intent?.getLongExtra(EXTRA_TASK_ID, -1L) ?: -1L
        if (taskId <= 0L) return

        val pending = goAsync()
        val pm = context.getSystemService(PowerManager::class.java)
        val wakeLock = runCatching {
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Smilesleep:SmileClawTask")?.apply {
                acquire(30_000L)
            }
        }.getOrNull()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                executeScheduledTask(context.applicationContext, taskId)
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "smile_claw_task_id"
        const val ACTION_FIRE_TASK = "com.example.claw.ACTION_FIRE_SCHEDULED_TASK"
    }
}

/**
 * Kept for compatibility if any older queued WorkManager task fires after app update.
 */
class SmileClawTaskWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, -1L)
        if (taskId <= 0L) return Result.success()
        executeScheduledTask(applicationContext, taskId)
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "smile_claw_task_id"
    }
}

private suspend fun executeScheduledTask(context: Context, taskId: Long) {
    val app = context as? SmilesleepApplication ?: return
    val repo = app.repository
    val task = repo.getSmileClawTaskById(taskId) ?: return
    if (task.status == "CANCELLED" || task.status == "COMPLETED") return

    var resultText = task.prompt.ifBlank { task.title }

    // If the offline GGUF model is already resident in memory, optionally generate a short briefing
    if (SmileClawEngine.engineState.value is EngineState.Ready && task.prompt.isNotBlank()) {
        val sb = StringBuilder()
        runCatching {
            SmileClawEngine.streamGeneration(
                systemPrompt = "You are Smile Offline Assistant executing a scheduled reminder briefly. Reply in 1-2 short sentences without JSON or <think> tags.",
                history = emptyList(),
                userPrompt = task.prompt,
                thinkEnabled = false,
            ).collect { ev ->
                if (ev is GenerationEvent.Delta) sb.append(ev.chunk)
            }
        }
        val generated = sb.toString().trim()
        if (generated.isNotBlank()) {
            resultText = SmileClawToolParser.parseCompletedResponse(
                rawText = generated,
                thinkModeEnabled = false,
            ).visibleAnswer.take(280)
        }
    }

    repo.updateSmileClawTaskStatus(
        taskId = taskId,
        status = "COMPLETED",
        preview = resultText,
    )
    runCatching {
        repo.insertNotification(
            AppNotificationEntity(
                title = task.title.ifBlank { "Smile Offline Assistant Reminder" },
                body = resultText,
                type = "AI_TASK",
                targetScreen = NotificationTarget.AI_ASSISTANT.name,
            ),
        )
    }
    SmileClawNotificationHelper.notifyScheduledTask(
        context = context,
        taskId = taskId,
        title = task.title,
        body = resultText,
    )
}

object SmileClawTaskScheduler {
    private const val REQUEST_CODE_BASE = 72_000
    private const val ALARM_WORK_ID_PREFIX = "alarm:"

    private fun uniqueWorkName(taskId: Long): String = "smile_claw_task_$taskId"

    private fun requestCodeFor(taskId: Long): Int =
        REQUEST_CODE_BASE + (taskId.toInt() and 0x0FFF)

    private fun buildTaskPendingIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context.applicationContext, SmileClawTaskReceiver::class.java).apply {
            action = SmileClawTaskReceiver.ACTION_FIRE_TASK
            putExtra(SmileClawTaskReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            requestCodeFor(taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun scheduleTask(context: Context, task: SmileClawTaskEntity): String {
        val appContext = context.applicationContext
        val triggerAtMs = task.scheduledAtMs.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        val pendingIntent = buildTaskPendingIntent(appContext, task.id)
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)

        if (alarmManager != null) {
            runCatching {
                val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    alarmManager.canScheduleExactAlarms()
                } else {
                    true
                }

                when {
                    canExact -> {
                        val showIntent = SmileClawNotificationHelper.buildOpenAppIntent(
                            context = appContext,
                            openScheduleTab = true,
                            requestCode = requestCodeFor(task.id),
                        )
                        alarmManager.setAlarmClock(
                            AlarmManager.AlarmClockInfo(triggerAtMs, showIntent),
                            pendingIntent,
                        )
                    }

                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMs,
                            pendingIntent,
                        )
                    }

                    else -> {
                        alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMs,
                            pendingIntent,
                        )
                    }
                }
            }.onFailure {
                // Graceful fallback if OEM denies exact alarm permission
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMs,
                            pendingIntent,
                        )
                    } else {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                    }
                }
            }
        }
        return "$ALARM_WORK_ID_PREFIX${task.id}"
    }

    fun cancelTask(context: Context, taskId: Long, workRequestId: String?) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
        val pendingIntent = buildTaskPendingIntent(appContext, taskId)
        runCatching { alarmManager?.cancel(pendingIntent) }
        runCatching { pendingIntent.cancel() }

        // Also cancel any legacy WorkManager task for backward compatibility
        val wm = WorkManager.getInstance(appContext)
        wm.cancelUniqueWork(uniqueWorkName(taskId))
        if (!workRequestId.isNullOrBlank() && !workRequestId.startsWith(ALARM_WORK_ID_PREFIX)) {
            runCatching { wm.cancelWorkById(UUID.fromString(workRequestId)) }
        }
    }
}
