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
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackSnapshot
import com.example.data.CloudExploreTrack
import com.example.data.SleepStory
import com.example.ui.ExploreUiState
import com.example.ui.components.PillSearchBar
import com.example.ui.components.TrackArtworkThumb
import com.example.ui.components.shimmerEffect
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import kotlinx.coroutines.delay

val EXPLORE_CATEGORIES = listOf(
    "All",
    "Favorites",
    "Sleep Music",
    "Rain & Nature",
    "Quran & Spiritual",
    "Lofi & Calm",
    "White Noise",
)

@Composable
fun ExploreScreen(
    exploreState: ExploreUiState,
    stories: List<SleepStory>,
    bookmarkedStoryIds: Set<String>,
    isSignedIn: Boolean,
    activeSection: Int,
    onSelectSection: (Int) -> Unit,
    playback: PlaybackSnapshot,
    onSignInClick: () -> Unit,
    onRefresh: () -> Unit,
    onPlayTrack: (CloudExploreTrack) -> Unit,
    onDownloadOffline: (CloudExploreTrack) -> Unit,
    onToggleFavorite: (CloudExploreTrack) -> Unit,
    onOpenStory: (SleepStory) -> Unit,
    onToggleStoryBookmark: (SleepStory) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var isSearchSettling by remember { mutableStateOf(false) }

    // Subtle skeleton pulse when filtering/searching so UI feels alive and responsive
    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) {
            isSearchSettling = true
            delay(220L)
            isSearchSettling = false
        } else {
            isSearchSettling = false
        }
    }

    val filteredTracks = remember(exploreState.tracks, exploreState.favoriteIds, searchQuery, selectedCategory) {
        exploreState.tracks.filter { track ->
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Favorites" -> track.id in exploreState.favoriteIds
                else -> track.category.equals(selectedCategory, ignoreCase = true)
            }
            val matchesQuery = searchQuery.isBlank() ||
                track.title.contains(searchQuery, ignoreCase = true) ||
                track.artist.contains(searchQuery, ignoreCase = true) ||
                track.category.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Segmented Switch: Audio Tracks | Nightly Reads
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Audio Tracks", "Nightly Reads").forEachIndexed { idx, label ->
                    val selected = activeSection == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) primary else smile.mutedPill,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectSection(idx) }
                            .testTag("explore_section_tab_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (activeSection == 1) {
                NightlyFeedContent(
                    stories = stories,
                    bookmarkedIds = bookmarkedStoryIds,
                    isSignedIn = isSignedIn,
                    onSignInClick = onSignInClick,
                    onOpenStory = onOpenStory,
                    onToggleBookmark = onToggleStoryBookmark,
                )
            } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Explore",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Curated calming tracks for deep sleep",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isSignedIn) {
                        Surface(
                            shape = CircleShape,
                            color = smile.mutedPill,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !exploreState.isLoading) { onRefresh() }
                                .testTag("explore_refresh_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh Explore songs",
                                    tint = primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Friendly Guest Sign-In Card when not signed in
            if (!isSignedIn) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(smile.blueSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Unlock More Sleep Audio",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Sign in with Google to stream new sleep tracks and save favorites. You can always enjoy Nightly Reads, offline rain sounds, and your own music as a guest.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))
                            androidx.compose.material3.OutlinedButton(
                                onClick = onSignInClick,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, smile.divider),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF1F2937),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                GoogleLogoIcon(size = 19.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Continue with Google", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {

            // Search bar
            item {
                PillSearchBar(
                    query = searchQuery,
                    placeholder = "Search ready songs, artists, categories…",
                    onQueryChange = { searchQuery = it },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("explore_search_bar"),
                )
            }

            // Category chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(EXPLORE_CATEGORIES) { cat ->
                        val selected = cat == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = smile.blueSoft,
                                selectedLabelColor = primary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = smile.divider,
                                selectedBorderColor = primary.copy(alpha = 0.4f),
                            ),
                        )
                    }
                }
            }

            // States: Skeleton Loading | Error | Empty | Populated
            when {
                exploreState.isLoading -> {
                    item { FeaturedSkeletonCard(modifier = Modifier.padding(horizontal = 16.dp)) }
                    items(5) {
                        TrackSkeletonCard(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                isSearchSettling -> {
                    items(4) {
                        TrackSkeletonCard(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                exploreState.error != null -> {
                    item {
                        ExploreStatusCard(
                            icon = Icons.Rounded.CloudOff,
                            iconTint = smile.coralIcon,
                            iconBg = smile.coralSoft,
                            title = "Could not load Explore",
                            body = exploreState.error,
                            buttonText = "Try Again",
                            onButtonClick = onRefresh,
                        )
                    }
                }

                filteredTracks.isEmpty() -> {
                    item {
                        ExploreStatusCard(
                            icon = if (searchQuery.isNotBlank()) Icons.Rounded.SearchOff else Icons.Rounded.Explore,
                            iconTint = primary,
                            iconBg = smile.blueSoft,
                            title = if (searchQuery.isNotBlank()) "No matching tracks" else "No songs published yet",
                            body = if (searchQuery.isNotBlank()) {
                                "Try a different keyword or select \"All\" categories."
                            } else {
                                "Tracks uploaded through Smilesleep Admin Studio will appear here automatically for instant streaming."
                            },
                            buttonText = if (searchQuery.isNotBlank()) "Clear Search" else "Refresh",
                            onButtonClick = {
                                if (searchQuery.isNotBlank()) {
                                    searchQuery = ""
                                    selectedCategory = "All"
                                } else {
                                    onRefresh()
                                }
                            },
                        )
                    }
                }

                else -> {
                    // Featured top track hero when not searching
                    if (searchQuery.isBlank() && selectedCategory == "All") {
                        val featured = filteredTracks.first()
                        item {
                            FeaturedExploreCard(
                                track = featured,
                                isPlaying = playback.isPlaying && playback.activeTrack?.uri == featured.audioUrl,
                                onPlay = { onPlayTrack(featured) },
                                onDownload = { onDownloadOffline(featured) },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    item {
                        Text(
                            text = if (searchQuery.isBlank()) "All Ready Tracks (${filteredTracks.size})"
                            else "Results (${filteredTracks.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                        )
                    }

                    items(filteredTracks, key = { it.id }) { track ->
                        val isCurrent = playback.activeTrack?.uri == track.audioUrl
                        val isFavorite = track.id in exploreState.favoriteIds
                        ExploreTrackRowCard(
                            track = track,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && playback.isPlaying,
                            isFavorite = isFavorite,
                            onPlay = { onPlayTrack(track) },
                            onDownload = { onDownloadOffline(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
            }
        }
            }
        }
    }
}

@Composable
private fun FeaturedExploreCard(
    track: CloudExploreTrack,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val entity = remember(track) { track.toPlayableTrackEntity() }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onPlay() }
            .testTag("explore_featured_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(smile.blueSoft, smile.cardSurface),
                    ),
                )
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackArtworkThumb(
                    track = entity,
                    size = 86.dp,
                    cornerRadius = 18.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary,
                    ) {
                        Text(
                            text = "FEATURED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} • ${track.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPlay,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isPlaying) "Playing" else "Play Now",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = smile.mutedPill,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { onDownload() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Save offline",
                                    tint = primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreTrackRowCard(
    track: CloudExploreTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val entity = remember(track) { track.toPlayableTrackEntity() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = smile.cardSurface,
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) primary else smile.divider,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onPlay() }
            .testTag("explore_track_card_${track.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtworkThumb(
                track = entity,
                size = 56.dp,
                cornerRadius = 14.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isCurrent) primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = smile.blueSoft,
                    ) {
                        Text(
                            text = track.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (track.durationMs > 0L) {
                        Text(
                            text = FormatUtils.formatDurationMs(track.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (track.fileSizeBytes > 0L) {
                        Text(
                            text = FormatUtils.formatBytes(track.fileSizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                    tint = if (isFavorite) smile.coralIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                )
            }
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download offline",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                )
            }
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = when {
                        isPlaying -> Icons.Rounded.Pause
                        isCurrent -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = if (isPlaying) "Pause" else "Play track",
                    tint = primary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun FeaturedSkeletonCard(modifier: Modifier = Modifier) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .shimmerEffect(),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect(),
                )
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .shimmerEffect(),
                )
            }
        }
    }
}

@Composable
private fun TrackSkeletonCard(modifier: Modifier = Modifier) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .shimmerEffect(),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(15.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .shimmerEffect(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .shimmerEffect(),
                )
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .shimmerEffect(),
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .shimmerEffect(),
            )
        }
    }
}

@Composable
private fun ExploreStatusCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    body: String,
    buttonText: String,
    onButtonClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onButtonClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(buttonText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
