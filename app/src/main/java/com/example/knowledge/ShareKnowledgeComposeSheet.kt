package com.example.knowledge

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.data.ArenaUserProfile
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ArenaNameplateBanner
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.launch

@Composable
fun ShareKnowledgeComposeSheet(
    isSignedIn: Boolean,
    myProfile: ArenaUserProfile?,
    myDisplayName: String,
    isPublishing: Boolean,
    onSignInClick: () -> Unit,
    onFetchSuggestedTitle: suspend (String) -> Result<String>,
    onPublish: (ParsedYouTubeLink, title: String, note: String, category: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()

    var urlText by rememberSaveable { mutableStateOf("") }
    var titleText by rememberSaveable { mutableStateOf("") }
    var valuableNote by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Learning") }
    var isFetchingTitle by remember { mutableStateOf(false) }
    var titleFetchError by remember { mutableStateOf<String?>(null) }

    val parsedLink = remember(urlText) { YouTubeUrlParser.parse(urlText) }
    val canSubmit = isSignedIn && parsedLink != null && titleText.isNotBlank() && valuableNote.isNotBlank() && !isPublishing

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("share_knowledge_compose_sheet"),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding(),
            ) {
                // Full-screen sheet top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("compose_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close share window",
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Share to $WISDOM_HUB_NAME",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                        )
                        Text(
                            text = "YouTube Videos & Shorts • Played right in-app",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Quick Guide Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.blueSoft.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "How to share a helpful video",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = primary,
                                )
                            }
                            Text(
                                text = "1. Open YouTube, tap Share on any educational Video or Short, and copy the link.\n2. Paste the link below — we auto-detect Videos & Shorts.\n3. Add a clear title and explain what you found valuable so others learn faster.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (!isSignedIn) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = smile.amberSoft,
                            border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sign in to share",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Your profile card & badge will appear next to videos you share.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = onSignInClick,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("compose_sign_in_button"),
                                ) {
                                    Text("Sign in")
                                }
                            }
                        }
                    } else if (myProfile != null) {
                        // Live Sharer Profile Preview
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ArenaAvatar(
                                    displayName = myProfile.displayName.ifBlank { myDisplayName },
                                    avatarBase64 = myProfile.avatarBase64,
                                    isPro = false,
                                    ringStyleId = "classic",
                                    animStyleId = "none",
                                    decorationUrl = null,
                                    size = 38.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sharing as",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = myProfile.displayName.ifBlank { myDisplayName },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (myProfile.isPro) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = primary.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 9.sp,
                                                    ),
                                                    color = primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (myProfile.handle.isNotBlank()) {
                                        Text(
                                            text = "@${myProfile.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // YouTube URL Input
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = {
                            urlText = it
                            titleFetchError = null
                        },
                        label = { Text("YouTube Video or Shorts URL") },
                        placeholder = { Text("https://youtu.be/... or youtube.com/shorts/...") },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        singleLine = true,
                        isError = urlText.isNotBlank() && parsedLink == null,
                        supportingText = {
                            when {
                                urlText.isNotBlank() && parsedLink == null -> {
                                    Text("Enter a valid YouTube link (watch?v=, youtu.be/, or shorts/)")
                                }
                                parsedLink != null -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = smile.successIcon,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (parsedLink.isShort) "Detected YouTube Short!" else "Detected YouTube Video!",
                                            color = smile.successIcon,
                                        )
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_youtube_url_input"),
                    )

                    // Live Thumbnail Preview + Auto-fill Title
                    if (parsedLink != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                        .background(if (parsedLink.isShort) Color(0xFF0F172A) else Color.Black),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = if (parsedLink.isShort) {
                                            Modifier
                                                .padding(vertical = 10.dp)
                                                .width(136.dp)
                                                .aspectRatio(9f / 14f)
                                                .clip(RoundedCornerShape(14.dp))
                                        } else {
                                            Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                        },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SubcomposeAsyncImage(
                                            model = parsedLink.thumbnailUrl,
                                            contentDescription = "Video thumbnail preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f)),
                                                    ),
                                                ),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircleFilled,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(54.dp),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (parsedLink.isShort) Color(0xFFE11D48) else Color(0xFF0F172A).copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp),
                                    ) {
                                        Text(
                                            text = if (parsedLink.isShort) "SHORT" else "VIDEO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp,
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "ID: ${parsedLink.videoId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    TextButton(
                                        onClick = {
                                            if (isFetchingTitle) return@TextButton
                                            isFetchingTitle = true
                                            titleFetchError = null
                                            scope.launch {
                                                val res = onFetchSuggestedTitle(parsedLink.normalizedUrl)
                                                isFetchingTitle = false
                                                res.onSuccess { fetched ->
                                                    titleText = fetched
                                                }.onFailure {
                                                    titleFetchError = "Could not fetch title automatically — type it below."
                                                }
                                            }
                                        },
                                        enabled = !isFetchingTitle,
                                        modifier = Modifier.testTag("compose_autofill_title_button"),
                                    ) {
                                        if (isFetchingTitle) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text("Auto-fill Title")
                                    }
                                }
                            }
                        }
                        if (titleFetchError != null) {
                            Text(
                                text = titleFetchError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = smile.amberIcon,
                            )
                        }
                    }

                    // Title Input
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { if (it.length <= 160) titleText = it },
                        label = { Text("Video Title") },
                        placeholder = { Text("e.g., How to build focus in 5 minutes") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        supportingText = { Text("${titleText.length}/160") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_title_input"),
                    )

                    // Category Selection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KNOWLEDGE_CATEGORIES.forEach { cat ->
                                val selected = selectedCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) primary else smile.mutedPill,
                                    border = if (selected) null else BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { selectedCategory = cat }
                                        .testTag("compose_cat_${cat.lowercase()}"),
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // What I Found Valuable Note
                    OutlinedTextField(
                        value = valuableNote,
                        onValueChange = { if (it.length <= 600) valuableNote = it },
                        label = { Text("What I found valuable in this video") },
                        placeholder = { Text("Share the key lesson, timestamp, or takeaway that helped you...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        supportingText = { Text("${valuableNote.length}/600 • Required") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_valuable_note_input"),
                    )

                    Text(
                        text = "Only share links to educational or helpful content. Original YouTube creators retain full ownership and receive credit via the embedded player.",
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Bottom Submit Bar
                Surface(
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("compose_cancel_button"),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val link = parsedLink ?: return@Button
                                onPublish(link, titleText, valuableNote, selectedCategory)
                            },
                            enabled = canSubmit,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("compose_submit_button"),
                        ) {
                            if (isPublishing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Sharing...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (parsedLink?.isShort == true) "Share Short" else "Share Video",
                                    fontWeight = FontWeight.Bold,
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
