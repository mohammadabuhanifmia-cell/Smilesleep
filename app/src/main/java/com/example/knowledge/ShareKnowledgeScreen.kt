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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.claw.SHARE_KNOWLEDGE_IDEA_GIF_URL
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ArenaNameplateBanner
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

    val directoryByUid = remember(arenaDirectory) {
        arenaDirectory.associateBy { it.userId }
    }

    LaunchedEffect(currentUser?.uid) {
        viewModel.syncAuth(currentUser != null)
    }

    LaunchedEffect(notice) {
        val msg = notice ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearNotice()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("share_knowledge_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header with Animated Idea GIF beside "Share Knowledge"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("share_knowledge_back_button"),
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
                                text = "Share Knowledge",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp,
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

                        // Matching Idea Animated GIF Box right beside "Share Knowledge"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = smile.blueSoft,
                            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.35f)),
                            shadowElevation = if (smile.isNight) 0.dp else 2.dp,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("share_knowledge_idea_gif_box"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AnimatedCosmeticImage(
                                    source = SHARE_KNOWLEDGE_IDEA_GIF_URL,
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

                // Main Scrollable Feed
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Top Motivation Banner (acts like an inspiring ad encouraging users to share!)
                    item(key = "motivation_banner") {
                        ShareKnowledgeMotivationBanner(
                            onShareClick = { showComposeSheet = true },
                        )
                    }

                    // Sort Tabs Row (Latest, Most Viewed, Most Loved) + Format Toggle (All, Videos, Shorts)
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
                                        color = if (active) primary else smile.cardSurface,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (active) primary else smile.divider,
                                        ),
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
                                            smile.mutedPill
                                        },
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
                                        color = if (active) smile.blueSoft else Color.Transparent,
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
                                    color = smile.cardSurface,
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
                                            text = "Sign in to explore shared videos",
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
                                                .testTag("share_knowledge_sign_in_button"),
                                        ) {
                                            Text("Sign in with Google", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        ShareKnowledgeUiState.Loading -> {
                            item(key = "loading_state") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = primary)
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
                                        color = smile.cardSurface,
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
                                items(items, key = { it.id }) { item ->
                                    val liveMember = directoryByUid[item.authorUid]
                                    val canDelete = isAdmin || (currentUser?.uid == item.authorUid)
                                    ShareKnowledgeFeedCard(
                                        item = item,
                                        liveMember = liveMember,
                                        currentUid = currentUser?.uid,
                                        canDelete = canDelete,
                                        onPlay = {
                                            viewModel.recordView(item.id)
                                            activePlayerItem = item
                                        },
                                        onToggleLove = {
                                            viewModel.toggleLove(item, currentUser?.uid)
                                        },
                                        onDelete = {
                                            viewModel.deleteItem(item.id)
                                        },
                                    )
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
                    .testTag("share_knowledge_fab"),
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

    // In-App YouTube Player Overlay
    activePlayerItem?.let { current ->
        val fresh = items.firstOrNull { it.id == current.id } ?: current
        ShareKnowledgePlayerDialog(
            item = fresh,
            liveMember = directoryByUid[fresh.authorUid],
            currentUid = currentUser?.uid,
            canDelete = isAdmin || (currentUser?.uid == fresh.authorUid),
            onToggleLove = { viewModel.toggleLove(fresh, currentUser?.uid) },
            onDelete = {
                viewModel.deleteItem(fresh.id)
                activePlayerItem = null
            },
            onDismiss = { activePlayerItem = null },
        )
    }
}

@Composable
private fun ShareKnowledgeMotivationBanner(
    onShareClick: () -> Unit,
) {
    val gradient = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF0F2957), Color(0xFF1E40AF), Color(0xFF0284C7)),
        )
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onShareClick)
            .testTag("share_knowledge_motivation_banner"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = "COMMUNITY LEARNING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.8.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "Learned something great today?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        ),
                    )
                    Text(
                        text = "Share a YouTube video or Short & tell everyone what made it valuable.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.88f),
                            lineHeight = 17.sp,
                        ),
                    )
                }

                Button(
                    onClick = onShareClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0F2957),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareKnowledgeFeedCard(
    item: SharedKnowledgeItem,
    liveMember: ArenaDirectoryMember?,
    currentUid: String?,
    canDelete: Boolean,
    onPlay: () -> Unit,
    onToggleLove: () -> Unit,
    onDelete: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val isLoved = currentUid != null && currentUid in item.lovedByUids

    // Merge live customized Arena profile fields when available so changes appear instantly
    val sharerName = liveMember?.displayName?.ifBlank { item.authorName } ?: item.authorName
    val sharerHandle = liveMember?.handle?.ifBlank { item.authorHandle } ?: item.authorHandle
    val sharerAvatar = liveMember?.avatarBase64 ?: item.authorAvatarBase64
    val sharerIsPro = liveMember?.isPro ?: item.authorIsPro
    val sharerDecoration = liveMember?.avatarDecorationUrl ?: item.authorAvatarDecorationUrl
    val sharerNameplate = liveMember?.nameplateUrl ?: item.authorNameplateUrl

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = if (smile.isNight) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlay)
            .testTag("knowledge_card_${item.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // YouTube-style Thumbnail Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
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
                                listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.42f),
                                ),
                            ),
                        ),
                )
                // Center Play Icon
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleFilled,
                            contentDescription = "Watch in app",
                            tint = Color.White,
                            modifier = Modifier.size(46.dp),
                        )
                    }
                }
                // Format Badge (SHORT / VIDEO)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (item.shortVideo) Color(0xFFE11D48) else Color(0xFF0F172A).copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = if (item.shortVideo) "SHORT" else "VIDEO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            fontSize = 10.sp,
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                // Category Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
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
                // Title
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

                // Sharer's Valuable Note Highlight
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = smile.blueSoft.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = item.valuableNote,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Sharer Customized Profile + Stats Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArenaAvatar(
                        displayName = sharerName,
                        avatarBase64 = sharerAvatar,
                        isPro = sharerIsPro,
                        ringStyleId = item.authorProRingStyle,
                        animStyleId = item.authorProAnimStyle,
                        decorationUrl = sharerDecoration,
                        size = 40.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        ArenaNameplateBanner(
                            displayName = sharerName,
                            subtitle = if (sharerHandle.isNotBlank()) "@$sharerHandle" else null,
                            nameplateUrl = sharerNameplate,
                            isPro = sharerIsPro,
                            compact = true,
                        )
                        if (sharerNameplate.isNullOrBlank() && sharerHandle.isNotBlank()) {
                            Text(
                                text = "@$sharerHandle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // View count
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
                            text = formatCompactCount(item.viewCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Love toggle button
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
                                contentDescription = "Delete shared video",
                                tint = smile.coralIcon,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
