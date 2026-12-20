package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.ScheduledAiTaskEntity

object AiTaskScheduler {
    const val EXTRA_TASK_ID = "extra_ai_task_id"

    fun scheduleTask(context: Context, task: ScheduledAiTaskEntity): Long? {
        if (task.status != "ACTIVE") {
            cancelTask(context, task.id)
            return null
        }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_AI_TASK_TRIGGER
            putExtra(EXTRA_TASK_ID, task.id)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            (40_000 + (task.id.toInt() and 0x7FFF)),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val triggerAt = task.scheduledAtMs.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact && task.actionType.uppercase() == "REMINDER") {
                val showPi = PendingIntent.getActivity(
                    context,
                    45_000 + (task.id.toInt() and 0x7FFF),
                    Intent(context, com.example.MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
            } else if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
        return triggerAt
    }

    fun cancelTask(context: Context, taskId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_AI_TASK_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            (40_000 + (taskId.toInt() and 0x7FFF)),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }
}
