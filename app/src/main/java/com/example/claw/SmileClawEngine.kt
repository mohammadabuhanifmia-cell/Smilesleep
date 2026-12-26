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
    data class Delta(val chunk: String, val metrics: StreamMetrics?) : GenerationEvent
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

                    val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
                    // Primary configuration: mmap + CPU threads (gpuLayers = 0 prevents mid-range GPU OOM/crashes)
                    LlamaBridge.updateGenerateParams(
                        temperature = 0.68f,
                        maxTokens = 1024,
                        topP = 0.92f,
                        topK = 40,
                        repeatPenalty = 1.12f,
                        contextLength = 2048,
                        numThreads = threads,
                        useMmap = true,
                        flashAttention = false,
                        batchSize = 256,
                        gpuLayers = 0,
                    )

                    var ok = LlamaBridge.initGenerateModel(modelPath)
                    if (!ok) {
                        // Safe low-memory fallback if mmap or 2048-token context fails on constrained devices
                        runCatching { LlamaBridge.shutdown() }
                        LlamaBridge.updateGenerateParams(
                            temperature = 0.68f,
                            maxTokens = 768,
                            topP = 0.92f,
                            topK = 40,
                            repeatPenalty = 1.12f,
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
                        throw IllegalStateException("Could not load $modelName into memory. Check free RAM or re-download the file.")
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
    ): String {
        val pairs = buildList {
            add("system" to systemPrompt)
            history.takeLast(12).forEach { msg ->
                val role = if (msg.role == "user") "user" else "assistant"
                if (msg.content.isNotBlank()) {
                    add(role to msg.content)
                }
            }
            add("user" to userPrompt)
        }

        val templated = runCatching {
            LlamaBridge.applyChatTemplate(pairs, true)
        }.getOrNull()

        if (!templated.isNullOrBlank()) {
            return templated
        }

        // ChatML fallback compatible with LFM3 / Qwen / Llama GGUFs
        val sb = StringBuilder()
        pairs.forEach { (role, content) ->
            sb.append("<|im_start|>").append(role).append('\n')
                .append(content).append("<|im_end|>\n")
        }
        sb.append("<|im_start|>assistant\n")
        return sb.toString()
    }

    fun streamGeneration(
        systemPrompt: String,
        history: List<SmileClawMessageEntity>,
        userPrompt: String,
    ): Flow<GenerationEvent> = callbackFlow {
        val prompt = buildChatPrompt(systemPrompt, history, userPrompt)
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
            // If consumer cancels flow early, request native cancellation safely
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
