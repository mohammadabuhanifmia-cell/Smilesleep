package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stream
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.data.DownloadState
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import com.example.ui.components.PillSearchBar
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    DEVICE("Device"),
    DOWNLOADED("Offline"),
    YOUTUBE("YouTube"),
    FAVORITES("Favorites"),
}

@Composable
fun LibraryScreen(
    tracks: List<TrackEntity>,
    playback: PlaybackSnapshot,
    downloadState: DownloadState,
    audioPermissionGranted: Boolean,
    isScanning: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onScanDeviceMusic: () -> Unit,
    onPickSafFiles: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onOpenExternal: (String) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    onCancelDownload: () -> Unit,
    onClearDownloadError: () -> Unit,
) {
    val smile = SmileTheme.colors
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }

    val visibleTracks = remember(tracks, selectedFilter, searchQuery) {
        tracks.filter { track ->
            val matchesFilter = when (selectedFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.DEVICE -> track.parsedSource == TrackSourceType.LOCAL_MEDIASTORE ||
                    track.parsedSource == TrackSourceType.IMPORTED_SAF
                LibraryFilter.DOWNLOADED -> track.parsedSource == TrackSourceType.DOWNLOADED_URL ||
                    track.parsedSource == TrackSourceType.STREAM_URL
                LibraryFilter.YOUTUBE -> track.parsedSource == TrackSourceType.YOUTUBE_LINK
                LibraryFilter.FAVORITES -> track.isFavorite
            }
            val matchesQuery = searchQuery.isBlank() ||
                track.title.contains(searchQuery, ignoreCase = true) ||
                track.artist.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp),
        ) {
            // Illustrated Hero Banner with embedded counts & scan button
            item {
                val deviceCount = remember(tracks) {
                    tracks.count {
                        it.parsedSource == TrackSourceType.LOCAL_MEDIASTORE ||
                            it.parsedSource == TrackSourceType.IMPORTED_SAF
                    }
                }
                val offlineCount = remember(tracks) {
                    tracks.count {
                        it.parsedSource == TrackSourceType.DOWNLOADED_URL ||
                            it.parsedSource == TrackSourceType.STREAM_URL
                    }
                }
                val favCount = remember(tracks) { tracks.count { it.isFavorite } }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xFF1A2340),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(176.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_library_hero),
                            contentDescription = "Your sleep audio library",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF121A35).copy(alpha = 0.88f),
                                            Color(0xFF1E2B54).copy(alpha = 0.58f),
                                            Color(0xFF121A35).copy(alpha = 0.18f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.18f),
                                    ) {
                                        Text(
                                            text = "PERSONAL COLLECTION",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Your Library",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${tracks.size} saved track${if (tracks.size == 1) "" else "s"} ready for bedtime",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.84f),
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (audioPermissionGranted) onScanDeviceMusic() else onRequestAudioPermission()
                                        }
                                        .testTag("scan_device_music_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isScanning) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = "Scan phone music",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Device" to deviceCount,
                                    "Offline" to offlineCount,
                                    "Favorites" to favCount,
                                ).forEach { (label, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.Black.copy(alpha = 0.30f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color(0xFFFDE68A),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.90f),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Triple("Scan Phone", Icons.Rounded.Refresh) {
                            if (audioPermissionGranted) onScanDeviceMusic() else onRequestAudioPermission()
                        },
                        Triple("Pick Files", Icons.Rounded.FolderOpen, onPickSafFiles),
                        Triple("Paste Link", Icons.Rounded.Link, onOpenAddSheet),
                    ).forEach { (label, icon, action) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = action),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            item {
                PillSearchBar(
                    query = searchQuery,
                    placeholder = "Search songs, artists, or saved links",
                    onQueryChange = onSearchQueryChange,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            // Active Download Banner
            if (downloadState.isDownloading || downloadState.error != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (downloadState.error != null) smile.alertBg else smile.infoBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (downloadState.error != null) "Download Failed" else "Downloading Audio Offline…",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (downloadState.error != null) smile.alertText else smile.infoText,
                                    )
                                    Text(
                                        text = downloadState.error ?: downloadState.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = (if (downloadState.error != null) smile.alertText else smile.infoText).copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (downloadState.isDownloading) onCancelDownload() else onClearDownloadError()
                                    },
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                                }
                            }
                            if (downloadState.isDownloading) {
                                Spacer(Modifier.height(8.dp))
                                if (downloadState.progress >= 0f) {
                                    LinearProgressIndicator(
                                        progress = { downloadState.progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (downloadState.totalBytes > 0) {
                                        "${FormatUtils.formatBytes(downloadState.bytesDownloaded)} / ${FormatUtils.formatBytes(downloadState.totalBytes)}"
                                    } else {
                                        FormatUtils.formatBytes(downloadState.bytesDownloaded)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = smile.infoText,
                                )
                            }
                        }
                    }
                }
            }

            // Permission callout if phone audio isn't granted yet
            if (!audioPermissionGranted) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.alertBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show all songs on your phone",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = smile.alertText,
                                )
                                Text(
                                    text = "Allow audio access to search and play your local music automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = smile.alertText.copy(alpha = 0.85f),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = onRequestAudioPermission) {
                                Text("Allow", fontWeight = FontWeight.Bold, color = smile.alertBadge)
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(LibraryFilter.entries) { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = smile.cardSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = smile.divider,
                            ),
                        )
                    }
                }
            }

            if (visibleTracks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_library_hero),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape),
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "No matches found" else "Add your sleep music",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Choose audio files from your phone, download a direct MP3/M4A link, or save YouTube bookmarks with title and thumbnail.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onPickSafFiles,
                                    shape = RoundedCornerShape(24.dp),
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick Files")
                                }
                                OutlinedButton(
                                    onClick = onOpenAddSheet,
                                    shape = RoundedCornerShape(24.dp),
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Paste Link")
                                }
                            }
                        }
                    }
                }
            } else {
                items(visibleTracks, key = { it.id }) { track ->
                    val isCurrent = playback.activeTrack?.id == track.id
                    TrackRowCard(
                        track = track,
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && playback.isMusicPlaying,
                        onPlay = { onPlayTrack(track) },
                        onOpenExternal = { track.externalUrl?.let(onOpenExternal) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onDelete = { onDeleteTrack(track) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenAddSheet,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 16.dp)
                .testTag("add_audio_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add audio or link")
        }
    }
}

@Composable
private fun TrackRowCard(
    track: TrackEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onOpenExternal: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val sourceLabel = when (track.parsedSource) {
        TrackSourceType.LOCAL_MEDIASTORE -> "Device"
        TrackSourceType.IMPORTED_SAF -> "Imported"
        TrackSourceType.DOWNLOADED_URL -> "Offline"
        TrackSourceType.STREAM_URL -> "Stream"
        TrackSourceType.YOUTUBE_LINK -> if (track.isPlayableInApp) "Audio Ready" else "Link Only"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onPlay() },
        shape = RoundedCornerShape(18.dp),
        color = smile.cardSurface,
        border = BorderStroke(
            width = if (isCurrent) 2.dp else 1.dp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else smile.divider,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center,
            ) {
                com.example.ui.components.TrackArtworkThumb(
                    track = track,
                    size = 54.dp,
                    cornerRadius = 13.dp,
                    showCornerBadge = true,
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.Black.copy(alpha = 0.38f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (track.parsedSource == TrackSourceType.YOUTUBE_LINK) smile.coralSoft else smile.blueSoft,
                    ) {
                        Text(
                            text = sourceLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (track.parsedSource == TrackSourceType.YOUTUBE_LINK) smile.coralIcon else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.durationMs > 0L) append(" • ${FormatUtils.formatDurationMs(track.durationMs)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (track.parsedSource == TrackSourceType.YOUTUBE_LINK && track.externalUrl != null) {
                IconButton(onClick = onOpenExternal) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open on YouTube",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Toggle favorite",
                    tint = if (track.isFavorite) smile.coralIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete track",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
