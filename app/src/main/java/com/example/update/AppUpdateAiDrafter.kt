package com.example.update

import com.example.data.ai.GroqAiAgentService

/**
 * Generates crisp, official, secret-free title, description, and notices for an app update.
 * Reuses the app's existing Groq integration when configured, and falls back gracefully
 * to a clean deterministic formatter if AI is unavailable or offline.
 */
object AppUpdateAiDrafter {
    suspend fun draftReleaseNotes(
        groq: GroqAiAgentService,
        releaseTag: String,
        rawNotes: String,
    ): AppUpdateDraft {
        val cleanTag = VersionHelper.normalizeTag(releaseTag).ifBlank { "New Version" }
        val sanitizedSource = ReleaseTextSanitizer.sanitize(rawNotes, maxLen = 2500)

        if (groq.isConfigured) {
            val aiRes = groq.generateReleaseNotesDraft(
                versionTag = cleanTag,
                rawCommitOrReleaseNotes = sanitizedSource,
            )
            if (aiRes.isSuccess) {
                val (rawTitle, rawDesc, rawNotices) = aiRes.getOrThrow()
                val safeTitle = ReleaseTextSanitizer.sanitize(rawTitle, 110)
                    .ifBlank { "Smilesleep $cleanTag Update" }
                val safeDesc = ReleaseTextSanitizer.sanitize(rawDesc, 1600)
                    .ifBlank { defaultDescription(cleanTag, sanitizedSource) }
                val safeNotices = ReleaseTextSanitizer.sanitize(rawNotices, 600)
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

    private fun defaultDescription(tag: String, sanitizedSource: String): String {
        val usefulLines = sanitizedSource.lines()
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .filter { line ->
                line.length >= 6 &&
                    !line.contains("raw APK", ignoreCase = true) &&
                    !line.contains("without unzipping", ignoreCase = true) &&
                    !line.contains("tap the .apk", ignoreCase = true)
            }
            .take(5)

        return if (usefulLines.isNotEmpty()) {
            usefulLines.joinToString("\n") { "• $it" }
        } else {
            "Smilesleep $tag brings stability refinements, smoother animations, and performance improvements for a calmer sleep experience."
        }
    }
}
