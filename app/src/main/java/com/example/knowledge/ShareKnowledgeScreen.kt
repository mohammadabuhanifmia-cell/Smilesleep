package com.example.knowledge

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.claw.WISDOM_HUB_IDEA_GIF_URL
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import com.google.firebase.auth.FirebaseUser

@Composable
fun ShareKnowledgeScreen(
    viewModel: ShareKnowledgeViewModel,
    currentUser: FirebaseUser?,
    myProfile: ArenaUserProfile?,
    isAdmin: Boolean,
    arenaDirectory: List<ArenaDirectoryMember>,
    followingUids: Set<String> = emptySet(),
    followCountsByUid: Map<String, Pair<Int, Int>> = emptyMap(),
    onLoadFollowCounts: (String) -> Unit = {},
    onToggleFollow: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
    onSignInClick: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val items by viewModel.filteredItems.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val formatFilter by viewModel.formatFilter.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    var showComposeSheet by rememberSaveable { mutableStateOf(false) }
    var activePlayerItem by remember { mutableStateOf<SharedKnowledgeItem?>(null) }
    var inspectProfileItem by remember { mutableStateOf<SharedKnowledgeItem?>(null) }

    val directoryByUid = remember(arenaDirectory) {
        arenaDirectory.associateBy { it.userId }
    }

    val shortsList = remember(items) { items.filter { it.shortVideo } }
    val regularVideosList = remember(items) { items.filter { !it.shortVideo } }

    LaunchedEffect(currentUser?.uid) {
        viewModel.syncAuth(currentUser != null)
    }

    LaunchedEffect(notice) {
        val msg = notice ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearNotice()
    }

    LaunchedEffect(inspectProfileItem?.authorUid) {
        val uid = inspectProfileItem?.authorUid
        if (!uid.isNullOrBlank()) {
            onLoadFollowCounts(uid)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wisdom_hub_screen"),
    ) {
        // Seamless repeating tiled background image across the whole page
        WisdomHubTiledBackground(modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Clean translucent top header bar with Animated Idea GIF beside "WisdomHub"
                Surface(
                    color = smile.cardSurface.copy(alpha = if (smile.isNight) 0.88f else 0.92f),
                    border = BorderStroke(0.5.dp, smile.divider.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("wisdom_hub_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Explore Hub",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = WISDOM_HUB_NAME,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        letterSpacing = (-0.3).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Useful YouTube videos & shorts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }

                            // Matching Idea Animated GIF Box right beside "WisdomHub"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.blueSoft,
                                border = BorderStroke(1.2.dp, primary.copy(alpha = 0.35f)),
                                shadowElevation = if (smile.isNight) 0.dp else 2.dp,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("wisdom_hub_idea_gif_box"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedCosmeticImage(
                                        source = WISDOM_HUB_IDEA_GIF_URL,
                                        contentDescription = "Animated idea lightbulb",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(11.dp)),
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Scrollable Feed (Shorts Shelf FIRST, then Regular Videos stacked below)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Redesigned Illustrated Motivation Banner (zero clipping!)
                    item(key = "motivation_banner") {
                        WisdomHubMotivationBanner(
                            onShareClick = { showComposeSheet = true },
                        )
                    }

                    // Sort Tabs Row + Format & Category Chips
                    item(key = "sort_and_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                KnowledgeSortMode.entries.forEach { mode ->
                                    val active = sortMode == mode
                                    val icon = when (mode) {
                                        KnowledgeSortMode.LATEST -> Icons.Rounded.Schedule
                                        KnowledgeSortMode.MOST_VIEWED -> Icons.Rounded.TrendingUp
                                        KnowledgeSortMode.MOST_LOVED -> Icons.Rounded.Favorite
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) primary else smile.cardSurface.copy(alpha = 0.94f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (active) primary else smile.divider,
                                        ),
                                        shadowElevation = if (active && !smile.isNight) 2.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { viewModel.setSortMode(mode) }
                                            .testTag("knowledge_sort_${mode.name.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                ),
                                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            // Format Pills (All / Videos / Shorts) + Category Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KnowledgeFormatFilter.entries.forEach { fmt ->
                                    val selected = formatFilter == fmt
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) {
                                            if (fmt == KnowledgeFormatFilter.SHORTS) Color(0xFFE11D48) else MaterialTheme.colorScheme.onBackground
                                        } else {
                                            smile.cardSurface.copy(alpha = 0.92f)
                                        },
                                        border = if (selected) null else BorderStroke(1.dp, smile.divider),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { viewModel.setFormatFilter(fmt) }
                                            .testTag("knowledge_format_${fmt.name.lowercase()}"),
                                    ) {
                                        Text(
                                            text = fmt.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) {
                                                if (fmt == KnowledgeFormatFilter.SHORTS) Color.White else MaterialTheme.colorScheme.background
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(smile.divider),
                                )

                                KNOWLEDGE_CATEGORIES.forEach { cat ->
                                    val active = selectedCategory == cat
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (active) smile.blueSoft else smile.cardSurface.copy(alpha = 0.88f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) primary else smile.divider,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { viewModel.setCategoryFilter(cat) }
                                            .testTag("knowledge_filter_cat_${cat.lowercase()}"),
                                    ) {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Feed States
                    when (val state = uiState) {
                        ShareKnowledgeUiState.SignedOut -> {
                            item(key = "signed_out_card") {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = smile.cardSurface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VideoLibrary,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Text(
                                            text = "Sign in to explore $WISDOM_HUB_NAME",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Watch curated YouTube videos & shorts in-app and see what the community found valuable.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = onSignInClick,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("wisdom_hub_sign_in_button"),
                                        ) {
                                            Text("Sign in with Google", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        ShareKnowledgeUiState.Loading -> {
                            item(key = "loading_state") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        repeat(2) {
                                            ShimmerSkeletonBox(
                                                modifier = Modifier
                                                    .width(152.dp)
                                                    .height(232.dp),
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                        }
                                    }
                                    ShimmerSkeletonBox(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(240.dp),
                                        shape = RoundedCornerShape(22.dp),
                                    )
                                }
                            }
                        }

                        is ShareKnowledgeUiState.Error -> {
                            item(key = "error_state") {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = smile.alertBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = smile.alertText,
                                        )
                                        TextButton(onClick = { viewModel.retry() }) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }

                        is ShareKnowledgeUiState.Success -> {
                            if (items.isEmpty()) {
                                item(key = "empty_feed") {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = smile.cardSurface.copy(alpha = 0.96f),
                                        border = BorderStroke(1.dp, smile.divider),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VideoLibrary,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(38.dp),
                                            )
                                            Text(
                                                text = "No videos shared yet",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                text = "Be the first to share a useful YouTube video or Short with your valuable takeaway!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Button(
                                                onClick = { showComposeSheet = true },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Share First Video", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                // 1. SHORTS FIRST — Horizontal Side-by-Side Portrait Cards
                                if (shortsList.isNotEmpty() && formatFilter != KnowledgeFormatFilter.VIDEOS) {
                                    item(key = "shorts_shelf") {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color(0xFFE11D48),
                                                    modifier = Modifier.size(26.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PlayArrow,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(17.dp),
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "Shorts",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 18.sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Color(0xFFE11D48).copy(alpha = 0.12f),
                                                ) {
                                                    Text(
                                                        text = "${shortsList.size}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color(0xFFE11D48),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }

                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                items(shortsList, key = { "short_${it.id}" }) { shortItem ->
                                                    WisdomShortShelfCard(
                                                        item = shortItem,
                                                        onClick = {
                                                            viewModel.recordView(shortItem, currentUser?.uid)
                                                            activePlayerItem = shortItem
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. REGULAR VIDEOS — Stacked Clean 16:9 Cards Below
                                if (regularVideosList.isNotEmpty() && formatFilter != KnowledgeFormatFilter.SHORTS) {
                                    item(key = "videos_section_header") {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = if (shortsList.isNotEmpty()) 4.dp else 0.dp),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = primary,
                                                modifier = Modifier.size(26.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.VideoLibrary,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Videos",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 18.sp,
                                                ),
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                        }
                                    }

                                    items(regularVideosList, key = { "video_${it.id}" }) { videoItem ->
                                        val liveMember = directoryByUid[videoItem.authorUid]
                                        val canDelete = isAdmin || (currentUser?.uid == videoItem.authorUid)
                                        WisdomVideoFeedCard(
                                            item = videoItem,
                                            liveMember = liveMember,
                                            currentUid = currentUser?.uid,
                                            canDelete = canDelete,
                                            onPlay = {
                                                viewModel.recordView(videoItem, currentUser?.uid)
                                                activePlayerItem = videoItem
                                            },
                                            onOpenProfile = { inspectProfileItem = videoItem },
                                            onToggleLove = {
                                                viewModel.toggleLove(videoItem, currentUser?.uid)
                                            },
                                            onDelete = {
                                                viewModel.deleteItem(videoItem.id)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Small compact Share Floating Action Button at the very bottom-right
            Surface(
                shape = CircleShape,
                color = primary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { showComposeSheet = true }
                    .testTag("wisdom_hub_fab"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Share a YouTube video or short",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        // Full Customized Profile Bottom Sheet when tapping author on a Video card
        inspectProfileItem?.let { profItem ->
            val live = directoryByUid[profItem.authorUid]
            val name = live?.displayName?.ifBlank { profItem.authorName } ?: profItem.authorName
            WisdomHubProfileBottomSheet(
                visible = true,
                item = profItem,
                liveMember = live,
                currentUid = currentUser?.uid,
                isFollowing = profItem.authorUid in followingUids,
                followCounts = followCountsByUid[profItem.authorUid],
                onToggleFollow = { onToggleFollow(profItem.authorUid, name) },
                onDismiss = { inspectProfileItem = null },
            )
        }
    }

    // Full-Screen Bottom Sheet for Sharing a Video / Short
    if (showComposeSheet) {
        ShareKnowledgeComposeSheet(
            isSignedIn = currentUser != null,
            myProfile = myProfile,
            myDisplayName = currentUser?.displayName ?: "Member",
            isPublishing = isPublishing,
            onSignInClick = onSignInClick,
            onFetchSuggestedTitle = { url -> viewModel.fetchSuggestedTitle(url) },
            onPublish = { link, title, note, category ->
                viewModel.publishItem(
                    user = currentUser,
                    profile = myProfile,
                    parsedLink = link,
                    title = title,
                    valuableNote = note,
                    category = category,
                    onSuccess = { showComposeSheet = false },
                )
            },
            onDismiss = { showComposeSheet = false },
        )
    }

    // Full-Screen Shorts VerticalPager Player OR Regular YouTube-style Video Player
    activePlayerItem?.let { current ->
        ShareKnowledgePlayerDialog(
            initialItem = current,
            allItems = items,
            directoryByUid = directoryByUid,
            currentUid = currentUser?.uid,
            isAdmin = isAdmin,
            followingUids = followingUids,
            followCountsByUid = followCountsByUid,
            onLoadFollowCounts = onLoadFollowCounts,
            onToggleFollow = onToggleFollow,
            onRecordView = { watched -> viewModel.recordView(watched, currentUser?.uid) },
            onToggleLove = { target -> viewModel.toggleLove(target, currentUser?.uid) },
            onDelete = { target ->
                viewModel.deleteItem(target.id)
                if (!target.shortVideo || shortsList.size <= 1) {
                    activePlayerItem = null
                }
            },
            onDismiss = { activePlayerItem = null },
        )
    }
}

@Composable
private fun WisdomHubMotivationBanner(
    onShareClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val gradient = remember(smile.isNight) {
        if (smile.isNight) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF172554), Color(0xFF1E3A8A), Color(0xFF0C4A6E)),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF0F2B5B), Color(0xFF1D4ED8), Color(0xFF0284C7)),
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = if (smile.isNight) 0.dp else 4.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onShareClick)
            .testTag("wisdom_hub_motivation_banner"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            // Subtle decorative glowing circles for illustrated depth (non-clipping!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8).copy(alpha = 0.14f)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Illustrated Animated Idea Badge
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier.size(60.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedCosmeticImage(
                            source = WISDOM_HUB_IDEA_GIF_URL,
                            contentDescription = "Share wisdom illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(13.dp)),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "SHARE IN $WISDOM_HUB_NAME",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                            ),
                            color = Color(0xFFFDE047),
                        )
                    }
                    Text(
                        text = "Learned something worth sharing?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            lineHeight = 21.sp,
                        ),
                    )
                    Text(
                        text = "Post a useful YouTube video or Short and tell everyone what made it valuable.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.9f),
                            lineHeight = 17.sp,
                        ),
                    )
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onShareClick),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color(0xFF0F2B5B),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Share Video",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF0F2B5B),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WisdomShortShelfCard(
    item: SharedKnowledgeItem,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F172A),
        shadowElevation = 3.dp,
        modifier = Modifier
            .width(152.dp)
            .height(242.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("knowledge_short_card_${item.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SubcomposeAsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
            )
            // Soft bottom scrim for crisp title readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.3f),
                                Color.Black.copy(alpha = 0.86f),
                            ),
                        ),
                    ),
            )
            // Clean SHORT badge top-left
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFE11D48),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = "SHORT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp,
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            // Title & unique view count bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 16.sp,
                        color = Color.White,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.7f),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f,
                        ),
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatCompactCount(item.uniqueViewCount)} views",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 10.5.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WisdomVideoFeedCard(
    item: SharedKnowledgeItem,
    liveMember: ArenaDirectoryMember?,
    currentUid: String?,
    canDelete: Boolean,
    onPlay: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleLove: () -> Unit,
    onDelete: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val isLoved = currentUid != null && currentUid in item.lovedByUids

    val sharerName = liveMember?.displayName?.ifBlank { item.authorName } ?: item.authorName
    val sharerHandle = liveMember?.handle?.ifBlank { item.authorHandle } ?: item.authorHandle
    val sharerAvatar = liveMember?.avatarBase64 ?: item.authorAvatarBase64
    val sharerIsPro = liveMember?.isPro ?: item.authorIsPro

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = smile.cardSurface.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = if (smile.isNight) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlay)
            .testTag("knowledge_card_${item.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Crisp 16:9 YouTube Thumbnail Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                            ),
                        ),
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleFilled,
                            contentDescription = "Watch video in app",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
                // Category Pill top-left
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                // Relative Time Pill bottom-right
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = formatRelativeTimeShort(item.createdAtMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 22.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Clean editorial takeaway preview (left accent bar, no harsh blue box)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .width(3.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(50))
                            .background(primary.copy(alpha = 0.75f)),
                    )
                    Text(
                        text = item.valuableNote,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Clean Footer: avatar + plain name/@handle + PRO pill (no clashing dark nameplate block!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenProfile)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ArenaAvatar(
                            displayName = sharerName,
                            avatarBase64 = sharerAvatar,
                            isPro = false,
                            ringStyleId = "classic",
                            animStyleId = "none",
                            decorationUrl = null,
                            size = 34.dp,
                        )
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = sharerName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (sharerIsPro) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = primary.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = "PRO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 8.5.sp,
                                            ),
                                            color = primary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            if (sharerHandle.isNotBlank()) {
                                Text(
                                    text = "@$sharerHandle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Unique Views count
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Views",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = formatCompactCount(item.uniqueViewCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Love toggle pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isLoved) Color(0xFFFFE4E6) else smile.mutedPill,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleLove)
                            .testTag("knowledge_love_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isLoved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isLoved) "Unlike" else "Love",
                                tint = if (isLoved) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = formatCompactCount(item.loveCount.toLong()),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isLoved) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("knowledge_delete_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete video",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
