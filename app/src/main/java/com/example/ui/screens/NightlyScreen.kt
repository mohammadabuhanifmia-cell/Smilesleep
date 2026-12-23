package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.data.NIGHTLY_CATEGORIES
import com.example.data.SleepStory
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.NightlyStoryComposerDialog
import com.example.ui.components.PillSearchBar
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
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
    authorsDirectory: List<ArenaDirectoryMember> = emptyList(),
    isSigningIn: Boolean = false,
    followingAuthorUids: Set<String> = emptySet(),
    followCountsByUid: Map<String, Pair<Int, Int>> = emptyMap(),
    onLoadAuthorFollowCounts: ((String) -> Unit)? = null,
    onToggleFollowAuthor: ((String) -> Unit)? = null,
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
    var searchQuery by remember { mutableStateOf("") }
    var selectedAuthorUid by remember { mutableStateOf<String?>(null) }
    var inspectingAuthor by remember { mutableStateOf<ArenaDirectoryMember?>(null) }
    var showComposerDialog by remember { mutableStateOf(false) }

    val authorByUid = remember(authorsDirectory) {
        authorsDirectory.associateBy { it.userId }
    }

    val visibleStories = remember(stories) {
        stories.filter { it.isApproved }
    }

    // Story authors + matching directory authors when searching
    val authorCards = remember(visibleStories, authorsDirectory, searchQuery) {
        val storyCounts = visibleStories
            .filter { it.authorUid.isNotBlank() }
            .groupingBy { it.authorUid }
            .eachCount()

        val candidates = linkedMapOf<String, ArenaDirectoryMember>()
        storyCounts.keys.forEach { uid ->
            val fromDir = authorByUid[uid]
            if (fromDir != null) {
                candidates[uid] = fromDir
            } else {
                val sampleStory = visibleStories.firstOrNull { it.authorUid == uid }
                if (sampleStory != null) {
                    candidates[uid] = ArenaDirectoryMember(
                        userId = uid,
                        displayName = sampleStory.authorName,
                        handle = "",
                    )
                }
            }
        }
        if (searchQuery.isNotBlank()) {
            authorsDirectory.forEach { member ->
                candidates.putIfAbsent(member.userId, member)
            }
        }

        val q = searchQuery.trim().lowercase().removePrefix("@")
        candidates.values.filter { member ->
            if (q.isBlank()) {
                (storyCounts[member.userId] ?: 0) > 0
            } else {
                member.displayName.lowercase().contains(q) ||
                    member.handle.lowercase().contains(q) ||
                    member.bio.lowercase().contains(q)
            }
        }.sortedByDescending { storyCounts[it.userId] ?: 0 }
            .take(16)
    }

    val storyCountByUid = remember(visibleStories) {
        visibleStories.filter { it.authorUid.isNotBlank() }.groupingBy { it.authorUid }.eachCount()
    }

    val filtered = remember(visibleStories, selectedCategory, bookmarkedIds, searchQuery, selectedAuthorUid, authorByUid) {
        val tokens = searchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        visibleStories.filter { story ->
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Saved" -> story.id in bookmarkedIds
                else -> story.category.equals(selectedCategory, ignoreCase = true)
            }
            val matchesAuthor = selectedAuthorUid == null || story.authorUid == selectedAuthorUid
            val matchesQuery = if (tokens.isEmpty()) {
                true
            } else {
                val author = authorByUid[story.authorUid]
                val searchable = buildString {
                    append(story.title).append(' ')
                    append(story.subtitle).append(' ')
                    append(story.body).append(' ')
                    append(story.category).append(' ')
                    append(story.authorName).append(' ')
                    append(story.tags.joinToString(" ")).append(' ')
                    if (author != null) {
                        append(author.displayName).append(' ')
                        append("@").append(author.handle).append(' ')
                    }
                }.lowercase()
                tokens.all { token ->
                    val clean = token.removePrefix("@")
                    searchable.contains(token) || (clean.isNotEmpty() && searchable.contains(clean))
                }
            }
            matchesCat && matchesAuthor && matchesQuery
        }
    }

    val categories = remember { listOf("All", "Saved") + NIGHTLY_CATEGORIES.filter { it != "All" } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(top = 6.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Compact Editorial Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, smile.divider),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_journal_hero),
                            contentDescription = "Nightly journal banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xE00F172A), Color(0x991E3A8A), Color(0x330F172A)),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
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
                                if (onSubmitStory != null) {
                                    Surface(
                                        onClick = {
                                            if (isSignedIn) {
                                                showComposerDialog = true
                                            } else if (!isSigningIn) {
                                                onSignInClick()
                                            }
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = primary,
                                        contentColor = Color.White,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .testTag("write_story_fab"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EditNote,
                                                contentDescription = "Write story",
                                                modifier = Modifier.size(17.dp),
                                            )
                                            Text(
                                                text = "Write Story",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Stories & Rituals for Deeper Rest",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 22.sp,
                                ),
                                color = Color.White,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Search stories, tags, or discover community authors.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                            )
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
                            modifier = Modifier.padding(12.dp),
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
                                    text = "Sign in with Google to publish, edit & follow authors.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onSignInClick,
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 44.dp),
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Signing in…", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                } else {
                                    Text("Sign In", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }

            // Smart Search Bar (title, body, tags, @author)
            item {
                PillSearchBar(
                    query = searchQuery,
                    placeholder = "Search stories, tags, or @author…",
                    onQueryChange = { searchQuery = it },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("nightly_search_bar"),
                )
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

            // Authors / Matching Authors Strip (with profile inspection & filter)
            if (authorCards.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "Matching Authors" else "Story Authors",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (selectedAuthorUid != null) {
                                TextButton(
                                    onClick = { selectedAuthorUid = null },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear author filter", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear author", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(authorCards, key = { it.userId }) { author ->
                                val isAuthorSelected = selectedAuthorUid == author.userId
                                val storyTotal = storyCountByUid[author.userId] ?: 0
                                Surface(
                                    onClick = { inspectingAuthor = author },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isAuthorSelected) smile.blueSoft else smile.cardSurface,
                                    border = BorderStroke(
                                        width = if (isAuthorSelected) 1.5.dp else 1.dp,
                                        color = if (isAuthorSelected) primary else smile.divider,
                                    ),
                                    modifier = Modifier
                                        .widthIn(min = 148.dp, max = 196.dp)
                                        .heightIn(min = 56.dp)
                                        .testTag("nightly_author_chip_${author.userId}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ArenaAvatar(
                                            displayName = author.displayName,
                                            avatarBase64 = author.avatarBase64,
                                            size = 36.dp,
                                            isPro = author.isPro,
                                            decorationUrl = author.avatarDecorationUrl,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = author.displayName,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isAuthorSelected) primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = buildString {
                                                    if (author.handle.isNotBlank()) {
                                                        append("@").append(author.handle)
                                                        if (storyTotal > 0) append(" • ")
                                                    }
                                                    if (storyTotal > 0) {
                                                        append("$storyTotal ")
                                                        append(if (storyTotal == 1) "story" else "stories")
                                                    } else if (author.handle.isBlank()) {
                                                        append("Author")
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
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
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() || selectedAuthorUid != null -> "No matching Nightly reads"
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
                                    searchQuery.isNotBlank() || selectedAuthorUid != null ->
                                        "Try clearing your search or author filter to see more stories."
                                    selectedCategory == "Saved" -> "Tap the bookmark icon on any Nightly read to keep it ready for bedtime."
                                    !isSignedIn -> "Sign in with Google to view live bedtime stories, sleep tips, and calm guides."
                                    stories.isEmpty() -> "Fresh calming stories and bedtime tips published from Smilesleep will appear right here."
                                    else -> "Try another category or check back tonight."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            if (searchQuery.isNotBlank() || selectedAuthorUid != null) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedAuthorUid = null
                                        selectedCategory = "All"
                                    },
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text("Reset filters")
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { story ->
                    val isBookmarked = story.id in bookmarkedIds
                    val isLiked = story.isLikedBy(currentUid)
                    val authorInfo = authorByUid[story.authorUid]
                    NightlyStoryCard(
                        story = story,
                        authorInfo = authorInfo,
                        isBookmarked = isBookmarked,
                        isLiked = isLiked,
                        likeCount = story.likedByUids.size,
                        currentUid = currentUid,
                        onClick = { onOpenStory(story) },
                        onAuthorClick = if (authorInfo != null) {
                            { inspectingAuthor = authorInfo }
                        } else if (story.authorUid.isNotBlank()) {
                            {
                                inspectingAuthor = ArenaDirectoryMember(
                                    userId = story.authorUid,
                                    handle = "",
                                    displayName = story.authorName,
                                )
                            }
                        } else null,
                        onToggleBookmark = { onToggleBookmark(story) },
                        onToggleLike = { onToggleLike?.invoke(story) },
                        onShare = { shareSleepStory(context, story) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }

    inspectingAuthor?.let { author ->
        LaunchedEffect(author.userId) {
            if (author.userId.isNotBlank()) {
                onLoadAuthorFollowCounts?.invoke(author.userId)
            }
        }
        val followCounts = followCountsByUid[author.userId]
        NightlyAuthorProfileDialog(
            author = author,
            storyCount = storyCountByUid[author.userId] ?: 0,
            followersCount = followCounts?.first ?: 0,
            followingCount = followCounts?.second ?: 0,
            isFilteredByThisAuthor = selectedAuthorUid == author.userId,
            isOwnProfile = !currentUid.isNullOrBlank() && author.userId == currentUid,
            isFollowing = author.userId in followingAuthorUids,
            onToggleFollow = if (onToggleFollowAuthor != null) {
                { onToggleFollowAuthor(author.userId) }
            } else null,
            onToggleFilterStories = {
                selectedAuthorUid = if (selectedAuthorUid == author.userId) null else author.userId
                inspectingAuthor = null
            },
            onDismiss = { inspectingAuthor = null },
        )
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
private fun NightlyAuthorProfileDialog(
    author: ArenaDirectoryMember,
    storyCount: Int,
    followersCount: Int = 0,
    followingCount: Int = 0,
    isFilteredByThisAuthor: Boolean,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    onToggleFollow: (() -> Unit)?,
    onToggleFilterStories: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, smile.divider),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Author Profile",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close author profile")
                    }
                }

                ArenaAvatar(
                    displayName = author.displayName,
                    avatarBase64 = author.avatarBase64,
                    size = 76.dp,
                    isPro = author.isPro,
                    decorationUrl = author.avatarDecorationUrl,
                )

                Text(
                    text = author.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                if (author.handle.isNotBlank()) {
                    Text(
                        text = "@${author.handle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (author.bio.isNotBlank()) {
                    Text(
                        text = author.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                // Compact Stats & Sleep Info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.blueSoft,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("$storyCount", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = primary)
                            Text("Stories", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.blueSoft,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (author.todaySleepMinutes > 0) FormatUtils.formatMinutesReadable(author.todaySleepMinutes) else "—",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                            )
                            Text("Today Sleep", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.blueSoft,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (author.avgSleepMinutes > 0) FormatUtils.formatMinutesReadable(author.avgSleepMinutes) else "—",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                            )
                            Text("Avg / Day", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Real Followers & Following Counts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Followers" to "$followersCount",
                        "Following" to "$followingCount",
                    ).forEach { (label, value) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = smile.mutedPill.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!isOwnProfile && onToggleFollow != null) {
                        Button(
                            onClick = onToggleFollow,
                            shape = RoundedCornerShape(50),
                            colors = if (isFollowing) {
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
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = if (isFollowing) "Following" else "Follow",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleFilterStories,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isFilteredByThisAuthor) "Show All" else "Read Stories",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NightlyStoryCard(
    story: SleepStory,
    authorInfo: ArenaDirectoryMember? = null,
    isBookmarked: Boolean,
    isLiked: Boolean = false,
    likeCount: Int = 0,
    currentUid: String? = null,
    onClick: () -> Unit,
    onAuthorClick: (() -> Unit)? = null,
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
    val isRecent = (System.currentTimeMillis() - story.createdAt) < 7L * 24 * 60 * 60 * 1000L
    val displayAuthor = authorInfo?.displayName?.takeIf { it.isNotBlank() } ?: story.authorName

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("nightly_story_card_${story.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = smile.blueSoft,
                        ) {
                            Text(
                                text = story.category,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (!story.isApproved && story.authorUid == currentUid) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFD97706),
                            ) {
                                Text(
                                    text = "Pending",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        } else if (isRecent) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = primary,
                            ) {
                                Text(
                                    text = "NEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${story.readMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    Text(
                        text = story.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp,
                            fontSize = 15.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = story.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Compact Rounded Thumbnail
                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 96.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(smile.blueSoft),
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
            }

            HorizontalDivider(
                color = smile.divider.copy(alpha = 0.65f),
                modifier = Modifier.padding(horizontal = 14.dp),
            )

            // Crisp Author & Action Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .let { mod ->
                            if (onAuthorClick != null) {
                                mod.clickable { onAuthorClick() }
                            } else {
                                mod
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    ArenaAvatar(
                        displayName = displayAuthor,
                        avatarBase64 = authorInfo?.avatarBase64,
                        size = 24.dp,
                        isPro = authorInfo?.isPro == true,
                        decorationUrl = authorInfo?.avatarDecorationUrl,
                    )
                    Text(
                        text = buildString {
                            append(displayAuthor)
                            if (!authorInfo?.handle.isNullOrBlank()) {
                                append(" @").append(authorInfo!!.handle)
                            }
                            append(" • ").append(dateText)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike story" else "Like story",
                            tint = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    if (likeCount > 0) {
                        Text(
                            text = "$likeCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 2.dp),
                        )
                    }
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share sleep guide",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Save for bedtime",
                        tint = if (isBookmarked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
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
    authorFollowCounts: Pair<Int, Int>? = null,
    onLoadAuthorProfile: ((String) -> Unit)? = null,
    isFollowingAuthor: Boolean = false,
    onToggleFollow: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onToggleDislike: (() -> Unit)? = null,
    onUpdateStory: ((
        title: String,
        subtitle: String,
        body: String,
        category: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit)? = null,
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
    val canEdit = !story.isBundledStarter && isOwner && onUpdateStory != null
    val canDelete = !story.isBundledStarter && (isOwner || isAdmin) && onDeleteStory != null
    val isLiked = story.isLikedBy(currentUid)
    val isDisliked = story.isDislikedBy(currentUid)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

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
                if (canEdit) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("story_reader_edit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit story",
                            tint = primary,
                        )
                    }
                }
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
                            if (authorFollowCounts != null || (authorProfile != null && (authorProfile.todaySleepMinutes > 0 || authorProfile.avgSleepMinutes > 0))) {
                                Text(
                                    text = buildString {
                                        if (authorFollowCounts != null) {
                                            append("${authorFollowCounts.first} followers • ${authorFollowCounts.second} following")
                                        }
                                        if (authorProfile != null && (authorProfile.todaySleepMinutes > 0 || authorProfile.avgSleepMinutes > 0)) {
                                            if (isNotEmpty()) append(" • ")
                                            append(if (authorProfile.todaySleepMinutes > 0) FormatUtils.formatMinutesReadable(authorProfile.todaySleepMinutes) else "—")
                                            append(" today")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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

    if (showEditDialog && onUpdateStory != null) {
        NightlyStoryComposerDialog(
            initialStory = story,
            onSubmit = { title, subtitle, body, cat, tags, coverUrl, coverB64, onDone ->
                onUpdateStory(title, subtitle, body, cat, tags, coverUrl, coverB64, onDone)
            },
            onDismiss = { showEditDialog = false },
        )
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
