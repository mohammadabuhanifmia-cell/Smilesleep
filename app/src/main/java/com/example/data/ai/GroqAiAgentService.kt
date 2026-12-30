package com.example.data.ai

import com.example.BuildConfig
import com.example.data.ARENA_EVENT_CATEGORIES
import com.example.data.AiEventDraft
import com.example.data.AiStoryDraft
import com.example.data.DreamQuizQuestion
import com.example.data.NIGHTLY_CATEGORIES
import com.example.data.StoryModerationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AiToolAction(
    val name: String,
    val args: JSONObject,
)

data class AiAgentResponse(
    val content: String,
    val reasoning: String? = null,
    val toolActions: List<AiToolAction> = emptyList(),
)

/**
 * Clean OkHttp client calling Groq's OpenAI-compatible chat completions API
 * using BuildConfig.GROQ_API_KEY (injected via .env / Secrets Gradle Plugin).
 * Zero API keys are hardcoded in source code.
 */
class GroqAiAgentService {
    companion object {
        const val ENDPOINT_URL = "https://api.groq.com/openai/v1/chat/completions"
        const val MODEL_ID = "openai/gpt-oss-120b"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    val isConfigured: Boolean
        get() = BuildConfig.GROQ_API_KEY.isNotBlank()

    suspend fun sendAgentMessage(
        userMessage: String,
        history: List<Pair<String, String>>,
        appContextSummary: String,
    ): Result<AiAgentResponse> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GROQ_API_KEY.trim()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "GROQ_API_KEY is not configured yet. Add GROQ_API_KEY in AI Studio Secrets (or GitHub Actions Secrets) and rebuild the APK.",
                ),
            )
        }

        val nowText = SimpleDateFormat("EEEE, MMM d, yyyy h:mm a", Locale.getDefault()).format(Date())

        val systemPrompt = """
            You are Smilesleep AI, a calm, helpful, intelligent sleep companion and hands-free app agent inside the Smilesleep Android app.
            Current device local time: $nowText.

            Live Smilesleep app state:
            $appContextSummary

            You can help users sleep better, answer questions about their latest Nightly Reads stories, Explore songs, local tracks, alarms, and perform REAL actions using tool calls!
            Available tools:
            - play_ambient_sound: start/adjust built-in sleep audio (sound_id: rain, storm, brown, pink, white, ocean, fan, fireplace; level: 0.1..1.0)
            - play_track: search local library and Explore songs and play a match (query: string)
            - stop_or_pause_audio: control playback (command: pause, resume, stop)
            - start_sleep_timer: start fade-out sleep timer (minutes: 1..240)
            - set_alarm: create & schedule a real exact wake-up alarm (hour: 0..23, minute: 0..59, label: string)
            - schedule_task: schedule a cron-like task for a future time (title, description, action_type in [PLAY_AMBIENT, STOP_AUDIO, START_TIMER, SET_ALARM, REMINDER], action_payload JSON string, delay_minutes OR target_hour & target_minute, repeat_daily: bool). For REMINDER notices, always include a helpful message inside action_payload like {"message":"..."} because Smilesleep presents REMINDER tasks as an illustrated alarm-style screen with gentle chime sound and your full note.

            Always respond warmly, clearly, and concisely in plain text (avoid raw JSON in your reply text).
            When you perform or schedule an action, confirm clearly when it runs and what it does.
        """.trimIndent()

        try {
            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                history.takeLast(10).forEach { (role, text) ->
                    put(JSONObject().put("role", role).put("content", text))
                }
                put(JSONObject().put("role", "user").put("content", userMessage))
            }

            val bodyJson = JSONObject().apply {
                put("model", MODEL_ID)
                put("messages", messages)
                put("temperature", 0.5)
                put("max_tokens", 1200)
                put("tools", buildToolsSchema())
                put("tool_choice", "auto")
            }

            val request = Request.Builder()
                .url(ENDPOINT_URL)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(raw).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                        ?: "AI service returned HTTP ${resp.code}"
                    return@withContext Result.failure(Exception(errMsg))
                }

                val root = JSONObject(raw)
                val messageObj = root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?: return@withContext Result.failure(Exception("AI returned an empty response."))

                val rawReasoning = messageObj.optString("reasoning", "")
                    .ifBlank { messageObj.optString("reasoning_content", "") }
                    .trim()
                val rawContent = messageObj.optString("content", "").trim()

                // Also extract <think>...</think> blocks if model emits inline tags
                val thinkRegex = Regex("(?s)<think>(.*?)</think>")
                val thinkMatches = thinkRegex.findAll(rawContent).map { it.groupValues[1].trim() }.toList()
                val cleanedContent = rawContent.replace(thinkRegex, "").trim()
                val combinedReasoning = listOfNotNull(
                    rawReasoning.takeIf { it.isNotBlank() },
                    thinkMatches.joinToString("\n\n").takeIf { it.isNotBlank() },
                ).joinToString("\n\n").takeIf { it.isNotBlank() }

                val actions = mutableListOf<AiToolAction>()
                val toolCalls = messageObj.optJSONArray("tool_calls")
                if (toolCalls != null) {
                    for (i in 0 until toolCalls.length()) {
                        val fn = toolCalls.optJSONObject(i)?.optJSONObject("function") ?: continue
                        val name = fn.optString("name", "").trim()
                        val argStr = fn.optString("arguments", "{}").ifBlank { "{}" }
                        val args = runCatching { JSONObject(argStr) }.getOrDefault(JSONObject())
                        if (name.isNotBlank()) actions += AiToolAction(name = name, args = args)
                    }
                }

                val finalReply = cleanedContent.ifBlank {
                    if (actions.isNotEmpty()) {
                        "All set! I've handled that for you inside Smilesleep."
                    } else {
                        "I'm here and ready to help you relax, play sounds, set alarms, or schedule sleep tasks."
                    }
                }

                Result.success(
                    AiAgentResponse(
                        content = finalReply,
                        reasoning = combinedReasoning,
                        toolActions = actions,
                    ),
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Could not reach Smilesleep AI. Check your internet connection."))
        }
    }

    private fun buildToolsSchema(): JSONArray = JSONArray().apply {
        put(
            toolDef(
                name = "play_ambient_sound",
                description = "Start or adjust a built-in Smilesleep ambient sleep sound.",
                properties = JSONObject()
                    .put("sound_id", JSONObject().put("type", "string").put("description", "One of: rain, storm, brown, pink, white, ocean, fan, fireplace"))
                    .put("level", JSONObject().put("type", "number").put("description", "Volume 0.1 to 1.0")),
                required = listOf("sound_id"),
            ),
        )
        put(
            toolDef(
                name = "play_track",
                description = "Search the user's library and Explore songs by name or artist and play the best match.",
                properties = JSONObject()
                    .put("query", JSONObject().put("type", "string").put("description", "Song title, artist, or mood keyword")),
                required = listOf("query"),
            ),
        )
        put(
            toolDef(
                name = "stop_or_pause_audio",
                description = "Pause, resume, or stop currently playing Smilesleep audio.",
                properties = JSONObject()
                    .put("command", JSONObject().put("type", "string").put("description", "One of: pause, resume, stop")),
                required = listOf("command"),
            ),
        )
        put(
            toolDef(
                name = "start_sleep_timer",
                description = "Start a gentle fade-out sleep timer in minutes.",
                properties = JSONObject()
                    .put("minutes", JSONObject().put("type", "integer").put("description", "Timer length in minutes (1-240)")),
                required = listOf("minutes"),
            ),
        )
        put(
            toolDef(
                name = "set_alarm",
                description = "Create and schedule a real exact wake-up alarm on the phone.",
                properties = JSONObject()
                    .put("hour", JSONObject().put("type", "integer").put("description", "Hour in 24h format 0-23"))
                    .put("minute", JSONObject().put("type", "integer").put("description", "Minute 0-59"))
                    .put("label", JSONObject().put("type", "string").put("description", "Alarm label")),
                required = listOf("hour", "minute"),
            ),
        )
        put(
            toolDef(
                name = "schedule_task",
                description = "Schedule a future automated Smilesleep cron-like task that executes at the specified time and sends a notification when complete.",
                properties = JSONObject()
                    .put("title", JSONObject().put("type", "string").put("description", "Short task name"))
                    .put("description", JSONObject().put("type", "string").put("description", "What the task will do"))
                    .put("action_type", JSONObject().put("type", "string").put("description", "One of: PLAY_AMBIENT, STOP_AUDIO, START_TIMER, SET_ALARM, REMINDER"))
                    .put("action_payload", JSONObject().put("type", "string").put("description", "JSON string with params like {\"sound_id\":\"rain\",\"level\":0.6} or {\"minutes\":30} or {\"message\":\"Time to unwind\"}"))
                    .put("delay_minutes", JSONObject().put("type", "integer").put("description", "Optional minutes from now (use if user says 'in 30 minutes')"))
                    .put("target_hour", JSONObject().put("type", "integer").put("description", "Optional 24h hour 0-23 (use if user specifies a clock time like 10 PM)"))
                    .put("target_minute", JSONObject().put("type", "integer").put("description", "Optional minute 0-59"))
                    .put("repeat_daily", JSONObject().put("type", "boolean").put("description", "True if this task should repeat every day")),
                required = listOf("title", "action_type"),
            ),
        )
    }

    private fun toolDef(
        name: String,
        description: String,
        properties: JSONObject,
        required: List<String>,
    ): JSONObject = JSONObject()
        .put("type", "function")
        .put(
            "function",
            JSONObject()
                .put("name", name)
                .put("description", description)
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "object")
                        .put("properties", properties)
                        .put("required", JSONArray(required)),
                ),
        )

    private suspend fun callJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 1200,
        forceJsonObject: Boolean = false,
    ): Result<JSONObject> =
        withContext(Dispatchers.IO) {
            val apiKey = BuildConfig.GROQ_API_KEY.trim()
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("GROQ_API_KEY is not configured. Add it in AI Studio Secrets and rebuild."),
                )
            }
            try {
                val bodyJson = JSONObject().apply {
                    put("model", MODEL_ID)
                    put(
                        "messages",
                        JSONArray()
                            .put(JSONObject().put("role", "system").put("content", systemPrompt))
                            .put(JSONObject().put("role", "user").put("content", userPrompt)),
                    )
                    put("temperature", 0.65)
                    put("max_tokens", maxTokens)
                    if (forceJsonObject) {
                        put("response_format", JSONObject().put("type", "json_object"))
                    }
                }
                val request = Request.Builder()
                    .url(ENDPOINT_URL)
                    .header("Authorization", "Bearer $apiKey")
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val errMsg = runCatching {
                            JSONObject(raw).optJSONObject("error")?.optString("message")
                        }.getOrNull()?.takeIf { it.isNotBlank() }
                            ?: "AI service returned HTTP ${resp.code}"
                        return@withContext Result.failure(Exception(errMsg))
                    }
                    val content = JSONObject(raw)
                        .optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                        .trim()
                    val cleaned = content
                        .removePrefix("```json")
                        .removePrefix("```")
                        .removeSuffix("```")
                        .trim()
                    val start = cleaned.indexOf('{')
                    val end = cleaned.lastIndexOf('}')
                    if (start < 0 || end <= start) {
                        return@withContext Result.failure(Exception("AI did not return valid draft data. Try again."))
                    }
                    Result.success(JSONObject(cleaned.substring(start, end + 1)))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun generateStoryDraft(topic: String): Result<AiStoryDraft> {
        val allowed = NIGHTLY_CATEGORIES.filter { it != "All" }
        val sys = """
            You write peaceful, comforting Nightly Reads articles for the Smilesleep Android app.
            Reply ONLY with a single raw JSON object (no markdown fences) matching:
            {"title":"...","subtitle":"...","category":"one of ${allowed.joinToString(", ")}","readMinutes":3,"body":"paragraph 1\n\nparagraph 2\n\nparagraph 3"}
            Keep the tone warm, gentle, and calming. Body should be 3-4 short paragraphs (around 160-260 words).
        """.trimIndent()
        val prompt = if (topic.isBlank()) {
            "Write a soothing evening sleep ritual story for tired listeners tonight."
        } else {
            "Write a Nightly Read based on this idea: ${topic.trim()}"
        }
        return callJsonCompletion(sys, prompt).mapCatching { obj ->
            val cat = obj.optString("category").trim().let { c ->
                allowed.firstOrNull { it.equals(c, ignoreCase = true) } ?: allowed.first()
            }
            AiStoryDraft(
                title = obj.optString("title").trim().take(120),
                subtitle = obj.optString("subtitle").trim().take(240),
                body = obj.optString("body").trim().take(6000),
                category = cat,
                readMinutes = obj.optInt("readMinutes", 3).coerceIn(1, 20),
            )
        }
    }

    suspend fun generateEventDraft(topic: String): Result<AiEventDraft> {
        val sys = """
            You design friendly, calm community events for the Smilesleep Chat Arena.
            Reply ONLY with a single raw JSON object (no markdown fences) matching:
            {"title":"...","subtitle":"...","category":"one of ${ARENA_EVENT_CATEGORIES.joinToString(", ")}","rewardLabel":"+50 XP"}
            Keep title under 48 chars, subtitle 1-2 inspiring sentences under 180 chars, and rewardLabel short like "+40 XP".
        """.trimIndent()
        val prompt = if (topic.isBlank()) {
            "Create a calming community sleep challenge event for this week."
        } else {
            "Create a Chat Arena event banner based on this idea: ${topic.trim()}"
        }
        return callJsonCompletion(sys, prompt).mapCatching { obj ->
            val cat = obj.optString("category").trim().let { c ->
                ARENA_EVENT_CATEGORIES.firstOrNull { it.equals(c, ignoreCase = true) } ?: ARENA_EVENT_CATEGORIES.first()
            }
            AiEventDraft(
                title = obj.optString("title").trim().take(120),
                subtitle = obj.optString("subtitle").trim().take(260),
                category = cat,
                rewardLabel = obj.optString("rewardLabel", "+50 XP").trim().take(40).ifBlank { "+50 XP" },
            )
        }
    }

    suspend fun reviewUserStory(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        tags: List<String>,
    ): Result<StoryModerationResult> {
        val sys = """
            You are a quiet content quality & safety reviewer for the Smilesleep Nightly Reads library.
            Decide whether this user-submitted story should be published publicly.
            Approve if it is safe, respectful, calm, sleep/mindfulness/reflection/spiritual/wellness appropriate, readable, and has meaningful value (no spam, gibberish, hate, violence, adult/NSFW content, self-harm, scams, or low-effort one-liners).
            Reply ONLY with a single raw JSON object (no markdown fences):
            {"approved":true,"reason":"Short clear explanation (1 sentence, friendly tone)."}
        """.trimIndent()
        val prompt = """
            Title: $title
            Subtitle: $subtitle
            Category: $category
            Tags: ${tags.joinToString(", ")}
            Body:
            ${body.take(4000)}
        """.trimIndent()
        return callJsonCompletion(sys, prompt).mapCatching { obj ->
            val approved = obj.optBoolean("approved", false)
            val reason = obj.optString("reason").trim().take(240).ifBlank {
                if (approved) "Your story meets Smilesleep Nightly Reads quality guidelines."
                else "Please add more calm, meaningful detail and try submitting again."
            }
            StoryModerationResult(approved = approved, reason = reason)
        }
    }

    suspend fun generateDreamQuizSet(seedHint: String = ""): Result<List<DreamQuizQuestion>> {
        val sys = """
            You are a creative quiz master for a calm sleep & wellness mobile game called Dream Guard.
            Generate EXACTLY 20 completely unique, varied, engaging multiple-choice trivia questions covering sleep science, astronomy, nature, world geography, history, literature, mindfulness, and fun general knowledge.
            Every question must have EXACTLY 4 distinct short options (1-5 words each), a valid correctIndex (0, 1, 2, or 3), and a brief explanation (under 14 words).
            Reply ONLY with a single raw JSON object (no markdown fences) matching:
            {"questions":[{"question":"...","options":["A","B","C","D"],"correctIndex":0,"explanation":"Short fact"}]}
        """.trimIndent()
        val nonce = System.currentTimeMillis() % 100000
        val prompt = "Create a fresh set of 20 completely different quiz questions (batch #$nonce ${seedHint.trim()})."
        return callJsonCompletion(
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 4096,
            forceJsonObject = true,
        ).mapCatching { obj ->
            val arr = obj.optJSONArray("questions") ?: throw IllegalStateException("AI did not return quiz questions.")
            val list = mutableListOf<DreamQuizQuestion>()
            for (i in 0 until arr.length()) {
                val q = arr.optJSONObject(i) ?: continue
                val text = q.optString("question").trim()
                val optsArr = q.optJSONArray("options") ?: continue
                val opts = buildList {
                    for (j in 0 until optsArr.length()) {
                        val o = optsArr.optString(j).trim()
                        if (o.isNotEmpty()) add(o)
                    }
                }
                if (text.isNotEmpty() && opts.size >= 4) {
                    val idx = q.optInt("correctIndex", 0).coerceIn(0, 3)
                    list += DreamQuizQuestion(
                        question = text,
                        options = opts.take(4),
                        correctIndex = idx,
                        explanation = q.optString("explanation").trim(),
                    )
                }
            }
            if (list.size < 5) throw IllegalStateException("Not enough quiz questions generated.")
            list.take(20)
        }
    }

    suspend fun generateReleaseNotesDraft(
        versionTag: String,
        rawCommitOrReleaseNotes: String,
    ): Result<Triple<String, String, String>> {
        val sys = """
            You write warm, crystal-clear, everyday user-facing release notes for the Smilesleep app — like Apple App Store or Google Play "What's New" notes.
            STRICT RULES:
            - NEVER copy commit prefixes like "feat:", "fix:", "chore:", "refactor:", "ci:", or "perf:".
            - NEVER mention GitHub, GitHub Actions, workflows, Gradle, APKs, pipelines, code, APIs, databases, commit hashes, or technical jargon.
            - NEVER include secrets, keys, tokens, emails, file paths, or URLs.
            - Write strictly about the real-life benefit the user will experience (e.g., "Smoother sleep sounds, louder and clearer alarms, and a steadier chat experience.").
            Reply ONLY with a single raw JSON object (no markdown fences) matching:
            {"title":"Warm, simple headline (under 48 chars)","description":"3-4 short plain-English bullet points starting with • ","notices":"Optional short user tip only if truly needed, otherwise empty string"}
        """.trimIndent()
        val prompt = """
            Version: $versionTag
            Raw notes / recent changes (summarize safely for end users):
            ${rawCommitOrReleaseNotes.ifBlank { "General performance improvements, smoother experience, and bug fixes." }.take(2200)}
        """.trimIndent()
        return callJsonCompletion(
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 700,
            forceJsonObject = true,
        ).mapCatching { obj ->
            Triple(
                obj.optString("title").trim(),
                obj.optString("description").trim(),
                obj.optString("notices").trim(),
            )
        }
    }

    suspend fun generatePlainSupportReply(
        systemPrompt: String,
        userPrompt: String,
    ): Result<String> {
        val sys = """
            $systemPrompt
            Reply ONLY with a single raw JSON object (no markdown fences) matching:
            {"reply":"Your concise serious response here"}
        """.trimIndent()
        return callJsonCompletion(
            systemPrompt = sys,
            userPrompt = userPrompt,
            maxTokens = 260,
            forceJsonObject = true,
        ).mapCatching { obj ->
            val txt = obj.optString("reply").trim()
            if (txt.isBlank()) throw IllegalStateException("Empty reply from Robo.")
            txt
        }
    }

    suspend fun recommendSmartControl(
        query: String,
        catalogDescription: String,
    ): Result<Pair<String, String>> {
        val sys = """
            You are the built-in Smart Controls assistant inside Smilesleep.
            Given a user's request and the list of available system utility controls (each with an exact id), choose the single best matching control id and explain in 1-2 short plain-English sentences how to use it.
            If no control closely matches, return controlId as empty string and briefly suggest submitting it using the 3-dot menu -> "Recommend a Utility".
            Reply ONLY with a single raw JSON object (no markdown fences) matching:
            {"controlId":"exact_id_or_empty","explanation":"Short helpful explanation here"}
        """.trimIndent()
        val prompt = """
            User request: "$query"
            Available controls:
            $catalogDescription
        """.trimIndent()
        return callJsonCompletion(
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 220,
            forceJsonObject = true,
        ).mapCatching { obj ->
            val id = obj.optString("controlId").trim()
            val explanation = obj.optString("explanation").trim()
            if (explanation.isBlank()) throw IllegalStateException("AI returned an empty answer.")
            id to explanation
        }
    }

    suspend fun generateCountryCities(
        countryName: String,
        countryCode: String,
    ): Result<List<com.example.data.CitySpec>> {
        val cleanName = countryName.trim().ifBlank { countryCode.uppercase() }
        val cleanCode = countryCode.trim().uppercase().take(8).ifBlank { "US" }
        val sys = """
            You are a precise geographic atlas assistant for a city-travel feature.
            For the country "$cleanName" ($cleanCode), return its real capital city FIRST (with "isCapital": true), followed by 7 major real cities spread across the country (with "isCapital": false).
            Every city MUST have accurate WGS84 latitude ("lat": -90..90), longitude ("lon": -180..180), and a calm 1-line "tagline" (under 64 chars).
            Reply ONLY with a single raw JSON object (no markdown fences) matching:
            {"cities":[{"name":"City Name","lat":0.0,"lon":0.0,"isCapital":true,"tagline":"Short atmospheric description"}]}
        """.trimIndent()
        val prompt = "List the capital first and 7 major real cities in $cleanName ($cleanCode) with accurate coordinates."
        return callJsonCompletion(
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 1400,
            forceJsonObject = true,
        ).mapCatching { obj ->
            val arr = obj.optJSONArray("cities")
                ?: throw IllegalStateException("Could not load cities for $cleanName.")
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val name = item.optString("name").trim().take(60)
                    val lat = item.optDouble("lat", Double.NaN)
                    val lon = item.optDouble("lon", Double.NaN)
                    if (name.isBlank() || lat.isNaN() || lon.isNaN()) continue
                    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
                    add(
                        com.example.data.CitySpec(
                            name = name,
                            countryCode = cleanCode,
                            lat = lat,
                            lon = lon,
                            isCapital = item.optBoolean("isCapital", i == 0),
                            tagline = item.optString("tagline", "").trim().take(90),
                        ),
                    )
                }
            }.distinctBy { it.name.lowercase() }
            if (parsed.size < 2) {
                throw IllegalStateException("Could not resolve enough cities for $cleanName.")
            }
            val capitals = parsed.filter { it.isCapital }
            val others = parsed.filterNot { it.isCapital }
            (capitals + others).ifEmpty { parsed }
        }
    }
}
