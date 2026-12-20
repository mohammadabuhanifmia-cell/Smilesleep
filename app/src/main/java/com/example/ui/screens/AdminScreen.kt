package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CloudExploreTrack
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import com.example.ui.AdminUploadUiState
import com.example.ui.ExploreUiState
import com.example.ui.YouTubeFetchUiState
import com.example.ui.components.TrackArtworkThumb
import com.example.ui.theme.SmileTheme
import com.example.util.AdminAuth
import com.example.util.FormatUtils

private val UPLOAD_CATEGORIES = EXPLORE_CATEGORIES.filter { it != "All" }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    exploreState: ExploreUiState,
    adminUploadState: AdminUploadUiState,
    ytState: YouTubeFetchUiState,
    localTracks: List<TrackEntity>,
    onLookupYouTube: (String) -> Unit,
    onClearYouTube: () -> Unit,
    onPublishLocalUri: (Uri, String, String, String, Uri?, String?) -> Unit,
    onPublishDirectUrl: (String, String, String, String, String?) -> Unit,
    onDeleteExploreTrack: (CloudExploreTrack) -> Unit,
    onPlayExploreTrack: (CloudExploreTrack) -> Unit,
    onRefreshExplore: () -> Unit,
    onClearUploadState: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var isUnlocked by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    var activeSection by remember { mutableIntStateOf(0) } // 0=Overview, 1=Upload, 2=Manage
    var trackToDelete by remember { mutableStateOf<CloudExploreTrack?>(null) }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!isUnlocked) {
            // Password Gate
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
                                .background(smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Admin Studio",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Enter your administrator passcode to manage Explore cloud audio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                passwordError = null
                            },
                            label = { Text("Admin Password") },
                            singleLine = true,
                            isError = passwordError != null,
                            supportingText = passwordError?.let { msg -> { Text(msg) } },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password visibility",
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_password_input"),
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (AdminAuth.verify(passwordInput)) {
                                    isUnlocked = true
                                    passwordError = null
                                    onRefreshExplore()
                                } else {
                                    passwordError = "Incorrect passcode. Please try again."
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_unlock_button"),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unlock Admin Studio", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                    }
                }
            }
        } else {
            // Unlocked Admin Studio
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
                        Text(
                            text = if (exploreState.isConfigured) {
                                "UploadThing Connected • ${exploreState.stats.region.ifBlank { "sea1" }}"
                            } else {
                                "UploadThing Token Missing"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (exploreState.isConfigured) smile.successIcon else smile.coralIcon,
                        )
                    }
                    IconButton(onClick = onRefreshExplore) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh cloud list", tint = primary)
                    }
                }

                // Scalable 3-tab section bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Overview", "Upload", "Manage (${exploreState.tracks.size})").forEachIndexed { idx, label ->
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
                        exploreState = exploreState,
                        onGoUpload = { activeSection = 1 },
                        onGoManage = { activeSection = 2 },
                    )

                    1 -> AdminUploadSection(
                        exploreConfigured = exploreState.isConfigured,
                        adminUploadState = adminUploadState,
                        ytState = ytState,
                        localTracks = localTracks,
                        onLookupYouTube = onLookupYouTube,
                        onClearYouTube = onClearYouTube,
                        onPublishLocalUri = onPublishLocalUri,
                        onPublishDirectUrl = onPublishDirectUrl,
                        onClearUploadState = onClearUploadState,
                    )

                    2 -> AdminManageSection(
                        exploreState = exploreState,
                        onPlay = onPlayExploreTrack,
                        onDeleteRequest = { trackToDelete = it },
                        onGoUpload = { activeSection = 1 },
                    )
                }
            }
        }
    }

    trackToDelete?.let { track ->
        AlertDialog(
            onDismissRequest = { trackToDelete = null },
            title = { Text("Delete Cloud Track?") },
            text = { Text("Remove \"${track.title}\" permanently from UploadThing and Explore?") },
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
    exploreState: ExploreUiState,
    onGoUpload: () -> Unit,
    onGoManage: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val stats = exploreState.stats

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!exploreState.isConfigured) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.alertBg,
                    border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = smile.coralIcon,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "UPLOADTHING_TOKEN Needed",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = smile.alertText,
                            )
                            Text(
                                text = "Add your UploadThing V7 token to the Secrets panel in AI Studio as UPLOADTHING_TOKEN, then rebuild the app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = smile.alertText,
                            )
                        }
                    }
                }
            }
        }

        // Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdminStatTile(
                    icon = Icons.Rounded.MusicNote,
                    label = "Published Tracks",
                    value = "${stats.trackCount}",
                    bg = smile.blueSoft,
                    fg = primary,
                    modifier = Modifier.weight(1f),
                )
                AdminStatTile(
                    icon = Icons.Rounded.Storage,
                    label = "Cloud Storage",
                    value = FormatUtils.formatBytes(stats.totalBytes),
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
                        text = "Storage Backend",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Service: UploadThing Cloud (REST v6/v7)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "App ID: ${stats.appId.ifBlank { "Not configured" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Region: ${stats.region.ifBlank { "—" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onGoUpload,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload Song", fontWeight = FontWeight.Bold)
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

        // Organized placeholder space for future Admin items (non-clickable info cards, zero dead buttons)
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
                    ModuleStatusRow("Explore Audio Uploads", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("YouTube Metadata Import", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("Cloud File Management", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("Curated Collections & Banners", "Planned slot", smile.mutedPill, MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUploadSection(
    exploreConfigured: Boolean,
    adminUploadState: AdminUploadUiState,
    ytState: YouTubeFetchUiState,
    localTracks: List<TrackEntity>,
    onLookupYouTube: (String) -> Unit,
    onClearYouTube: () -> Unit,
    onPublishLocalUri: (Uri, String, String, String, Uri?, String?) -> Unit,
    onPublishDirectUrl: (String, String, String, String, String?) -> Unit,
    onClearUploadState: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var uploadMode by remember { mutableIntStateOf(0) } // 0=Phone Storage, 1=YouTube Meta + Direct URL
    var selectedAudioUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAudioLabel by remember { mutableStateOf("") }
    var selectedCoverUri by remember { mutableStateOf<Uri?>(null) }

    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(UPLOAD_CATEGORIES.first()) }
    var ytUrlInput by remember { mutableStateOf("") }
    var directAudioUrl by remember { mutableStateOf("") }

    val deviceAudioOnly = remember(localTracks) {
        localTracks.filter {
            it.parsedSource == TrackSourceType.LOCAL_MEDIASTORE ||
                it.parsedSource == TrackSourceType.IMPORTED_SAF ||
                it.parsedSource == TrackSourceType.DOWNLOADED_URL
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            selectedAudioUri = it
            selectedAudioLabel = it.lastPathSegment?.substringAfterLast('/') ?: "Selected Audio"
            if (title.isBlank()) {
                title = selectedAudioLabel.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
            }
        }
    }

    // Zero-permission Android Photo Picker for cover art
    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) selectedCoverUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Upload progress banner
        if (adminUploadState.isUploading || adminUploadState.error != null || adminUploadState.publishedTrack != null) {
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
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when {
                                    adminUploadState.error != null -> Icons.Rounded.ErrorOutline
                                    adminUploadState.publishedTrack != null -> Icons.Rounded.CheckCircle
                                    else -> Icons.Rounded.CloudUpload
                                },
                                contentDescription = null,
                                tint = when {
                                    adminUploadState.error != null -> smile.coralIcon
                                    adminUploadState.publishedTrack != null -> smile.successIcon
                                    else -> primary
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = adminUploadState.error
                                    ?: adminUploadState.publishedTrack?.let { "Published \"${it.title}\" to Explore!" }
                                    ?: adminUploadState.statusText,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (!adminUploadState.isUploading) {
                                TextButton(onClick = onClearUploadState) { Text("Dismiss") }
                            }
                        }
                        if (adminUploadState.isUploading) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { adminUploadState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Source Mode Picker
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = uploadMode == 0,
                    onClick = { uploadMode = 0 },
                    label = { Text("Phone Storage") },
                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = uploadMode == 1,
                    onClick = { uploadMode = 1 },
                    label = { Text("YouTube + URL") },
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (uploadMode == 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("1. Choose Audio File", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedAudioUri == null) "Browse Phone Music Files" else selectedAudioLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (deviceAudioOnly.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Or pick quickly from your scanned Library:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            deviceAudioOnly.take(6).forEach { local ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = smile.mutedPill,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedAudioUri = if (local.uri.startsWith("/")) {
                                                Uri.fromFile(java.io.File(local.uri))
                                            } else {
                                                Uri.parse(local.uri)
                                            }
                                            selectedAudioLabel = local.title
                                            title = local.title
                                            artist = local.artist
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(local.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(local.artist, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (selectedCoverUri == null) "Optional: Pick Cover Thumbnail" else "Cover Artwork Selected ✓")
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("1. Fetch Song Info from YouTube", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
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
                                            .size(56.dp)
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
                                    }) { Text("Use") }
                                }
                            }
                        }

                        HorizontalDivider(color = smile.divider)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = smile.infoBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = smile.infoBadge, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Direct YouTube audio extraction is blocked by YouTube Terms of Service. Paste a licensed direct HTTPS audio file URL (.mp3, .m4a, .ogg, .wav) below to download and upload with the fetched title and thumbnail.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = smile.infoText,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = directAudioUrl,
                            onValueChange = { directAudioUrl = it },
                            label = { Text("Direct Audio URL (https://...mp3)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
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
                    Text("2. Track Details", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Song Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Artist / Creator") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        UPLOAD_CATEGORIES.forEach { cat ->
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
                            if (uploadMode == 0 && selectedAudioUri != null) {
                                onPublishLocalUri(
                                    selectedAudioUri!!,
                                    title.ifBlank { selectedAudioLabel },
                                    artist.ifBlank { "Smilesleep" },
                                    category,
                                    selectedCoverUri,
                                    ytState.preview?.thumbnailUrl,
                                )
                            } else if (uploadMode == 1 && directAudioUrl.isNotBlank()) {
                                val resolvedTitle = title.ifBlank { ytState.preview?.title.orEmpty() }
                                val resolvedArtist = artist.ifBlank { ytState.preview?.authorName.orEmpty().ifBlank { "Smilesleep" } }
                                onPublishDirectUrl(
                                    directAudioUrl,
                                    resolvedTitle,
                                    resolvedArtist,
                                    category,
                                    ytState.preview?.thumbnailUrl,
                                )
                                onClearYouTube()
                            }
                        },
                        enabled = exploreConfigured && !adminUploadState.isUploading &&
                            ((uploadMode == 0 && selectedAudioUri != null) || (uploadMode == 1 && directAudioUrl.startsWith("https://"))),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_publish_button"),
                    ) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (adminUploadState.isUploading) "Publishing…" else "Upload to Explore",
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
    onGoUpload: () -> Unit,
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
                Text("No cloud songs yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(6.dp))
                Text("Upload your first sleep song to populate Explore.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onGoUpload, shape = RoundedCornerShape(50)) {
                    Text("Upload First Song", fontWeight = FontWeight.Bold)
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
                shape = RoundedCornerShape(16.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtworkThumb(track = entity, size = 48.dp, cornerRadius = 12.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} • ${track.category} • ${FormatUtils.formatBytes(track.fileSizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onPlay(track) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview", tint = primary)
                    }
                    IconButton(onClick = { onDeleteRequest(track) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = smile.coralIcon)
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
        shape = RoundedCornerShape(18.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ModuleStatusRow(
    title: String,
    badge: String,
    bg: Color,
    fg: Color,
) {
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
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}
