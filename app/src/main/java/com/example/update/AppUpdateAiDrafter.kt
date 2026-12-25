package com.example.update

import com.example.data.ai.GroqAiAgentService

/**
 * Generates crisp, official, secret-free title, description, and notices for an app update.
 * Reuses the app's existing Groq integration when configured, and falls back gracefully
 * to a clean deterministic formatter if AI is unavailable or offline.
 */
object AppUpdateAiDrafter {
    private val commitPrefixRegex = Regex(
        """^(feat|fix|chore|ci|docs|style|refactor|perf|test|build|revert)(\([^)]*\))?!?:\s*""",
        RegexOption.IGNORE_CASE,
    )
    private val jargonLineRegex = Regex(
        """(?i)(github\s*action|workflow|ci/cd|gradle|assembledebug|keystore|sha-?256|raw\s+apk|without\s+unzipping|tap\s+the\s+\.apk|merge\s+pull\s+request|automated\s+build|build\s+succeeded|commit\s+[0-9a-f]{7,}|runner|pipeline|yaml|\.yml)""",
    )
    private val prOrHashRegex = Regex("""\s*(\(#\d+\)|\[[0-9a-f]{6,}\]|\b[0-9a-f]{7,40}\b)""")

    suspend fun draftReleaseNotes(
        groq: GroqAiAgentService,
        releaseTag: String,
        rawNotes: String,
    ): AppUpdateDraft {
        val cleanTag = VersionHelper.normalizeTag(releaseTag).ifBlank { "New Version" }
        val sanitizedSource = scrubTechnicalJargon(ReleaseTextSanitizer.sanitize(rawNotes, maxLen = 2500))

        if (groq.isConfigured) {
            val aiRes = groq.generateReleaseNotesDraft(
                versionTag = cleanTag,
                rawCommitOrReleaseNotes = sanitizedSource,
            )
            if (aiRes.isSuccess) {
                val (rawTitle, rawDesc, rawNotices) = aiRes.getOrThrow()
                val safeTitle = cleanSingleLine(ReleaseTextSanitizer.sanitize(rawTitle, 90))
                    .ifBlank { "Smoother Smilesleep $cleanTag" }
                val safeDesc = cleanUserBullets(ReleaseTextSanitizer.sanitize(rawDesc, 1400))
                    .ifBlank { defaultDescription(cleanTag, sanitizedSource) }
                val safeNotices = scrubTechnicalJargon(ReleaseTextSanitizer.sanitize(rawNotices, 420))
                return AppUpdateDraft(
                    title = safeTitle,
                    description = safeDesc,
                    notices = safeNotices,
                    usedAi = true,
                )
            }
        }

        return AppUpdateDraft(
            title = "Smilesleep $cleanTag is ready",
            description = defaultDescription(cleanTag, sanitizedSource),
            notices = "",
            usedAi = false,
        )
    }

    private fun cleanSingleLine(line: String): String =
        line.replace(commitPrefixRegex, "")
            .replace(prOrHashRegex, "")
            .replace(Regex("""^[•\-*]+\s*"""), "")
            .trim()
            .let { if (it.isNotEmpty() && jargonLineRegex.containsMatchIn(it)) "" else it }
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    private fun cleanUserBullets(raw: String): String {
        val lines = raw.lines()
            .map { cleanSingleLine(it) }
            .filter { it.length >= 10 && !jargonLineRegex.containsMatchIn(it) }
            .distinct()
            .take(5)
        return lines.joinToString("\n") { "• $it" }
    }

    private fun scrubTechnicalJargon(raw: String): String {
        return raw.lines()
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
            .filter { it.isNotBlank() && !jargonLineRegex.containsMatchIn(it) }
            .map { cleanSingleLine(it) }
            .filter { it.length >= 6 }
            .distinct()
            .take(8)
            .joinToString("\n")
    }

    private fun defaultDescription(tag: String, sanitizedSource: String): String {
        val usefulLines = sanitizedSource.lines()
            .map { cleanSingleLine(it) }
            .filter { it.length >= 10 && !jargonLineRegex.containsMatchIn(it) }
            .take(4)

        return if (usefulLines.isNotEmpty()) {
            usefulLines.joinToString("\n") { "• $it" }
        } else {
            "• Smoother performance and faster responsiveness throughout Smilesleep.\n• Refined alarms, reminders, and sleep sound controls.\n• General reliability and visual polish improvements for $tag."
        }
    }
}
