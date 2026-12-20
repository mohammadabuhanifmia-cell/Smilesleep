package com.example.data

import android.util.Base64
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.TimeUnit

data class UploadThingConfig(
    val apiKey: String,
    val appId: String,
    val regions: List<String>,
) {
    fun fileUrlFor(key: String): String = "https://$appId.ufs.sh/f/$key"
}

data class UploadThingStats(
    val trackCount: Int = 0,
    val totalBytes: Long = 0L,
    val appId: String = "",
    val region: String = "",
    val configured: Boolean = false,
)

private data class TrackManifestJson(
    val id: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val category: String? = null,
    val audioUrl: String? = null,
    val audioKey: String? = null,
    val thumbnailUrl: String? = null,
    val thumbnailKey: String? = null,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val uploadedAt: Long = 0L,
)

/**
 * Real UploadThing REST v6/v7 client authenticated via BuildConfig.UPLOADTHING_TOKEN
 * (configured securely via AI Studio Secrets panel / .env).
 */
class UploadThingService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val manifestAdapter = moshi.adapter(TrackManifestJson::class.java)
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val audioExtensions = setOf("mp3", "m4a", "wav", "ogg", "aac", "flac", "opus", "webm")
    private val manifestSuffix = ".smilesleep.json"

    fun parseConfig(): UploadThingConfig? {
        val raw = runCatching { BuildConfig.UPLOADTHING_TOKEN }.getOrNull().orEmpty().trim()
        if (raw.isBlank() || raw == "MY_UPLOADTHING_TOKEN") return null

        // Strip accidental wrappers like UPLOADTHING_TOKEN='...' or quotes
        val stripped = raw
            .removePrefix("UPLOADTHING_TOKEN=")
            .trim()
            .trim('"', '\'')
            .trim()
        if (stripped.isBlank() || stripped == "MY_UPLOADTHING_TOKEN") return null

        // If user pasted raw sk_live_ key directly, we still know apiKey (appId unavailable)
        if (stripped.startsWith("sk_live_") || stripped.startsWith("sk_test_")) {
            return UploadThingConfig(apiKey = stripped, appId = "", regions = listOf("sea1"))
        }

        return runCatching {
            val decodedBytes = Base64.decode(stripped, Base64.DEFAULT)
            val json = JSONObject(String(decodedBytes, Charsets.UTF_8))
            val apiKey = json.optString("apiKey").trim()
            val appId = json.optString("appId").trim()
            val regionsArr = json.optJSONArray("regions")
            val regions = mutableListOf<String>()
            if (regionsArr != null) {
                for (i in 0 until regionsArr.length()) {
                    regionsArr.optString(i).takeIf { it.isNotBlank() }?.let { regions.add(it) }
                }
            }
            if (apiKey.isBlank()) null
            else UploadThingConfig(
                apiKey = apiKey,
                appId = appId,
                regions = regions.ifEmpty { listOf("sea1") },
            )
        }.getOrNull()
    }

    fun isConfigured(): Boolean = parseConfig() != null

    fun currentStatsPreview(tracks: List<CloudExploreTrack>): UploadThingStats {
        val cfg = parseConfig()
        return UploadThingStats(
            trackCount = tracks.size,
            totalBytes = tracks.sumOf { it.fileSizeBytes },
            appId = cfg?.appId.orEmpty(),
            region = cfg?.regions?.firstOrNull().orEmpty(),
            configured = cfg != null,
        )
    }

    suspend fun listExploreTracks(): Result<List<CloudExploreTrack>> = withContext(Dispatchers.IO) {
        val cfg = parseConfig()
            ?: return@withContext Result.failure(
                IllegalStateException("UPLOADTHING_TOKEN is not configured. Add it in AI Studio Secrets."),
            )

        runCatching {
            val payload = JSONObject().put("limit", 100).put("offset", 0).toString()
            val req = Request.Builder()
                .url("https://api.uploadthing.com/v6/listFiles")
                .header("x-uploadthing-api-key", cfg.apiKey)
                .post(payload.toRequestBody(jsonMedia))
                .build()

            val fileItems = client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("UploadThing list failed (HTTP ${resp.code})")
                }
                val root = JSONObject(bodyStr)
                val filesArr = root.optJSONArray("files") ?: JSONArray()
                buildList {
                    for (i in 0 until filesArr.length()) {
                        val o = filesArr.optJSONObject(i) ?: continue
                        val key = o.optString("key")
                        if (key.isBlank()) continue
                        add(
                            ListedFile(
                                key = key,
                                name = o.optString("name"),
                                size = o.optLong("size", 0L),
                                status = o.optString("status"),
                                uploadedAt = o.optLong("uploadedAt", System.currentTimeMillis()),
                            ),
                        )
                    }
                }
            }

            val completed = fileItems.filter { it.status.equals("Uploaded", ignoreCase = true) || it.status.isBlank() }
            val manifestFiles = completed.filter { it.name.endsWith(manifestSuffix, ignoreCase = true) }

            val manifestedTracks: List<CloudExploreTrack> = coroutineScope {
                manifestFiles.map { mf ->
                    async {
                        val manifestUrl = buildFileUrl(cfg, mf.key)
                        fetchManifest(manifestUrl)?.let { m ->
                            val audioUrl = m.audioUrl?.takeIf { it.startsWith("https://") }
                                ?: m.audioKey?.takeIf { it.isNotBlank() }?.let { buildFileUrl(cfg, it) }
                                ?: return@let null
                            CloudExploreTrack(
                                id = m.id?.takeIf { it.isNotBlank() } ?: mf.key,
                                title = m.title?.trim().takeUnless { it.isNullOrBlank() } ?: "Sleep Track",
                                artist = m.artist?.trim().takeUnless { it.isNullOrBlank() } ?: "Smilesleep",
                                category = m.category?.trim().takeUnless { it.isNullOrBlank() } ?: "Sleep Music",
                                audioUrl = audioUrl,
                                audioKey = m.audioKey.orEmpty(),
                                manifestKey = mf.key,
                                thumbnailUrl = m.thumbnailUrl?.takeIf { it.startsWith("https://") },
                                thumbnailKey = m.thumbnailKey,
                                durationMs = m.durationMs,
                                fileSizeBytes = m.fileSizeBytes,
                                uploadedAt = if (m.uploadedAt > 0L) m.uploadedAt else mf.uploadedAt,
                            )
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            val coveredAudioKeys = manifestedTracks.mapNotNull { it.audioKey.takeIf { k -> k.isNotBlank() } }.toSet()

            // Also automatically display standalone audio files uploaded straight to UploadThing dashboard
            val rawAudioTracks = completed
                .filter { it.key !in coveredAudioKeys && isAudioFileName(it.name) }
                .map { af ->
                    CloudExploreTrack(
                        id = af.key,
                        title = cleanDisplayTitle(af.name),
                        artist = "Smilesleep Cloud",
                        category = "Sleep Music",
                        audioUrl = buildFileUrl(cfg, af.key),
                        audioKey = af.key,
                        manifestKey = null,
                        thumbnailUrl = null,
                        durationMs = 0L,
                        fileSizeBytes = af.size,
                        uploadedAt = af.uploadedAt,
                    )
                }

            (manifestedTracks + rawAudioTracks).sortedByDescending { it.uploadedAt }
        }
    }

    suspend fun publishTrack(
        audioFile: File,
        audioMimeType: String,
        title: String,
        artist: String,
        category: String,
        durationMs: Long,
        thumbnailBytes: ByteArray? = null,
        thumbnailMimeType: String = "image/jpeg",
        externalThumbnailUrl: String? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): Result<CloudExploreTrack> = withContext(Dispatchers.IO) {
        val cfg = parseConfig()
            ?: return@withContext Result.failure(
                IllegalStateException("UPLOADTHING_TOKEN is not configured. Add it in AI Studio Secrets."),
            )

        runCatching {
            if (!audioFile.exists() || audioFile.length() <= 0L) {
                throw IllegalArgumentException("Selected audio file is missing or empty.")
            }

            val safeExt = audioFile.extension.lowercase().takeIf { it in audioExtensions } ?: "mp3"
            val safeBase = sanitizeBaseName(title)

            // 1. Optional cover image upload
            var uploadedThumbUrl = externalThumbnailUrl?.trim()?.takeIf { it.startsWith("https://") }
            var uploadedThumbKey: String? = null
            if (thumbnailBytes != null && thumbnailBytes.isNotEmpty()) {
                onProgress(0.05f, "Uploading cover artwork…")
                val imgExt = if (thumbnailMimeType.contains("png")) "png" else "jpg"
                val imgUpload = uploadBytes(
                    cfg = cfg,
                    bytes = thumbnailBytes,
                    fileName = "${safeBase}_cover_${System.currentTimeMillis()}.$imgExt",
                    mimeType = thumbnailMimeType,
                )
                uploadedThumbKey = imgUpload.key
                uploadedThumbUrl = imgUpload.url
            }

            // 2. Upload audio file with real byte-level progress
            onProgress(0.15f, "Preparing audio upload…")
            val audioUploadName = "${safeBase}_${System.currentTimeMillis()}.$safeExt"
            val audioUpload = uploadFile(
                cfg = cfg,
                file = audioFile,
                fileName = audioUploadName,
                mimeType = audioMimeType.ifBlank { mimeForExtension(safeExt) },
                onByteProgress = { frac ->
                    onProgress(0.15f + frac * 0.72f, "Uploading audio ${(frac * 100).toInt()}%…")
                },
            )

            // 3. Upload metadata manifest JSON so Explore shows rich metadata on every phone
            onProgress(0.90f, "Publishing to Explore catalog…")
            val trackId = "ss_${System.currentTimeMillis()}"
            val now = System.currentTimeMillis()
            val manifestObj = JSONObject()
                .put("id", trackId)
                .put("title", title.trim().ifBlank { safeBase })
                .put("artist", artist.trim().ifBlank { "Smilesleep" })
                .put("category", category.trim().ifBlank { "Sleep Music" })
                .put("audioUrl", audioUpload.url)
                .put("audioKey", audioUpload.key)
                .put("thumbnailUrl", uploadedThumbUrl ?: JSONObject.NULL)
                .put("thumbnailKey", uploadedThumbKey ?: JSONObject.NULL)
                .put("durationMs", durationMs)
                .put("fileSizeBytes", audioFile.length())
                .put("uploadedAt", now)

            val manifestBytes = manifestObj.toString().toByteArray(Charsets.UTF_8)
            val manifestUpload = uploadBytes(
                cfg = cfg,
                bytes = manifestBytes,
                fileName = "${safeBase}_${now}$manifestSuffix",
                mimeType = "application/json",
            )

            onProgress(1f, "Published to Explore!")
            CloudExploreTrack(
                id = trackId,
                title = title.trim().ifBlank { safeBase },
                artist = artist.trim().ifBlank { "Smilesleep" },
                category = category.trim().ifBlank { "Sleep Music" },
                audioUrl = audioUpload.url,
                audioKey = audioUpload.key,
                manifestKey = manifestUpload.key,
                thumbnailUrl = uploadedThumbUrl,
                thumbnailKey = uploadedThumbKey,
                durationMs = durationMs,
                fileSizeBytes = audioFile.length(),
                uploadedAt = now,
            )
        }
    }

    suspend fun deleteTrack(track: CloudExploreTrack): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = parseConfig()
            ?: return@withContext Result.failure(IllegalStateException("UPLOADTHING_TOKEN is not configured."))

        runCatching {
            val keys = buildList {
                if (track.audioKey.isNotBlank()) add(track.audioKey)
                track.manifestKey?.takeIf { it.isNotBlank() }?.let { add(it) }
                track.thumbnailKey?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            if (keys.isEmpty()) throw IllegalArgumentException("No UploadThing file key found for this track.")

            val body = JSONObject().put("fileKeys", JSONArray(keys)).toString()
            val req = Request.Builder()
                .url("https://api.uploadthing.com/v6/deleteFiles")
                .header("x-uploadthing-api-key", cfg.apiKey)
                .post(body.toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Delete failed (HTTP ${resp.code})")
                }
            }
        }
    }

    private data class ListedFile(
        val key: String,
        val name: String,
        val size: Long,
        val status: String,
        val uploadedAt: Long,
    )

    private data class UploadedResult(val key: String, val url: String)

    private data class PresignedTarget(
        val key: String,
        val publicUrl: String,
        val uploadUrl: String,
        val fields: List<Pair<String, String>>,
    )

    private fun requestPresigned(
        cfg: UploadThingConfig,
        fileName: String,
        size: Long,
        mimeType: String,
    ): PresignedTarget {
        val fileObj = JSONObject()
            .put("name", fileName)
            .put("size", size)
            .put("type", mimeType)
        val payload = JSONObject()
            .put("files", JSONArray().put(fileObj))
            .put("acl", "public-read")
            .put("contentDisposition", "inline")
            .toString()

        val req = Request.Builder()
            .url("https://api.uploadthing.com/v6/uploadFiles")
            .header("x-uploadthing-api-key", cfg.apiKey)
            .post(payload.toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("UploadThing init failed (HTTP ${resp.code})")
            }
            val root = JSONObject(bodyStr)
            val dataArr = root.optJSONArray("data")
                ?: throw IllegalStateException("Unexpected UploadThing response.")
            val item = dataArr.optJSONObject(0)
                ?: throw IllegalStateException("Missing presigned upload target.")
            val key = item.optString("key").ifBlank { item.optString("fileKey") }
            val returnedUrl = item.optString("url").takeIf { it.startsWith("https://") }
            val publicUrl = if (cfg.appId.isNotBlank()) buildFileUrl(cfg, key) else (returnedUrl ?: "https://utfs.io/f/$key")

            val presigned = item.optJSONObject("presignedUrl")
            val uploadUrl = presigned?.optString("url").takeUnless { it.isNullOrBlank() }
                ?: item.optString("uploadUrl").takeUnless { it.isBlank() }
                ?: throw IllegalStateException("UploadThing did not return an upload URL.")

            val fieldsObj = presigned?.optJSONObject("fields") ?: item.optJSONObject("fields")
            val fields = mutableListOf<Pair<String, String>>()
            if (fieldsObj != null) {
                val iter = fieldsObj.keys()
                while (iter.hasNext()) {
                    val k = iter.next()
                    fields.add(k to fieldsObj.optString(k))
                }
            }

            return PresignedTarget(key = key, publicUrl = publicUrl, uploadUrl = uploadUrl, fields = fields)
        }
    }

    private fun uploadBytes(
        cfg: UploadThingConfig,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): UploadedResult {
        val target = requestPresigned(cfg, fileName, bytes.size.toLong(), mimeType)
        val body = if (target.fields.isNotEmpty()) {
            MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .apply {
                    target.fields.forEach { (k, v) -> addFormDataPart(k, v) }
                    addFormDataPart("file", fileName, bytes.toRequestBody(mimeType.toMediaType()))
                }
                .build()
        } else {
            bytes.toRequestBody(mimeType.toMediaType())
        }

        val req = Request.Builder()
            .url(target.uploadUrl)
            .apply {
                if (target.fields.isNotEmpty()) post(body) else put(body)
            }
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 204) {
                throw IllegalStateException("Storage upload failed (HTTP ${resp.code})")
            }
        }
        return UploadedResult(key = target.key, url = target.publicUrl)
    }

    private fun uploadFile(
        cfg: UploadThingConfig,
        file: File,
        fileName: String,
        mimeType: String,
        onByteProgress: (Float) -> Unit,
    ): UploadedResult {
        val fileLen = file.length()
        val target = requestPresigned(cfg, fileName, fileLen, mimeType)

        val streamingBody = object : RequestBody() {
            override fun contentType() = mimeType.toMediaType()
            override fun contentLength(): Long = fileLen
            override fun writeTo(sink: BufferedSink) {
                var uploaded = 0L
                val buffer = ByteArray(16 * 1024)
                FileInputStream(file).use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        sink.write(buffer, 0, read)
                        uploaded += read
                        if (fileLen > 0) {
                            onByteProgress((uploaded.toFloat() / fileLen).coerceIn(0f, 1f))
                        }
                    }
                }
            }
        }

        val req = if (target.fields.isNotEmpty()) {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .apply {
                    target.fields.forEach { (k, v) -> addFormDataPart(k, v) }
                    addFormDataPart("file", fileName, streamingBody)
                }
                .build()
            Request.Builder().url(target.uploadUrl).post(multipart).build()
        } else {
            Request.Builder().url(target.uploadUrl).put(streamingBody).build()
        }

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 204) {
                throw IllegalStateException("Audio upload failed (HTTP ${resp.code})")
            }
        }
        return UploadedResult(key = target.key, url = target.publicUrl)
    }

    private fun fetchManifest(url: String): TrackManifestJson? {
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SmilesleepAndroid/1.0").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                manifestAdapter.fromJson(body)
            }
        }.getOrNull()
    }

    private fun buildFileUrl(cfg: UploadThingConfig, key: String): String {
        return if (cfg.appId.isNotBlank()) cfg.fileUrlFor(key) else "https://utfs.io/f/$key"
    }

    private fun isAudioFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in audioExtensions
    }

    private fun cleanDisplayTitle(rawName: String): String {
        return rawName.substringBeforeLast('.')
            .replace(Regex("_[0-9]{10,}$"), "")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "Sleep Track" }
    }

    private fun sanitizeBaseName(raw: String): String {
        return raw.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').take(40).ifBlank { "smilesleep_track" }
    }

    private fun mimeForExtension(ext: String): String = when (ext.lowercase()) {
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "ogg" -> "audio/ogg"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        "opus" -> "audio/opus"
        "webm" -> "audio/webm"
        else -> "audio/mpeg"
    }
}
