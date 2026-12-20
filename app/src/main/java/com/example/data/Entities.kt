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
    HOME("Go Home"),
}

@Entity(tableName = "notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val type: String = "INFO", // WELCOME, BEDTIME, FAJR, EXPLORE_NEW, SYSTEM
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

val STARTER_SLEEP_STORIES = listOf(
    SleepStory(
        id = "starter_478_breath",
        title = "The 4-7-8 Breath for Racing Minds",
        subtitle = "Slow your heart rate in under two minutes with this gentle bedtime rhythm.",
        body = "When the room goes quiet, thoughts often get louder. Instead of fighting them, give your breath a soft rhythm.\n\n1. Inhale quietly through your nose for 4 calm seconds.\n2. Pause and hold gently for 7 seconds — let your shoulders drop.\n3. Exhale slowly through your mouth for 8 seconds like a warm sigh.\n\nRepeat just four rounds while soft rain plays softly in Smilesleep. Most people feel a noticeable wave of stillness by the third cycle.\n\nTip: Pair this with the 30-minute Sleep Timer so your audio fades out smoothly once you drift off.",
        category = "Quick Tip",
        authorName = "Ismail Mohammed",
        readMinutes = 2,
        isBundledStarter = true,
    ),
    SleepStory(
        id = "starter_rain_science",
        title = "Why Steady Rain Sounds Help You Sleep Deeper",
        subtitle = "The gentle science behind acoustic masking and calm nighttime environments.",
        body = "Sudden tiny noises — a distant door, traffic outside, a ticking clock — trigger the brain's alert system even during light sleep.\n\nSteady rain and soft brown noise create a warm sound blanket. Because their volume changes smoothly without sharp spikes, your brain stops scanning for interruptions and settles into deeper, more restorative rest.\n\nTry layering Light Rain at 65% with Soft Brown Noise at 25% in Library → Sleep Sounds. It mimics a cozy rainy night by a quiet window, giving you a safe and comforting space to unwind.",
        category = "Sleep Science",
        authorName = "Smilesleep Editorial",
        readMinutes = 3,
        isBundledStarter = true,
    ),
    SleepStory(
        id = "starter_fajr_ritual",
        title = "A Peaceful 10-Minute Wind-Down Before Sleep & Fajr",
        subtitle = "Simple habits to close the day with gratitude and wake calmly at dawn.",
        body = "Good mornings begin the night before. Giving yourself ten screen-free minutes helps your mind release unfinished worries.\n\n• Dim your phone brightness and turn on Dim Night Mode in Smilesleep.\n• Put your phone face-down with your favorite soft loop or spiritual track.\n• Whisper three quiet things you are grateful for today.\n• Let Smilesleep's local Fajr wake-up reminder call you gently at dawn.\n\nRest well tonight. Tomorrow arrives softly.",
        category = "Spiritual Peace",
        authorName = "Ismail Mohammed",
        readMinutes = 4,
        isBundledStarter = true,
    ),
)


