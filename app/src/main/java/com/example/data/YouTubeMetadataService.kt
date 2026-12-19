package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class YouTubeMetadata(
    val videoId: String,
    val title: String,
    val authorName: String,
    val thumbnailUrl: String,
    val watchUrl: String,
)

private data class OEmbedResponse(
    val title: String? = null,
    @Json(name = "author_name") val authorName: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
)

class YouTubeMetadataService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(OEmbedResponse::class.java)

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        val patterns = listOf(
            Regex("""(?:youtube\.com/watch\?.*v=|youtu\.be/|youtube\.com/shorts/|youtube\.com/embed/|music\.youtube\.com/watch\?.*v=)([A-Za-z0-9_-]{11})"""),
            Regex("""^([A-Za-z0-9_-]{11})$"""),
        )
        for (pattern in patterns) {
            val match = pattern.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    fun isYouTubeUrl(url: String): Boolean = extractVideoId(url) != null

    fun isDirectAudioUrl(url: String): Boolean {
        val clean = url.trim().lowercase()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) return false
        val path = clean.substringBefore('?').substringBefore('#')
        return path.endsWith(".mp3") || path.endsWith(".m4a") ||
            path.endsWith(".aac") || path.endsWith(".ogg") ||
            path.endsWith(".wav") || path.endsWith(".flac") ||
            path.endsWith(".opus") || path.endsWith(".webm")
    }

    suspend fun fetchMetadata(rawUrl: String): Result<YouTubeMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val videoId = extractVideoId(rawUrl)
                ?: throw IllegalArgumentException("Please enter a valid YouTube video URL (youtube.com or youtu.be).")
            val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
            val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
            val request = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("User-Agent", "SmilesleepAndroid/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Could not load YouTube details (HTTP ${response.code}). Check the link or connection.")
                }
                val body = response.body?.string()
                    ?: throw IllegalStateException("Empty response from YouTube.")
                val parsed = adapter.fromJson(body)
                    ?: throw IllegalStateException("Unexpected response format from YouTube.")
                val thumb = parsed.thumbnailUrl?.takeIf { it.startsWith("https://") }
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                YouTubeMetadata(
                    videoId = videoId,
                    title = parsed.title?.trim().takeUnless { it.isNullOrBlank() } ?: "YouTube Audio ($videoId)",
                    authorName = parsed.authorName?.trim().takeUnless { it.isNullOrBlank() } ?: "YouTube",
                    thumbnailUrl = thumb,
                    watchUrl = canonicalUrl,
                )
            }
        }
    }
}
