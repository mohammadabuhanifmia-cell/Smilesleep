package com.example.claw

import com.example.data.SmileClawMessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class OpenRouterKeyVerification(
    val valid: Boolean,
    val label: String,
    val limitRemainingText: String?,
    val errorMessage: String? = null,
)

object OpenRouterClient {
    private const val BASE_URL = "https://openrouter.ai/api/v1"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    private var activeCall: Call? = null

    val fallbackFreeModels: List<OpenRouterModelInfo> = listOf(
        OpenRouterModelInfo(
            id = "liquid/lfm-3-1.7b:free",
            name = "LiquidAI: LFM3-1.7B (free)",
            contextLength = 262144,
            promptPrice = 0.0,
            completionPrice = 0.0,
            supportsReasoning = true,
            description = "Fast, free LiquidAI LFM3 model with optional reasoning.",
        ),
        OpenRouterModelInfo(
            id = "openrouter/free",
            name = "Free Models Router",
            contextLength = 128000,
            promptPrice = 0.0,
            completionPrice = 0.0,
            supportsReasoning = true,
            description = "Auto-routes to the best available free OpenRouter model.",
        ),
        OpenRouterModelInfo(
            id = "google/gemma-4-26b-a4b-it:free",
            name = "Google: Gemma 4 26B A4B (free)",
            contextLength = 131072,
            promptPrice = 0.0,
            completionPrice = 0.0,
            supportsReasoning = true,
        ),
        OpenRouterModelInfo(
            id = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free",
            name = "NVIDIA: Nemotron 3 Nano Omni (free)",
            contextLength = 131072,
            promptPrice = 0.0,
            completionPrice = 0.0,
            supportsReasoning = true,
        ),
    )

    suspend fun verifyApiKey(apiKey: String): OpenRouterKeyVerification = withContext(Dispatchers.IO) {
        val clean = apiKey.trim()
        if (clean.length < 12) {
            return@withContext OpenRouterKeyVerification(
                valid = false,
                label = "",
                limitRemainingText = null,
                errorMessage = "Please enter a valid OpenRouter API key (starts with sk-or-).",
            )
        }

        val req = Request.Builder()
            .url("$BASE_URL/auth/key")
            .header("Authorization", "Bearer $clean")
            .header("HTTP-Referer", "https://smilesleep.app")
            .header("X-Title", "Smilesleep Smile Offline Assistant")
            .get()
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val parsedErr = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                    return@withContext OpenRouterKeyVerification(
                        valid = false,
                        label = "",
                        limitRemainingText = null,
                        errorMessage = parsedErr ?: "OpenRouter rejected key (HTTP ${resp.code}).",
                    )
                }
                val data = runCatching { JSONObject(body).optJSONObject("data") }.getOrNull()
                val label = data?.optString("label").orEmpty().ifBlank { "OpenRouter Key" }
                val remaining = if (data != null && data.has("limit_remaining") && !data.isNull("limit_remaining")) {
                    val amt = data.optDouble("limit_remaining", -1.0)
                    if (amt >= 0.0) String.format(Locale.US, "$%.2f left", amt) else null
                } else {
                    val isFreeTier = data?.optBoolean("is_free_tier", false) ?: false
                    if (isFreeTier) "Free tier" else "Unlimited / Pay-as-you-go"
                }
                OpenRouterKeyVerification(
                    valid = true,
                    label = label,
                    limitRemainingText = remaining,
                )
            }
        }.getOrElse { err ->
            OpenRouterKeyVerification(
                valid = false,
                label = "",
                limitRemainingText = null,
                errorMessage = err.message ?: "Network error while verifying key.",
            )
        }
    }

    suspend fun fetchModels(apiKey: String? = null): Result<List<OpenRouterModelInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val builder = Request.Builder()
                    .url("$BASE_URL/models")
                    .header("HTTP-Referer", "https://smilesleep.app")
                    .header("X-Title", "Smilesleep Smile Offline Assistant")
                    .get()
                if (!apiKey.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer ${apiKey.trim()}")
                }
                client.newCall(builder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Could not load OpenRouter models (HTTP ${resp.code})")
                    }
                    val body = resp.body?.string().orEmpty()
                    val dataArr = JSONObject(body).optJSONArray("data") ?: JSONArray()
                    val parsed = mutableListOf<OpenRouterModelInfo>()
                    for (i in 0 until dataArr.length()) {
                        val obj = dataArr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        if (id.isBlank()) continue
                        val name = obj.optString("name").trim().ifBlank { id }
                        val ctx = obj.optInt("context_length", 0)
                        val pricing = obj.optJSONObject("pricing")
                        val promptPrice = pricing?.optString("prompt")?.toDoubleOrNull() ?: -1.0
                        val completionPrice = pricing?.optString("completion")?.toDoubleOrNull() ?: -1.0
                        val desc = obj.optString("description").trim().take(180)
                        val paramsArr = obj.optJSONArray("supported_parameters")
                        var supportsReasoning = false
                        if (paramsArr != null) {
                            for (j in 0 until paramsArr.length()) {
                                val p = paramsArr.optString(j)
                                if (p == "reasoning" || p == "include_reasoning") {
                                    supportsReasoning = true
                                    break
                                }
                            }
                        }
                        parsed += OpenRouterModelInfo(
                            id = id,
                            name = name,
                            contextLength = ctx,
                            promptPrice = promptPrice.coerceAtLeast(0.0),
                            completionPrice = completionPrice.coerceAtLeast(0.0),
                            supportsReasoning = supportsReasoning,
                            description = desc,
                        )
                    }

                    // Sort: FREE first, liquid/lfm-3-1.7b:free pinned #1, then other Liquid/openrouter free models, then paid alphabetically
                    parsed.sortedWith(
                        compareByDescending<OpenRouterModelInfo> { it.id.equals(DEFAULT_OPENROUTER_MODEL_ID, ignoreCase = true) }
                            .thenByDescending { it.isFree }
                            .thenByDescending { it.id.contains("liquid", ignoreCase = true) }
                            .thenByDescending { it.id.equals("openrouter/free", ignoreCase = true) }
                            .thenBy { it.name.lowercase(Locale.US) },
                    )
                }
            }
        }

    fun streamChatCompletion(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<SmileClawMessageEntity>,
        userPrompt: String,
        thinkEnabled: Boolean,
    ): Flow<GenerationEvent> = callbackFlow {
        val messagesArr = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                },
            )
            history.takeLast(12).forEach { msg ->
                val role = if (msg.role == "user") "user" else "assistant"
                if (msg.content.isNotBlank()) {
                    put(
                        JSONObject().apply {
                            put("role", role)
                            put("content", msg.content.take(2500))
                        },
                    )
                }
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", userPrompt)
                },
            )
        }

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messagesArr)
            put("stream", true)
            put("temperature", if (thinkEnabled) 0.65 else 0.55)
            put("max_tokens", if (thinkEnabled) 2048 else 1200)
            put(
                "reasoning",
                JSONObject().apply {
                    if (thinkEnabled) {
                        put("enabled", true)
                        put("exclude", false)
                    } else {
                        put("enabled", false)
                        put("exclude", true)
                    }
                },
            )
        }

        val req = Request.Builder()
            .url("$BASE_URL/chat/completions")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .header("HTTP-Referer", "https://smilesleep.app")
            .header("X-Title", "Smilesleep Smile Offline Assistant")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        val call = client.newCall(req)
        activeCall = call
        val startedAt = System.currentTimeMillis()
        var firstTokenAt = 0L
        var tokenCount = 0

        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errBody = resp.body?.string().orEmpty()
                    val msg = runCatching {
                        JSONObject(errBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                        ?: "OpenRouter error (HTTP ${resp.code}). Check your API key or selected model."
                    trySend(GenerationEvent.Error(msg))
                    close()
                    return@callbackFlow
                }

                val bodyStream = resp.body?.byteStream()
                if (bodyStream == null) {
                    trySend(GenerationEvent.Error("Empty response from OpenRouter."))
                    close()
                    return@callbackFlow
                }

                BufferedReader(InputStreamReader(bodyStream, Charsets.UTF_8)).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        val trimmed = line.trim()
                        if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                        if (!trimmed.startsWith("data:")) continue
                        val data = trimmed.removePrefix("data:").trim()
                        if (data == "[DONE]") break

                        val obj = runCatching { JSONObject(data) }.getOrNull() ?: continue
                        val errObj = obj.optJSONObject("error")
                        if (errObj != null) {
                            val errMsg = errObj.optString("message").ifBlank { "OpenRouter stream error" }
                            trySend(GenerationEvent.Error(errMsg))
                            close()
                            return@callbackFlow
                        }

                        val choice = obj.optJSONArray("choices")?.optJSONObject(0) ?: continue
                        val delta = choice.optJSONObject("delta") ?: continue

                        val reasoningPiece = if (thinkEnabled) {
                            val r1 = delta.optString("reasoning", "")
                            val r2 = delta.optString("reasoning_content", "")
                            (r1.ifEmpty { r2 }).takeIf { it.isNotEmpty() }
                        } else {
                            null
                        }
                        val contentPiece = delta.optString("content", "").takeIf { it.isNotEmpty() }

                        if (contentPiece != null || reasoningPiece != null) {
                            val now = System.currentTimeMillis()
                            if (firstTokenAt == 0L) firstTokenAt = now
                            tokenCount += max(
                                1,
                                ((contentPiece.orEmpty() + reasoningPiece.orEmpty()).length / 4).coerceAtLeast(1),
                            )
                            val ttft = (firstTokenAt - startedAt).coerceAtLeast(1L)
                            val genMs = (now - firstTokenAt).coerceAtLeast(1L)
                            trySend(
                                GenerationEvent.Delta(
                                    chunk = contentPiece.orEmpty(),
                                    reasoningChunk = reasoningPiece,
                                    metrics = StreamMetrics(
                                        msPerToken = genMs.toDouble() / tokenCount.toDouble(),
                                        tokensPerSec = (tokenCount.toDouble() * 1000.0) / genMs.toDouble(),
                                        ttftMs = ttft,
                                        tokenCount = tokenCount,
                                    ),
                                ),
                            )
                        }
                    }
                }

                val now = System.currentTimeMillis()
                val ttft = if (firstTokenAt > 0L) (firstTokenAt - startedAt).coerceAtLeast(1L) else (now - startedAt)
                val genMs = if (firstTokenAt > 0L) (now - firstTokenAt).coerceAtLeast(1L) else 1L
                val safeTokens = max(1, tokenCount)
                trySend(
                    GenerationEvent.Completed(
                        StreamMetrics(
                            msPerToken = genMs.toDouble() / safeTokens.toDouble(),
                            tokensPerSec = (safeTokens.toDouble() * 1000.0) / genMs.toDouble(),
                            ttftMs = ttft,
                            tokenCount = safeTokens,
                        ),
                    ),
                )
                close()
            }
        } catch (err: Throwable) {
            if (!call.isCanceled()) {
                trySend(GenerationEvent.Error(err.message ?: "OpenRouter connection failed"))
            }
            close()
        } finally {
            if (activeCall === call) activeCall = null
        }

        awaitClose {
            runCatching { call.cancel() }
            if (activeCall === call) activeCall = null
        }
    }.flowOn(Dispatchers.IO)

    fun cancelGeneration() {
        runCatching { activeCall?.cancel() }
        activeCall = null
    }
}
