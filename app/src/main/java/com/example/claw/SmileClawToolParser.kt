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
)

object SmileClawToolParser {
    private val TOOL_BLOCK_REGEX = Regex("""\{[\s\S]*?"tool"[\s\S]*?\}""")
    private val FENCED_TOOL_JSON_REGEX = Regex("""```(?:json)?\s*(\{[\s\S]*?"tool"[\s\S]*?\})\s*```""", RegexOption.IGNORE_CASE)

    fun buildSystemPrompt(
        memories: List<SmileClawMemoryEntity>,
        thinkEnabled: Boolean,
    ): String {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val sb = StringBuilder()
        sb.appendLine("You are Smile Claw, a fast, helpful, offline personal AI agent.")
        sb.appendLine("Respond in the same language as the user (Arabic or English). Support clean Markdown lists and bold headings.")
        sb.appendLine("Current local date/time: $nowIso.")
        if (thinkEnabled) {
            sb.appendLine("Think carefully step-by-step inside <think>...</think> tags before giving your final answer.")
        } else {
            sb.appendLine("Answer directly and concisely without <think> tags.")
        }
        sb.appendLine()
        sb.appendLine("Offline Agent Tools — ONLY when the user explicitly asks to schedule a task/reminder, save a note, or remember a fact, append a strict JSON command block at the very end of your reply:")
        sb.appendLine("""1. Schedule Task: {"tool": "schedule_task", "title": "...", "datetime": "ISO-8601", "prompt": "..."}""")
        sb.appendLine("""2. Add Note: {"tool": "add_note", "title": "...", "content": "..."}""")
        sb.appendLine("""3. Save Memory: {"tool": "save_memory", "fact": "..."}""")
        if (memories.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Persistent User Memory (facts remembered from previous chats):")
            memories.takeLast(25).forEach { m ->
                sb.appendLine("- ${m.fact}")
            }
        }
        return sb.toString().trim()
    }

    /**
     * Splits live streaming text into <think> reasoning and visible answer tokens cleanly.
     */
    fun splitLiveThinking(rawText: String, thinkModeEnabled: Boolean): LiveStreamSections {
        val startIdx = rawText.indexOf("<think>", ignoreCase = true)
        if (startIdx >= 0) {
            val afterStart = startIdx + "<think>".length
            val endIdx = rawText.indexOf("</think>", startIndex = afterStart, ignoreCase = true)
            return if (endIdx >= 0) {
                val thinking = rawText.substring(afterStart, endIdx).trim()
                val before = rawText.substring(0, startIdx).trim()
                val after = rawText.substring(endIdx + "</think>".length).trim()
                val answer = listOf(before, after).filter { it.isNotEmpty() }.joinToString("\n\n")
                LiveStreamSections(
                    reasoning = thinking,
                    answer = answer,
                    isThinkingOpen = false,
                )
            } else {
                val thinking = rawText.substring(afterStart).trimStart()
                val before = rawText.substring(0, startIdx).trim()
                LiveStreamSections(
                    reasoning = thinking,
                    answer = before,
                    isThinkingOpen = true,
                )
            }
        }
        val closeOnlyIdx = rawText.indexOf("</think>", ignoreCase = true)
        if (closeOnlyIdx >= 0) {
            val thinking = rawText.substring(0, closeOnlyIdx).trim()
            val after = rawText.substring(closeOnlyIdx + "</think>".length).trim()
            return LiveStreamSections(reasoning = thinking, answer = after, isThinkingOpen = false)
        }
        return LiveStreamSections(
            reasoning = "",
            answer = rawText,
            isThinkingOpen = false,
        )
    }

    /**
     * Parses completed assistant output, separating <think> reasoning and defensively extracting
     * structured JSON tool blocks inside try/catch without crashing on malformed output.
     */
    fun parseCompletedResponse(rawText: String, thinkModeEnabled: Boolean): ParsedAssistantResponse {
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

        val finalAnswer = cleanedAnswer
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
            .ifBlank {
                if (extracted.isNotEmpty()) defaultSummaryForCommands(extracted) else rawText.trim()
            }

        return ParsedAssistantResponse(
            reasoning = split.reasoning.takeIf { it.isNotBlank() },
            visibleAnswer = finalAnswer,
            commands = extracted,
        )
    }

    private fun tryParseToolJson(rawJson: String): SmileClawToolCommand? {
        return try {
            val obj = JSONObject(rawJson.trim())
            when (obj.optString("tool").trim().lowercase(Locale.US)) {
                "schedule_task" -> {
                    val title = obj.optString("title").trim().ifBlank { "Scheduled Task" }
                    val isoDatetime = obj.optString("datetime").trim()
                    val prompt = obj.optString("prompt").trim().ifBlank { title }
                    val scheduledMs = parseIso8601ToMillis(isoDatetime)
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
                is SmileClawToolCommand.ScheduleTask -> "Scheduled \"${cmd.title}\"."
                is SmileClawToolCommand.AddNote -> "Saved note \"${cmd.title}\"."
                is SmileClawToolCommand.SaveMemory -> "Saved to memory: ${cmd.fact}"
            }
        }

    fun parseIso8601ToMillis(raw: String): Long {
        val now = System.currentTimeMillis()
        if (raw.isBlank()) return now + 60_000L
        val cleaned = raw.trim()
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
        return now + 15 * 60_000L
    }

    fun formatIso8601(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date(ms))

    fun formatFriendlyTime(ms: Long): String =
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(ms))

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
