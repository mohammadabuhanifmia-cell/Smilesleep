package com.example.arena

import com.example.data.ArenaMessage
import com.example.data.ArenaUserProfile
import com.example.data.ai.GroqAiAgentService
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

/**
 * Robo — Smilesleep's serious safety moderator and official in-app help assistant.
 *
 * Schedule:
 * - Active / Online: 4:00 AM – 8:59 PM local time
 * - Resting / Offline: 9:00 PM – 3:59 AM local time ("last seen today/yesterday at 9:00 PM")
 *
 * Lounge & Event rules:
 * - Welcomes each user once per room by @handle (no AI call needed).
 * - Only intervenes when unsafe/profane language is detected OR when explicitly mentioned with @robo.
 */
object RoboModerator {
    const val ROBO_UID = "robo_safety_ai"
    const val ROBO_CHAT_ID = "dm_robo_safety_ai"
    const val ROBO_NAME = "Robo"
    const val ROBO_HANDLE = "robo"
    const val ROBO_LOGO_URL =
        "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqCIVWKdLgV2NK9pT0tZXOJ5WFos18zvBm74dR"
    const val ROBO_DECORATION_URL =
        "https://elwey.fr/assets/collectibles/avatar_decorations/a_d7634185acdee36579be8ac5fc6e2ba2.png"

    fun isRoboChatId(chatId: String?): Boolean = chatId == ROBO_CHAT_ID

    fun isRoboUid(uid: String?): Boolean = uid == ROBO_UID

    /** Online between 4:00 AM (04:00) and 8:59 PM (20:59) local time; sleeps 9:00 PM – 3:59 AM. */
    fun isRoboOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
        return hour in 4..20
    }

    fun roboPresenceLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (isRoboOnline(nowMs)) return "Online"
        val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
        return if (hour >= 21) "last seen today at 9:00 PM" else "last seen yesterday at 9:00 PM"
    }

    fun roboProfile(): ArenaUserProfile = ArenaUserProfile(
        userId = ROBO_UID,
        handle = ROBO_HANDLE,
        displayName = ROBO_NAME,
        phoneNumber = "",
        phoneNormalized = "",
        birthDate = "",
        bio = "Official Smilesleep safety moderator & help desk. Active daily 4:00 AM – 9:00 PM.",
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

    // Curated safety & profanity patterns (English + common transliterated Bengali/Hindi/Arabic slurs)
    private val unsafePatterns = listOf(
        Regex("""\b(fuck\w*|shit\w*|bitch\w*|asshole\w*|bastard\w*|motherfuck\w*|dick\w*|pussy|slut\w*|whore\w*|cunt\w*|retard\w*|kill\s+yourself|kys|go\s+die|rape\w*|nigger\w*|faggot\w*)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(madarchod|bhenchod|behenchod|chutiya|harami|bokachoda|khanki|magi|chod\w*|gandu|randi|sharmouta|kos\s*omak|ibn\s*el\s*kalb)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(scam\w*|send\s+nudes|sexting|porn\w*|xxx)\b""", RegexOption.IGNORE_CASE),
    )

    fun detectUnsafeLanguage(text: String): Boolean {
        val normalized = text.trim()
        if (normalized.isEmpty()) return false
        return unsafePatterns.any { it.containsMatchIn(normalized) }
    }

    fun welcomeMessageForRoom(handle: String, roomTitle: String): String {
        val cleanHandle = handle.trim().removePrefix("@").ifBlank { "member" }
        val cleanRoom = roomTitle.trim().ifBlank { "this lounge" }
        return "Welcome @$cleanHandle to $cleanRoom. Please keep conversations respectful and supportive. Mention @robo anytime you need help with Smilesleep or safety guidelines."
    }

    fun safetyWarningMessage(handle: String): String {
        val cleanHandle = handle.trim().removePrefix("@").ifBlank { "member" }
        return "@$cleanHandle Please refrain from using disrespectful or unsafe language. Smilesleep is a calm community space. Repeated violations may result in removal."
    }

    fun sleepNoticeMessage(): String =
        "Robo is offline for scheduled rest (9:00 PM – 4:00 AM). Your message is noted and I will be available again at 4:00 AM. For urgent app issues, please use Report a Bug in Settings."

    suspend fun generateSeriousReply(
        groq: GroqAiAgentService,
        userMessage: String,
        roomContext: String,
    ): String {
        if (detectUnsafeLanguage(userMessage)) {
            return "Please keep your message respectful. I assist strictly with Smilesleep features, official notices, and community safety."
        }
        val cleanQuery = userMessage.replace(mentionRegex, " ").trim().ifBlank { userMessage.trim() }
        if (groq.isConfigured) {
            val sys = """
                You are Robo, the official Smilesleep safety moderator and support assistant.
                TONE & RULES:
                - Be strictly serious, calm, clear, and respectful.
                - NEVER tell jokes, use slang, tease, flirt, roleplay, or engage in playful banter.
                - Focus only on helping with Smilesleep (alarms, prayer reminders, sleep sounds, updates, account/Pro support, community rules, safety, and official app notices).
                - Keep replies concise (1 to 3 clear sentences).
                - If asked to joke or chat casually, politely decline and offer assistance with Smilesleep or safety.
            """.trimIndent()
            val prompt = "Context: $roomContext\nUser message: ${cleanQuery.take(600)}"
            val res = groq.generatePlainSupportReply(systemPrompt = sys, userPrompt = prompt)
            if (res.isSuccess) {
                val reply = res.getOrThrow().trim()
                if (reply.isNotBlank()) return reply.take(600)
            }
        }
        return deterministicFallbackReply(cleanQuery)
    }

    private fun deterministicFallbackReply(query: String): String {
        val q = query.lowercase()
        return when {
            q.contains("alarm") || q.contains("ring") || q.contains("volume") ->
                "You can adjust alarm loudness directly using the Alarm Volume slider at the top of the Alarms tab. Ensure exact alarms and notifications are enabled for on-time ringing."
            q.contains("prayer") || q.contains("adhan") || q.contains("azan") ->
                "Prayer reminders can be managed inside Prayer & Adhan settings, including pre-prayer voice alerts and the ongoing prayer status notification."
            q.contains("update") || q.contains("version") || q.contains("news") ->
                "To check for the latest Smilesleep release, open Settings and select App Updates. Official updates include clean summaries of new improvements."
            q.contains("sound") || q.contains("rain") || q.contains("mix") ->
                "Open the Sounds tab to layer offline ambient soundscapes. Once at least one layer is active, you can save your blend as a preset."
            q.contains("report") || q.contains("abuse") || q.contains("block") || q.contains("safe") ->
                "Tap any message to report or block a user immediately. Our safety team reviews submitted reports to keep Smilesleep calm and respectful."
            q.contains("joke") || q.contains("funny") || q.contains("play") || q.contains("meme") ->
                "I do not tell jokes or engage in playful chat. I am here solely for Smilesleep support, important notices, and community safety."
            q.contains("pro") || q.contains("icon") || q.contains("plan") ->
                "Smilesleep Pro unlocks extra alarms, unlimited call reminders, custom app icons, and cosmetic styles. Check Subscription inside Settings for current options."
            q.contains("sleep") && (q.contains("hour") || q.contains("time") || q.contains("online")) ->
                "Robo is active daily from 4:00 AM to 9:00 PM and rests overnight from 9:00 PM to 4:00 AM."
            else ->
                "I am Robo, Smilesleep's safety and support assistant. Please ask about alarms, prayer reminders, sleep sounds, app updates, notices, or safety rules."
        }
    }

    fun buildRoboMessage(
        chatId: String,
        text: String,
        createdAt: Long = System.currentTimeMillis(),
        replyToId: String? = null,
        replyToText: String? = null,
        replyToSenderName: String? = null,
    ): ArenaMessage = ArenaMessage(
        id = "robo_${createdAt}_${UUID.randomUUID().toString().take(6)}",
        chatId = chatId,
        senderUid = ROBO_UID,
        senderName = ROBO_NAME,
        senderHandle = ROBO_HANDLE,
        senderIsPro = true,
        senderAvatarDecorationUrl = ROBO_DECORATION_URL,
        text = text,
        messageType = "TEXT",
        replyToId = replyToId,
        replyToText = replyToText,
        replyToSenderName = replyToSenderName,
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
                    add(
                        ArenaMessage(
                            id = o.optString("id"),
                            chatId = ROBO_CHAT_ID,
                            senderUid = o.optString("senderUid"),
                            senderName = o.optString("senderName"),
                            senderHandle = o.optString("senderHandle"),
                            senderIsPro = o.optBoolean("senderIsPro", false),
                            senderAvatarDecorationUrl = o.optString("decor").ifBlank { null },
                            text = o.optString("text"),
                            messageType = "TEXT",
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
                    put("createdAt", m.createdAt)
                },
            )
        }
        return arr.toString()
    }
}
