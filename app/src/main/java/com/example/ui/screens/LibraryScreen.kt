package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.data.DownloadState
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import com.example.ui.components.PillSearchBar
import com.example.ui.components.TrackArtworkThumb
import com.example.ui.components.rememberMonoPalette
import com.example.util.FormatUtils

private val CrimsonAccent = Color(0xFFDC2626)
private val AmberAccent = Color(0xFFB45309)
private val EmeraldAccent = Color(0xFF16A34A)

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
    onOpenAudioSettings: () -> Unit = {},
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
    val mono = rememberMonoPalette()
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }

    val countsByFilter = remember(tracks) {
        val device = tracks.count {
            it.parsedSource == TrackSourceType.LOCAL_MEDIASTORE ||
                it.parsedSource == TrackSourceType.IMPORTED_SAF
        }
        val offline = tracks.count {
            it.parsedSource == TrackSourceType.DOWNLOADED_URL ||
                it.parsedSource == TrackSourceType.STREAM_URL
        }
        val yt = tracks.count { it.parsedSource == TrackSourceType.YOUTUBE_LINK }
        val fav = tracks.count { it.isFavorite }
        mapOf(
            LibraryFilter.ALL to tracks.size,
            LibraryFilter.DEVICE to device,
            LibraryFilter.DOWNLOADED to offline,
            LibraryFilter.YOUTUBE to yt,
            LibraryFilter.FAVORITES to fav,
        )
    }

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

    val pulseTransition = rememberInfiniteTransition(label = "lib_playing_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp),
        ) {
            // Luxury Editorial Hero Card (Zero Blue)
            item {
                val deviceCount = countsByFilter[LibraryFilter.DEVICE] ?: 0
                val offlineCount = countsByFilter[LibraryFilter.DOWNLOADED] ?: 0
                val favCount = countsByFilter[LibraryFilter.FAVORITES] ?: 0

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0B0B0D),
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 0.dp,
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
                            alpha = 0.30f,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF0B0B0D).copy(alpha = 0.94f),
                                            Color(0xFF151518).copy(alpha = 0.78f),
                                            Color(0xFF0B0B0D).copy(alpha = 0.45f),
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
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                    ) {
                                        Text(
                                            text = "PERSONAL COLLECTION",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                letterSpacing = 0.9.sp,
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                                        color = Color.White.copy(alpha = 0.80f),
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !isScanning) {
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
                                                contentDescription = "Refresh device audio",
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
                                        color = Color.Black.copy(alpha = 0.36f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.86f),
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

            // Active Track Spotlight Strip (if an in-app track is loaded)
            val activeTrack = playback.activeTrack
            if (activeTrack != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = mono.pill,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onPlayTrack(activeTrack) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtworkThumb(
                                track = activeTrack,
                                size = 40.dp,
                                cornerRadius = 10.dp,
                                showCornerBadge = false,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .alpha(if (playback.isMusicPlaying) pulseAlpha else 0.45f)
                                            .clip(CircleShape)
                                            .background(if (playback.isMusicPlaying) EmeraldAccent else mono.muted),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (playback.isMusicPlaying) "NOW PLAYING" else "PAUSED IN PLAYER",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp,
                                            fontSize = 10.sp,
                                        ),
                                        color = mono.muted,
                                    )
                                }
                                Text(
                                    text = activeTrack.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(20.dp),
                            )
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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isScanning) {
                                if (audioPermissionGranted) onScanDeviceMusic() else onRequestAudioPermission()
                            }
                            .testTag("library_refresh_action"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = mono.ink,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh device audio",
                                    tint = mono.ink,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isScanning) "Scanning" else "Refresh",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = mono.ink,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    listOf(
                        Triple("Pick Files", Icons.Rounded.FolderOpen, onPickSafFiles),
                        Triple("Paste Link", Icons.Rounded.Link, onOpenAddSheet),
                    ).forEach { (label, icon, action) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = action),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = mono.ink,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = mono.ink,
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

            // Active Download Banner (Strict Monochrome / Crimson — Zero Blue)
            if (downloadState.isDownloading || downloadState.error != null) {
                item {
                    val isError = downloadState.error != null
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, if (isError) CrimsonAccent.copy(alpha = 0.45f) else mono.divider),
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
                                        text = if (isError) "Download Failed" else "Saving Audio Offline…",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isError) CrimsonAccent else mono.ink,
                                    )
                                    Text(
                                        text = downloadState.error ?: downloadState.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (downloadState.isDownloading) onCancelDownload() else onClearDownloadError()
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Dismiss",
                                        tint = mono.ink,
                                    )
                                }
                            }
                            if (downloadState.isDownloading) {
                                Spacer(Modifier.height(8.dp))
                                if (downloadState.progress >= 0f) {
                                    LinearProgressIndicator(
                                        progress = { downloadState.progress },
                                        color = mono.accentBg,
                                        trackColor = mono.pill,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = mono.accentBg,
                                        trackColor = mono.pill,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (downloadState.totalBytes > 0) {
                                        "${FormatUtils.formatBytes(downloadState.bytesDownloaded)} / ${FormatUtils.formatBytes(downloadState.totalBytes)}"
                                    } else {
                                        FormatUtils.formatBytes(downloadState.bytesDownloaded)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                )
                            }
                        }
                    }
                }
            }

            // Permission Callout Card (Monochrome + Warm Amber Accent — Zero Blue)
            item {
                AnimatedVisibility(visible = !audioPermissionGranted) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = AmberAccent.copy(alpha = 0.14f),
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LockOpen,
                                            contentDescription = null,
                                            tint = AmberAccent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Show songs stored on your phone",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                    )
                                    Text(
                                        text = "Allow audio access so Refresh scans MP3, M4A, WAV & music folders on this device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = onRequestAudioPermission,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("grant_audio_permission_button"),
                                ) {
                                    Text(
                                        text = "Allow Access",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenAudioSettings,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Settings",
                                        color = mono.ink,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Editorial Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(LibraryFilter.entries) { filter ->
                        val selected = selectedFilter == filter
                        val count = countsByFilter[filter] ?: 0
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = if (count > 0) "${filter.label} · $count" else filter.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mono.accentBg,
                                selectedLabelColor = mono.accentFg,
                                containerColor = mono.pill,
                                labelColor = mono.muted,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = mono.divider,
                                selectedBorderColor = mono.accentBg,
                            ),
                        )
                    }
                }
            }

            if (visibleTracks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 30.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = mono.pill,
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier.size(72.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No matching tracks"
                                    selectedFilter != LibraryFilter.ALL -> "No ${selectedFilter.label.lowercase()} tracks yet"
                                    !audioPermissionGranted -> "Allow audio access or pick files"
                                    else -> "Add your sleep music"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "Try a different song title or artist keyword."
                                    !audioPermissionGranted -> "Grant audio permission to sync songs from your phone, or pick individual files directly."
                                    else -> "Tap Refresh to scan audio files on your device, pick files directly, or save links."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        if (audioPermissionGranted) onScanDeviceMusic() else onRequestAudioPermission()
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (audioPermissionGranted) "Refresh" else "Allow",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onPickSafFiles,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Pick Files",
                                        color = mono.ink,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            TextButton(
                                onClick = onOpenAddSheet,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = mono.muted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Or paste an audio / YouTube link",
                                    color = mono.muted,
                                    fontWeight = FontWeight.Medium,
                                )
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
            containerColor = mono.accentBg,
            contentColor = mono.accentFg,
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
    val mono = rememberMonoPalette()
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
        color = if (isCurrent) mono.pill else mono.card,
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) mono.ink else mono.divider,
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
                TrackArtworkThumb(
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
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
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
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isCurrent) mono.accentBg else mono.pill,
                    ) {
                        Text(
                            text = sourceLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                            ),
                            color = if (isCurrent) mono.accentFg else mono.ink,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.durationMs > 0L) append(" • ${FormatUtils.formatDurationMs(track.durationMs)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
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
                        tint = mono.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Toggle favorite",
                    tint = if (track.isFavorite) CrimsonAccent else mono.muted,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete track",
                    tint = mono.muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
