package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class DownloadState(
    val isDownloading: Boolean = false,
    val url: String = "",
    val title: String = "",
    val progress: Float = 0f, // 0..1, -1 indeterminate
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val error: String? = null,
)

data class DownloadedAudioResult(
    val filePath: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val detectedTitle: String,
    val detectedArtist: String,
)

class AudioDownloadManager(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    private val _state = MutableStateFlow(DownloadState())
    val state: StateFlow<DownloadState> = _state.asStateFlow()

    @Volatile
    private var cancelRequested = false

    fun cancelActiveDownload() {
        cancelRequested = true
    }

    suspend fun downloadAudio(url: String, preferredTitle: String): Result<DownloadedAudioResult> =
        withContext(Dispatchers.IO) {
            cancelRequested = false
            val trimmed = url.trim()
            if (!trimmed.startsWith("https://")) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please use a secure https:// direct audio link (.mp3, .m4a, .ogg, .wav)."),
                )
            }

            _state.value = DownloadState(
                isDownloading = true,
                url = trimmed,
                title = preferredTitle.ifBlank { guessFileName(trimmed) },
                progress = -1f,
            )

            var tempFile: File? = null
            try {
                val request = Request.Builder()
                    .url(trimmed)
                    .header("User-Agent", "SmilesleepAndroid/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Server returned HTTP ${response.code}.")
                    }
                    val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                    if (contentType.contains("text/html")) {
                        throw IllegalArgumentException("This link points to a web page, not a direct audio file.")
                    }

                    val body = response.body ?: throw IllegalStateException("Empty download response.")
                    val totalBytes = body.contentLength()
                    val ext = guessExtension(trimmed, contentType)
                    val safeName = sanitizeFileName(preferredTitle.ifBlank { guessFileName(trimmed) })
                    val targetFile = File(downloadsDir, "${safeName}_${System.currentTimeMillis()}.$ext")
                    tempFile = File(downloadsDir, "${targetFile.name}.part")

                    var downloaded = 0L
                    val buffer = ByteArray(8 * 1024)
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            while (true) {
                                if (cancelRequested) throw CancellationException("Download canceled")
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val pct = if (totalBytes > 0) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else -1f
                                _state.value = _state.value.copy(
                                    progress = pct,
                                    bytesDownloaded = downloaded,
                                    totalBytes = totalBytes,
                                )
                            }
                            output.flush()
                        }
                    }

                    if (!tempFile!!.renameTo(targetFile)) {
                        tempFile!!.copyTo(targetFile, overwrite = true)
                        tempFile!!.delete()
                    }
                    tempFile = null

                    val metadata = extractMetadata(targetFile.absolutePath)
                    _state.value = DownloadState()
                    Result.success(
                        DownloadedAudioResult(
                            filePath = targetFile.absolutePath,
                            fileSizeBytes = targetFile.length(),
                            durationMs = metadata.durationMs,
                            detectedTitle = preferredTitle.ifBlank {
                                metadata.title.ifBlank { guessFileName(trimmed) }
                            },
                            detectedArtist = metadata.artist.ifBlank { "Downloaded Audio" },
                        ),
                    )
                }
            } catch (ce: CancellationException) {
                tempFile?.delete()
                _state.value = DownloadState(error = "Download canceled")
                Result.failure(ce)
            } catch (t: Throwable) {
                tempFile?.delete()
                val msg = t.message ?: "Download failed. Check your connection and URL."
                _state.value = DownloadState(error = msg)
                Result.failure(t)
            }
        }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun getDownloadedStorageBytes(): Long {
        return downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun deleteFileIfOwned(path: String): Boolean {
        val file = File(path)
        return if (file.exists() && file.parentFile?.absolutePath == downloadsDir.absolutePath) {
            file.delete()
        } else {
            false
        }
    }

    fun clearAllDownloads(): Long {
        val bytes = getDownloadedStorageBytes()
        downloadsDir.listFiles()?.forEach { it.delete() }
        return bytes
    }

    private data class AudioMeta(val title: String = "", val artist: String = "", val durationMs: Long = 0L)

    private fun extractMetadata(filePath: String): AudioMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            AudioMeta(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty(),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
            )
        } catch (_: Exception) {
            AudioMeta()
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun guessExtension(url: String, contentType: String): String {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return when {
            path.endsWith(".m4a") || contentType.contains("mp4") -> "m4a"
            path.endsWith(".aac") || contentType.contains("aac") -> "aac"
            path.endsWith(".ogg") || contentType.contains("ogg") -> "ogg"
            path.endsWith(".wav") || contentType.contains("wav") -> "wav"
            path.endsWith(".flac") || contentType.contains("flac") -> "flac"
            path.endsWith(".opus") || contentType.contains("opus") -> "opus"
            else -> "mp3"
        }
    }

    private fun guessFileName(url: String): String {
        val seg = url.substringBefore('?').substringBefore('#').substringAfterLast('/')
        return seg.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
            .ifBlank { "Sleep Track" }
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').take(40).ifBlank { "audio" }
    }
}
