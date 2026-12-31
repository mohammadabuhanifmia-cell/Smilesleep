package com.example.data

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceAudioScanResult(
    val tracks: List<TrackEntity>,
    val succeeded: Boolean,
    val errorMessage: String? = null,
)

class MediaStoreScanner(private val context: Context) {

    suspend fun scanDeviceAudio(): List<TrackEntity> = scanDeviceAudioDetailed().tracks

    suspend fun scanDeviceAudioDetailed(): DeviceAudioScanResult = withContext(Dispatchers.IO) {
        val collectionsToTry = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL))
            }
            add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }.distinct()

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.IS_PENDING)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.MediaColumns.IS_TRASHED)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val seenUris = HashSet<String>()
        val tracks = mutableListOf<TrackEntity>()
        var anyQuerySucceeded = false
        var lastError: String? = null
        val artworkBase = Uri.parse("content://media/external/audio/albumart")

        for (collection in collectionsToTry) {
            val res = runCatching {
                context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                    anyQuerySucceeded = true
                    val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                    val displayCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                    val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                    val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                    val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                    val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                    val pendingCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.IS_PENDING)
                    } else {
                        -1
                    }
                    val trashedCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.IS_TRASHED)
                    } else {
                        -1
                    }

                    if (idCol < 0) return@use

                    while (cursor.moveToNext()) {
                        val isPending = pendingCol >= 0 && !cursor.isNull(pendingCol) && cursor.getInt(pendingCol) == 1
                        val isTrashed = trashedCol >= 0 && !cursor.isNull(trashedCol) && cursor.getInt(trashedCol) == 1
                        if (isPending || isTrashed) continue

                        val id = cursor.getLongOrZero(idCol)
                        if (id <= 0L) continue

                        val size = cursor.getLongOrZero(sizeCol)
                        val duration = cursor.getLongOrZero(durCol)
                        val displayName = cursor.getStringOrNull(displayCol)?.trim().orEmpty()
                        // Skip completely empty or phantom MediaStore rows
                        if (size <= 0L && duration <= 0L && displayName.isBlank()) continue

                        val canonicalUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ).toString()
                        if (!seenUris.add(canonicalUri)) continue

                        val rawTitle = cursor.getStringOrNull(titleCol)?.trim()
                        val cleanedDisplay = displayName.substringBeforeLast('.').trim()
                        val title = when {
                            !rawTitle.isNullOrBlank() && rawTitle != "<unknown>" -> rawTitle
                            cleanedDisplay.isNotBlank() -> cleanedDisplay
                            else -> "Audio Track"
                        }

                        val rawArtist = cursor.getStringOrNull(artistCol)?.trim()
                        val artist = rawArtist
                            ?.takeUnless { it.isBlank() || it.equals("<unknown>", ignoreCase = true) }
                            ?: "Device Audio"

                        val albumId = cursor.getLongOrZero(albumCol)
                        val artUri = if (albumId > 0L) {
                            ContentUris.withAppendedId(artworkBase, albumId).toString()
                        } else {
                            null
                        }

                        val addedSec = cursor.getLongOrZero(dateCol)
                        val addedMs = if (addedSec > 0L) addedSec * 1000L else System.currentTimeMillis()

                        tracks.add(
                            TrackEntity(
                                title = title,
                                artist = artist,
                                sourceType = TrackSourceType.LOCAL_MEDIASTORE.name,
                                uri = canonicalUri,
                                thumbnailUri = artUri,
                                durationMs = duration.coerceAtLeast(0L),
                                fileSizeBytes = size.coerceAtLeast(0L),
                                addedAt = addedMs,
                            ),
                        )
                    }
                }
            }
            if (res.isFailure) {
                lastError = res.exceptionOrNull()?.localizedMessage ?: "Audio storage query failed"
            }
            if (tracks.isNotEmpty()) break
        }

        DeviceAudioScanResult(
            tracks = tracks,
            succeeded = anyQuerySucceeded,
            errorMessage = if (anyQuerySucceeded) null else lastError,
        )
    }

    suspend fun inspectSafAudioUri(uri: Uri): TrackEntity = withContext(Dispatchers.IO) {
        var displayName = "Imported Audio"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) {
                        displayName = c.getString(nameIdx)?.substringBeforeLast('.')?.ifBlank { displayName } ?: displayName
                    }
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) {
                        sizeBytes = c.getLong(sizeIdx)
                    }
                }
            }
        }

        var durationMs = 0L
        var artist = "Imported File"
        var title = displayName
        val retriever = android.media.MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it }
            durationMs = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        }
        runCatching { retriever.release() }

        TrackEntity(
            title = title,
            artist = artist,
            sourceType = TrackSourceType.IMPORTED_SAF.name,
            uri = uri.toString(),
            durationMs = durationMs,
            fileSizeBytes = sizeBytes,
            addedAt = System.currentTimeMillis(),
        )
    }
}

private fun Cursor.getStringOrNull(colIdx: Int): String? {
    if (colIdx < 0 || isNull(colIdx)) return null
    return runCatching { getString(colIdx) }.getOrNull()
}

private fun Cursor.getLongOrZero(colIdx: Int): Long {
    if (colIdx < 0 || isNull(colIdx)) return 0L
    return runCatching { getLong(colIdx) }.getOrDefault(0L)
}
