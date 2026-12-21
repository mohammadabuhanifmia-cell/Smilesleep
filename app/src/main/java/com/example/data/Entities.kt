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
    val fadeInSeconds: Int = 30,
    val snoozeMinutes: Int = 9,
    val vibrate: Boolean = true,
    val isOneShotSleepWake: Boolean = false,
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
    COMMUNITY("Sleep Circle"),
    PRAYER_ADHAN("Prayer & Adhan"),
    HOME("Go Home"),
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
    val coverImageUrl: String? = null,
    val readMinutes: Int = 3,
    val createdAt: Long = System.currentTimeMillis(),
    val isBundledStarter: Boolean = false,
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

val SLEEP_AVATAR_STYLES = listOf(
    "moon",
    "star",
    "cloud",
    "wave",
    "lantern",
    "owl",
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

data class SleepCircleMember(
    val userId: String,
    val displayName: String,
    val avatarStyle: String = "moon",
    val xp: Long = 0L,
    val level: Int = 1,
    val totalMinutes: Long = 0L,
    val sessionsCompleted: Int = 0,
    val streakDays: Int = 0,
    val statusNote: String = "Winding down peacefully",
    val lastActiveMs: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class SleepCheer(
    val id: String,
    val senderUid: String,
    val senderName: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis(),
)
