package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import android.graphics.BitmapFactory
import android.util.Base64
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.ArenaUserProfile
import com.example.ui.components.ArenaAvatar
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.NIGHTLY_CATEGORIES
import com.example.data.SleepStory
import com.example.ui.components.NightlyStoryComposerDialog
import com.example.ui.theme.SmileTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun fallbackDrawableForStory(story: SleepStory): Int = when (story.category) {
    "Sleep Science" -> R.drawable.img_hero_rain
    "Spiritual Peace" -> R.drawable.img_hero_waves
    "Calm Story" -> R.drawable.img_journal_hero
    "Quick Tip" -> R.drawable.img_hero_wake
    else -> R.drawable.img_journal_hero
}

private fun shareSleepStory(context: android.content.Context, story: SleepStory) {
    val shareText = buildString {
        append("\"${story.title}\"\n\n")
        append("${story.subtitle}\n\n")
        append("Read more peaceful bedtime guides on Smilesleep — calming sounds, rain mixes & gentle alarms.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, story.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share sleep tip").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun NightlyFeedContent(
    stories: List<SleepStory>,
    bookmarkedIds: Set<String>,
    isSignedIn: Boolean,
    onSignInClick: () -> Unit,
    onOpenStory: (SleepStory) -> Unit,
    onToggleBookmark: (SleepStory) -> Unit,
    currentUid: String? = null,
    onSubmitStory: ((
        title: String,
        subtitle: String,
        body: String,
        category: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit)? = null,
    onToggleLike: ((SleepStory) -> Unit)? = null,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var selectedCategory by remember { mutableStateOf("All") }
    var showComposerDialog by remember { mutableStateOf(false) }

    val visibleStories = remember(stories) {
        stories.filter { it.isApproved }
    }

    val filtered = remember(visibleStories, selectedCategory, bookmarkedIds) {
        when (selectedCategory) {
            "All" -> visibleStories
            "Saved" -> visibleStories.filter { it.id in bookmarkedIds }
            else -> visibleStories.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    val categories = remember { listOf("All", "Saved") + NIGHTLY_CATEGORIES.filter { it != "All" } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(top = 8.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // Serene Editorial Banner
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = smile.blueSoft,
                border = BorderStroke(1.dp, smile.divider),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(152.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_journal_hero),
                        contentDescription = "Nightly journal banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xD00F172A), Color(0x661E3A8A), Color.Transparent),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp)
                            .fillMaxWidth(0.84f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f),
                        ) {
                            Text(
                                text = "NIGHTLY JOURNAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Stories & Rituals for Deeper Rest",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 26.sp,
                            ),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Short calming reads to share & unwind before bed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = {
                                if (isSignedIn) {
                                    showComposerDialog = true
                                } else {
                                    onSignInClick()
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.testTag("write_story_banner_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Write a Sleep Story",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0F172A),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gentle sign-in nudge only for Guests
        if (!isSignedIn) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Get new Nightly posts live",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Sign in with Google to receive fresh stories & alerts.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onSignInClick,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp),
                        ) {
                            Text("Sign In", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // Category pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories) { cat ->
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
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = when {
                                selectedCategory == "Saved" -> "No saved reads yet"
                                !isSignedIn -> "Sign in to read Nightly posts"
                                stories.isEmpty() -> "No Nightly reads yet"
                                else -> "No stories in this category"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                selectedCategory == "Saved" -> "Tap the bookmark icon on any Nightly read to keep it ready for bedtime."
                                !isSignedIn -> "Sign in with Google to view live bedtime stories, sleep tips, and calm guides."
                                stories.isEmpty() -> "Fresh calming stories and bedtime tips published from Smilesleep Admin will appear right here."
                                else -> "Try another category or check back tonight."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { story ->
                val isBookmarked = story.id in bookmarkedIds
                val isLiked = story.isLikedBy(currentUid)
                NightlyStoryCard(
                    story = story,
                    isBookmarked = isBookmarked,
                    isLiked = isLiked,
                    likeCount = story.likedByUids.size,
                    currentUid = currentUid,
                    onClick = { onOpenStory(story) },
                    onToggleBookmark = { onToggleBookmark(story) },
                    onToggleLike = { onToggleLike?.invoke(story) },
                    onShare = { shareSleepStory(context, story) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            }
        }

        // Always-visible Write Story button above bottom navigation & mini-player
        if (onSubmitStory != null) {
            ExtendedFloatingActionButton(
                onClick = {
                    if (isSignedIn) {
                        showComposerDialog = true
                    } else {
                        onSignInClick()
                    }
                },
                icon = {
                    Icon(Icons.Rounded.EditNote, contentDescription = "Write story")
                },
                text = {
                    Text("Write Story", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                },
                containerColor = primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 104.dp)
                    .testTag("write_story_fab"),
            )
        }
    }

    if (showComposerDialog && onSubmitStory != null) {
        NightlyStoryComposerDialog(
            onSubmit = { title, subtitle, body, cat, tags, coverUrl, coverB64, onDone ->
                onSubmitStory(title, subtitle, body, cat, tags, coverUrl, coverB64, onDone)
            },
            onDismiss = { showComposerDialog = false },
        )
    }
}

@Composable
private fun NightlyStoryCard(
    story: SleepStory,
    isBookmarked: Boolean,
    isLiked: Boolean = false,
    likeCount: Int = 0,
    currentUid: String? = null,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleLike: () -> Unit = {},
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val fallbackRes = remember(story.category) { fallbackDrawableForStory(story) }
    val dateText = remember(story.createdAt) {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(story.createdAt))
    }
    val decodedBitmap = remember(story.coverImageBase64) {
        story.coverImageBase64?.let { b64 ->
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() }
            .testTag("nightly_story_card_${story.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cover Illustration / Remote Image URL / Base64 User Cover
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(smile.blueSoft),
            ) {
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = story.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (!story.coverImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = story.coverImageUrl,
                        contentDescription = story.title,
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = fallbackRes),
                        error = painterResource(id = fallbackRes),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = story.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = story.category,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (!story.isApproved && story.authorUid == currentUid) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFD97706),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = "Pending Review",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                } else {
                    val isRecent = (System.currentTimeMillis() - story.createdAt) < 7L * 24 * 60 * 60 * 1000L
                    if (isRecent) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "NEW",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = story.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = story.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${story.readMinutes} min read • $dateText • ${story.authorName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleLike) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isLiked) "Unlike story" else "Like story",
                                tint = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (likeCount > 0) {
                            Text(
                                text = "$likeCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                        }
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share sleep guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Save for bedtime",
                            tint = if (isBookmarked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NightlyReaderScreen(
    story: SleepStory,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onStartBreathing: () -> Unit,
    onPlaySleepSounds: () -> Unit,
    onDismiss: () -> Unit,
    currentUid: String? = null,
    isAdmin: Boolean = false,
    authorProfile: ArenaUserProfile? = null,
    onLoadAuthorProfile: ((String) -> Unit)? = null,
    isFollowingAuthor: Boolean = false,
    onToggleFollow: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onToggleDislike: (() -> Unit)? = null,
    onDeleteStory: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val fallbackRes = remember(story.category) { fallbackDrawableForStory(story) }
    val dateText = remember(story.createdAt) {
        SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(story.createdAt))
    }
    val decodedBitmap = remember(story.coverImageBase64) {
        story.coverImageBase64?.let { b64 ->
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }
    val isOwner = !currentUid.isNullOrBlank() && story.authorUid == currentUid
    val canDelete = !story.isBundledStarter && (isOwner || isAdmin) && onDeleteStory != null
    val isLiked = story.isLikedBy(currentUid)
    val isDisliked = story.isDislikedBy(currentUid)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(story.authorUid) {
        if (story.authorUid.isNotBlank()) {
            onLoadAuthorProfile?.invoke(story.authorUid)
        }
    }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = smile.mutedPill,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (canDelete) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("story_reader_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete story",
                            tint = Color(0xFFDC2626),
                        )
                    }
                }
                IconButton(onClick = { shareSleepStory(context, story) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share guide", tint = primary)
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark guide",
                        tint = primary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = smile.blueSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                ) {
                    when {
                        decodedBitmap != null -> Image(
                            bitmap = decodedBitmap.asImageBitmap(),
                            contentDescription = story.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        !story.coverImageUrl.isNullOrBlank() -> AsyncImage(
                            model = story.coverImageUrl,
                            contentDescription = story.title,
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(id = fallbackRes),
                            error = painterResource(id = fallbackRes),
                            modifier = Modifier.fillMaxSize(),
                        )
                        else -> Image(
                            painter = painterResource(id = fallbackRes),
                            contentDescription = story.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Customized Author Profile Bar + Red Follow Button
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val displayName = authorProfile?.displayName?.takeIf { it.isNotBlank() } ?: story.authorName
                        ArenaAvatar(
                            displayName = displayName,
                            avatarBase64 = authorProfile?.avatarBase64,
                            size = 44.dp,
                            isPro = authorProfile?.isPro == true,
                            ringStyleId = authorProfile?.proRingStyle ?: "classic",
                            animStyleId = authorProfile?.proAnimStyle ?: "none",
                            decorationUrl = authorProfile?.avatarDecorationUrl,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    if (!authorProfile?.handle.isNullOrBlank()) {
                                        append("@${authorProfile!!.handle} • ")
                                    }
                                    append(dateText)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!isOwner && story.authorUid.isNotBlank() && onToggleFollow != null) {
                            Button(
                                onClick = onToggleFollow,
                                shape = RoundedCornerShape(50),
                                colors = if (isFollowingAuthor) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = smile.mutedPill,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626),
                                        contentColor = Color.White,
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("story_follow_author_button"),
                            ) {
                                Text(
                                    text = if (isFollowingAuthor) "Following" else "Follow",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.blueSoft,
                ) {
                    Text(
                        text = "${story.category} • ${story.readMinutes} min read",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = story.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 31.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = story.subtitle,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 16.dp))

                Text(
                    text = story.body,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        lineHeight = 28.sp,
                        fontSize = 16.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(Modifier.height(20.dp))

                // Like & Dislike reaction bar (Dislike COUNT visible ONLY to owner!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { onToggleLike?.invoke() },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (isLiked) primary else smile.divider,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isLiked) smile.blueSoft else Color.Transparent,
                            contentColor = if (isLiked) primary else MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("story_reader_like_button"),
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                            contentDescription = "Like story",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${story.likedByUids.size}",
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = { onToggleDislike?.invoke() },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (isDisliked) Color(0xFFDC2626) else smile.divider,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDisliked) Color(0xFFDC2626).copy(alpha = 0.12f) else Color.Transparent,
                            contentColor = if (isDisliked) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("story_reader_dislike_button"),
                    ) {
                        Icon(
                            imageVector = if (isDisliked) Icons.Rounded.ThumbDown else Icons.Rounded.ThumbDownOffAlt,
                            contentDescription = "Dislike story",
                            modifier = Modifier.size(18.dp),
                        )
                        if (isOwner) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${story.dislikedByUids.size}",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    OutlinedButton(
                        onClick = { shareSleepStory(context, story) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Interactive Sleep Companion Action Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Try This Tonight",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Pair this read with soft rain or a calming breathing session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onPlaySleepSounds,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = primary),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play Rain", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onStartBreathing,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Breathe", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(40.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Story?") },
            text = {
                Text("Remove \"${story.title}\" from Nightly Reads permanently? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteStory?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
