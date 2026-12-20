package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CloudExploreTrack
import com.example.data.firebase.FirestoreExploreRepository
import com.example.data.firebase.GoogleAuthHelper
import com.example.ui.AdminUploadUiState
import com.example.ui.ExploreUiState
import com.example.ui.YouTubeFetchUiState
import com.example.ui.components.TrackArtworkThumb
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils

private val PUBLISH_CATEGORIES = FirestoreExploreRepository.ALLOWED_CATEGORIES

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    currentUserEmail: String?,
    isAdminUser: Boolean,
    exploreState: ExploreUiState,
    adminUploadState: AdminUploadUiState,
    ytState: YouTubeFetchUiState,
    onLookupYouTube: (String) -> Unit,
    onClearYouTube: () -> Unit,
    onPublishTrack: (title: String, artist: String, category: String, audioUrl: String, thumbnailUrl: String?, durationMinutes: Int) -> Unit,
    onDeleteExploreTrack: (CloudExploreTrack) -> Unit,
    onPlayExploreTrack: (CloudExploreTrack) -> Unit,
    onRefreshExplore: () -> Unit,
    onClearUploadState: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var activeSection by remember { mutableIntStateOf(0) } // 0=Overview, 1=Add Song, 2=Manage
    var trackToDelete by remember { mutableStateOf<CloudExploreTrack?>(null) }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!isAdminUser) {
            // Backend-enforced verified Google Admin gate
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(smile.coralSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = smile.coralIcon,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Admin Access Restricted",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "For security, only the verified Smilesleep administrator Google account (${GoogleAuthHelper.PRIMARY_ADMIN_EMAIL}) can add or delete Explore tracks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = smile.mutedPill,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Signed in as: ${currentUserEmail ?: "Unknown"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Back to Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = smile.mutedPill,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .testTag("admin_back_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close Admin Studio",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Studio",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = smile.successIcon,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Firebase Cloud Secured",
                                style = MaterialTheme.typography.bodySmall,
                                color = smile.successIcon,
                            )
                        }
                    }
                    IconButton(onClick = onRefreshExplore) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh cloud list", tint = primary)
                    }
                }

                // 3-tab section bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Overview", "Add Song", "Manage (${exploreState.tracks.size})").forEachIndexed { idx, label ->
                        val selected = activeSection == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) primary else smile.mutedPill,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { activeSection = idx }
                                .testTag("admin_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                when (activeSection) {
                    0 -> AdminOverviewSection(
                        currentUserEmail = currentUserEmail,
                        exploreState = exploreState,
                        onGoAdd = { activeSection = 1 },
                        onGoManage = { activeSection = 2 },
                    )

                    1 -> AdminPublishSection(
                        adminUploadState = adminUploadState,
                        ytState = ytState,
                        onLookupYouTube = onLookupYouTube,
                        onClearYouTube = onClearYouTube,
                        onPublishTrack = onPublishTrack,
                        onClearUploadState = onClearUploadState,
                    )

                    2 -> AdminManageSection(
                        exploreState = exploreState,
                        onPlay = onPlayExploreTrack,
                        onDeleteRequest = { trackToDelete = it },
                        onGoAdd = { activeSection = 1 },
                    )
                }
            }
        }
    }

    trackToDelete?.let { track ->
        AlertDialog(
            onDismissRequest = { trackToDelete = null },
            title = { Text("Remove Track from Explore?") },
            text = { Text("Delete \"${track.title}\" from the cloud catalog? Users won't see it in Explore anymore.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExploreTrack(track)
                        trackToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { trackToDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AdminOverviewSection(
    currentUserEmail: String?,
    exploreState: ExploreUiState,
    onGoAdd: () -> Unit,
    onGoManage: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdminStatTile(
                    icon = Icons.Rounded.MusicNote,
                    label = "Published Tracks",
                    value = "${exploreState.stats.trackCount}",
                    bg = smile.blueSoft,
                    fg = primary,
                    modifier = Modifier.weight(1f),
                )
                AdminStatTile(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = "Security Rules",
                    value = "Verified",
                    bg = smile.successSoft,
                    fg = smile.successIcon,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Cloud Database Status",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Backend: Firebase Firestore (Zero APK secrets)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Admin: ${currentUserEmail ?: GoogleAuthHelper.PRIMARY_ADMIN_EMAIL}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Status: ${if (exploreState.stats.isConnected) "Connected & live" else "Check connection"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (exploreState.stats.isConnected) smile.successIcon else smile.coralIcon,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onGoAdd,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Song", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onGoManage,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Manage Library", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Studio Modules",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleStatusRow("Realtime Explore Sync", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("YouTube Metadata Lookup", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("Google Admin Protection", "Enforced", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("Zero Private Keys in APK", "Safe to share", smile.blueSoft, primary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminPublishSection(
    adminUploadState: AdminUploadUiState,
    ytState: YouTubeFetchUiState,
    onLookupYouTube: (String) -> Unit,
    onClearYouTube: () -> Unit,
    onPublishTrack: (title: String, artist: String, category: String, audioUrl: String, thumbnailUrl: String?, durationMinutes: Int) -> Unit,
    onClearUploadState: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PUBLISH_CATEGORIES.first()) }
    var ytUrlInput by remember { mutableStateOf("") }
    var audioUrl by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var durationMinutesInput by remember { mutableStateOf("") }

    val canPublish = !adminUploadState.isPublishing &&
        title.trim().isNotEmpty() &&
        FirestoreExploreRepository.isValidHttpsUrl(audioUrl) &&
        (thumbnailUrl.isBlank() || FirestoreExploreRepository.isValidHttpsUrl(thumbnailUrl))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (adminUploadState.isPublishing || adminUploadState.error != null || adminUploadState.publishedTrack != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        adminUploadState.error != null -> smile.alertBg
                        adminUploadState.publishedTrack != null -> smile.successSoft
                        else -> smile.blueSoft
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (adminUploadState.isPublishing) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                imageVector = if (adminUploadState.error != null) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (adminUploadState.error != null) smile.coralIcon else smile.successIcon,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = adminUploadState.error
                                ?: adminUploadState.publishedTrack?.let { "Published \"${it.title}\" to Explore!" }
                                ?: adminUploadState.statusText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (!adminUploadState.isPublishing) {
                            TextButton(onClick = onClearUploadState) { Text("Dismiss") }
                        }
                    }
                }
            }
        }

        // Optional YouTube metadata autofill
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Optional: Auto-Fill from YouTube Link",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    OutlinedTextField(
                        value = ytUrlInput,
                        onValueChange = { ytUrlInput = it },
                        label = { Text("YouTube Video URL") },
                        placeholder = { Text("https://youtu.be/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onLookupYouTube(ytUrlInput) },
                        enabled = !ytState.isLoading && ytUrlInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (ytState.isLoading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Fetch Title & Thumbnail")
                        }
                    }
                    ytState.error?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = smile.coralIcon)
                    }
                    ytState.preview?.let { meta ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = smile.blueSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    model = meta.thumbnailUrl,
                                    contentDescription = meta.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(meta.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(meta.authorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    title = meta.title
                                    artist = meta.authorName
                                    thumbnailUrl = meta.thumbnailUrl
                                }) { Text("Use") }
                            }
                        }
                    }
                }
            }
        }

        // Song Details Form
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Track Link & Details",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.infoBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = smile.infoBadge, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Upload your MP3/M4A file on UploadThing's dashboard (or Archive.org / Cloudflare R2), then paste its public https:// file link below. No secret API keys are stored in the APK.",
                                style = MaterialTheme.typography.labelSmall,
                                color = smile.infoText,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = audioUrl,
                        onValueChange = { audioUrl = it },
                        label = { Text("Public Audio URL (https://...)") },
                        placeholder = { Text("https://...ufs.sh/f/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_audio_url_input"),
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Song Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_title_input"),
                    )
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Artist / Creator") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = thumbnailUrl,
                            onValueChange = { thumbnailUrl = it },
                            label = { Text("Cover URL (optional)") },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = durationMinutesInput,
                            onValueChange = { s -> durationMinutesInput = s.filter { it.isDigit() }.take(4) },
                            label = { Text("Min") },
                            placeholder = { Text("15") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                        )
                    }
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PUBLISH_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            onPublishTrack(
                                title.trim(),
                                artist.trim().ifBlank { "Smilesleep" },
                                category,
                                audioUrl.trim(),
                                thumbnailUrl.trim().takeIf { it.isNotBlank() },
                                durationMinutesInput.toIntOrNull() ?: 0,
                            )
                            onClearYouTube()
                            title = ""
                            artist = ""
                            audioUrl = ""
                            thumbnailUrl = ""
                            durationMinutesInput = ""
                            ytUrlInput = ""
                        },
                        enabled = canPublish,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_publish_button"),
                    ) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (adminUploadState.isPublishing) "Publishing…" else "Publish to Explore",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminManageSection(
    exploreState: ExploreUiState,
    onPlay: (CloudExploreTrack) -> Unit,
    onDeleteRequest: (CloudExploreTrack) -> Unit,
    onGoAdd: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    if (exploreState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (exploreState.tracks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No Explore tracks yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(6.dp))
                Text("Add your first track to share it live with all Smilesleep listeners.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onGoAdd, shape = RoundedCornerShape(50)) {
                    Text("Add First Song", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(exploreState.tracks, key = { it.id }) { track ->
            val entity = remember(track) { track.toPlayableTrackEntity() }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtworkThumb(track = entity, size = 48.dp, cornerRadius = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${track.artist} • ${track.category}${if (track.durationMs > 0) " • ${FormatUtils.formatDurationMs(track.durationMs)}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onPlay(track) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview track", tint = primary)
                    }
                    IconButton(onClick = { onDeleteRequest(track) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete track", tint = smile.coralIcon)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ModuleStatusRow(title: String, badge: String, bg: Color, fg: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(50), color = bg) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
