package com.example.knowledge

import androidx.annotation.Keep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

const val WISDOM_HUB_NAME = "WisdomHub"

val KNOWLEDGE_CATEGORIES: List<String> = listOf(
    "Learning",
    "Science",
    "Productivity",
    "Tech",
    "Health",
    "Motivation",
    "Finance",
    "Other",
)

enum class KnowledgeSortMode(val label: String) {
    LATEST("Latest"),
    MOST_VIEWED("Most Viewed"),
    MOST_LOVED("Most Loved"),
}

enum class KnowledgeFormatFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    SHORTS("Shorts"),
}

@Keep
data class SharedKnowledgeItem(
    val id: String = "",
    val videoId: String = "",
    val youtubeUrl: String = "",
    val shortVideo: Boolean = false,
    val title: String = "",
    val valuableNote: String = "",
    val category: String = "Learning",
    val authorUid: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarBase64: String? = null,
    val authorIsPro: Boolean = false,
    val authorProRingStyle: String = "classic",
    val authorProAnimStyle: String = "none",
    val authorAvatarDecorationUrl: String? = null,
    val authorNameplateUrl: String? = null,
    val viewCount: Long = 0L,
    val viewedByUids: List<String> = emptyList(),
    val lovedByUids: List<String> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
) {
    val thumbnailUrl: String
        get() = YouTubeUrlParser.thumbnailUrl(videoId)

    val loveCount: Int
        get() = lovedByUids.size

    val uniqueViewCount: Long
        get() = maxOf(viewCount, viewedByUids.size.toLong())
}

data class ParsedYouTubeLink(
    val videoId: String,
    val normalizedUrl: String,
    val isShort: Boolean,
    val thumbnailUrl: String,
    val embedUrl: String,
)

object YouTubeUrlParser {
    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

    fun isValidVideoId(id: String): Boolean = VIDEO_ID_REGEX.matches(id)

    fun thumbnailUrl(videoId: String): String =
        "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

    fun embedUrl(videoId: String): String =
        "https://www.youtube-nocookie.com/embed/$videoId?autoplay=1&playsinline=1&rel=0&modestbranding=1"

    fun parse(rawInput: String): ParsedYouTubeLink? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.US)?.removePrefix("www.")?.removePrefix("m.") ?: return null
        val path = uri.path.orEmpty()
        val segments = path.split('/').filter { it.isNotBlank() }

        var videoId: String? = null
        var isShort = false

        when (host) {
            "youtu.be" -> {
                videoId = segments.firstOrNull()
            }
            "youtube.com", "youtube-nocookie.com", "music.youtube.com" -> {
                when {
                    segments.firstOrNull().equals("shorts", ignoreCase = true) -> {
                        videoId = segments.getOrNull(1)
                        isShort = true
                    }
                    segments.firstOrNull().equals("embed", ignoreCase = true) ||
                        segments.firstOrNull().equals("live", ignoreCase = true) ||
                        segments.firstOrNull().equals("v", ignoreCase = true) -> {
                        videoId = segments.getOrNull(1)
                    }
                    path.startsWith("/watch", ignoreCase = true) -> {
                        val query = uri.rawQuery.orEmpty()
                        videoId = query.split('&')
                            .mapNotNull { pair ->
                                val idx = pair.indexOf('=')
                                if (idx <= 0) null
                                else pair.substring(0, idx) to pair.substring(idx + 1)
                            }
                            .firstOrNull { it.first == "v" }
                            ?.second
                    }
                }
            }
            else -> return null
        }

        val cleanId = videoId?.substringBefore('?')?.substringBefore('&')?.substringBefore('#')?.trim()
            ?: return null
        if (!isValidVideoId(cleanId)) return null

        val normalizedUrl = if (isShort) {
            "https://www.youtube.com/shorts/$cleanId"
        } else {
            "https://www.youtube.com/watch?v=$cleanId"
        }

        return ParsedYouTubeLink(
            videoId = cleanId,
            normalizedUrl = normalizedUrl,
            isShort = isShort,
            thumbnailUrl = thumbnailUrl(cleanId),
            embedUrl = embedUrl(cleanId),
        )
    }
}

object YouTubeOEmbedFetcher {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun fetchSuggestedTitle(normalizedYoutubeUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(normalizedYoutubeUrl, "UTF-8")
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("Accept", "application/json")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Could not fetch video title (HTTP ${resp.code})")
                }
                val body = resp.body?.string().orEmpty()
                val title = JSONObject(body).optString("title").trim()
                if (title.isBlank()) throw IllegalStateException("Video title was empty")
                title.take(160)
            }
        }
    }
}

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0).removeSuffix(".0")
    count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0).removeSuffix(".0")
    else -> count.toString()
}

fun formatRelativeTimeShort(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Just now"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        diffSec < 7L * 86_400L -> "${diffSec / 86_400L}d ago"
        diffSec < 30L * 86_400L -> "${diffSec / (7L * 86_400L)}w ago"
        else -> "${diffSec / (30L * 86_400L)}mo ago"
    }
}

fun formatMonthDayLabel(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Today"
    return SimpleDateFormat("MMM d", Locale.US).format(Date(timestampMs))
}

fun formatYearLabel(timestampMs: Long): String {
    val ms = if (timestampMs > 0L) timestampMs else System.currentTimeMillis()
    return SimpleDateFormat("yyyy", Locale.US).format(Date(ms))
}
