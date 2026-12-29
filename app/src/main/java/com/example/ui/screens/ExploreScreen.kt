package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackSnapshot
import com.example.data.CloudExploreTrack
import com.example.data.MusicRecommendation
import com.example.data.RECOMMENDATION_KINDS
import com.example.data.firebase.FirestoreExploreRepository
import com.example.ui.ExploreUiState
import com.example.ui.components.SmilesleepNavButton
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

private data class ExploreMonoPalette(
    val isNight: Boolean,
    val bg: Color,
    val card: Color,
    val pill: Color,
    val ink: Color,
    val muted: Color,
    val divider: Color,
    val accentBg: Color,
    val accentFg: Color,
)

@Composable
private fun rememberExploreMonoPalette(): ExploreMonoPalette {
    val isNight = SmileTheme.colors.isNight
    return remember(isNight) {
        if (isNight) {
            ExploreMonoPalette(
                isNight = true,
                bg = Color(0xFF0B0B0D),
                card = Color(0xFF151518),
                pill = Color(0xFF222226),
                ink = Color(0xFFFFFFFF),
                muted = Color(0xFF9E9EA6),
                divider = Color(0xFF2A2A2F),
                accentBg = Color(0xFFFFFFFF),
                accentFg = Color(0xFF0B0B0D),
            )
        } else {
            ExploreMonoPalette(
                isNight = false,
                bg = Color(0xFFFFFFFF),
                card = Color(0xFFFFFFFF),
                pill = Color(0xFFF3F3F5),
                ink = Color(0xFF0F0F12),
                muted = Color(0xFF6B6B73),
                divider = Color(0xFFE6E6EA),
                accentBg = Color(0xFF0F0F12),
                accentFg = Color(0xFFFFFFFF),
            )
        }
    }
}

private data class ExploreCatMeta(
    val key: String,
    val shortLabel: String,
    val icon: ImageVector,
)

private val EXPLORE_CAT_ITEMS = listOf(
    ExploreCatMeta("All", "ALL", Icons.Rounded.Apps),
    ExploreCatMeta("Favorites", "FAV", Icons.Rounded.Favorite),
    ExploreCatMeta("Sleep Music", "SLEEP", Icons.Rounded.Bedtime),
    ExploreCatMeta("Rain & Nature", "NATURE", Icons.Rounded.Water),
    ExploreCatMeta("Quran & Spiritual", "SPIRITUAL", Icons.Rounded.NightsStay),
    ExploreCatMeta("Lofi & Calm", "LOFI", Icons.Rounded.Headphones),
    ExploreCatMeta("White Noise", "NOISE", Icons.Rounded.GraphicEq),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    exploreState: ExploreUiState,
    myRecommendations: List<MusicRecommendation> = emptyList(),
    isSignedIn: Boolean,
    activeSection: Int,
    onSelectSection: (Int) -> Unit,
    librarySubTab: Int = 0,
    onSelectLibrarySubTab: (Int) -> Unit = {},
    playback: PlaybackSnapshot,
    onSignInClick: () -> Unit,
    onRefresh: () -> Unit,
    onPlayTrack: (CloudExploreTrack) -> Unit,
    onDownloadOffline: (CloudExploreTrack) -> Unit,
    onToggleFavorite: (CloudExploreTrack) -> Unit,
    onSubmitRecommendation: (title: String, kind: String, mediaUrl: String?, note: String?, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    isSigningIn: Boolean = false,
    onOpenNavDrawer: (() -> Unit)? = null,
    libraryContent: @Composable () -> Unit = {},
) {
    val p = rememberExploreMonoPalette()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var isSearchSettling by remember { mutableStateOf(false) }
    var showAllTopTracks by remember { mutableStateOf(false) }
    var showRecommendSheet by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) {
            isSearchSettling = true
            delay(180L)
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

    val categoryCollections = remember(exploreState.tracks) {
        EXPLORE_CATEGORIES
            .filter { it != "All" && it != "Favorites" }
            .mapNotNull { category ->
                val list = exploreState.tracks.filter { it.category.equals(category, ignoreCase = true) }
                if (list.isEmpty()) null else category to list
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Segmented Monochrome Header Switch: Audio Tracks | Library + Nav Drawer Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Audio Tracks", "Library").forEachIndexed { idx, label ->
                    val selected = activeSection == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) p.accentBg else p.pill,
                        border = BorderStroke(1.dp, if (selected) p.accentBg else p.divider),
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
                                color = if (selected) p.accentFg else p.muted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                if (onOpenNavDrawer != null) {
                    SmilesleepNavButton(onClick = onOpenNavDrawer)
                }
            }

            if (activeSection == 1) {
                // Embedded Library: My Music | Sleep Sounds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("My Music", "Sleep Sounds").forEachIndexed { idx, label ->
                        val selected = librarySubTab == idx
                        val tag = if (idx == 0) "library_tab_music" else "library_tab_sounds"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) p.accentBg else p.card,
                            border = BorderStroke(1.dp, if (selected) p.accentBg else p.divider),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectLibrarySubTab(idx) }
                                .testTag(tag),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) p.accentFg else p.muted,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    libraryContent()
                }
            } else {
                // Monochrome Audio Tracks Discovery Feed
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 128.dp),
                ) {
                    // 1. Minimalist Pill Search Bar + Refresh / Recommend icon actions
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MonoExploreSearchBar(
                                query = searchQuery,
                                placeholder = "Search audio tracks",
                                onQueryChange = { searchQuery = it },
                                p = p,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("explore_search_bar"),
                            )
                            Surface(
                                shape = CircleShape,
                                color = p.pill,
                                border = BorderStroke(1.dp, p.divider),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (isSignedIn) showRecommendSheet = true else onSignInClick()
                                    }
                                    .testTag("explore_add_recommendation_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Recommend track",
                                        tint = p.ink,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            if (isSignedIn) {
                                Surface(
                                    shape = CircleShape,
                                    color = p.pill,
                                    border = BorderStroke(1.dp, p.divider),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !exploreState.isLoading) { onRefresh() }
                                        .testTag("explore_refresh_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (exploreState.isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = p.ink,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = "Refresh tracks",
                                                tint = p.ink,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Monochrome Icon Category Strip
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                items(EXPLORE_CAT_ITEMS, key = { it.key }) { itemMeta ->
                                    val selected = selectedCategory == itemMeta.key
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedCategory = itemMeta.key }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("explore_cat_${itemMeta.shortLabel.lowercase()}"),
                                    ) {
                                        Icon(
                                            imageVector = itemMeta.icon,
                                            contentDescription = itemMeta.key,
                                            tint = if (selected) p.ink else p.muted,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            text = itemMeta.shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                letterSpacing = 0.5.sp,
                                            ),
                                            color = if (selected) p.ink else p.muted,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(2.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(if (selected) p.ink else Color.Transparent),
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = p.divider, thickness = 0.8.dp)
                        }
                    }

                    if (!isSignedIn) {
                        item {
                            MonoGuestSignInCard(
                                p = p,
                                isSigningIn = isSigningIn,
                                onSignInClick = onSignInClick,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                            )
                        }
                    } else {
                        when {
                            exploreState.isLoading -> {
                                item {
                                    FeaturedCarouselSkeleton(
                                        p = p,
                                        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
                                    )
                                }
                                items(5) {
                                    TrackSkeletonRow(p = p, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }

                            isSearchSettling -> {
                                items(4) {
                                    TrackSkeletonRow(p = p, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }

                            exploreState.error != null -> {
                                item {
                                    MonoStatusCard(
                                        p = p,
                                        icon = Icons.Rounded.CloudOff,
                                        title = "Could not load tracks",
                                        body = exploreState.error,
                                        buttonText = "Try Again",
                                        onButtonClick = onRefresh,
                                    )
                                }
                            }

                            filteredTracks.isEmpty() -> {
                                item {
                                    MonoStatusCard(
                                        p = p,
                                        icon = if (searchQuery.isNotBlank()) Icons.Rounded.SearchOff else Icons.Rounded.Explore,
                                        title = if (searchQuery.isNotBlank()) "No matching tracks" else "No tracks available",
                                        body = if (searchQuery.isNotBlank()) {
                                            "Try another keyword or switch back to ALL."
                                        } else {
                                            "Uploaded sleep tracks appear here automatically."
                                        },
                                        buttonText = if (searchQuery.isNotBlank() || selectedCategory != "All") "Show All" else "Refresh",
                                        onButtonClick = {
                                            if (searchQuery.isNotBlank() || selectedCategory != "All") {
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
                                // 3. Featured Horizontal Tall Artwork Cards
                                if (searchQuery.isBlank() && selectedCategory == "All") {
                                    val featuredItems = filteredTracks.take(6)
                                    item {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.testTag("explore_featured_card"),
                                        ) {
                                            items(featuredItems, key = { "feat_${it.id}" }) { track ->
                                                val isPlaying = playback.isPlaying && playback.activeTrack?.uri == track.audioUrl
                                                MonoFeaturedTallCard(
                                                    track = track,
                                                    isPlaying = isPlaying,
                                                    onPlay = { onPlayTrack(track) },
                                                )
                                            }
                                        }
                                    }
                                }

                                // 4. TOP TRACKS Header + MORE >
                                val showExpandToggle = searchQuery.isBlank() && filteredTracks.size > 5
                                val displayedTracks = if (!showExpandToggle || showAllTopTracks) {
                                    filteredTracks
                                } else {
                                    filteredTracks.take(5)
                                }

                                item {
                                    MonoSectionHeader(
                                        title = if (searchQuery.isNotBlank()) "RESULTS (${filteredTracks.size})"
                                        else if (selectedCategory != "All") "${selectedCategory.uppercase()} (${filteredTracks.size})"
                                        else "TOP TRACKS",
                                        actionLabel = if (showExpandToggle) {
                                            if (showAllTopTracks) "LESS" else "MORE"
                                        } else {
                                            null
                                        },
                                        onActionClick = { showAllTopTracks = !showAllTopTracks },
                                        p = p,
                                    )
                                }

                                items(displayedTracks, key = { it.id }) { track ->
                                    val isCurrent = playback.activeTrack?.uri == track.audioUrl
                                    val isFavorite = track.id in exploreState.favoriteIds
                                    MonoFlatTrackRow(
                                        track = track,
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && playback.isPlaying,
                                        isFavorite = isFavorite,
                                        p = p,
                                        onPlay = { onPlayTrack(track) },
                                        onDownload = { onDownloadOffline(track) },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                    )
                                    HorizontalDivider(
                                        color = p.divider.copy(alpha = 0.7f),
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(start = 84.dp, end = 16.dp),
                                    )
                                }

                                // 5. CURATED COLLECTIONS Horizontal Album Row
                                if (searchQuery.isBlank() && categoryCollections.isNotEmpty()) {
                                    item {
                                        Spacer(Modifier.height(10.dp))
                                        MonoSectionHeader(
                                            title = "COLLECTIONS",
                                            actionLabel = if (selectedCategory != "All") "ALL" else null,
                                            onActionClick = { selectedCategory = "All" },
                                            p = p,
                                        )
                                    }
                                    item {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            items(categoryCollections, key = { it.first }) { (catName, catTracks) ->
                                                val leadTrack = catTracks.first()
                                                MonoCollectionSquareCard(
                                                    title = catName,
                                                    trackCount = catTracks.size,
                                                    leadTrack = leadTrack,
                                                    p = p,
                                                    onClick = { selectedCategory = catName },
                                                    onPlayLead = { onPlayTrack(leadTrack) },
                                                )
                                            }
                                        }
                                    }
                                }

                                // 6. Slim Monochrome Track Recommendation Strip
                                item {
                                    Spacer(Modifier.height(10.dp))
                                    MonoRecommendationRow(
                                        myRecommendations = myRecommendations,
                                        p = p,
                                        onClick = { showRecommendSheet = true },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecommendSheet) {
        RecommendationSubmissionSheet(
            myRecommendations = myRecommendations,
            p = p,
            onSubmit = onSubmitRecommendation,
            onDismiss = { showRecommendSheet = false },
        )
    }
}

@Composable
private fun MonoExploreSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    p: ExploreMonoPalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = p.pill,
        border = BorderStroke(1.dp, p.divider),
        modifier = modifier.height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search tracks",
                tint = p.muted,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(9.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.ink),
                    cursorBrush = SolidColor(p.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("clear_explore_search"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = p.muted,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonoFeaturedTallCard(
    track: CloudExploreTrack,
    isPlaying: Boolean,
    onPlay: () -> Unit,
) {
    val entity = remember(track) { track.toPlayableTrackEntity() }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF151518),
        shadowElevation = 2.dp,
        modifier = Modifier
            .width(120.dp)
            .height(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TrackArtworkThumb(
                track = entity,
                size = 156.dp,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.84f),
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = track.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.3.dp, Color.White),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoSectionHeader(
    title: String,
    actionLabel: String?,
    onActionClick: () -> Unit,
    p: ExploreMonoPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
            ),
            color = p.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = p.ink,
                    maxLines = 1,
                    softWrap = false,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = p.ink,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun MonoFlatTrackRow(
    track: CloudExploreTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    p: ExploreMonoPalette,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val entity = remember(track) { track.toPlayableTrackEntity() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(start = 16.dp, end = 8.dp, top = 11.dp, bottom = 11.dp)
            .testTag("explore_track_card_${track.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Circular Artwork with Play Overlay + Optional Favorite Heart Dot
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center,
        ) {
            TrackArtworkThumb(
                track = entity,
                size = 54.dp,
                cornerRadius = 27.dp,
            )
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = if (isCurrent) 0.48f else 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when {
                        isPlaying -> Icons.Rounded.Pause
                        isCurrent -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (isFavorite) {
                Surface(
                    shape = CircleShape,
                    color = p.accentBg,
                    border = BorderStroke(1.2.dp, p.bg),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = p.accentFg,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
                color = p.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${track.artist} - ${track.category}",
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            val meta = buildString {
                if (track.durationMs > 0L) append(FormatUtils.formatDurationMs(track.durationMs))
                if (track.fileSizeBytes > 0L) {
                    if (isNotEmpty()) append("  •  ")
                    append(FormatUtils.formatBytes(track.fileSizeBytes))
                }
                if (isEmpty()) append("Ready to stream")
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = p.muted.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                tint = if (isFavorite) p.ink else p.muted,
                modifier = Modifier.size(19.dp),
            )
        }

        IconButton(onClick = onDownload) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, p.divider),
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Save offline",
                        tint = p.ink,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonoCollectionSquareCard(
    title: String,
    trackCount: Int,
    leadTrack: CloudExploreTrack,
    p: ExploreMonoPalette,
    onClick: () -> Unit,
    onPlayLead: () -> Unit,
) {
    val entity = remember(leadTrack) { leadTrack.toPlayableTrackEntity() }
    Column(
        modifier = Modifier
            .width(120.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            TrackArtworkThumb(
                track = entity,
                size = 120.dp,
                cornerRadius = 16.dp,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f)),
            )
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.54f),
                border = BorderStroke(1.2.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayLead),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play $title",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = p.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
        )
        Text(
            text = "$trackCount track${if (trackCount == 1) "" else "s"}",
            style = MaterialTheme.typography.labelSmall,
            color = p.muted,
            maxLines = 1,
        )
    }
}

@Composable
private fun MonoRecommendationRow(
    myRecommendations: List<MusicRecommendation>,
    p: ExploreMonoPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = p.pill,
        border = BorderStroke(1.dp, p.divider),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("explore_recommend_card"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(p.card),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = p.ink,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Suggest a track or sound",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = p.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (myRecommendations.isNotEmpty()) {
                        "${myRecommendations.size} request(s) submitted"
                    } else {
                        "Share a song, sound, or link for curation"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = p.muted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MonoGuestSignInCard(
    p: ExploreMonoPalette,
    isSigningIn: Boolean,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = p.card,
        border = BorderStroke(1.dp, p.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(p.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = p.ink,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Sign in to stream Audio Tracks",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = p.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "You can switch to Library anytime for offline sleep sounds and your own local music as a guest.",
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onSignInClick,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, p.divider),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = p.accentBg,
                    contentColor = p.accentFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = p.accentFg,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Signing in…", fontWeight = FontWeight.Bold)
                } else {
                    GoogleLogoIcon(size = 18.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Continue with Google", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FeaturedCarouselSkeleton(
    p: ExploreMonoPalette,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(3) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(156.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.pill)
                    .shimmerEffect(),
            )
        }
    }
}

@Composable
private fun TrackSkeletonRow(
    p: ExploreMonoPalette,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(p.pill)
                .shimmerEffect(),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(p.pill)
                    .shimmerEffect(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(p.pill)
                    .shimmerEffect(),
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(p.pill)
                .shimmerEffect(),
        )
    }
}

@Composable
private fun MonoStatusCard(
    p: ExploreMonoPalette,
    icon: ImageVector,
    title: String,
    body: String,
    buttonText: String,
    onButtonClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = p.card,
        border = BorderStroke(1.dp, p.divider),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(p.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = p.ink,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = p.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onButtonClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accentBg,
                    contentColor = p.accentFg,
                ),
            ) {
                Text(buttonText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecommendationSubmissionSheet(
    myRecommendations: List<MusicRecommendation>,
    p: ExploreMonoPalette,
    onSubmit: (title: String, kind: String, mediaUrl: String?, note: String?, onDone: (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf(RECOMMENDATION_KINDS.first()) }
    var mediaUrl by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf(false) }

    val urlIsValid = mediaUrl.isBlank() || FirestoreExploreRepository.isValidHttpsUrl(mediaUrl.trim())
    val canSubmit = !isSubmitting && title.trim().length >= 2 && urlIsValid

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.card,
        contentColor = p.ink,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(p.pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = p.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Recommend Audio Track",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = p.ink,
                        )
                        Text(
                            text = "We'll notify you if your suggestion is added.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.muted,
                        )
                    }
                }
            }

            if (feedbackMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.pill,
                        border = BorderStroke(1.dp, p.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (feedbackSuccess) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = p.ink, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = feedbackMessage ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = p.ink,
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Track or Sound Name *") },
                    placeholder = { Text("e.g., Soft Midnight Piano") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("recommend_title_input"),
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Type",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.muted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RECOMMENDATION_KINDS.forEach { kind ->
                            val selected = selectedKind == kind
                            FilterChip(
                                selected = selected,
                                onClick = { selectedKind = kind },
                                label = { Text(text = kind, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = p.accentBg,
                                    selectedLabelColor = p.accentFg,
                                ),
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = { mediaUrl = it },
                    label = { Text("YouTube or Direct Link (optional)") },
                    placeholder = { Text("https://youtu.be/...") },
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    isError = !urlIsValid,
                    supportingText = if (!urlIsValid) {
                        { Text("Please enter a valid https:// link.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth().testTag("recommend_url_input"),
                )
            }

            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Great for drifting off gently…") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Button(
                    onClick = {
                        isSubmitting = true
                        feedbackMessage = null
                        onSubmit(
                            title.trim(),
                            selectedKind,
                            mediaUrl.trim().takeIf { it.isNotBlank() },
                            note.trim().takeIf { it.isNotBlank() },
                        ) { ok, msg ->
                            isSubmitting = false
                            feedbackSuccess = ok
                            feedbackMessage = msg
                            if (ok) {
                                title = ""
                                mediaUrl = ""
                                note = ""
                            }
                        }
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.accentBg,
                        contentColor = p.accentFg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("recommend_submit_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = p.accentFg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send Recommendation", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (myRecommendations.isNotEmpty()) {
                item {
                    Text(
                        text = "Your Requests (${myRecommendations.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = p.muted,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                items(myRecommendations.take(10), key = { it.id }) { rec ->
                    val badgeText = when (rec.status.lowercase()) {
                        "approved" -> "Approved"
                        "declined" -> "Reviewed"
                        else -> "Pending"
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.pill,
                        border = BorderStroke(1.dp, p.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = rec.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = p.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = p.card,
                                    border = BorderStroke(1.dp, p.divider),
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = p.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(
                                text = rec.kind,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}
