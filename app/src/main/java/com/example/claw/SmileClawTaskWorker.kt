package com.example.claw

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.SmilesleepApplication
import com.example.data.SmileClawTaskEntity
import java.util.UUID
import java.util.concurrent.TimeUnit

class SmileClawTaskWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, -1L)
        if (taskId <= 0L) return Result.success()

        val app = applicationContext as? SmilesleepApplication ?: return Result.failure()
        val repo = app.repository
        val task = repo.getSmileClawTaskById(taskId) ?: return Result.success()
        if (task.status == "CANCELLED") return Result.success()

        var resultText = task.prompt.ifBlank { task.title }

        // If the GGUF model is already loaded in memory, let it generate a crisp task briefing
        if (SmileClawEngine.engineState.value is EngineState.Ready && task.prompt.isNotBlank()) {
            val sb = StringBuilder()
            runCatching {
                SmileClawEngine.streamGeneration(
                    systemPrompt = "You are Smile Claw executing a scheduled reminder briefly in the user's language. No JSON.",
                    history = emptyList(),
                    userPrompt = task.prompt,
                ).collect { ev ->
                    if (ev is GenerationEvent.Delta) sb.append(ev.chunk)
                }
            }
            val generated = sb.toString().trim()
            if (generated.isNotBlank()) {
                resultText = SmileClawToolParser.parseCompletedResponse(generated, thinkModeEnabled = false)
                    .visibleAnswer
                    .take(280)
            }
        }

        repo.updateSmileClawTaskStatus(
            taskId = taskId,
            status = "COMPLETED",
            preview = resultText,
        )
        SmileClawNotificationHelper.notifyScheduledTask(
            context = applicationContext,
            taskId = taskId,
            title = task.title,
            body = resultText,
        )
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "smile_claw_task_id"
    }
}

object SmileClawTaskScheduler {
    private fun uniqueWorkName(taskId: Long): String = "smile_claw_task_$taskId"

    fun scheduleTask(context: Context, task: SmileClawTaskEntity): String {
        val delayMs = (task.scheduledAtMs - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val input = Data.Builder()
            .putLong(SmileClawTaskWorker.KEY_TASK_ID, task.id)
            .build()

        val request = OneTimeWorkRequestBuilder<SmileClawTaskWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag(uniqueWorkName(task.id))
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                uniqueWorkName(task.id),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        return request.id.toString()
    }

    fun cancelTask(context: Context, taskId: Long, workRequestId: String?) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(uniqueWorkName(taskId))
        if (!workRequestId.isNullOrBlank()) {
            runCatching { wm.cancelWorkById(UUID.fromString(workRequestId)) }
        }
    }
}
