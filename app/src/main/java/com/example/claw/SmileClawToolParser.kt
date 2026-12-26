package com.example.claw

import com.example.data.SmileClawMemoryEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

sealed interface SmileClawToolCommand {
    data class ScheduleTask(
        val title: String,
        val isoDatetime: String,
        val scheduledAtMs: Long,
        val prompt: String,
    ) : SmileClawToolCommand

    data class AddNote(
        val title: String,
        val content: String,
    ) : SmileClawToolCommand

    data class SaveMemory(
        val fact: String,
    ) : SmileClawToolCommand
}

data class ToolConfirmationBadge(
    val type: String, // schedule_task, add_note, save_memory
    val label: String,
)

data class ParsedAssistantResponse(
    val reasoning: String?,
    val visibleAnswer: String,
    val commands: List<SmileClawToolCommand>,
)

data class LiveStreamSections(
    val reasoning: String,
    val answer: String,
    val isThinkingOpen: Boolean,
    val isSkippingHiddenThinking: Boolean = false,
)

object SmileClawToolParser {
    private val TOOL_BLOCK_REGEX = Regex("""\{[\s\S]*?"tool"[\s\S]*?\}""")
    private val FENCED_TOOL_JSON_REGEX = Regex("""```(?:json)?\s*(\{[\s\S]*?"tool"[\s\S]*?\})\s*```""", RegexOption.IGNORE_CASE)

    fun buildSystemPrompt(
        memories: List<SmileClawMemoryEntity>,
        thinkEnabled: Boolean,
    ): String {
        val nowMs = System.currentTimeMillis()
        val nowIso = formatIso8601(nowMs)
        val inOneMinIso = formatIso8601(nowMs + 60_000L)
        val sb = StringBuilder()
        sb.appendLine("You are Smile Claw, a fast, helpful personal AI agent.")
        sb.appendLine("Reply in the same language as the user. Use clean Markdown.")
        sb.appendLine("Current local time: $nowIso.")
        if (thinkEnabled) {
            sb.appendLine("Think step-by-step inside <think>...</think> tags before giving your final answer.")
        } else {
            sb.appendLine("CRITICAL: Answer directly and concisely. DO NOT think step-by-step and DO NOT output <think> or </think> tags.")
        }
        sb.appendLine("Tools (ONLY append one strict JSON block at the end when explicitly asked):")
        sb.appendLine("""- Schedule: {"tool":"schedule_task","title":"...","delay_seconds":60,"datetime":"$inOneMinIso","prompt":"..."}""")
        sb.appendLine("""- Note: {"tool":"add_note","title":"...","content":"..."}""")
        sb.appendLine("""- Memory: {"tool":"save_memory","fact":"..."}""")
        sb.appendLine("Use delay_seconds for relative reminders (e.g. after 1 minute => 60, in 5 minutes => 300, in 1 hour => 3600).")
        if (memories.isNotEmpty()) {
            sb.appendLine("User memory:")
            memories.takeLast(15).forEach { m ->
                sb.appendLine("- ${m.fact}")
            }
        }
        return sb.toString().trim()
    }

    /**
     * Splits live streaming text into <think> reasoning and visible answer tokens cleanly.
     * When thinkModeEnabled is FALSE, any <think>...</think> block emitted by a model is
     * strictly suppressed so the user never sees thinking output.
     */
    fun splitLiveThinking(rawText: String, thinkModeEnabled: Boolean): LiveStreamSections {
        val startIdx = rawText.indexOf("<think>", ignoreCase = true)
        if (startIdx >= 0) {
            val afterStart = startIdx + "<think>".length
            val endIdx = rawText.indexOf("</think>", startIndex = afterStart, ignoreCase = true)
            return if (endIdx >= 0) {
                val thinking = if (thinkModeEnabled) rawText.substring(afterStart, endIdx).trim() else ""
                val before = rawText.substring(0, startIdx).trim()
                val after = rawText.substring(endIdx + "</think>".length).trim()
                val answer = listOf(before, after).filter { it.isNotEmpty() }.joinToString("\n\n")
                LiveStreamSections(
                    reasoning = thinking,
                    answer = answer,
                    isThinkingOpen = false,
                    isSkippingHiddenThinking = false,
                )
            } else {
                val before = rawText.substring(0, startIdx).trim()
                if (thinkModeEnabled) {
                    val thinking = rawText.substring(afterStart).trimStart()
                    LiveStreamSections(
                        reasoning = thinking,
                        answer = before,
                        isThinkingOpen = true,
                        isSkippingHiddenThinking = false,
                    )
                } else {
                    LiveStreamSections(
                        reasoning = "",
                        answer = before,
                        isThinkingOpen = false,
                        isSkippingHiddenThinking = true,
                    )
                }
            }
        }

        val closeOnlyIdx = rawText.indexOf("</think>", ignoreCase = true)
        if (closeOnlyIdx >= 0) {
            val thinking = if (thinkModeEnabled) rawText.substring(0, closeOnlyIdx).trim() else ""
            val after = rawText.substring(closeOnlyIdx + "</think>".length).trim()
            return LiveStreamSections(
                reasoning = thinking,
                answer = after,
                isThinkingOpen = false,
                isSkippingHiddenThinking = false,
            )
        }

        // Handle partial opening tag while streaming (e.g., "<thi")
        val strippedPartialTag = stripTrailingPartialThinkTag(rawText)
        return LiveStreamSections(
            reasoning = "",
            answer = strippedPartialTag,
            isThinkingOpen = false,
            isSkippingHiddenThinking = false,
        )
    }

    private fun stripTrailingPartialThinkTag(text: String): String {
        val candidates = listOf("<think>", "</think>")
        val lastLt = text.lastIndexOf('<')
        if (lastLt >= 0 && text.length - lastLt <= 8) {
            val suffix = text.substring(lastLt).lowercase(Locale.US)
            if (candidates.any { it.startsWith(suffix) && suffix != it }) {
                return text.substring(0, lastLt)
            }
        }
        return text
    }

    /**
     * Parses completed assistant output, separating (or stripping when Think is OFF) <think>
     * reasoning and defensively extracting structured JSON tool blocks without crashing.
     */
    fun parseCompletedResponse(
        rawText: String,
        thinkModeEnabled: Boolean,
        explicitReasoning: String? = null,
    ): ParsedAssistantResponse {
        val split = splitLiveThinking(rawText, thinkModeEnabled)
        var cleanedAnswer = split.answer
        val extracted = mutableListOf<SmileClawToolCommand>()

        try {
            val fencedMatches = FENCED_TOOL_JSON_REGEX.findAll(cleanedAnswer).toList()
            fencedMatches.forEach { match ->
                val jsonCandidate = match.groupValues.getOrNull(1).orEmpty()
                val cmd = tryParseToolJson(jsonCandidate)
                if (cmd != null) {
                    extracted += cmd
                    cleanedAnswer = cleanedAnswer.replace(match.value, "").trim()
                }
            }

            val rawMatches = TOOL_BLOCK_REGEX.findAll(cleanedAnswer).toList()
            rawMatches.forEach { match ->
                val cmd = tryParseToolJson(match.value)
                if (cmd != null) {
                    extracted += cmd
                    cleanedAnswer = cleanedAnswer.replace(match.value, "").trim()
                }
            }
        } catch (_: Throwable) {
            // Leave text untouched if extraction encounters malformed model output
        }

        // Remove any lingering think tags defensively when Think mode is OFF
        if (!thinkModeEnabled) {
            cleanedAnswer = cleanedAnswer
                .replace(Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""</?think>""", RegexOption.IGNORE_CASE), "")
                .trim()
        }

        val finalAnswer = cleanedAnswer
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
            .ifBlank {
                if (extracted.isNotEmpty()) defaultSummaryForCommands(extracted) else rawText.trim()
            }

        val resolvedReasoning = if (thinkModeEnabled) {
            listOfNotNull(
                explicitReasoning?.trim()?.takeIf { it.isNotBlank() },
                split.reasoning.trim().takeIf { it.isNotBlank() },
            ).distinct().joinToString("\n\n").takeIf { it.isNotBlank() }
        } else {
            null
        }

        return ParsedAssistantResponse(
            reasoning = resolvedReasoning,
            visibleAnswer = finalAnswer,
            commands = extracted,
        )
    }

    /**
     * Reliable fallback for relative reminder requests like "remind me after 1 minute to ..."
     * when a lightweight offline model responds conversationally without emitting JSON.
     */
    fun extractFallbackScheduleFromUserPrompt(userPrompt: String): SmileClawToolCommand.ScheduleTask? {
        val lower = userPrompt.lowercase(Locale.US)
        val hasReminderIntent = listOf(
            "remind me", "set a reminder", "set reminder", "schedule", "notify me", "alert me",
            "timer for", "wake me",
        ).any { lower.contains(it) }
        if (!hasReminderIntent) return null

        val delaySeconds = parseRelativeDelaySeconds(lower) ?: return null
        val triggerMs = System.currentTimeMillis() + (delaySeconds * 1000L).coerceAtLeast(10_000L)

        // Extract clean subject after "to ..." or "about ..." or "for ..."
        val subjectMatch = Regex(
            """(?:to|about)\s+(.+?)(?:\s+(?:in|after)\s+\d+|\s*[.!?]*$)""",
            RegexOption.IGNORE_CASE,
        ).find(userPrompt)
        val afterTimeSubject = Regex(
            """(?:in|after)\s+\d+\s*(?:seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h)\s+(?:to|about|that)?\s*(.+?)[.!?]*$""",
            RegexOption.IGNORE_CASE,
        ).find(userPrompt)

        val rawTitle = afterTimeSubject?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.length >= 2 }
            ?: subjectMatch?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.length >= 2 }
            ?: userPrompt.trim().take(60)

        val cleanTitle = rawTitle.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }.take(80)

        return SmileClawToolCommand.ScheduleTask(
            title = cleanTitle,
            isoDatetime = formatIso8601(triggerMs),
            scheduledAtMs = triggerMs,
            prompt = cleanTitle,
        )
    }

    fun parseRelativeDelaySeconds(rawText: String): Long? {
        val lower = rawText.lowercase(Locale.US)
        val match = Regex(
            """\b(?:in|after|for)\s+(an?|one|\d+)\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)\b""",
        ).find(lower) ?: return null
        val qtyToken = match.groupValues[1]
        val qty = when (qtyToken) {
            "a", "an", "one" -> 1L
            else -> qtyToken.toLongOrNull() ?: return null
        }
        if (qty <= 0L) return null
        val unit = match.groupValues[2]
        return when {
            unit.startsWith("sec") -> qty.coerceAtMost(86_400L)
            unit.startsWith("min") -> (qty * 60L).coerceAtMost(7L * 86_400L)
            unit.startsWith("hour") || unit.startsWith("hr") -> (qty * 3600L).coerceAtMost(30L * 86_400L)
            else -> null
        }
    }

    private fun tryParseToolJson(rawJson: String): SmileClawToolCommand? {
        return try {
            val obj = JSONObject(rawJson.trim())
            when (obj.optString("tool").trim().lowercase(Locale.US)) {
                "schedule_task" -> {
                    val title = obj.optString("title").trim().ifBlank { "Scheduled Reminder" }
                    val isoDatetime = obj.optString("datetime").trim()
                    val prompt = obj.optString("prompt").trim().ifBlank { title }
                    val delaySeconds = if (obj.has("delay_seconds")) {
                        obj.optLong("delay_seconds", -1L).takeIf { it > 0L }
                    } else if (obj.has("delay_minutes")) {
                        obj.optLong("delay_minutes", -1L).takeIf { it > 0L }?.times(60L)
                    } else null

                    val scheduledMs = if (delaySeconds != null) {
                        System.currentTimeMillis() + (delaySeconds * 1000L).coerceAtLeast(10_000L)
                    } else {
                        parseIso8601ToMillis(isoDatetime)
                    }
                    SmileClawToolCommand.ScheduleTask(
                        title = title,
                        isoDatetime = isoDatetime.ifBlank { formatIso8601(scheduledMs) },
                        scheduledAtMs = scheduledMs,
                        prompt = prompt,
                    )
                }

                "add_note" -> {
                    val title = obj.optString("title").trim().ifBlank { "Quick Note" }
                    val content = obj.optString("content").trim()
                    if (content.isBlank() && title == "Quick Note") null
                    else SmileClawToolCommand.AddNote(title = title, content = content.ifBlank { title })
                }

                "save_memory" -> {
                    val fact = obj.optString("fact").trim()
                    if (fact.isBlank()) null else SmileClawToolCommand.SaveMemory(fact = fact)
                }

                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun defaultSummaryForCommands(commands: List<SmileClawToolCommand>): String =
        commands.joinToString("\n") { cmd ->
            when (cmd) {
                is SmileClawToolCommand.ScheduleTask ->
                    "Scheduled \"${cmd.title}\" for ${formatFriendlyTime(cmd.scheduledAtMs)}."
                is SmileClawToolCommand.AddNote -> "Saved note \"${cmd.title}\"."
                is SmileClawToolCommand.SaveMemory -> "Saved to memory: ${cmd.fact}"
            }
        }

    fun parseIso8601ToMillis(raw: String): Long {
        val now = System.currentTimeMillis()
        if (raw.isBlank()) return now + 60_000L
        val cleaned = raw.trim()

        // Check relative phrases first (e.g. "in 1 minute", "after 5 minutes")
        parseRelativeDelaySeconds(cleaned)?.let { secs ->
            return now + (secs * 1000L).coerceAtLeast(10_000L)
        }

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
        )
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    fmt.timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = fmt.parse(cleaned)
                if (parsed != null) {
                    return parsed.time.coerceAtLeast(now + 10_000L)
                }
            } catch (_: Throwable) {
            }
        }
        // Fallback: HH:mm today or tomorrow
        try {
            val timeMatch = Regex("""(\d{1,2}):(\d{2})""").find(cleaned)
            if (timeMatch != null) {
                val hour = timeMatch.groupValues[1].toInt().coerceIn(0, 23)
                val min = timeMatch.groupValues[2].toInt().coerceIn(0, 59)
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, min)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
                }
                return cal.timeInMillis
            }
        } catch (_: Throwable) {
        }
        return now + 60_000L
    }

    fun formatIso8601(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date(ms))

    fun formatFriendlyTime(ms: Long): String =
        SimpleDateFormat("MMM d, h:mm:ss a", Locale.getDefault()).format(Date(ms))

    fun encodeToolBadges(badges: List<ToolConfirmationBadge>): String? {
        if (badges.isEmpty()) return null
        val arr = JSONArray()
        badges.forEach { badge ->
            arr.put(
                JSONObject().apply {
                    put("type", badge.type)
                    put("label", badge.label)
                },
            )
        }
        return arr.toString()
    }

    fun decodeToolBadges(json: String?): List<ToolConfirmationBadge> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val label = obj.optString("label").trim()
                    if (label.isNotBlank()) {
                        add(
                            ToolConfirmationBadge(
                                type = obj.optString("type").trim(),
                                label = label,
                            ),
                        )
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
