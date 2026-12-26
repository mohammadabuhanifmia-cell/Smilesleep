package com.example.claw

import com.example.data.SmileClawMessageEntity
import com.llamatik.core.platform.GenStream
import com.llamatik.core.platform.LlamaBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max

data class StreamMetrics(
    val msPerToken: Double,
    val tokensPerSec: Double,
    val ttftMs: Long,
    val tokenCount: Int,
) {
    fun formatSummary(): String = String.format(
        Locale.US,
        "%.0fms/token, %.2f tokens/sec, %dms TTFT",
        msPerToken,
        tokensPerSec,
        ttftMs,
    )
}

sealed interface GenerationEvent {
    data class Delta(
        val chunk: String,
        val metrics: StreamMetrics?,
        val reasoningChunk: String? = null,
    ) : GenerationEvent

    data class Completed(val metrics: StreamMetrics) : GenerationEvent
    data class Error(val message: String) : GenerationEvent
}

object SmileClawEngine {
    private val modelMutex = Mutex()

    @Volatile
    private var loadedModelPath: String? = null

    private val _engineState = MutableStateFlow<EngineState>(EngineState.Unloaded)
    val engineState: StateFlow<EngineState> = _engineState.asStateFlow()

    suspend fun ensureModelLoaded(modelId: String, modelName: String, modelPath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            modelMutex.withLock {
                if (loadedModelPath == modelPath && _engineState.value is EngineState.Ready) {
                    return@withContext Result.success(Unit)
                }

                val file = File(modelPath)
                if (!file.exists() || file.length() < 1024L * 1024L || !SmileClawDownloadService.isValidGgufHeader(file)) {
                    val err = IllegalStateException("Model file is incomplete or invalid GGUF: $modelName")
                    _engineState.value = EngineState.Error(modelName, err.message ?: "Invalid model file")
                    return@withContext Result.failure(err)
                }

                _engineState.value = EngineState.Loading(modelName)

                return@withContext runCatching {
                    if (loadedModelPath != null) {
                        runCatching { LlamaBridge.shutdown() }
                        loadedModelPath = null
                    }

                    val threads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(2, 6)
                    // Tuned for faster mobile CPU prompt prefill (batchSize = 512) & lower TTFT
                    LlamaBridge.updateGenerateParams(
                        temperature = 0.62f,
                        maxTokens = 768,
                        topP = 0.90f,
                        topK = 40,
                        repeatPenalty = 1.10f,
                        contextLength = 1536,
                        numThreads = threads,
                        useMmap = true,
                        flashAttention = false,
                        batchSize = 512,
                        gpuLayers = 0,
                    )

                    var ok = LlamaBridge.initGenerateModel(modelPath)
                    if (!ok) {
                        // Safe low-memory fallback if mmap or 1536-token context fails on constrained devices
                        runCatching { LlamaBridge.shutdown() }
                        LlamaBridge.updateGenerateParams(
                            temperature = 0.62f,
                            maxTokens = 512,
                            topP = 0.90f,
                            topK = 40,
                            repeatPenalty = 1.10f,
                            contextLength = 1024,
                            numThreads = threads.coerceAtMost(4),
                            useMmap = false,
                            flashAttention = false,
                            batchSize = 128,
                            gpuLayers = 0,
                        )
                        ok = LlamaBridge.initGenerateModel(modelPath)
                    }
                    if (!ok) {
                        throw IllegalStateException("Could not load $modelName into memory. Check free RAM or try the lighter LFM2.5-1.2B model.")
                    }
                    loadedModelPath = modelPath
                    _engineState.value = EngineState.Ready(
                        modelId = modelId,
                        modelName = modelName,
                        modelPath = modelPath,
                    )
                }.onFailure { err ->
                    loadedModelPath = null
                    _engineState.value = EngineState.Error(modelName, err.message ?: "Model load error")
                }
            }
        }

    fun buildChatPrompt(
        systemPrompt: String,
        history: List<SmileClawMessageEntity>,
        userPrompt: String,
        thinkEnabled: Boolean = true,
    ): String {
        // Keep history concise so CPU prompt-processing (TTFT) stays fast
        val pairs = buildList {
            add("system" to systemPrompt)
            history.takeLast(6).forEach { msg ->
                val role = if (msg.role == "user") "user" else "assistant"
                val clipped = msg.content.trim().take(600)
                if (clipped.isNotEmpty()) {
                    add(role to clipped)
                }
            }
            add("user" to userPrompt)
        }

        val templated = runCatching {
            LlamaBridge.applyChatTemplate(pairs, true)
        }.getOrNull()

        val basePrompt = if (!templated.isNullOrBlank()) {
            templated
        } else {
            val sb = StringBuilder()
            pairs.forEach { (role, content) ->
                sb.append("<|im_start|>").append(role).append('\n')
                    .append(content).append("<|im_end|>\n")
            }
            sb.append("<|im_start|>assistant\n")
            sb.toString()
        }

        // When Think mode is OFF, prefill an empty closed think block so reasoning-capable
        // LiquidAI/Qwen models skip internal chain-of-thought tokens immediately.
        return if (!thinkEnabled) {
            val alreadyHasThink = basePrompt.endsWith("<think>") || basePrompt.endsWith("<think>\n")
            if (alreadyHasThink) {
                "$basePrompt\n</think>\n\n"
            } else {
                "$basePrompt<think>\n\n</think>\n\n"
            }
        } else {
            basePrompt
        }
    }

    fun streamGeneration(
        systemPrompt: String,
        history: List<SmileClawMessageEntity>,
        userPrompt: String,
        thinkEnabled: Boolean = true,
    ): Flow<GenerationEvent> = callbackFlow {
        val threads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(2, 6)
        runCatching {
            LlamaBridge.updateGenerateParams(
                temperature = if (thinkEnabled) 0.62f else 0.50f,
                maxTokens = if (thinkEnabled) 1024 else 480,
                topP = 0.90f,
                topK = 40,
                repeatPenalty = 1.10f,
                contextLength = 1536,
                numThreads = threads,
                useMmap = true,
                flashAttention = false,
                batchSize = 512,
                gpuLayers = 0,
            )
        }

        val prompt = buildChatPrompt(systemPrompt, history, userPrompt, thinkEnabled)
        val startedAt = System.currentTimeMillis()
        var firstTokenAt = 0L
        var tokenCount = 0

        val stream = object : GenStream {
            override fun onDelta(delta: String) {
                val now = System.currentTimeMillis()
                if (firstTokenAt == 0L) {
                    firstTokenAt = now
                }
                tokenCount += max(1, delta.split(Regex("""\s+""")).count { it.isNotEmpty() }.coerceAtLeast(1))
                val ttft = (firstTokenAt - startedAt).coerceAtLeast(1L)
                val genMs = (now - firstTokenAt).coerceAtLeast(1L)
                val msPerTok = genMs.toDouble() / tokenCount.toDouble()
                val tokPerSec = (tokenCount.toDouble() * 1000.0) / genMs.toDouble()
                trySend(
                    GenerationEvent.Delta(
                        chunk = delta,
                        metrics = StreamMetrics(
                            msPerToken = msPerTok,
                            tokensPerSec = tokPerSec,
                            ttftMs = ttft,
                            tokenCount = tokenCount,
                        ),
                    ),
                )
            }

            override fun onComplete() {
                val now = System.currentTimeMillis()
                val ttft = if (firstTokenAt > 0L) (firstTokenAt - startedAt).coerceAtLeast(1L) else (now - startedAt)
                val genMs = if (firstTokenAt > 0L) (now - firstTokenAt).coerceAtLeast(1L) else 1L
                val safeTokens = max(1, tokenCount)
                val metrics = StreamMetrics(
                    msPerToken = genMs.toDouble() / safeTokens.toDouble(),
                    tokensPerSec = (safeTokens.toDouble() * 1000.0) / genMs.toDouble(),
                    ttftMs = ttft,
                    tokenCount = safeTokens,
                )
                trySend(GenerationEvent.Completed(metrics))
                close()
            }

            override fun onError(message: String) {
                trySend(GenerationEvent.Error(message))
                close()
            }
        }

        try {
            LlamaBridge.generateStream(prompt, stream)
        } catch (err: Throwable) {
            trySend(GenerationEvent.Error(err.message ?: "Native inference failed"))
            close()
        }

        awaitClose {
            runCatching { LlamaBridge.nativeCancelGenerate() }
        }
    }.flowOn(Dispatchers.IO)

    fun cancelGeneration() {
        runCatching { LlamaBridge.nativeCancelGenerate() }
    }

    suspend fun unloadModel() = withContext(Dispatchers.IO) {
        modelMutex.withLock {
            if (loadedModelPath != null) {
                runCatching { LlamaBridge.shutdown() }
                loadedModelPath = null
            }
            _engineState.value = EngineState.Unloaded
        }
    }
}
