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
import com.example.ui.components.rememberMonoPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NightlyHeartRed = Color(0xFFDC2626)
private val NightlyPendingAmber = Color(0xFFB45309)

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
    val mono = rememberMonoPalette()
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Luxury Editorial Hero Banner (Zero Blue)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0B0B0D),
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_journal_hero),
                            contentDescription = "Nightly journal banner",
                            contentScale = ContentScale.Crop,
                            alpha = 0.34f,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF0B0B0D).copy(alpha = 0.94f),
                                            Color(0xFF151518).copy(alpha = 0.78f),
                                            Color(0xFF0B0B0D).copy(alpha = 0.48f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                ) {
                                    Text(
                                        text = "NIGHTLY JOURNAL",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.9.sp,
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
                                        color = Color.White,
                                        contentColor = Color(0xFF0B0B0D),
                                        modifier = Modifier
                                            .heightIn(min = 42.dp)
                                            .testTag("write_story_fab"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EditNote,
                                                contentDescription = "Write story",
                                                tint = Color(0xFF0B0B0D),
                                                modifier = Modifier.size(17.dp),
                                            )
                                            Text(
                                                text = "Write Story",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF0B0B0D),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Stories & Rituals for Deeper Rest",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 25.sp,
                                ),
                                color = Color.White,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Curated bedtime essays, quiet reflections, and community authors.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Stories" to visibleStories.size,
                                    "Saved" to bookmarkedIds.size,
                                    "Authors" to storyCountByUid.size,
                                ).forEach { (label, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.Black.copy(alpha = 0.36f),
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
                                                color = Color.White,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.84f),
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

            // Guest Sign-in Callout (Monochrome — Zero Blue)
            if (!isSignedIn) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = mono.pill,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Join the Nightly Journal",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = "Sign in with Google to publish, edit & follow authors.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onSignInClick,
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = mono.accentBg,
                                    contentColor = mono.accentFg,
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = mono.accentFg,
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

            // Smart Search Bar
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

            // Monochrome Category Pills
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

            // Authors Strip
            if (authorCards.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "Matching Authors" else "Featured Authors",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            if (selectedAuthorUid != null) {
                                TextButton(
                                    onClick = { selectedAuthorUid = null },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Clear author filter",
                                        tint = mono.ink,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Clear filter",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = mono.ink,
                                    )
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
                                    color = if (isAuthorSelected) mono.pill else mono.card,
                                    border = BorderStroke(
                                        width = if (isAuthorSelected) 1.5.dp else 1.dp,
                                        color = if (isAuthorSelected) mono.ink else mono.divider,
                                    ),
                                    modifier = Modifier
                                        .widthIn(min = 148.dp, max = 200.dp)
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
                                                color = mono.ink,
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
                                                color = mono.muted,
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
                        shape = RoundedCornerShape(22.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = mono.pill,
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() || selectedAuthorUid != null -> "No matching Nightly reads"
                                    selectedCategory == "Saved" -> "No saved reads yet"
                                    !isSignedIn -> "Sign in to read Nightly posts"
                                    stories.isEmpty() -> "No Nightly reads yet"
                                    else -> "No stories in this category"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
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
                                color = mono.muted,
                                textAlign = TextAlign.Center,
                            )
                            if (searchQuery.isNotBlank() || selectedAuthorUid != null) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedAuthorUid = null
                                        selectedCategory = "All"
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Reset filters", color = mono.ink, fontWeight = FontWeight.SemiBold)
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
    val mono = rememberMonoPalette()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            tonalElevation = 0.dp,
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
                        color = mono.ink,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close author profile",
                            tint = mono.ink,
                        )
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
                    color = mono.ink,
                    textAlign = TextAlign.Center,
                )
                if (author.handle.isNotBlank()) {
                    Text(
                        text = "@${author.handle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.muted,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (author.bio.isNotBlank()) {
                    Text(
                        text = author.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                        textAlign = TextAlign.Center,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Stories" to "$storyCount",
                        "Followers" to "$followersCount",
                        "Following" to "$followingCount",
                    ).forEach { (label, value) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = mono.pill,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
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
                                    containerColor = mono.pill,
                                    contentColor = mono.ink,
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = mono.accentBg,
                                    contentColor = mono.accentFg,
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
                                softWrap = false,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleFilterStories,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = mono.ink,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isFilteredByThisAuthor) "Show All" else "Read Stories",
                            color = mono.ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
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
    val mono = rememberMonoPalette()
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
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        shadowElevation = 0.dp,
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
                    .padding(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                            border = BorderStroke(1.dp, mono.divider),
                        ) {
                            Text(
                                text = story.category,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = mono.ink,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (!story.isApproved && story.authorUid == currentUid) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NightlyPendingAmber,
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
                                color = mono.accentBg,
                            ) {
                                Text(
                                    text = "NEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = mono.accentFg,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${story.readMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = mono.muted,
                            maxLines = 1,
                        )
                    }

                    Text(
                        text = story.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp,
                            fontSize = 15.5.sp,
                        ),
                        color = mono.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = story.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        color = mono.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 96.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(mono.pill),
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
                color = mono.divider,
                modifier = Modifier.padding(horizontal = 14.dp),
            )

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
                            if (onAuthorClick != null) mod.clickable { onAuthorClick() } else mod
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
                        color = mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike story" else "Like story",
                            tint = if (isLiked) NightlyHeartRed else mono.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    if (likeCount > 0) {
                        Text(
                            text = "$likeCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isLiked) NightlyHeartRed else mono.muted,
                            modifier = Modifier.padding(end = 2.dp),
                        )
                    }
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share sleep guide",
                        tint = mono.muted,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Save for bedtime",
                        tint = if (isBookmarked) mono.ink else mono.muted,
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
    val mono = rememberMonoPalette()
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
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = mono.pill,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = mono.ink,
                            modifier = Modifier.size(22.dp),
                        )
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
                            tint = mono.ink,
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
                            tint = NightlyHeartRed,
                        )
                    }
                }
                IconButton(onClick = { shareSleepStory(context, story) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share guide", tint = mono.ink)
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark guide",
                        tint = mono.ink,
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
                    color = mono.pill,
                    border = BorderStroke(1.dp, mono.divider),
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

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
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
                                color = mono.ink,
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
                                color = mono.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (authorFollowCounts != null) {
                                Text(
                                    text = "${authorFollowCounts.first} followers • ${authorFollowCounts.second} following",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = mono.ink,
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
                                        containerColor = mono.pill,
                                        contentColor = mono.ink,
                                    )
                                } else {
                                    ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(42.dp)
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
                    color = mono.pill,
                    border = BorderStroke(1.dp, mono.divider),
                ) {
                    Text(
                        text = "${story.category} • ${story.readMinutes} min read",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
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
                    color = mono.ink,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = story.subtitle,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = mono.muted,
                )

                HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 16.dp))

                Text(
                    text = story.body,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        lineHeight = 28.sp,
                        fontSize = 16.sp,
                    ),
                    color = mono.ink,
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { onToggleLike?.invoke() },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (isLiked) mono.ink else mono.divider),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isLiked) mono.accentBg else Color.Transparent,
                            contentColor = if (isLiked) mono.accentFg else mono.ink,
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
                        border = BorderStroke(1.dp, if (isDisliked) NightlyHeartRed else mono.divider),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDisliked) NightlyHeartRed.copy(alpha = 0.12f) else Color.Transparent,
                            contentColor = if (isDisliked) NightlyHeartRed else mono.muted,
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
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = mono.ink, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", color = mono.ink, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(22.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Try This Tonight",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Pair this read with soft rain or a calming breathing session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onPlaySleepSounds,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = mono.accentBg,
                                    contentColor = mono.accentFg,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play Rain", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onStartBreathing,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Air, contentDescription = null, tint = mono.ink, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Breathe", color = mono.ink, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
            containerColor = mono.card,
            title = { Text("Delete Story?", color = mono.ink, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove \"${story.title}\" from Nightly Reads permanently? This cannot be undone.",
                    color = mono.muted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteStory?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NightlyHeartRed),
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = mono.ink, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}
