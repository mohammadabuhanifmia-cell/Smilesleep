package com.example.claw

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.SmilesleepApplication
import com.example.data.SmileClawMemoryEntity
import com.example.data.SmileClawMessageEntity
import com.example.data.SmileClawNoteEntity
import com.example.data.SmileClawTaskEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LiveStreamingMessageState(
    val isGenerating: Boolean = false,
    val sessionId: Long = -1L,
    val rawText: String = "",
    val reasoningText: String = "",
    val answerText: String = "",
    val isThinkingOpen: Boolean = false,
    val isSkippingHiddenThinking: Boolean = false,
    val metrics: StreamMetrics? = null,
    val statusLabel: String? = null,
    val startedAtMs: Long = 0L,
    val providerLabel: String? = null,
)

class SmileClawInferenceService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var generationJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        SmileClawNotificationHelper.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_GENERATION -> {
                val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                val userPrompt = intent.getStringExtra(EXTRA_USER_PROMPT) ?: ""
                val modelId = intent.getStringExtra(EXTRA_MODEL_ID) ?: SmileClawPrefs.DEFAULT_MODEL_ID
                val modelName = intent.getStringExtra(EXTRA_MODEL_NAME) ?: modelId
                val modelPath = intent.getStringExtra(EXTRA_MODEL_PATH) ?: ""
                val thinkEnabled = intent.getBooleanExtra(EXTRA_THINK_ENABLED, true)
                val providerModeName = intent.getStringExtra(EXTRA_PROVIDER_MODE)
                    ?: SmileClawProviderMode.OFFLINE.name
                val providerMode = runCatching {
                    SmileClawProviderMode.valueOf(providerModeName)
                }.getOrDefault(SmileClawProviderMode.OFFLINE)
                val openRouterModelId = intent.getStringExtra(EXTRA_OPENROUTER_MODEL_ID)
                    ?.takeIf { it.isNotBlank() } ?: DEFAULT_OPENROUTER_MODEL_ID

                val invalidOffline = providerMode == SmileClawProviderMode.OFFLINE && modelPath.isBlank()
                if (sessionId <= 0L || userPrompt.isBlank() || invalidOffline) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                val notifModelLabel = if (providerMode == SmileClawProviderMode.OPENROUTER) {
                    openRouterModelId.substringAfter('/')
                } else {
                    modelName
                }
                startForegroundInference(notifModelLabel)
                runInference(
                    sessionId = sessionId,
                    userPrompt = userPrompt,
                    modelId = modelId,
                    modelName = modelName,
                    modelPath = modelPath,
                    thinkEnabled = thinkEnabled,
                    providerMode = providerMode,
                    openRouterModelId = openRouterModelId,
                )
            }

            ACTION_STOP_GENERATION -> {
                SmileClawEngine.cancelGeneration()
                OpenRouterClient.cancelGeneration()
                generationJob?.cancel()
                releaseWakeLock()
                _liveState.value = LiveStreamingMessageState()
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundInference(modelName: String) {
        val notification = SmileClawNotificationHelper.buildInferenceRunningNotification(this, modelName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SmileClawNotificationHelper.INFERENCE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(SmileClawNotificationHelper.INFERENCE_NOTIFICATION_ID, notification)
        }
        acquireWakeLock()
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock == null) {
                val pm = getSystemService(PowerManager::class.java)
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Smilesleep:SmileClawInference")
            }
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(5 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
    }

    private fun runInference(
        sessionId: Long,
        userPrompt: String,
        modelId: String,
        modelName: String,
        modelPath: String,
        thinkEnabled: Boolean,
        providerMode: SmileClawProviderMode,
        openRouterModelId: String,
    ) {
        generationJob?.cancel()
        generationJob = serviceScope.launch {
            val app = application as SmilesleepApplication
            val repo = app.repository
            val startedAtMs = System.currentTimeMillis()
            val providerLabel = if (providerMode == SmileClawProviderMode.OPENROUTER) "OpenRouter" else "Offline CPU"

            try {
                if (providerMode == SmileClawProviderMode.OFFLINE) {
                    _liveState.value = LiveStreamingMessageState(
                        isGenerating = true,
                        sessionId = sessionId,
                        statusLabel = "Loading model into memory...",
                        startedAtMs = startedAtMs,
                        providerLabel = providerLabel,
                    )

                    val loadResult = SmileClawEngine.ensureModelLoaded(modelId, modelName, modelPath)
                    if (loadResult.isFailure) {
                        val errMsg = loadResult.exceptionOrNull()?.message ?: "Could not load model"
                        repo.insertSmileClawMessage(
                            SmileClawMessageEntity(
                                sessionId = sessionId,
                                role = "assistant",
                                content = errMsg,
                            ),
                        )
                        _liveState.value = LiveStreamingMessageState()
                        return@launch
                    }
                }

                val memories = repo.getSmileClawMemoriesOnce()
                val history = repo.getSmileClawMessagesOnce(sessionId)
                    .dropLast(1) // Exclude just-inserted user message since we pass it explicitly
                val systemPrompt = SmileClawToolParser.buildSystemPrompt(memories, thinkEnabled)

                val rawBuilder = StringBuilder()
                val explicitReasoningBuilder = StringBuilder()
                var lastMetrics: StreamMetrics? = null
                var errorMessage: String? = null

                val initialWaitLabel = if (providerMode == SmileClawProviderMode.OPENROUTER) {
                    "Connecting to OpenRouter..."
                } else {
                    if (thinkEnabled) "Reading your prompt & preparing thoughts..." else "Reading your prompt..."
                }
                _liveState.value = LiveStreamingMessageState(
                    isGenerating = true,
                    sessionId = sessionId,
                    statusLabel = initialWaitLabel,
                    startedAtMs = startedAtMs,
                    providerLabel = providerLabel,
                )

                val eventFlow = if (providerMode == SmileClawProviderMode.OPENROUTER) {
                    // Read key exclusively inside the service from Keystore-backed encrypted store (never via Intent extras)
                    val apiKey = SmileClawSecureStore(this@SmileClawInferenceService).getLocalApiKey()
                    if (apiKey.isNullOrBlank()) {
                        repo.insertSmileClawMessage(
                            SmileClawMessageEntity(
                                sessionId = sessionId,
                                role = "assistant",
                                content = "OpenRouter API key is missing. Open Settings → Smile Claw AI Models to add and verify your key.",
                            ),
                        )
                        _liveState.value = LiveStreamingMessageState()
                        return@launch
                    }
                    OpenRouterClient.streamChatCompletion(
                        apiKey = apiKey,
                        modelId = openRouterModelId,
                        systemPrompt = systemPrompt,
                        history = history,
                        userPrompt = userPrompt,
                        thinkEnabled = thinkEnabled,
                    )
                } else {
                    SmileClawEngine.streamGeneration(
                        systemPrompt = systemPrompt,
                        history = history,
                        userPrompt = userPrompt,
                        thinkEnabled = thinkEnabled,
                    )
                }

                eventFlow.collect { event ->
                    when (event) {
                        is GenerationEvent.Delta -> {
                            if (event.chunk.isNotEmpty()) {
                                rawBuilder.append(event.chunk)
                            }
                            if (thinkEnabled && !event.reasoningChunk.isNullOrEmpty()) {
                                explicitReasoningBuilder.append(event.reasoningChunk)
                            }
                            lastMetrics = event.metrics
                            val raw = rawBuilder.toString()
                            val sections = SmileClawToolParser.splitLiveThinking(raw, thinkEnabled)
                            val combinedReasoning = if (thinkEnabled) {
                                listOf(
                                    explicitReasoningBuilder.toString().trim(),
                                    sections.reasoning.trim(),
                                ).filter { it.isNotEmpty() }.distinct().joinToString("\n\n")
                            } else {
                                ""
                            }
                            val liveStatus = when {
                                sections.isSkippingHiddenThinking && sections.answer.isBlank() -> "Answering directly..."
                                thinkEnabled && combinedReasoning.isNotBlank() && sections.answer.isBlank() -> "Thinking..."
                                sections.answer.isBlank() -> initialWaitLabel
                                else -> null
                            }
                            _liveState.value = LiveStreamingMessageState(
                                isGenerating = true,
                                sessionId = sessionId,
                                rawText = raw,
                                reasoningText = combinedReasoning,
                                answerText = sections.answer,
                                isThinkingOpen = thinkEnabled && (
                                    sections.isThinkingOpen ||
                                        (combinedReasoning.isNotBlank() && sections.answer.isBlank())
                                    ),
                                isSkippingHiddenThinking = sections.isSkippingHiddenThinking,
                                metrics = lastMetrics,
                                statusLabel = liveStatus,
                                startedAtMs = startedAtMs,
                                providerLabel = providerLabel,
                            )
                        }

                        is GenerationEvent.Completed -> {
                            lastMetrics = event.metrics
                        }

                        is GenerationEvent.Error -> {
                            errorMessage = event.message
                        }
                    }
                }

                val rawFinal = rawBuilder.toString().trim()
                val explicitReasoning = explicitReasoningBuilder.toString().takeIf { thinkEnabled && it.isNotBlank() }
                if (rawFinal.isEmpty() && errorMessage != null) {
                    repo.insertSmileClawMessage(
                        SmileClawMessageEntity(
                            sessionId = sessionId,
                            role = "assistant",
                            content = errorMessage ?: "Generation stopped",
                        ),
                    )
                } else if (rawFinal.isNotEmpty()) {
                    val parsed = SmileClawToolParser.parseCompletedResponse(
                        rawText = rawFinal,
                        thinkModeEnabled = thinkEnabled,
                        explicitReasoning = explicitReasoning,
                    )
                    val commandsToRun = parsed.commands.toMutableList()
                    // Guaranteed fallback for relative reminder phrases (e.g. "after 1 minute") even when
                    // lightweight offline models answer conversationally without emitting tool JSON.
                    if (commandsToRun.none { it is SmileClawToolCommand.ScheduleTask }) {
                        SmileClawToolParser.extractFallbackScheduleFromUserPrompt(userPrompt)?.let { fallback ->
                            commandsToRun += fallback
                        }
                    }
                    val badges = executeAgentCommands(commandsToRun)

                    repo.insertSmileClawMessage(
                        SmileClawMessageEntity(
                            sessionId = sessionId,
                            role = "assistant",
                            content = parsed.visibleAnswer,
                            reasoning = parsed.reasoning,
                            toolSummaryJson = SmileClawToolParser.encodeToolBadges(badges),
                            metricsText = lastMetrics?.formatSummary(),
                        ),
                    )

                    if (!isAppInForeground) {
                        SmileClawNotificationHelper.notifyBackgroundReplyPreview(
                            context = this@SmileClawInferenceService,
                            sessionId = sessionId,
                            previewText = parsed.visibleAnswer,
                        )
                    }
                }
            } catch (_: CancellationException) {
                val partial = rawTextOrNull()
                if (!partial.isNullOrBlank()) {
                    val parsed = SmileClawToolParser.parseCompletedResponse(
                        rawText = partial,
                        thinkModeEnabled = thinkEnabled,
                    )
                    repo.insertSmileClawMessage(
                        SmileClawMessageEntity(
                            sessionId = sessionId,
                            role = "assistant",
                            content = parsed.visibleAnswer,
                            reasoning = parsed.reasoning,
                        ),
                    )
                }
            } finally {
                _liveState.value = LiveStreamingMessageState()
                releaseWakeLock()
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private fun rawTextOrNull(): String? = _liveState.value.rawText.takeIf { it.isNotBlank() }

    private suspend fun executeAgentCommands(commands: List<SmileClawToolCommand>): List<ToolConfirmationBadge> {
        if (commands.isEmpty()) return emptyList()
        val app = application as SmilesleepApplication
        val repo = app.repository
        val badges = mutableListOf<ToolConfirmationBadge>()

        for (cmd in commands) {
            when (cmd) {
                is SmileClawToolCommand.ScheduleTask -> {
                    val entity = SmileClawTaskEntity(
                        title = cmd.title,
                        prompt = cmd.prompt,
                        isoDatetime = cmd.isoDatetime,
                        scheduledAtMs = cmd.scheduledAtMs,
                        status = "SCHEDULED",
                    )
                    val taskId = repo.upsertSmileClawTask(entity)
                    val workId = SmileClawTaskScheduler.scheduleTask(
                        context = this@SmileClawInferenceService,
                        task = entity.copy(id = taskId),
                    )
                    repo.updateSmileClawTaskWorkId(taskId, workId)
                    badges += ToolConfirmationBadge(
                        type = "schedule_task",
                        label = "Reminder set for ${SmileClawToolParser.formatFriendlyTime(cmd.scheduledAtMs)}",
                    )
                }

                is SmileClawToolCommand.AddNote -> {
                    repo.upsertSmileClawNote(
                        SmileClawNoteEntity(
                            title = cmd.title,
                            content = cmd.content,
                        ),
                    )
                    badges += ToolConfirmationBadge(
                        type = "add_note",
                        label = "Saved to Notes: ${cmd.title}",
                    )
                }

                is SmileClawToolCommand.SaveMemory -> {
                    repo.upsertSmileClawMemory(
                        SmileClawMemoryEntity(fact = cmd.fact),
                    )
                    badges += ToolConfirmationBadge(
                        type = "save_memory",
                        label = "Saved to Memory",
                    )
                }
            }
        }
        return badges
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onDestroy() {
        generationJob?.cancel()
        OpenRouterClient.cancelGeneration()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_GENERATION = "com.example.claw.inference.START"
        const val ACTION_STOP_GENERATION = "com.example.claw.inference.STOP"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_USER_PROMPT = "extra_user_prompt"
        const val EXTRA_MODEL_ID = "extra_model_id"
        const val EXTRA_MODEL_NAME = "extra_model_name"
        const val EXTRA_MODEL_PATH = "extra_model_path"
        const val EXTRA_THINK_ENABLED = "extra_think_enabled"
        const val EXTRA_PROVIDER_MODE = "extra_provider_mode"
        const val EXTRA_OPENROUTER_MODEL_ID = "extra_openrouter_model_id"

        @Volatile
        var isAppInForeground: Boolean = true

        private val _liveState = MutableStateFlow(LiveStreamingMessageState())
        val liveState: StateFlow<LiveStreamingMessageState> = _liveState.asStateFlow()

        fun startGeneration(
            context: Context,
            sessionId: Long,
            userPrompt: String,
            modelId: String,
            modelName: String,
            modelPath: String,
            thinkEnabled: Boolean,
            providerMode: SmileClawProviderMode = SmileClawProviderMode.OFFLINE,
            openRouterModelId: String = DEFAULT_OPENROUTER_MODEL_ID,
        ) {
            val intent = Intent(context, SmileClawInferenceService::class.java).apply {
                action = ACTION_START_GENERATION
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_USER_PROMPT, userPrompt)
                putExtra(EXTRA_MODEL_ID, modelId)
                putExtra(EXTRA_MODEL_NAME, modelName)
                putExtra(EXTRA_MODEL_PATH, modelPath)
                putExtra(EXTRA_THINK_ENABLED, thinkEnabled)
                putExtra(EXTRA_PROVIDER_MODE, providerMode.name)
                putExtra(EXTRA_OPENROUTER_MODEL_ID, openRouterModelId)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopGeneration(context: Context) {
            val intent = Intent(context, SmileClawInferenceService::class.java).apply {
                action = ACTION_STOP_GENERATION
            }
            context.startService(intent)
        }
    }
}
