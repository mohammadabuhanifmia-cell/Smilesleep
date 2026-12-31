package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TrackSourceType {
    LOCAL_MEDIASTORE,
    IMPORTED_SAF,
    DOWNLOADED_URL,
    STREAM_URL,
    YOUTUBE_LINK,
}

enum class LoopMode(val label: String) {
    ONE("Loop 1"),
    ALL("Loop All"),
    OFF("No Loop"),
}

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String = "Unknown Artist",
    val sourceType: String = TrackSourceType.LOCAL_MEDIASTORE.name,
    val uri: String,
    val externalUrl: String? = null,
    val thumbnailUri: String? = null,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L,
) {
    val parsedSource: TrackSourceType
        get() = runCatching { TrackSourceType.valueOf(sourceType) }.getOrDefault(TrackSourceType.LOCAL_MEDIASTORE)

    val isPlayableInApp: Boolean
        get() = parsedSource != TrackSourceType.YOUTUBE_LINK || uri.startsWith("http").not() && uri.isNotBlank() ||
            (parsedSource == TrackSourceType.YOUTUBE_LINK && uri != externalUrl && uri.isNotBlank())
}

@Entity(tableName = "mix_presets")
data class MixPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val channelLevelsJson: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "Wake Up",
    val hour: Int = 7,
    val minute: Int = 0,
    val repeatDaysMask: Int = 0, // bit 0=Mon .. bit 6=Sun; 0 = once
    val enabled: Boolean = true,
    val ringtoneUri: String = "chime:sunrise",
    val ringtoneTitle: String = "Gentle Sunrise Chime",
    val fadeInSeconds: Int = 0,
    val snoozeMinutes: Int = 9,
    val vibrate: Boolean = true,
    val isOneShotSleepWake: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "call_reminders")
data class CallReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callerName: String = "Sleep Reminder",
    val scheduledDateMillis: Long = System.currentTimeMillis(),
    val hour: Int = 8,
    val minute: Int = 0,
    val repeatDaysMask: Int = 0, // 0 = 1 Time (on scheduledDateMillis), else bit 0=Mon..bit 6=Sun
    val contentType: String = "TEXT", // "TEXT" (TTS) or "VOICE" (recorded file)
    val messageText: String = "",
    val voiceFilePath: String = "",
    val voiceDurationSec: Int = 0,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sleep_logs")
data class SleepSessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long,
    val durationMinutes: Int,
    val sourceSummary: String,
)

enum class NotificationTarget(val label: String) {
    SETTINGS("Open Settings"),
    EXPLORE("Explore Songs"),
    NIGHTLY("Nightly Reads"),
    ALARMS("Open Alarms"),
    AI_ASSISTANT("Smilesleep AI"),
    RECOMMENDATIONS("View Requests"),
    BUG_REPORT("View Bug Status"),
    SUBSCRIPTION("Smilesleep Pro"),
    CHAT_ARENA("Chat Arena"),
    PRAYER_ADHAN("Prayer & Adhan"),
    SLEEP_ANALYTICS("Sleep Analytics"),
    SMART_CONTROLS("Smart Controls"),
    SLEEP_MODE("Sleep Mode"),
    PRO_GIFT("Open Gift"),
    HOME("Go Home"),
}

const val PRO_GIFT_CARD_IMAGE_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq6LZvG9M0ctDLClpg57WVnIzUFZSmRX9Oajwf"
const val PRO_GIFT_SENT_ANIM_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqUp9RTU8nQN0Wyb3qMXmkhlREw7iS4IH8FsZd"
const val PRO_GIFT_RECEIVE_ANIM_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq4n04MJeEucslIMYBngkedJvZUCrDw8t3hjWf"

const val AI_CREDIT_CARD_10_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqgS5rqlUMbLumVWclYkPXf4ivdJSET1hrq6eO"
const val AI_CREDIT_CARD_50_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqo7MusaDI9gpPCKZY2vnb3oVdhOiW7LmEeGQj"
const val AI_CREDIT_CARD_100_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqf4tGOXgjPMRyXtCLOSaN2HpsVxZI17iKoT0J"

const val SPERX_GIFT_CARD_10_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqTld56wK6rA3Vtv4Q8Hdjb0qeEpwNPfFRxzCa"
const val SPERX_GIFT_CARD_50_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0XShPICnd5jorZ9esaYGluc4JEPVk8Btf0q6"
const val SPERX_GIFT_CARD_100_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqZENyQ9F1NgzMR61tIupXaGxl7VbZfKsQCYwO"

fun aiCreditImageForAmount(amount: Long): String = when {
    amount >= 100L -> AI_CREDIT_CARD_100_URL
    amount >= 50L -> AI_CREDIT_CARD_50_URL
    else -> AI_CREDIT_CARD_10_URL
}

fun sperxGiftImageForAmount(amount: Long): String = when {
    amount >= 100L -> SPERX_GIFT_CARD_100_URL
    amount >= 50L -> SPERX_GIFT_CARD_50_URL
    else -> SPERX_GIFT_CARD_10_URL
}

data class ProGift(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val senderAvatarBase64: String? = null,
    val recipientUid: String = "",
    val recipientName: String = "",
    val recipientHandle: String = "",
    val planType: String = "monthly", // "monthly", "lifetime", "credits", "sperx"
    val giftCategory: String = "pro", // "pro", "ai_credits", "sperx"
    val giftAmount: Long = 0L,
    val giftName: String = "Pro Subscription",
    val giftImageUrl: String = PRO_GIFT_CARD_IMAGE_URL,
    val message: String = "",
    val status: String = "sent", // "sent", "opened", "redeemed"
    val openedAtMs: Long = 0L,
    val redeemedAtMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isRedeemed: Boolean get() = status == "redeemed"
    val isOpened: Boolean get() = status == "opened" || status == "redeemed"
    val isProGift: Boolean get() = giftCategory == "pro"
    val planLabel: String
        get() = when (giftCategory) {
            "ai_credits" -> "${if (giftAmount > 0L) giftAmount else 10L} AI Credits"
            "sperx" -> "${if (giftAmount > 0L) giftAmount else 10L} Sperx"
            else -> if (planType == "lifetime") "One-Time Pro (Lifetime)" else "Monthly Pro (30 Days)"
        }
}

@Entity(tableName = "notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val type: String = "INFO", // WELCOME, BEDTIME, FAJR, EXPLORE_NEW, AI_TASK, REC_APPROVED, BUG_APPROVED, PRO_UNLOCKED, SYSTEM
    val targetScreen: String = NotificationTarget.SETTINGS.name,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val parsedTarget: NotificationTarget
        get() = runCatching { NotificationTarget.valueOf(targetScreen) }.getOrDefault(NotificationTarget.HOME)
}

data class CloudExploreTrack(
    val id: String,
    val title: String,
    val artist: String = "Smilesleep",
    val category: String = "Sleep Music",
    val audioUrl: String,
    val audioKey: String = "",
    val manifestKey: String? = null,
    val thumbnailUrl: String? = null,
    val thumbnailKey: String? = null,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val uploadedAt: Long = System.currentTimeMillis(),
) {
    fun toPlayableTrackEntity(): TrackEntity = TrackEntity(
        id = (id.hashCode().toLong() and 0x7FFFFFFFL) + 1_000_000L,
        title = title,
        artist = artist.ifBlank { "Smilesleep Explore" },
        sourceType = TrackSourceType.STREAM_URL.name,
        uri = audioUrl,
        externalUrl = audioUrl,
        thumbnailUri = thumbnailUrl,
        durationMs = durationMs,
        fileSizeBytes = fileSizeBytes,
        addedAt = uploadedAt,
    )
}

data class SleepStory(
    val id: String,
    val title: String,
    val subtitle: String,
    val body: String,
    val category: String = "Evening Ritual",
    val authorName: String = "Smilesleep",
    val authorUid: String = "",
    val coverImageUrl: String? = null,
    val coverImageBase64: String? = null,
    val tags: List<String> = emptyList(),
    val readMinutes: Int = 3,
    val moderationStatus: String = "approved", // pending, approved, rejected (missing defaults approved)
    val moderationReason: String = "",
    val likedByUids: List<String> = emptyList(),
    val dislikedByUids: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val isBundledStarter: Boolean = false,
) {
    val isApproved: Boolean
        get() = moderationStatus.isBlank() || moderationStatus.equals("approved", ignoreCase = true)

    fun isLikedBy(uid: String?): Boolean = !uid.isNullOrBlank() && uid in likedByUids
    fun isDislikedBy(uid: String?): Boolean = !uid.isNullOrBlank() && uid in dislikedByUids
}

data class StoryModerationResult(
    val approved: Boolean,
    val reason: String,
)

val NIGHTLY_CATEGORIES = listOf(
    "All",
    "Sleep Science",
    "Evening Ritual",
    "Calm Story",
    "Spiritual Peace",
    "Quick Tip",
)

data class MusicRecommendation(
    val id: String,
    val title: String,
    val kind: String = "Song",
    val mediaUrl: String? = null,
    val note: String? = null,
    val submittedByUid: String,
    val submittedByName: String,
    val status: String = "pending", // pending, approved, declined
    val adminMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

val RECOMMENDATION_KINDS = listOf(
    "Song",
    "Sleep Sound",
    "Ringtone",
    "YouTube Link",
)

data class BugReport(
    val id: String,
    val title: String,
    val category: String = "Technical Problem",
    val importance: String = "Normal",
    val description: String,
    val recommendedSolution: String? = null,
    val screenshotBase64: String? = null,
    val submittedByUid: String,
    val submittedByName: String,
    val status: String = "pending", // pending, approved, fixed, declined
    val adminMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

val BUG_REPORT_CATEGORIES = listOf(
    "Technical Problem",
    "Audio / Playback",
    "Alarm / Prayer",
    "UI / Layout",
    "Other",
)

val BUG_IMPORTANCE_LEVELS = listOf(
    "Very Important",
    "High",
    "Normal",
    "Low",
)

const val FREE_AI_CREDITS = 50
const val PRO_MONTHLY_AI_CREDITS = 100
const val FREE_MAX_ALARMS = 2
const val FREE_MAX_CALL_REMINDERS = 2
const val ADS_REQUIRED_FOR_PRO_MONTH = 5
const val MONTH_MILLIS = 30L * 24L * 60L * 60L * 1000L

data class UserEntitlement(
    val planType: String = "free", // free, monthly, lifetime, ad_monthly
    val aiCredits: Int = FREE_AI_CREDITS,
    val proExpiresAtMs: Long = 0L,
    val creditsResetAtMs: Long = System.currentTimeMillis() + MONTH_MILLIS,
    val adsWatched: Int = 0,
    val paymentMethod: String = "",
    val countryCode: String = "",
) {
    fun isProActive(nowMs: Long = System.currentTimeMillis()): Boolean = when (planType) {
        "lifetime" -> true
        "monthly", "ad_monthly" -> proExpiresAtMs > nowMs
        else -> false
    }

    fun isLifetime(nowMs: Long = System.currentTimeMillis()): Boolean = planType == "lifetime"

    fun remainingProDays(nowMs: Long = System.currentTimeMillis()): Int {
        if (planType == "lifetime") return Int.MAX_VALUE
        if (!isProActive(nowMs)) return 0
        return (((proExpiresAtMs - nowMs) / 86_400_000L) + 1L).toInt().coerceAtLeast(1)
    }

    fun planDisplayLabel(nowMs: Long = System.currentTimeMillis()): String = when {
        planType == "lifetime" -> "Smilesleep Pro • Active"
        planType == "monthly" && proExpiresAtMs > nowMs -> "Smilesleep Pro • ${remainingProDays(nowMs)}d left"
        planType == "ad_monthly" && proExpiresAtMs > nowMs -> "Smilesleep Pro (Ad) • ${remainingProDays(nowMs)}d left"
        else -> "Free Plan"
    }
}

const val CREDIT_PACK_AMOUNT = 100

data class CreditTopUpOrder(
    val id: String,
    val submittedByUid: String,
    val submittedByName: String,
    val countryCode: String,
    val paymentMethod: String,
    val amountLabel: String,
    val creditsRequested: Int = CREDIT_PACK_AMOUNT,
    val transactionRef: String,
    val status: String = "pending", // pending, approved, declined
    val adminMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

enum class AppColorPalette(
    val id: String,
    val title: String,
    val lightPrimaryHex: Long,
    val lightPrimaryDarkHex: Long,
    val lightSoftHex: Long,
    val darkPrimaryHex: Long,
    val darkSoftHex: Long,
) {
    OCEAN_BLUE("ocean_blue", "Ocean Blue", 0xFF147CE5, 0xFF0E63BA, 0xFFE8F2FE, 0xFF4DA3FF, 0xFF1A2B42),
    MIDNIGHT_INDIGO("midnight_indigo", "Royal Indigo", 0xFF4F46E5, 0xFF3730A3, 0xFFEEF2FF, 0xFF818CF8, 0xFF1E1B4B),
    EMERALD_SANCTUARY("emerald_sanctuary", "Emerald Peace", 0xFF0D9488, 0xFF0F766E, 0xFFE6FAF7, 0xFF2DD4BF, 0xFF132E2B),
    ROSEWOOD_DUSK("rosewood_dusk", "Rosewood Dusk", 0xFFC83268, 0xFF9D174D, 0xFFFCE7F0, 0xFFF472B6, 0xFF361928),
    DESERT_AMBER("desert_amber", "Warm Amber", 0xFFC27803, 0xFF92400E, 0xFFFEF3C7, 0xFFFBBF24, 0xFF332612);

    companion object {
        fun byId(id: String?): AppColorPalette =
            entries.firstOrNull { it.id == id } ?: OCEAN_BLUE
    }
}

@Entity(tableName = "scheduled_ai_tasks")
data class ScheduledAiTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val actionType: String, // PLAY_AMBIENT, PLAY_TRACK, STOP_AUDIO, START_TIMER, SET_ALARM, REMINDER
    val actionPayloadJson: String = "{}",
    val scheduledAtMs: Long,
    val repeatDaily: Boolean = false,
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, CANCELLED
    val lastRunAtMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ai_chat_messages")
data class AiChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user, assistant
    val content: String,
    val reasoning: String? = null,
    val actionSummary: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

fun sleepLevelForXp(xp: Long): Int = ((xp.coerceAtLeast(0L) / 100L) + 1L).toInt()

fun sleepLevelProgress(xp: Long): Float = ((xp.coerceAtLeast(0L) % 100L) / 100f).coerceIn(0f, 1f)

fun sleepXpIntoLevel(xp: Long): Int = (xp.coerceAtLeast(0L) % 100L).toInt()

fun sleepLevelTitle(level: Int): String = when {
    level <= 1 -> "Dreamer"
    level <= 3 -> "Star Seeker"
    level <= 5 -> "Calm Voyager"
    level <= 8 -> "Night Guardian"
    level <= 12 -> "Moon Keeper"
    else -> "Aurora Master"
}

const val HEALTHY_MIN_SLEEP_MINUTES = 360 // 6h healthy minimum threshold for low-sleep notice

fun todaySleepDateKey(nowMs: Long = System.currentTimeMillis()): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(nowMs))

fun parseDailySleepMap(json: String): Map<String, Int> {
    if (json.isBlank() || json == "{}") return emptyMap()
    return runCatching {
        val obj = org.json.JSONObject(json)
        val out = linkedMapOf<String, Int>()
        obj.keys().forEach { k ->
            val v = obj.optInt(k, 0).coerceIn(0, 1440)
            if (k.length == 10 && v > 0) out[k] = v
        }
        out
    }.getOrDefault(emptyMap())
}

fun todaySleepMinutesFromJson(json: String, nowMs: Long = System.currentTimeMillis()): Int =
    parseDailySleepMap(json)[todaySleepDateKey(nowMs)] ?: 0

fun averageSleepMinutesFromJson(json: String): Int {
    val map = parseDailySleepMap(json)
    if (map.isEmpty()) return 0
    return (map.values.sum().toDouble() / map.size.toDouble()).toInt().coerceIn(0, 1440)
}

fun encodeDailySleepMap(map: Map<String, Int>): String {
    val obj = org.json.JSONObject()
    map.entries
        .filter { it.key.length == 10 && it.value > 0 }
        .sortedBy { it.key }
        .takeLast(30)
        .forEach { (k, v) -> obj.put(k, v.coerceIn(1, 1440)) }
    return obj.toString()
}

fun mergeDailySleepMapsJson(localJson: String, cloudJson: String): String {
    val localMap = parseDailySleepMap(localJson)
    val cloudMap = parseDailySleepMap(cloudJson)
    if (localMap.isEmpty() && cloudMap.isEmpty()) return "{}"
    val merged = linkedMapOf<String, Int>()
    (localMap.keys + cloudMap.keys).sorted().takeLast(30).forEach { k ->
        val v = maxOf(localMap[k] ?: 0, cloudMap[k] ?: 0).coerceIn(0, 1440)
        if (v > 0) merged[k] = v
    }
    return encodeDailySleepMap(merged)
}

fun parseSleepMoodMap(json: String): Map<String, String> {
    if (json.isBlank() || json == "{}") return emptyMap()
    return runCatching {
        val obj = org.json.JSONObject(json)
        val out = linkedMapOf<String, String>()
        obj.keys().forEach { k ->
            val v = obj.optString(k, "").trim().take(24)
            if (k.length == 10 && v.isNotBlank()) out[k] = v
        }
        out
    }.getOrDefault(emptyMap())
}

fun mergeSleepMoodMapsJson(localJson: String, cloudJson: String): String {
    val localMap = parseSleepMoodMap(localJson)
    val cloudMap = parseSleepMoodMap(cloudJson)
    if (localMap.isEmpty() && cloudMap.isEmpty()) return "{}"
    val merged = linkedMapOf<String, String>()
    // Cloud first, then non-blank local overrides so recent edits win
    cloudMap.forEach { (k, v) -> merged[k] = v }
    localMap.forEach { (k, v) -> merged[k] = v }
    val obj = org.json.JSONObject()
    merged.entries
        .sortedBy { it.key }
        .takeLast(45)
        .forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
}

// --- Chat Arena (WhatsApp-style Safe Messaging, Contacts, Challenges & Events) ---

const val GLOBAL_SLEEP_ARENA_CHAT_ID = "global_sleep_arena"

fun normalizeLoungeCountryCode(raw: String?): String {
    val clean = raw.orEmpty().trim().lowercase().filter { it in 'a'..'z' }.take(2)
    return if (clean.length == 2) clean else "us"
}

fun arenaLoungeChatIdFor(countryCode: String?): String =
    "lounge_${normalizeLoungeCountryCode(countryCode)}"

fun isRegionalLoungeChatId(chatId: String): Boolean =
    chatId == GLOBAL_SLEEP_ARENA_CHAT_ID ||
        (chatId.length == 9 && chatId.startsWith("lounge_") && chatId[7] in 'a'..'z' && chatId[8] in 'a'..'z')

fun normalizeArenaPhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return digits.take(18)
}

fun normalizeArenaHandle(raw: String): String {
    return raw.trim()
        .removePrefix("@")
        .lowercase()
        .filter { it.isLetterOrDigit() || it == '_' }
        .take(24)
}

fun dmChatIdFor(uidA: String, uidB: String): String {
    val sorted = listOf(uidA.trim(), uidB.trim()).sorted()
    return "dm_${sorted[0]}_${sorted[1]}"
}

enum class ArenaCosmeticCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
) {
    NAMEPLATE("nameplate", "Nameplates", "Nameplate"),
    PROFILE_DESIGN("profile_design", "Profile Designs", "Design"),
    AVATAR_DECORATION("avatar_decoration", "Avatar Decorations", "Decoration"),
    PROFILE_EFFECT("profile_effect", "Profile Effects", "Effect");

    companion object {
        fun byId(id: String?): ArenaCosmeticCategory =
            entries.firstOrNull { it.id == id } ?: AVATAR_DECORATION
    }
}

data class ArenaCosmeticItem(
    val id: String,
    val title: String,
    val category: String = ArenaCosmeticCategory.AVATAR_DECORATION.id,
    val imageUrl: String,
    val isProOnly: Boolean = false,
    val sperxPrice: Int = 0,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    val parsedCategory: ArenaCosmeticCategory
        get() = ArenaCosmeticCategory.byId(category)
}

enum class ArenaProRingStyle(
    val id: String,
    val label: String,
    val colors: List<Long>,
) {
    CLASSIC("classic", "Classic Blue", listOf(0xFF147CE5, 0xFF60A5FA)),
    AURORA("aurora", "Aurora Gradient", listOf(0xFFEC4899, 0xFF8B5CF6, 0xFF06B6D4, 0xFF10B981)),
    ROYAL_GOLD("royal_gold", "Royal Gold", listOf(0xFFF59E0B, 0xFFFDE047, 0xFFD97706)),
    NEON_EMERALD("neon_emerald", "Emerald Glow", listOf(0xFF10B981, 0xFF34D399, 0xFF0EA5E9)),
    COSMIC_ROSE("cosmic_rose", "Cosmic Rose", listOf(0xFFF43F5E, 0xFFA855F7, 0xFF6366F1));

    companion object {
        fun byId(id: String?): ArenaProRingStyle =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class ArenaProAnimStyle(
    val id: String,
    val label: String,
) {
    NONE("none", "Static"),
    PULSE("pulse", "Soft Pulse"),
    ORBIT("orbit", "Orbit Spark"),
    FLOAT("float", "Shimmer Ring");

    companion object {
        fun byId(id: String?): ArenaProAnimStyle =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class ArenaWallpaperStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val isProOnly: Boolean,
    val lightBgHex: Long,
    val lightPatternHex: Long,
    val darkBgHex: Long,
    val darkPatternHex: Long,
    val isIllustrated: Boolean = false,
) {
    CALM_SKY("calm_sky", "Smilesleep Sky", "Classic doodle", false, 0xFFEAF2FA, 0x16147CE5, 0xFF0B1424, 0x185BA6FF, false),
    STARLIGHT_CLOUDS("starlight_clouds", "Starlight Clouds", "Illustrated", false, 0xFFDCEAF8, 0x12147CE5, 0xFF0E1D33, 0x1493C5FD, true),
    FLOATING_LANTERNS("floating_lanterns", "Lantern Cove", "Illustrated", true, 0xFF1A2942, 0x16FBBF24, 0xFF0E1728, 0x16FBBF24, true),
    AURORA_PINES("aurora_pines", "Aurora Pines", "Illustrated", true, 0xFF142430, 0x162DD4BF, 0xFF0B1720, 0x162DD4BF, true),
    MOONLIT_INDIGO("moonlit_indigo", "Moon Indigo", "Minimal doodle", true, 0xFFEDEFFE, 0x184F46E5, 0xFF0E1026, 0x1A818CF8, false),
    WARM_SAND("warm_sand", "Warm Parchment", "Minimal doodle", true, 0xFFF7F2EA, 0x1A92400E, 0xFF1C1710, 0x1AFBBF24, false);

    companion object {
        fun byId(id: String?): ArenaWallpaperStyle =
            entries.firstOrNull { it.id == id } ?: CALM_SKY
    }
}

data class HomeBanner(
    val id: String,
    val title: String,
    val content: String,
    val imageUrl: String,
    val buttonText: String,
    val actionRoute: String = "explore",
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class XpHistoryEntry(
    val id: String,
    val sourceTitle: String,
    val xpDelta: Int,
    val category: String = "Sleep",
    val timestampMs: Long = System.currentTimeMillis(),
)

data class ArenaDirectoryMember(
    val userId: String,
    val handle: String,
    val displayName: String,
    val countryCode: String = "",
    val homeServerCode: String = "",
    val homeServerJoinedAtMs: Long = 0L,
    val bio: String = "",
    val avatarBase64: String? = null,
    val isPro: Boolean = false,
    val nameplateId: String? = null,
    val nameplateUrl: String? = null,
    val profileDesignId: String? = null,
    val profileDesignUrl: String? = null,
    val avatarDecorationId: String? = null,
    val avatarDecorationUrl: String? = null,
    val profileEffectId: String? = null,
    val profileEffectUrl: String? = null,
    val xp: Int = 0,
    val level: Int = 1,
    val streakDays: Int = 0,
    val statusText: String = "",
    val statusEmoji: String = "",
    val statusExpiresAtMs: Long = 0L,
    val statusVisibility: String = "everyone",
    val pureSleepMinutes: Int = 0,
    val dreamCoins: Int = 0,
    val bestNightMinutes: Int = 0,
    val guardianLevel: Int = 1,
    val todaySleepMinutes: Int = 0,
    val avgSleepMinutes: Int = 0,
    val lastSeenMs: Long = System.currentTimeMillis(),
) {
    fun activeStatus(nowMs: Long = System.currentTimeMillis()): Pair<String, String>? {
        val txt = statusText.trim()
        if (txt.isEmpty()) return null
        if (statusExpiresAtMs > 0L && statusExpiresAtMs <= nowMs) return null
        return statusEmoji.trim() to txt
    }

    fun isOnline(nowMs: Long = System.currentTimeMillis()): Boolean =
        arenaIsOnline(lastSeenMs, nowMs)

    fun presenceLabel(nowMs: Long = System.currentTimeMillis()): String =
        arenaPresenceLabel(lastSeenMs, nowMs)

    fun toArenaProfile(): ArenaUserProfile = ArenaUserProfile(
        userId = userId,
        handle = handle,
        displayName = displayName,
        phoneNumber = "",
        phoneNormalized = "",
        birthDate = "",
        bio = bio,
        avatarBase64 = avatarBase64,
        countryCode = countryCode,
        isPro = isPro,
        nameplateId = nameplateId,
        nameplateUrl = nameplateUrl,
        profileDesignId = profileDesignId,
        profileDesignUrl = profileDesignUrl,
        avatarDecorationId = avatarDecorationId,
        avatarDecorationUrl = avatarDecorationUrl,
        profileEffectId = profileEffectId,
        profileEffectUrl = profileEffectUrl,
        statusText = statusText,
        statusEmoji = statusEmoji,
        statusExpiresAtMs = statusExpiresAtMs,
        statusVisibility = statusVisibility,
        pureSleepMinutes = pureSleepMinutes,
        dreamCoins = dreamCoins,
        bestNightMinutes = bestNightMinutes,
        guardianLevel = guardianLevel,
        todaySleepMinutes = todaySleepMinutes,
        avgSleepMinutes = avgSleepMinutes,
        lastSeenMs = lastSeenMs,
    )
}

data class AiStoryDraft(
    val title: String,
    val subtitle: String,
    val body: String,
    val category: String,
    val readMinutes: Int = 3,
)

data class AiEventDraft(
    val title: String,
    val subtitle: String,
    val category: String,
    val rewardLabel: String,
)

val ARENA_STATUS_SUGGESTIONS: List<Pair<String, String>> = listOf(
    "🌙" to "Away, leave a message",
    "😴" to "Sleeping peacefully",
    "🧘" to "Winding down for bed",
    "📖" to "Reading before sleep",
    "🤲" to "Making evening dua",
    "☕" to "Calm tea break",
    "💼" to "At work",
    "✈️" to "Travelling",
    "💪" to "At the gym",
    "🎧" to "Listening to rain sounds",
)

val ARENA_EVENT_CATEGORIES = listOf(
    "Sleep Challenge",
    "Fajr & Dhikr",
    "Calm Streak",
    "Arena Event",
)

val ARENA_REACTIONS = listOf("❤️", "😂", "😮", "😢", "🙏", "👍", "🌙")

data class ArenaStickerItem(
    val id: String,
    val label: String,
    val altEmoji: String,
    val url: String = "",
    val isAnimatedWebp: Boolean = true,
)

private fun notoEmojiUrl(code: String): String =
    "https://fonts.gstatic.com/s/e/notoemoji/latest/$code/512.webp"

val NOTO_ANIMATED_EMOJIS: List<ArenaStickerItem> = listOf(
    "1f600" to "😀", "1f604" to "😄", "1f601" to "😁", "1f606" to "😆",
    "1f605" to "😅", "1f602" to "😂", "1f923" to "🤣", "1f62d" to "😭",
    "1f609" to "😉", "1f617" to "😗", "1f61a" to "😚", "1f618" to "😘",
    "1f929" to "🤩", "1f973" to "🥳", "1fae0" to "🫠", "1f643" to "🙃",
    "1f642" to "🙂", "1f972" to "🥲", "1f979" to "🥹", "1f60a" to "😊",
    "263a_fe0f" to "☺", "1f60c" to "😌", "1f642_200d_2195_fe0f" to "🙂", "1f642_200d_2194_fe0f" to "🙂",
    "1f60f" to "😏", "1f924" to "🤤", "1f60b" to "😋", "1f61b" to "😛",
    "1f61d" to "😝", "1f61c" to "😜", "1f92a" to "🤪", "1faea" to "🫪",
    "1f614" to "😔", "1f97a" to "🥺", "1f62c" to "😬", "1f611" to "😑",
    "1f610" to "😐", "1f636" to "😶", "1f636_200d_1f32b_fe0f" to "😶", "1fae5" to "🫥",
    "1f910" to "🤐", "1fae1" to "🫡", "1f914" to "🤔", "1f92b" to "🤫",
    "1fae2" to "🫢", "1f92d" to "🤭", "1f971" to "🥱", "1f917" to "🤗",
    "1fae3" to "🫣", "1f631" to "😱", "1f928" to "🤨", "1f9d0" to "🧐",
    "1f612" to "😒", "1f644" to "🙄", "1f62e_200d_1f4a8" to "😮", "1f624" to "😤",
    "1f621" to "😡", "1f92c" to "🤬", "1f613" to "😓", "1f61e" to "😞",
    "1f61f" to "😟", "1f622" to "😢", "1f630" to "😰", "1f92f" to "🤯",
    "1f635_200d_1f4ab" to "😵", "1f974" to "🥴", "1f976" to "🥶", "1f634" to "😴",
    "1f922" to "🤢", "1fae9" to "🫩", "1f389" to "🎉", "1f4af" to "💯",
    "1f44d_1f3fb" to "👍", "1f64f_1f3fb" to "🙏",
).mapIndexed { idx, (code, alt) ->
    ArenaStickerItem(
        id = "noto_$code",
        label = alt,
        altEmoji = alt,
        url = notoEmojiUrl(code),
        isAnimatedWebp = true,
    )
}

val CLASSIC_ARENA_EMOJIS: List<String> = listOf(
    "😀", "😄", "😁", "😂", "🤣", "😊", "😍", "😘",
    "🥰", "😌", "😴", "🥱", "🤗", "🙏", "👍", "👏",
    "❤️", "💙", "💜", "🤍", "🌙", "⭐", "✨", "🌟",
    "☁️", "🌧️", "🌊", "🕯️", "🍵", "📖", "🤲", "🕊️",
    "🎉", "💯", "🔥", "🌸", "🌺", "🌿", "🎧", "💤",
)

val CALM_ARENA_STICKERS: List<ArenaStickerItem> = listOf(
    ArenaStickerItem("calm_sleep", "Sweet Dreams", "😴", notoEmojiUrl("1f634")),
    ArenaStickerItem("calm_peace", "Peaceful", "😌", notoEmojiUrl("1f60c")),
    ArenaStickerItem("calm_dua", "Blessings", "🙏", notoEmojiUrl("1f64f_1f3fb")),
    ArenaStickerItem("calm_yawn", "Sleepy", "🥱", notoEmojiUrl("1f971")),
    ArenaStickerItem("calm_hug", "Warm Hug", "🤗", notoEmojiUrl("1f917")),
    ArenaStickerItem("calm_party", "Congrats", "🎉", notoEmojiUrl("1f389")),
    ArenaStickerItem("calm_hundred", "Keep Going", "💯", notoEmojiUrl("1f4af")),
    ArenaStickerItem("calm_salute", "Respect", "🫡", notoEmojiUrl("1fae1")),
    ArenaStickerItem("calm_tears", "Touched", "🥹", notoEmojiUrl("1f979")),
    ArenaStickerItem("calm_thumbs", "Got It", "👍", notoEmojiUrl("1f44d_1f3fb")),
    ArenaStickerItem("calm_smile", "Good Vibes", "😊", notoEmojiUrl("1f60a")),
    ArenaStickerItem("calm_star", "Amazing", "🤩", notoEmojiUrl("1f929")),
)

const val ARENA_ONLINE_WINDOW_MS = 32_000L // 32s window paired with 15s heartbeat & instant background offline write

fun arenaIsOnline(lastSeenMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
    lastSeenMs > 0L && (nowMs - lastSeenMs) in -45_000L..ARENA_ONLINE_WINDOW_MS

fun arenaPresenceLabel(lastSeenMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (lastSeenMs <= 0L) return ""
    if (arenaIsOnline(lastSeenMs, nowMs)) return "Online"
    val diffMs = (nowMs - lastSeenMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    if (mins < 60L) return "last seen ${mins.coerceAtLeast(1L)}m ago"
    val hours = mins / 60L
    if (hours <= 3L) return "last seen ${hours}h ago"
    val lastCal = java.util.Calendar.getInstance().apply { timeInMillis = lastSeenMs }
    val nowCal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    val timeStr = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(lastSeenMs))
    val sameDay = lastCal.get(java.util.Calendar.YEAR) == nowCal.get(java.util.Calendar.YEAR) &&
        lastCal.get(java.util.Calendar.DAY_OF_YEAR) == nowCal.get(java.util.Calendar.DAY_OF_YEAR)
    if (sameDay) return "last seen today at $timeStr"
    val yesterdayCal = java.util.Calendar.getInstance().apply {
        timeInMillis = nowMs
        add(java.util.Calendar.DAY_OF_YEAR, -1)
    }
    val isYesterday = lastCal.get(java.util.Calendar.YEAR) == yesterdayCal.get(java.util.Calendar.YEAR) &&
        lastCal.get(java.util.Calendar.DAY_OF_YEAR) == yesterdayCal.get(java.util.Calendar.DAY_OF_YEAR)
    if (isYesterday) return "last seen yesterday at $timeStr"
    val dateStr = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(lastSeenMs))
    return "last seen $dateStr at $timeStr"
}

data class ArenaAnnouncement(
    val chatId: String,
    val title: String,
    val body: String,
    val updatedByName: String = "Smilesleep Admin",
    val updatedAtMs: Long = System.currentTimeMillis(),
)

data class ArenaSafetyReport(
    val id: String,
    val reporterUid: String,
    val reporterName: String,
    val targetUid: String,
    val targetName: String,
    val chatId: String = "",
    val messageId: String = "",
    val messageExcerpt: String = "",
    val reason: String,
    val details: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

val ARENA_REPORT_REASONS = listOf(
    "Harassment or unkindness",
    "Spam or unwanted links",
    "Inappropriate content",
    "Safety concern",
    "Other",
)

data class ArenaUserProfile(
    val userId: String,
    val handle: String,
    val displayName: String,
    val phoneNumber: String,
    val phoneNormalized: String,
    val birthDate: String,
    val bio: String = "",
    val avatarBase64: String? = null,
    val countryCode: String = "",
    val isPro: Boolean = false,
    val proRingStyle: String = ArenaProRingStyle.CLASSIC.id,
    val proAnimStyle: String = ArenaProAnimStyle.NONE.id,
    val bubbleTintId: String = "sky",
    val nameplateId: String? = null,
    val nameplateUrl: String? = null,
    val profileDesignId: String? = null,
    val profileDesignUrl: String? = null,
    val avatarDecorationId: String? = null,
    val avatarDecorationUrl: String? = null,
    val profileEffectId: String? = null,
    val profileEffectUrl: String? = null,
    val statusText: String = "",
    val statusEmoji: String = "",
    val statusExpiresAtMs: Long = 0L,
    val statusVisibility: String = "everyone",
    val autoReplyEnabled: Boolean = false,
    val autoReplyText: String = "",
    val autoReplyImageUrl: String = "",
    val homeServerCode: String = "",
    val homeServerJoinedAtMs: Long = 0L,
    val homeServerSwitchTimestamps: List<Long> = emptyList(),
    val homeServerSwitchAdsWatched: Int = 0,
    val pureSleepMinutes: Int = 0,
    val dreamCoins: Int = 0,
    val bestNightMinutes: Int = 0,
    val guardianLevel: Int = 1,
    val dreamGameUpgrades: Map<String, Int> = emptyMap(),
    val todaySleepMinutes: Int = 0,
    val avgSleepMinutes: Int = 0,
    val dailySleepJson: String = "{}",
    val sleepMoodJson: String = "{}",
    val suspended: Boolean = false,
    val suspendReason: String = "",
    val arenaUnblockApprovedAtMs: Long = 0L,
    val lastSeenMs: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun activeStatus(nowMs: Long = System.currentTimeMillis()): Pair<String, String>? {
        val txt = statusText.trim()
        if (txt.isEmpty()) return null
        if (statusExpiresAtMs > 0L && statusExpiresAtMs <= nowMs) return null
        return statusEmoji.trim() to txt
    }

    fun isOnline(nowMs: Long = System.currentTimeMillis()): Boolean =
        arenaIsOnline(lastSeenMs, nowMs)

    fun presenceLabel(nowMs: Long = System.currentTimeMillis()): String =
        arenaPresenceLabel(lastSeenMs, nowMs)
}

data class DreamGuardStats(
    val pureSleepMinutes: Int = 0,
    val dreamCoins: Int = 0,
    val bestNightMinutes: Int = 0,
    val guardianLevel: Int = 1,
    val moonLanternLv: Int = 1,
    val rainShieldLv: Int = 0,
    val lullabyChimeLv: Int = 0,
    val warmBlanketLv: Int = 0,
    val burstCharges: Int = 1,
    val freezeCharges: Int = 1,
    val hint5050Charges: Int = 2,
    val shieldCharges: Int = 1,
    val peekCharges: Int = 1,
    val coinBoostCharges: Int = 0,
) {
    fun toUpgradesMap(): Map<String, Int> = mapOf(
        "moonLantern" to moonLanternLv.coerceIn(1, 10),
        "rainShield" to rainShieldLv.coerceIn(0, 10),
        "lullabyChime" to lullabyChimeLv.coerceIn(0, 10),
        "warmBlanket" to warmBlanketLv.coerceIn(0, 10),
        "burstCharges" to burstCharges.coerceIn(0, 99),
        "freezeCharges" to freezeCharges.coerceIn(0, 99),
        "hint5050" to hint5050Charges.coerceIn(0, 99),
        "sleepShield" to shieldCharges.coerceIn(0, 99),
        "peekCrystal" to peekCharges.coerceIn(0, 99),
        "coinBoost" to coinBoostCharges.coerceIn(0, 99),
    )

    companion object {
        fun fromProfile(profile: ArenaUserProfile?): DreamGuardStats {
            if (profile == null) return DreamGuardStats()
            val u = profile.dreamGameUpgrades
            return DreamGuardStats(
                pureSleepMinutes = profile.pureSleepMinutes.coerceAtLeast(0),
                dreamCoins = profile.dreamCoins.coerceAtLeast(0),
                bestNightMinutes = profile.bestNightMinutes.coerceAtLeast(0),
                guardianLevel = profile.guardianLevel.coerceIn(1, 100),
                moonLanternLv = (u["moonLantern"] ?: 1).coerceIn(1, 10),
                rainShieldLv = (u["rainShield"] ?: 0).coerceIn(0, 10),
                lullabyChimeLv = (u["lullabyChime"] ?: 0).coerceIn(0, 10),
                warmBlanketLv = (u["warmBlanket"] ?: 0).coerceIn(0, 10),
                burstCharges = (u["burstCharges"] ?: 1).coerceIn(0, 99),
                freezeCharges = (u["freezeCharges"] ?: 1).coerceIn(0, 99),
                hint5050Charges = (u["hint5050"] ?: 2).coerceIn(0, 99),
                shieldCharges = (u["sleepShield"] ?: 1).coerceIn(0, 99),
                peekCharges = (u["peekCrystal"] ?: 1).coerceIn(0, 99),
                coinBoostCharges = (u["coinBoost"] ?: 0).coerceIn(0, 99),
            )
        }
    }
}

fun guardianRankTitle(level: Int): String = when {
    level >= 25 -> "Celestial Guardian"
    level >= 15 -> "Astral Keeper"
    level >= 10 -> "Starlight Warden"
    level >= 6 -> "Moon Sentinel"
    level >= 3 -> "Dream Watcher"
    else -> "Sleepy Sprout"
}

data class ArenaContact(
    val contactUid: String,
    val handle: String,
    val displayName: String,
    val phoneNumber: String,
    val nickname: String = "",
    val avatarBase64: String? = null,
    val isPro: Boolean = false,
    val proRingStyle: String = ArenaProRingStyle.CLASSIC.id,
    val proAnimStyle: String = ArenaProAnimStyle.NONE.id,
    val avatarDecorationUrl: String? = null,
    val nameplateUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val preferredName: String
        get() = nickname.trim().takeIf { it.isNotEmpty() }
            ?: displayName.trim().takeIf { it.isNotEmpty() }
            ?: "@$handle"
}

data class ArenaEventBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String = "Sleep Challenge",
    val rewardLabel: String = "+50 XP",
    val coverImageUrl: String? = null,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class ArenaChatRoom(
    val id: String,
    val isGlobal: Boolean = false,
    val isEvent: Boolean = false,
    val eventId: String = "",
    val eventImageUrl: String? = null,
    val eventAdminUid: String = "",
    val eventEnded: Boolean = false,
    val title: String = "Sleep Arena Lounge",
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageSenderUid: String = "",
    val lastMessageSenderName: String = "",
    val lastMessageId: String = "",
    val lastMessageAtMs: Long = 0L,
    val lastMessageDeliveredToUids: List<String> = emptyList(),
    val lastMessageReadByUids: List<String> = emptyList(),
    val typingByUid: Map<String, Long> = emptyMap(),
    val updatedAt: Long = 0L,
) {
    fun isPeerTyping(peerUid: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (peerUid.isNullOrBlank()) return false
        val ts = typingByUid[peerUid] ?: return false
        return ts > 0L && (nowMs - ts) in -5_000L..6_000L
    }

    fun lastMessageDeliveryState(peerUid: String?): ArenaMessageDeliveryState {
        if (lastMessageId.isBlank() && lastMessageAtMs <= 0L) return ArenaMessageDeliveryState.SENT
        if (peerUid != null) {
            if (peerUid in lastMessageReadByUids) return ArenaMessageDeliveryState.READ
            if (peerUid in lastMessageDeliveredToUids) return ArenaMessageDeliveryState.DELIVERED
            return ArenaMessageDeliveryState.SENT
        }
        val othersRead = lastMessageReadByUids.any { it != lastMessageSenderUid }
        if (othersRead) return ArenaMessageDeliveryState.READ
        val othersDelivered = lastMessageDeliveredToUids.any { it != lastMessageSenderUid }
        if (othersDelivered) return ArenaMessageDeliveryState.DELIVERED
        return ArenaMessageDeliveryState.SENT
    }
}

fun isEventChatId(chatId: String): Boolean = chatId.startsWith("event_")

fun eventChatIdFor(eventId: String): String =
    "event_${eventId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)}"

data class DreamQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
)

data class DreamQuizSet(
    val id: String,
    val title: String = "Midnight Mind Challenge",
    val questions: List<DreamQuizQuestion> = emptyList(),
    val createdBy: String = "",
    val playedByUids: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
)

data class FriendMemoryDuel(
    val id: String,
    val chatId: String,
    val hostUid: String,
    val hostName: String,
    val guestUid: String,
    val guestName: String,
    val memberUids: List<String> = emptyList(),
    val status: String = "invited", // invited, playing, finished, declined
    val turnUid: String = "",
    val shapes: List<Int> = emptyList(), // 16 ints (0..7 pairs)
    val matchedByUid: List<String> = emptyList(), // 16 strings ("" or uid)
    val flippedIndices: List<Int> = emptyList(), // 0..2 currently flipped indices
    val hostScore: Int = 0,
    val guestScore: Int = 0,
    val winnerUid: String = "",
    val hostActiveAtMs: Long = 0L,
    val guestActiveAtMs: Long = 0L,
    val remindedUid: String = "",
    val remindedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val createdAtMs: Long = 0L,
)

enum class ArenaMessageDeliveryState {
    PENDING_OFFLINE, // clock icon
    SENT,            // single grey tick ✓
    DELIVERED,       // double grey ticks ✓✓
    READ,            // double blue ticks ✓✓
}

data class PreSleepTask(
    val id: String,
    val title: String,
    val description: String = "",
    val coverImageSource: String = "", // HTTPS URL or data:image/... base64
    val timeTakenText: String = "",
    val scheduledTimeText: String = "",
    val importance: String = "Normal", // Essential, High, Normal, Low
    val createdAt: Long = System.currentTimeMillis(),
)

object PreSleepTaskCodec {
    fun parse(json: String): List<PreSleepTask> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim()
                    if (title.isBlank()) continue
                    add(
                        PreSleepTask(
                            id = o.optString("id").ifBlank { "pst_${i}_${title.hashCode()}" },
                            title = title,
                            description = o.optString("description").trim(),
                            coverImageSource = o.optString("cover").trim(),
                            timeTakenText = o.optString("timeTaken").trim(),
                            scheduledTimeText = o.optString("timeAt").trim(),
                            importance = o.optString("importance").trim().ifBlank { "Normal" },
                            createdAt = o.optLong("createdAt", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encode(tasks: List<PreSleepTask>): String {
        val arr = org.json.JSONArray()
        tasks.take(30).forEach { t ->
            arr.put(
                org.json.JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("description", t.description)
                    put("cover", t.coverImageSource)
                    put("timeTaken", t.timeTakenText)
                    put("timeAt", t.scheduledTimeText)
                    put("importance", t.importance)
                    put("createdAt", t.createdAt)
                },
            )
        }
        return arr.toString()
    }
}

data class ArenaMessage(
    val id: String,
    val chatId: String,
    val memberUids: List<String> = emptyList(),
    val senderUid: String,
    val senderName: String,
    val senderHandle: String,
    val senderAvatarBase64: String? = null,
    val senderIsPro: Boolean = false,
    val senderProRingStyle: String? = null,
    val senderProAnimStyle: String? = null,
    val senderAvatarDecorationUrl: String? = null,
    val senderNameplateUrl: String? = null,
    val text: String,
    val messageType: String = "TEXT", // TEXT, CHALLENGE, VOICE, STICKER, IMAGE, FILE
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,
    val challengeTitle: String? = null,
    val challengeReward: String? = null,
    val challengeStatus: String? = null, // INVITED, ACCEPTED, COMPLETED
    val voiceBase64: String? = null,
    val voiceDurationSec: Int = 0,
    val stickerUrl: String? = null,
    val mediaUrl: String? = null,
    val mediaBase64: String? = null,
    val mediaName: String? = null,
    val mediaMime: String? = null,
    val mediaSizeBytes: Long = 0L,
    val actionRoute: String? = null,
    val actionButtonsJson: String? = null,
    val broadcastTag: String? = null,
    val isAutoReply: Boolean = false,
    val isEdited: Boolean = false,
    val deletedForEveryone: Boolean = false,
    val deletedForUids: List<String> = emptyList(),
    val reactions: Map<String, String> = emptyMap(), // uid -> emoji
    val deliveredToUids: List<String> = emptyList(),
    val readByUids: List<String> = emptyList(),
    val isPendingLocal: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun deliveryStateForSender(peerUid: String?): ArenaMessageDeliveryState {
        if (isPendingLocal) return ArenaMessageDeliveryState.PENDING_OFFLINE
        if (peerUid != null) {
            if (peerUid in readByUids) return ArenaMessageDeliveryState.READ
            if (peerUid in deliveredToUids) return ArenaMessageDeliveryState.DELIVERED
            return ArenaMessageDeliveryState.SENT
        }
        val othersRead = readByUids.any { it != senderUid }
        if (othersRead) return ArenaMessageDeliveryState.READ
        val othersDelivered = deliveredToUids.any { it != senderUid }
        if (othersDelivered) return ArenaMessageDeliveryState.DELIVERED
        return ArenaMessageDeliveryState.SENT
    }
}

@Entity(tableName = "arena_outbox")
data class ArenaOutboxEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val memberUidsCsv: String,
    val senderUid: String,
    val senderName: String,
    val senderHandle: String,
    val senderAvatarBase64: String? = null,
    val senderIsPro: Boolean = false,
    val text: String,
    val messageType: String = "TEXT",
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,
    val challengeTitle: String? = null,
    val challengeReward: String? = null,
    val challengeStatus: String? = null,
    val voiceBase64: String? = null,
    val voiceDurationSec: Int = 0,
    val stickerUrl: String? = null,
    val mediaBase64: String? = null,
    val mediaName: String? = null,
    val mediaMime: String? = null,
    val mediaSizeBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toPendingArenaMessage(): ArenaMessage = ArenaMessage(
        id = id,
        chatId = chatId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        senderUid = senderUid,
        senderName = senderName,
        senderHandle = senderHandle,
        senderAvatarBase64 = senderAvatarBase64,
        senderIsPro = senderIsPro,
        text = text,
        messageType = messageType,
        replyToId = replyToId,
        replyToText = replyToText,
        replyToSenderName = replyToSenderName,
        challengeTitle = challengeTitle,
        challengeReward = challengeReward,
        challengeStatus = challengeStatus,
        voiceBase64 = voiceBase64,
        voiceDurationSec = voiceDurationSec,
        stickerUrl = stickerUrl,
        mediaBase64 = mediaBase64,
        mediaName = mediaName,
        mediaMime = mediaMime,
        mediaSizeBytes = mediaSizeBytes,
        isPendingLocal = true,
        createdAt = createdAt,
        updatedAt = createdAt,
    )
}

const val CUSTOM_GALLERY_WALLPAPER_ID = "custom_gallery"
const val CLOUD_WALLPAPER_PREFIX = "cloud_"

data class ArenaCloudWallpaper(
    val id: String,
    val title: String = "",
    val imageUrl: String = "",
    val isProOnly: Boolean = false,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class AdminSecurityConfig(
    val hasPassword: Boolean = false,
    val updatedBy: String = "",
    val updatedAt: Long = 0L,
)

data class AdminMessageSearchHit(
    val chatId: String,
    val roomTitle: String,
    val isGlobal: Boolean,
    val isEvent: Boolean,
    val message: ArenaMessage,
)

data class SleepTemplate(
    val id: String,
    val name: String,
    val description: String = "",
    val sleepType: String = "MAIN", // MAIN or NAP
    val targetMinutes: Int = 480,
    val alarmId: Long = 0L,
    val alarmLabel: String = "",
    val alarmSpecs: List<SleepAlarmSpec> = emptyList(),
    val trackId: Long = 0L,
    val trackUri: String = "",
    val trackTitle: String = "",
    val trackArtist: String = "",
    val trackThumbUrl: String = "",
    val trackSourceType: String = "",
    val musicVolume: Float = 0.85f,
    val ambientLevelsJson: String = "{}",
    val wakeNote: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class SleepAlarmSpec(
    val alarmId: Long = 0L,
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "Wake Up",
    val ringtoneUri: String = "chime:sunrise",
    val ringtoneTitle: String = "Gentle Sunrise Chime",
    val fadeInSeconds: Int = 0,
    val snoozeMinutes: Int = 9,
    val vibrate: Boolean = true,
)

object SleepTemplateCodec {
    fun parse(json: String): List<SleepTemplate> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    if (name.isBlank()) continue
                    val specsArr = o.optJSONArray("alarmSpecs")
                    val parsedSpecs = buildList {
                        if (specsArr != null) {
                            for (j in 0 until specsArr.length()) {
                                val s = specsArr.optJSONObject(j) ?: continue
                                add(
                                    SleepAlarmSpec(
                                        alarmId = s.optLong("alarmId", 0L).coerceAtLeast(0L),
                                        hour = s.optInt("hour", 7).coerceIn(0, 23),
                                        minute = s.optInt("minute", 0).coerceIn(0, 59),
                                        label = s.optString("label").trim().ifBlank { "Wake Up" },
                                        ringtoneUri = s.optString("ringtoneUri").ifBlank { "chime:sunrise" },
                                        ringtoneTitle = s.optString("ringtoneTitle").ifBlank { "Gentle Sunrise Chime" },
                                        fadeInSeconds = s.optInt("fadeInSeconds", 0).coerceIn(0, 300),
                                        snoozeMinutes = s.optInt("snoozeMinutes", 9).coerceIn(1, 60),
                                        vibrate = s.optBoolean("vibrate", true),
                                    ),
                                )
                            }
                        }
                    }
                    add(
                        SleepTemplate(
                            id = o.optString("id").ifBlank { "tpl_${i}_${name.hashCode()}" },
                            name = name,
                            description = o.optString("description").trim(),
                            sleepType = if (o.optString("sleepType") == "NAP") "NAP" else "MAIN",
                            targetMinutes = o.optInt("targetMinutes", 480).coerceIn(10, 960),
                            alarmId = o.optLong("alarmId", 0L).coerceAtLeast(0L),
                            alarmLabel = o.optString("alarmLabel").trim(),
                            alarmSpecs = parsedSpecs,
                            trackId = o.optLong("trackId", 0L).coerceAtLeast(0L),
                            trackUri = o.optString("trackUri").trim(),
                            trackTitle = o.optString("trackTitle").trim(),
                            trackArtist = o.optString("trackArtist").trim(),
                            trackThumbUrl = o.optString("trackThumbUrl").trim(),
                            trackSourceType = o.optString("trackSourceType").trim(),
                            musicVolume = o.optDouble("musicVolume", 0.85).toFloat().coerceIn(0f, 1f),
                            ambientLevelsJson = o.optString("ambientLevelsJson").ifBlank { "{}" },
                            wakeNote = o.optString("wakeNote").trim(),
                            createdAtMs = o.optLong("createdAtMs", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<SleepTemplate>): String {
        val arr = org.json.JSONArray()
        items.take(20).forEach { t ->
            arr.put(
                org.json.JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name.take(60))
                    put("description", t.description.take(180))
                    put("sleepType", if (t.sleepType == "NAP") "NAP" else "MAIN")
                    put("targetMinutes", t.targetMinutes.coerceIn(10, 960))
                    put("alarmId", t.alarmId)
                    put("alarmLabel", t.alarmLabel.take(140))
                    put(
                        "alarmSpecs",
                        org.json.JSONArray().apply {
                            t.alarmSpecs.take(10).forEach { s ->
                                put(
                                    org.json.JSONObject().apply {
                                        put("alarmId", s.alarmId)
                                        put("hour", s.hour.coerceIn(0, 23))
                                        put("minute", s.minute.coerceIn(0, 59))
                                        put("label", s.label.take(80))
                                        put("ringtoneUri", s.ringtoneUri.take(300))
                                        put("ringtoneTitle", s.ringtoneTitle.take(120))
                                        put("fadeInSeconds", s.fadeInSeconds.coerceIn(0, 300))
                                        put("snoozeMinutes", s.snoozeMinutes.coerceIn(1, 60))
                                        put("vibrate", s.vibrate)
                                    },
                                )
                            }
                        },
                    )
                    put("trackId", t.trackId)
                    put("trackUri", t.trackUri.take(600))
                    put("trackTitle", t.trackTitle.take(160))
                    put("trackArtist", t.trackArtist.take(120))
                    put("trackThumbUrl", t.trackThumbUrl.take(600))
                    put("trackSourceType", t.trackSourceType.take(40))
                    put("musicVolume", t.musicVolume.coerceIn(0f, 1f).toDouble())
                    put("ambientLevelsJson", t.ambientLevelsJson.take(1000))
                    put("wakeNote", t.wakeNote.take(300))
                    put("createdAtMs", t.createdAtMs)
                },
            )
        }
        return arr.toString()
    }
}

val APP_SURVEY_OPTIONS: List<String> = listOf(
    "Extremely well",
    "Very well",
    "Somewhat well",
    "Slightly well",
    "Not at all well",
    "Haven't seen enough to say",
)

data class UserSurveySubmission(
    val id: String,
    val userId: String,
    val userName: String,
    val userEmail: String = "",
    val countryCode: String = "",
    val rating: String,
    val note: String = "",
    val triggerContext: String = "",
    val reviewed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

const val HOME_SERVER_SWITCH_COOLDOWN_MS = 5L * 24L * 60L * 60L * 1000L
const val AUTO_REPLY_COOLDOWN_MS = 4L * 60L * 60L * 1000L

@Entity(tableName = "smile_claw_sessions")
data class SmileClawSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "New Chat",
    val modelName: String = "LFM3-1.7B-Q4_K_M.gguf",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "smile_claw_messages")
data class SmileClawMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val role: String, // "user" or "assistant"
    val content: String,
    val reasoning: String? = null,
    val toolSummaryJson: String? = null,
    val metricsText: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "smile_claw_notes")
data class SmileClawNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "smile_claw_tasks")
data class SmileClawTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val prompt: String,
    val isoDatetime: String,
    val scheduledAtMs: Long,
    val status: String = "SCHEDULED", // SCHEDULED, COMPLETED, FAILED, CANCELLED
    val workRequestId: String? = null,
    val lastResultPreview: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "smile_claw_memories")
data class SmileClawMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fact: String,
    val createdAt: Long = System.currentTimeMillis(),
)




