package com.example.knowledge

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.data.ArenaDirectoryMember
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

@Composable
fun ShareKnowledgePlayerDialog(
    initialItem: SharedKnowledgeItem,
    allItems: List<SharedKnowledgeItem>,
    directoryByUid: Map<String, ArenaDirectoryMember>,
    currentUid: String?,
    isAdmin: Boolean,
    followingUids: Set<String>,
    followCountsByUid: Map<String, Pair<Int, Int>>,
    onLoadFollowCounts: (String) -> Unit,
    onToggleFollow: (targetUid: String, targetName: String) -> Unit,
    onRecordView: (SharedKnowledgeItem) -> Unit,
    onToggleLove: (SharedKnowledgeItem) -> Unit,
    onDelete: (SharedKnowledgeItem) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        if (initialItem.shortVideo) {
            val shortsQueue = remember(initialItem.id, allItems) {
                val allShorts = allItems.filter { it.shortVideo }
                if (allShorts.any { it.id == initialItem.id }) {
                    allShorts
                } else {
                    listOf(initialItem) + allShorts
                }
            }
            val startIndex = remember(initialItem.id, shortsQueue) {
                shortsQueue.indexOfFirst { it.id == initialItem.id }.coerceAtLeast(0)
            }
            WisdomHubShortsPagerPlayer(
                shortsQueue = shortsQueue,
                startIndex = startIndex,
                directoryByUid = directoryByUid,
                currentUid = currentUid,
                isAdmin = isAdmin,
                followingUids = followingUids,
                followCountsByUid = followCountsByUid,
                onLoadFollowCounts = onLoadFollowCounts,
                onToggleFollow = onToggleFollow,
                onRecordView = onRecordView,
                onToggleLove = onToggleLove,
                onDelete = onDelete,
                onDismiss = onDismiss,
            )
        } else {
            var activeVideo by remember(initialItem.id) { mutableStateOf(initialItem) }
            val freshVideo = allItems.firstOrNull { it.id == activeVideo.id } ?: activeVideo
            val relatedVideos = remember(allItems, freshVideo.id) {
                allItems.filter { !it.shortVideo && it.id != freshVideo.id }
            }
            WisdomHubRegularVideoPlayer(
                item = freshVideo,
                relatedVideos = relatedVideos,
                liveMember = directoryByUid[freshVideo.authorUid],
                currentUid = currentUid,
                canDelete = isAdmin || (currentUid != null && currentUid == freshVideo.authorUid),
                isFollowing = freshVideo.authorUid in followingUids,
                followCounts = followCountsByUid[freshVideo.authorUid],
                onLoadFollowCounts = onLoadFollowCounts,
                onToggleFollow = onToggleFollow,
                onRecordView = onRecordView,
                onSelectRelated = { picked ->
                    activeVideo = picked
                    onRecordView(picked)
                },
                onToggleLove = onToggleLove,
                onDelete = onDelete,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun WisdomHubShortsPagerPlayer(
    shortsQueue: List<SharedKnowledgeItem>,
    startIndex: Int,
    directoryByUid: Map<String, ArenaDirectoryMember>,
    currentUid: String?,
    isAdmin: Boolean,
    followingUids: Set<String>,
    followCountsByUid: Map<String, Pair<Int, Int>>,
    onLoadFollowCounts: (String) -> Unit,
    onToggleFollow: (targetUid: String, targetName: String) -> Unit,
    onRecordView: (SharedKnowledgeItem) -> Unit,
    onToggleLove: (SharedKnowledgeItem) -> Unit,
    onDelete: (SharedKnowledgeItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = startIndex.coerceIn(0, (shortsQueue.size - 1).coerceAtLeast(0)),
        pageCount = { shortsQueue.size },
    )
    var showInfoSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var likeBurstKey by remember { mutableIntStateOf(0) }

    val currentShort = shortsQueue.getOrNull(pagerState.currentPage) ?: shortsQueue.first()
    val liveMember = directoryByUid[currentShort.authorUid]
    val sharerName = liveMember?.displayName?.ifBlank { currentShort.authorName } ?: currentShort.authorName
    val sharerHandle = liveMember?.handle?.ifBlank { currentShort.authorHandle } ?: currentShort.authorHandle
    val sharerAvatar = liveMember?.avatarBase64 ?: currentShort.authorAvatarBase64
    val isLoved = currentUid != null && currentUid in currentShort.lovedByUids
    val isSelf = currentUid != null && currentUid == currentShort.authorUid
    val isFollowing = currentShort.authorUid in followingUids
    val canDelete = isAdmin || isSelf

    LaunchedEffect(currentShort.id) {
        onRecordView(currentShort)
        showInfoSheet = false
        showProfileSheet = false
    }

    LaunchedEffect(showProfileSheet, currentShort.authorUid) {
        if (showProfileSheet && currentShort.authorUid.isNotBlank()) {
            onLoadFollowCounts(currentShort.authorUid)
        }
    }

    BackHandler {
        when {
            showProfileSheet -> showProfileSheet = false
            showInfoSheet -> showInfoSheet = false
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("wisdom_hub_shorts_player"),
    ) {
        VerticalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            userScrollEnabled = !showInfoSheet && !showProfileSheet,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val pageItem = shortsQueue[page]
            val isCurrentPage = page == pagerState.currentPage
            var isVideoReady by remember(pageItem.id) { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                if (isCurrentPage) {
                    YouTubeEmbedWebView(
                        videoId = pageItem.videoId,
                        isShort = true,
                        onReady = { isVideoReady = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                    WisdomHubVideoLoadingOverlay(
                        visible = !isVideoReady,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    // Clean poster while paging to next/prev Short
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                }
            }
        }

        // Subtle Top Gradient Scrim + Minimal Floating Back/Delete Controls
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                    ),
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("player_close_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to WisdomHub",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                if (pagerState.currentPage == shortsQueue.lastIndex && shortsQueue.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.48f),
                    ) {
                        Text(
                            text = "Last Short",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                if (canDelete) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                onDelete(currentShort)
                                if (shortsQueue.size <= 1) onDismiss()
                            }
                            .testTag("player_delete_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Short",
                                tint = Color(0xFFFF6B6B),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }
        }

        // Bottom Scrim + Clean Shorts Overlay (Profile image ONLY + @handle + Follow + Title | Right: Like ONLY)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.45f),
                            Color.Black.copy(alpha = 0.82f),
                        ),
                    ),
                )
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 10.dp, top = 44.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Bottom-left: clean avatar (no effects) + @handle + Follow pill + Title
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showProfileSheet = true }
                                .testTag("shorts_profile_trigger"),
                        ) {
                            // Distraction-free circular profile image ONLY — NO effects/rings/decorations!
                            ArenaAvatar(
                                displayName = sharerName,
                                avatarBase64 = sharerAvatar,
                                isPro = false,
                                ringStyleId = "classic",
                                animStyleId = "none",
                                decorationUrl = null,
                                size = 36.dp,
                            )
                            Text(
                                text = if (sharerHandle.isNotBlank()) "@$sharerHandle" else sharerName,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.7f),
                                        offset = Offset(0f, 1f),
                                        blurRadius = 4f,
                                    ),
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (!isSelf) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isFollowing) Color.White.copy(alpha = 0.22f) else Color.White,
                                border = if (isFollowing) BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)) else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleFollow(currentShort.authorUid, sharerName) }
                                    .testTag("shorts_follow_button"),
                            ) {
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                    ),
                                    color = if (isFollowing) Color.White else Color.Black,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    // Video Title (tap opens bottom Description / Info sheet!)
                    Text(
                        text = currentShort.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp,
                            color = Color.White,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.75f),
                                offset = Offset(0f, 1f),
                                blurRadius = 4f,
                            ),
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showInfoSheet = true }
                            .padding(vertical = 2.dp)
                            .testTag("shorts_title_trigger"),
                    )
                }

                // Right-side overlay: LIKE BUTTON ONLY (heart + count)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (!isLoved) {
                                likeBurstKey++
                            }
                            onToggleLove(currentShort)
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("player_love_button"),
                ) {
                    Icon(
                        imageVector = if (isLoved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLoved) "Unlike Short" else "Like Short",
                        tint = if (isLoved) Color(0xFFFF3B5C) else Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = formatCompactCount(currentShort.loveCount.toLong()),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.7f),
                                offset = Offset(0f, 1f),
                                blurRadius = 4f,
                            ),
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        // Center one-shot Like GIF burst animation
        WisdomHubLikeBurstOverlay(
            burstKey = likeBurstKey,
            onFinished = { likeBurstKey = 0 },
        )

        // Description / Info Bottom Sheet (video remains visible at top!)
        WisdomHubInfoBottomSheet(
            visible = showInfoSheet,
            item = currentShort,
            sharerName = sharerName,
            sharerHandle = sharerHandle,
            sharerAvatar = sharerAvatar,
            onOpenProfile = {
                showInfoSheet = false
                showProfileSheet = true
            },
            onDismiss = { showInfoSheet = false },
        )

        // Full Customized Sharer Profile Bottom Sheet (ALL effects!)
        WisdomHubProfileBottomSheet(
            visible = showProfileSheet,
            item = currentShort,
            liveMember = liveMember,
            currentUid = currentUid,
            isFollowing = isFollowing,
            followCounts = followCountsByUid[currentShort.authorUid],
            onToggleFollow = { onToggleFollow(currentShort.authorUid, sharerName) },
            onDismiss = { showProfileSheet = false },
        )
    }
}

@Composable
private fun WisdomHubRegularVideoPlayer(
    item: SharedKnowledgeItem,
    relatedVideos: List<SharedKnowledgeItem>,
    liveMember: ArenaDirectoryMember?,
    currentUid: String?,
    canDelete: Boolean,
    isFollowing: Boolean,
    followCounts: Pair<Int, Int>?,
    onLoadFollowCounts: (String) -> Unit,
    onToggleFollow: (targetUid: String, targetName: String) -> Unit,
    onRecordView: (SharedKnowledgeItem) -> Unit,
    onSelectRelated: (SharedKnowledgeItem) -> Unit,
    onToggleLove: (SharedKnowledgeItem) -> Unit,
    onDelete: (SharedKnowledgeItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val isLoved = currentUid != null && currentUid in item.lovedByUids
    val isSelf = currentUid != null && currentUid == item.authorUid

    val sharerName = liveMember?.displayName?.ifBlank { item.authorName } ?: item.authorName
    val sharerHandle = liveMember?.handle?.ifBlank { item.authorHandle } ?: item.authorHandle
    val sharerAvatar = liveMember?.avatarBase64 ?: item.authorAvatarBase64

    var isVideoReady by remember(item.id) { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var likeBurstKey by remember { mutableIntStateOf(0) }
    var relatedShimmer by remember(item.id) { mutableStateOf(relatedVideos.isNotEmpty()) }

    LaunchedEffect(item.id) {
        onRecordView(item)
        showProfileSheet = false
        if (relatedVideos.isNotEmpty()) {
            relatedShimmer = true
            delay(280L)
            relatedShimmer = false
        }
    }

    LaunchedEffect(showProfileSheet, item.authorUid) {
        if (showProfileSheet && item.authorUid.isNotBlank()) {
            onLoadFollowCounts(item.authorUid)
        }
    }

    BackHandler {
        when {
            showProfileSheet -> showProfileSheet = false
            isFullscreen -> isFullscreen = false
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullscreen) Color.Black else MaterialTheme.colorScheme.background)
            .testTag("wisdom_hub_video_player"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isFullscreen) Modifier else Modifier.statusBarsPadding()),
        ) {
            // Video Player Area (16:9 or Fullscreen)
            Box(
                modifier = if (isFullscreen) {
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                },
                contentAlignment = Alignment.Center,
            ) {
                YouTubeEmbedWebView(
                    videoId = item.videoId,
                    isShort = false,
                    onReady = { isVideoReady = true },
                    modifier = Modifier.fillMaxSize(),
                )
                WisdomHubVideoLoadingOverlay(
                    visible = !isVideoReady,
                    modifier = Modifier.fillMaxSize(),
                )

                // Floating Back/Close button top-left
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
                        .padding(8.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (isFullscreen) isFullscreen = false else onDismiss()
                        }
                        .testTag("player_close_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Close video player",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Fullscreen toggle top-right
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (canDelete && !isFullscreen) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.48f),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onDelete(item) }
                                .testTag("player_delete_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete video",
                                    tint = Color(0xFFFF6B6B),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.48f),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { isFullscreen = !isFullscreen }
                            .testTag("player_fullscreen_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            if (!isFullscreen) {
                // Clean YouTube-style details & related videos below
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Title & subtle meta row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                lineHeight = 25.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${formatCompactCount(item.uniqueViewCount)} views",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${formatMonthDayLabel(item.createdAtMs)}, ${formatYearLabel(item.createdAtMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = primary,
                            )
                        }
                    }

                    // Clean Sharer Row (avatar ONLY with NO effects!) + Follow pill + Like pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showProfileSheet = true }
                                .padding(vertical = 4.dp)
                                .testTag("video_profile_trigger"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ArenaAvatar(
                                displayName = sharerName,
                                avatarBase64 = sharerAvatar,
                                isPro = false,
                                ringStyleId = "classic",
                                animStyleId = "none",
                                decorationUrl = null,
                                size = 38.dp,
                            )
                            Column {
                                Text(
                                    text = sharerName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (sharerHandle.isNotBlank()) {
                                    Text(
                                        text = "@$sharerHandle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (!isSelf) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isFollowing) smile.mutedPill else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleFollow(item.authorUid, sharerName) }
                                    .testTag("video_follow_button"),
                            ) {
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isFollowing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.background,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                )
                            }
                        }

                        // Like Pill Button
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isLoved) Color(0xFFFFE4E6) else smile.mutedPill,
                            border = if (isLoved) BorderStroke(1.dp, Color(0xFFF43F5E).copy(alpha = 0.4f)) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    if (!isLoved) likeBurstKey++
                                    onToggleLove(item)
                                }
                                .testTag("player_love_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (isLoved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (isLoved) "Unlike video" else "Like video",
                                    tint = if (isLoved) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = formatCompactCount(item.loveCount.toLong()),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isLoved) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Editorial "What I found valuable" section (clean, refined — no harsh small blue box)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(primary),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "What I found valuable",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = item.valuableNote,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Related Regular Videos ONLY (NO Shorts!) — hidden when empty
                    if (relatedVideos.isNotEmpty()) {
                        HorizontalDivider(color = smile.divider.copy(alpha = 0.7f))
                        Text(
                            text = "More Videos",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (relatedShimmer) {
                            repeat(2) {
                                ShimmerSkeletonBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp),
                                    shape = RoundedCornerShape(14.dp),
                                )
                            }
                        } else {
                            relatedVideos.forEach { related ->
                                val relMember = directoryByUidFallback(related, liveMember)
                                WisdomRelatedVideoRow(
                                    video = related,
                                    authorLabel = relMember,
                                    onClick = { onSelectRelated(related) },
                                )
                            }
                        }
                    }

                    Text(
                        text = "Embedded directly from YouTube • Original creators retain all rights.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                }
            }
        }

        // Center one-shot Like GIF burst animation
        WisdomHubLikeBurstOverlay(
            burstKey = likeBurstKey,
            onFinished = { likeBurstKey = 0 },
        )

        // Full Customized Sharer Profile Bottom Sheet (ALL effects!)
        WisdomHubProfileBottomSheet(
            visible = showProfileSheet,
            item = item,
            liveMember = liveMember,
            currentUid = currentUid,
            isFollowing = isFollowing,
            followCounts = followCounts,
            onToggleFollow = { onToggleFollow(item.authorUid, sharerName) },
            onDismiss = { showProfileSheet = false },
        )
    }
}

private fun directoryByUidFallback(video: SharedKnowledgeItem, ignored: ArenaDirectoryMember?): String =
    video.authorName.ifBlank { "Member" }

@Composable
private fun WisdomRelatedVideoRow(
    video: SharedKnowledgeItem,
    authorLabel: String,
    onClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("related_video_${video.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.54f),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 18.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$authorLabel • ${formatCompactCount(video.uniqueViewCount)} views",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbedWebView(
    videoId: String,
    isShort: Boolean,
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeVideoId = remember(videoId) {
        if (YouTubeUrlParser.isValidVideoId(videoId)) videoId else ""
    }
    var firedReady by remember(safeVideoId) { mutableStateOf(false) }

    val embedHtml = remember(safeVideoId, isShort) {
        val extraParams = if (isShort) "&loop=1&playlist=$safeVideoId" else ""
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            * { margin: 0; padding: 0; box-sizing: border-box; }
            html, body { width: 100%; height: 100%; background: #000; overflow: hidden; }
            iframe { position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: 0; }
          </style>
        </head>
        <body>
          <iframe
            src="https://www.youtube-nocookie.com/embed/$safeVideoId?autoplay=1&playsinline=1&rel=0&modestbranding=1&iv_load_policy=3$extraParams"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen"
            allowfullscreen>
          </iframe>
        </body>
        </html>
        """.trimIndent()
    }

    // Safety fallback so loading screen never stays stuck on slow iframe callbacks
    LaunchedEffect(safeVideoId) {
        delay(2600L)
        if (!firedReady) {
            firedReady = true
            onReady()
        }
    }

    val webViewHolder = remember(safeVideoId) { arrayOfNulls<WebView>(1) }
    DisposableEffect(safeVideoId) {
        onDispose {
            webViewHolder[0]?.let { wv ->
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            webViewHolder[0] = null
        }
    }

    if (safeVideoId.isEmpty()) {
        Box(
            modifier = modifier.background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Invalid video link",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        return
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (!firedReady) {
                            view?.postDelayed({
                                if (!firedReady) {
                                    firedReady = true
                                    onReady()
                                }
                            }, 550L)
                        }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val host = request?.url?.host?.lowercase().orEmpty()
                        val allowedEmbedHost = host == "www.youtube-nocookie.com" ||
                            host == "youtube-nocookie.com" ||
                            host == "www.youtube.com" ||
                            host == "youtube.com" ||
                            host == "m.youtube.com" ||
                            host.endsWith(".googlevideo.com") ||
                            host.endsWith(".ytimg.com")
                        if (!allowedEmbedHost) return true
                        val path = request?.url?.path.orEmpty()
                        return path.startsWith("/watch") || path.startsWith("/shorts") || path.startsWith("/channel")
                    }
                }
                loadDataWithBaseURL(
                    "https://www.youtube-nocookie.com",
                    embedHtml,
                    "text/html",
                    "UTF-8",
                    null,
                )
                webViewHolder[0] = this
            }
        },
    )
}
