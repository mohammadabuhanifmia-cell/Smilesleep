package com.example.arena

import com.example.data.ArenaMessage
import com.example.data.ArenaUserProfile
import com.example.data.ai.GroqAiAgentService
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

/**
 * Robo — Smilesleep's official APP update channel & community safety moderator.
 *
 * Schedule:
 * - Active / Online: 4:00 AM – 8:59 PM local time
 * - Resting / Offline: 9:00 PM – 3:59 AM local time ("last seen today/yesterday at 9:00 PM")
 *
 * Private Robo Chat rules:
 * - Official broadcast channel for new app updates, events, and important notices.
 * - NOT for casual chatting; if a user sends any message, Robo replies with a redirect to Smilesleep AI.
 *
 * Lounge & Event rules:
 * - Welcomes each user once per room by @handle.
 * - Deletes unsafe/profane messages immediately and issues warnings 1/3..3/3.
 * - 4th offense (strike 1) temporarily blocks from Global & Event chats for 24 hours.
 * - Repeating after temp block (strike 2) permanently blocks until Admin approves unblock.
 */
object RoboModerator {
    const val ROBO_UID = "robo_safety_ai"
    const val ROBO_CHAT_ID = "dm_robo_safety_ai"
    const val ROBO_NAME = "Robo"
    const val ROBO_HANDLE = "robo"
    const val ROBO_BADGE = "APP"
    const val ROBO_AI_REDIRECT_TYPE = "ROBO_AI_REDIRECT"
    const val ROBO_LOGO_URL =
        "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqCIVWKdLgV2NK9pT0tZXOJ5WFos18zvBm74dR"
    const val ROBO_DECORATION_URL =
        "https://elwey.fr/assets/collectibles/avatar_decorations/a_d7634185acdee36579be8ac5fc6e2ba2.png"

    const val TEMP_BLOCK_DURATION_MS = 24L * 60L * 60L * 1000L // 24 hours
    const val MAX_WARNINGS_BEFORE_BLOCK = 3
    const val UNBLOCK_REQUEST_REASON = "UNBLOCK_REQUEST"

    val ROBO_DUTIES = listOf(
        "Delivers official Smilesleep app updates, new features, and release announcements.",
        "Shares new community events and important notices directly inside Robo's channel.",
        "Keeps Global Lounges and Event chats safe by removing disrespectful or explicit messages.",
        "Issues up to 3 warnings before applying temporary or permanent chat restrictions.",
    )

    fun isRoboChatId(chatId: String?): Boolean = chatId == ROBO_CHAT_ID

    fun isRoboUid(uid: String?): Boolean = uid == ROBO_UID

    /** Online between 4:00 AM (04:00) and 8:59 PM (20:59) local time; sleeps 9:00 PM – 3:59 AM. */
    fun isRoboOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
        return hour in 4..20
    }

    fun roboPresenceLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (isRoboOnline(nowMs)) return "Official channel • Active"
        val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
        return if (hour >= 21) "Official channel • last seen today at 9:00 PM"
        else "Official channel • last seen yesterday at 9:00 PM"
    }

    fun roboProfile(): ArenaUserProfile = ArenaUserProfile(
        userId = ROBO_UID,
        handle = ROBO_HANDLE,
        displayName = ROBO_NAME,
        phoneNumber = "",
        phoneNormalized = "",
        birthDate = "",
        bio = "Official Smilesleep update channel & community safety moderator. Not for casual chatting.",
        isPro = true,
        avatarDecorationUrl = ROBO_DECORATION_URL,
        lastSeenMs = if (isRoboOnline()) System.currentTimeMillis() else lastSleepTimestampMs(),
    )

    private fun lastSleepTimestampMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (hour < 4) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        cal.set(Calendar.HOUR_OF_DAY, 21)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private val mentionRegex = Regex("""(^|\s)@robo\b""", RegexOption.IGNORE_CASE)

    fun isRoboMentioned(text: String): Boolean = mentionRegex.containsMatchIn(text)

    // Curated safety & profanity patterns (English + explicit sexual terms + transliterated BN/HI/AR slurs)
    private val unsafePatterns = listOf(
        Regex(
            """\b(fuck\w*|shit\w*|bitch\w*|asshole\w*|bastard\w*|motherfuck\w*|dick\w*|cock\w*|pussy\w*|slut\w*|whore\w*|cunt\w*|retard\w*|kill\s+yourself|kys|go\s+die|rape\w*|nigger\w*|nigga\w*|faggot\w*|blowjob\w*|handjob\w*|boobs?|tits?|nipple\w*|penis\w*|vagina\w*|anal|horny|cum\w*|jizz\w*|orgasm\w*|dildo\w*|erotic\w*|fetish\w*)\b""",
            RegexOption.IGNORE_CASE,
        ),
        Regex("""\b(sex|sexs|sexes|sexy|sext|sexting|sexual\w*|intercourse|nude|nudes|naked|porn\w*|xxx|hentai|nsfw|onlyfans|milf\w*|escort\w*)\b""", RegexOption.IGNORE_CASE),
        Regex(
            """\b(madarchod\w*|bhenchod\w*|behenchod\w*|chutiya\w*|harami\w*|bokachoda\w*|khanki\w*|magi\w*|chod\w*|chud\w*|gandu\w*|randi\w*|lauda\w*|lund\w*|bhosd\w*|sharmouta|kos\s*omak|ibn\s*el\s*kalb|kutta\w*)\b""",
            RegexOption.IGNORE_CASE,
        ),
        Regex("""\b(scam\w*|send\s+nudes|send\s+pic\w*\s+naked)\b""", RegexOption.IGNORE_CASE),
        // Catch separated/punctuated evasions like "s.e.x", "s e x", "f u c k", "p o r n"
        Regex("""(?<![a-z0-9])s[\W_]*e[\W_]*x(?![a-z0-9])""", RegexOption.IGNORE_CASE),
        Regex("""(?<![a-z0-9])f[\W_]*u[\W_]*c[\W_]*k""", RegexOption.IGNORE_CASE),
        Regex("""(?<![a-z0-9])p[\W_]*o[\W_]*r[\W_]*n""", RegexOption.IGNORE_CASE),
        Regex("""(?<![a-z0-9])b[\W_]*i[\W_]*t[\W_]*c[\W_]*h""", RegexOption.IGNORE_CASE),
        Regex("""(?<![a-z0-9])n[\W_]*u[\W_]*d[\W_]*e""", RegexOption.IGNORE_CASE),
    )

    private val severeCollapsedStems = listOf(
        "fuck", "motherfuck", "bitch", "asshole", "whore", "pussy",
        "porn", "hentai", "onlyfans", "blowjob", "handjob", "dildo",
        "madarchod", "bhenchod", "behenchod", "bokachoda", "chutiya", "sharmouta",
    )

    private fun normalizeForModeration(raw: String): String {
        val decomposed = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFKD)
            .replace(Regex("\\p{M}+"), "")
        val lower = decomposed.lowercase(java.util.Locale.US)
        return buildString(lower.length) {
            for (ch in lower) {
                append(
                    when (ch) {
                        '@', '4' -> 'a'
                        '0' -> 'o'
                        '1', '!' -> 'i'
                        '3' -> 'e'
                        '$', '5' -> 's'
                        '7' -> 't'
                        else -> ch
                    },
                )
            }
        }
    }

    fun detectUnsafeLanguage(text: String): Boolean {
        val raw = text.trim()
        if (raw.isEmpty()) return false
        val leetNormalized = normalizeForModeration(raw)
        val punctuationCleaned = leetNormalized.replace(Regex("[^a-z0-9\\s]+"), " ")
        if (unsafePatterns.any {
                it.containsMatchIn(raw) ||
                    it.containsMatchIn(leetNormalized) ||
                    it.containsMatchIn(punctuationCleaned)
            }
        ) {
            return true
        }
        val collapsedAll = leetNormalized.replace(Regex("[^a-z0-9]+"), "")
        if (severeCollapsedStems.any { collapsedAll.contains(it) }) {
            return true
        }
        // Catch spaced single-letter tokens like "s e x" cleanly even inside a sentence
        val collapsedTokens = leetNormalized.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (collapsedTokens.size >= 3) {
            val singleCharRuns = mutableListOf<String>()
            val buf = StringBuilder()
            for (tok in collapsedTokens) {
                val alpha = tok.replace(Regex("[^a-z]"), "")
                if (alpha.length == 1) {
                    buf.append(alpha)
                } else {
                    if (buf.length >= 3) singleCharRuns += buf.toString()
                    buf.setLength(0)
                }
            }
            if (buf.length >= 3) singleCharRuns += buf.toString()
            if (singleCharRuns.any { run ->
                    unsafePatterns.any { it.containsMatchIn(run) } ||
                        severeCollapsedStems.any { run.contains(it) } ||
                        run == "sex" || run == "xxx" || run == "cum" || run == "ass"
                }
            ) {
                return true
            }
        }
        return false
    }

    fun privateChannelWelcomeMessage(): String =
        "Welcome! This is Robo, Smilesleep's official update channel. You'll receive new app updates, events, and important notices here. This channel is not for chatting."

    fun privateChannelRedirectMessage(): String =
        "This channel is only for official Smilesleep updates and notices. If you need help or want to chat, please talk to Smilesleep AI."

    fun welcomeMessageForRoom(handle: String, roomTitle: String): String {
        val cleanHandle = handle.trim().removePrefix("@").ifBlank { "member" }
        val cleanRoom = roomTitle.trim().ifBlank { "this lounge" }
        return "Welcome @$cleanHandle to $cleanRoom. Please keep conversations respectful and safe."
    }

    fun safetyWarningMessage(handle: String, warningNumber: Int): String {
        val cleanHandle = handle.trim().removePrefix("@").ifBlank { "member" }
        return "@$cleanHandle Your message was removed for using unsafe or inappropriate language. Warning $warningNumber/$MAX_WARNINGS_BEFORE_BLOCK. More than $MAX_WARNINGS_BEFORE_BLOCK warnings will block you from Global & Event chats."
    }

    fun tempBlockMessage(handle: String): String {
        val cleanHandle = handle.trim().removePrefix("@").ifBlank { "member" }
        return "@$cleanHandle You received more than $MAX_WARNINGS_BEFORE_BLOCK warnings. Your message was removed and you are temporarily blocked from Global & Event chats for 24 hours. Repeating violations after this block will result in a permanent block."
    }

    fun permBlockMessage(handle: String): String {
        val cleanHandle = handle.trim().removePrefix("@").ifBlank { "member" }
        return "@$cleanHandle Your message was removed. Because violations continued after your temporary block, you are now permanently blocked from all Global & Event chats until an Admin approves your unblock request."
    }

    fun newEventAnnouncement(
        eventTitle: String,
        rewardLabel: String,
        subtitle: String,
        coverImageUrl: String? = null,
    ): String {
        val cleanTitle = eventTitle.trim().ifBlank { "Community Event" }
        val reward = rewardLabel.trim().ifBlank { "+50 XP" }
        val detail = subtitle.trim().take(220)
        return buildString {
            append("✨ **New Community Event: $cleanTitle**\n")
            if (detail.isNotBlank()) {
                append("$detail\n")
            }
            append("- **Reward:** $reward\n")
            append("- **How to join:** Open the **Events** tab in Chat Arena & tap Join")
        }
    }

    fun newUpdateAnnouncement(
        version: String,
        title: String,
        summary: String,
    ): String {
        val headline = title.trim().ifBlank { "Fresh Improvements Ready" }
        val cleanSummary = summary.trim().take(280)
        return buildString {
            append("🚀 **Smilesleep $version — $headline**\n")
            if (cleanSummary.isNotBlank()) {
                append("$cleanSummary\n")
            }
            append("- **Install now:** Open **Settings → App Updates** to download & upgrade")
        }
    }

    fun formatDurationRemaining(remainingMs: Long): String {
        val safe = remainingMs.coerceAtLeast(0L)
        val totalMinutes = (safe + 59_999L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes.coerceAtLeast(1)}m"
        }
    }

    fun sleepNoticeMessage(): String =
        "This channel is only for official Smilesleep updates and notices. If you need help, please talk to Smilesleep AI."

    suspend fun generateSeriousReply(
        groq: GroqAiAgentService,
        userMessage: String,
        roomContext: String,
    ): String {
        if (detectUnsafeLanguage(userMessage)) {
            return "Please keep your message respectful. Unsafe or explicit language is not allowed in Smilesleep."
        }
        val cleanQuery = userMessage.replace(mentionRegex, " ").trim().ifBlank { userMessage.trim() }
        if (groq.isConfigured) {
            val sys = """
                You are Robo, Smilesleep's official moderation and notice bot.
                RULES:
                - Reply in 1 to 2 strictly serious, calm sentences.
                - NEVER tell jokes, flirt, roleplay, or engage in casual chat.
                - Only answer about community safety rules, app updates, or direct the user to Smilesleep AI for full help.
            """.trimIndent()
            val prompt = "Context: $roomContext\nUser message: ${cleanQuery.take(500)}"
            val res = groq.generatePlainSupportReply(systemPrompt = sys, userPrompt = prompt)
            if (res.isSuccess) {
                val reply = res.getOrThrow().trim()
                if (reply.isNotBlank()) return reply.take(400)
            }
        }
        return "For general help and questions, please open Smilesleep AI from the Home screen. Keep all community chats respectful."
    }

    fun buildRoboMessage(
        chatId: String,
        text: String,
        messageType: String = "TEXT",
        createdAt: Long = System.currentTimeMillis(),
        replyToId: String? = null,
        replyToText: String? = null,
        replyToSenderName: String? = null,
        mediaUrl: String? = null,
        actionRoute: String? = null,
        actionButtonsJson: String? = null,
        broadcastTag: String? = null,
        explicitId: String? = null,
    ): ArenaMessage = ArenaMessage(
        id = explicitId?.takeIf { it.isNotBlank() } ?: "robo_${createdAt}_${UUID.randomUUID().toString().take(6)}",
        chatId = chatId,
        senderUid = ROBO_UID,
        senderName = ROBO_NAME,
        senderHandle = ROBO_HANDLE,
        senderIsPro = true,
        senderAvatarDecorationUrl = ROBO_DECORATION_URL,
        text = text,
        messageType = messageType,
        replyToId = replyToId,
        replyToText = replyToText,
        replyToSenderName = replyToSenderName,
        mediaUrl = mediaUrl?.takeIf { it.startsWith("https://") },
        actionRoute = actionRoute?.takeIf { it.isNotBlank() },
        actionButtonsJson = actionButtonsJson?.takeIf { it.isNotBlank() && it != "[]" },
        broadcastTag = broadcastTag?.takeIf { it.isNotBlank() },
        createdAt = createdAt,
        readByUids = listOf(ROBO_UID),
    )

    fun parsePrivateMessages(json: String): List<ArenaMessage> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val rawText = o.optString("text")
                    val rawType = o.optString("type", "TEXT").ifBlank { "TEXT" }
                    val rawAction = o.optString("actionRoute").ifBlank { null }
                    // Hide app update version announcements from Robo chat per user instruction
                    if (rawAction == "SETTINGS_UPDATE" ||
                        rawText.contains("Settings → App Updates", ignoreCase = true) ||
                        rawText.startsWith("🚀 **Smilesleep ")
                    ) {
                        continue
                    }
                    // Upgrade legacy verbose intro message cleanly on load
                    val cleanText = if (rawText.contains("Active hours: 4:00 AM", ignoreCase = true) ||
                        rawText.contains("Ask me about alarms, prayer reminders", ignoreCase = true)
                    ) {
                        privateChannelWelcomeMessage()
                    } else {
                        rawText
                    }
                    add(
                        ArenaMessage(
                            id = o.optString("id"),
                            chatId = ROBO_CHAT_ID,
                            senderUid = o.optString("senderUid"),
                            senderName = o.optString("senderName"),
                            senderHandle = o.optString("senderHandle"),
                            senderIsPro = o.optBoolean("senderIsPro", false),
                            senderAvatarDecorationUrl = o.optString("decor").ifBlank { null },
                            text = cleanText,
                            messageType = rawType,
                            mediaUrl = o.optString("mediaUrl").takeIf { it.startsWith("https://") },
                            actionRoute = rawAction,
                            actionButtonsJson = o.optString("actionButtonsJson").ifBlank { null },
                            broadcastTag = o.optString("broadcastTag").ifBlank { null },
                            createdAt = o.optLong("createdAt", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodePrivateMessages(messages: List<ArenaMessage>): String {
        val bounded = messages.takeLast(80)
        val arr = JSONArray()
        bounded.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("senderUid", m.senderUid)
                    put("senderName", m.senderName)
                    put("senderHandle", m.senderHandle)
                    put("senderIsPro", m.senderIsPro)
                    put("decor", m.senderAvatarDecorationUrl.orEmpty())
                    put("text", m.text)
                    put("type", m.messageType.ifBlank { "TEXT" })
                    if (!m.mediaUrl.isNullOrBlank()) put("mediaUrl", m.mediaUrl)
                    if (!m.actionRoute.isNullOrBlank()) put("actionRoute", m.actionRoute)
                    if (!m.actionButtonsJson.isNullOrBlank()) put("actionButtonsJson", m.actionButtonsJson)
                    if (!m.broadcastTag.isNullOrBlank()) put("broadcastTag", m.broadcastTag)
                    put("createdAt", m.createdAt)
                },
            )
        }
        return arr.toString()
    }
}
