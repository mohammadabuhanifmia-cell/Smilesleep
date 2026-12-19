package com.example.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreScanner(private val context: Context) {

    suspend fun scanDeviceAudio(): List<TrackEntity> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<TrackEntity>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                val artworkBase = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val albumId = cursor.getLong(albumCol)
                    val artUri = ContentUris.withAppendedId(artworkBase, albumId).toString()
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Audio Track"
                    val artist = cursor.getString(artistCol)
                        ?.takeUnless { it.isBlank() || it == "<unknown>" } ?: "Device Audio"
                    val duration = cursor.getLong(durCol)
                    val size = cursor.getLong(sizeCol)
                    val added = cursor.getLong(dateCol) * 1000L

                    tracks.add(
                        TrackEntity(
                            title = title,
                            artist = artist,
                            sourceType = TrackSourceType.LOCAL_MEDIASTORE.name,
                            uri = contentUri.toString(),
                            thumbnailUri = artUri,
                            durationMs = duration,
                            fileSizeBytes = size,
                            addedAt = if (added > 0L) added else System.currentTimeMillis(),
                        ),
                    )
                }
            }
        }
        tracks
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
                    if (nameIdx >= 0) {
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
