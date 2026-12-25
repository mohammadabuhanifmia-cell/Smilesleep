package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.SmileTheme
import com.example.update.AppUpdateDraft
import com.example.update.AppUpdateRelease
import com.example.update.DEFAULT_UPDATE_COVER_IMAGE_URL
import com.example.update.GitHubReleaseInfo
import com.example.update.ReleaseTextSanitizer
import com.example.update.UPDATE_MODE_AUTO
import com.example.update.UPDATE_MODE_MANUAL
import com.example.update.VersionHelper
import com.example.util.FormatUtils

@Composable
fun AdminUpdatesSection(
    activeUpdate: AppUpdateRelease?,
    updateHistory: List<AppUpdateRelease>,
    githubReleases: List<GitHubReleaseInfo>,
    githubLoading: Boolean,
    githubError: String?,
    onFetchGitHubReleases: () -> Unit,
    onSetMode: (String) -> Unit,
    onAiDraftNotes: (tag: String, rawBody: String, onDone: (AppUpdateDraft) -> Unit) -> Unit,
    onPublishUpdate: (
        mode: String,
        releaseTag: String,
        versionName: String,
        versionCode: Int,
        apkUrl: String,
        apkSizeBytes: Long,
        title: String,
        description: String,
        coverImageUrl: String,
        notices: String,
        forceUpdate: Boolean,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onClearActiveUpdate: () -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val currentInstalledDisplay = remember { VersionHelper.currentInstalledDisplay() }
    val currentInstalledCode = remember { VersionHelper.currentInstalledCode() }

    val currentMode = activeUpdate?.mode ?: UPDATE_MODE_MANUAL

    var selectedRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
    var expandAllReleases by remember { mutableStateOf(false) }

    var versionInput by remember { mutableStateOf("") }
    var apkUrlInput by remember { mutableStateOf("") }
    var apkSizeBytes by remember { mutableStateOf(0L) }
    var titleInput by remember { mutableStateOf("") }
    var descriptionInput by remember { mutableStateOf("") }
    var coverUrlInput by remember { mutableStateOf(DEFAULT_UPDATE_COVER_IMAGE_URL) }
    var noticesInput by remember { mutableStateOf("") }
    var forceUpdate by remember { mutableStateOf(false) }

    var aiDrafting by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    var feedbackMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // Fetch GitHub Releases automatically when opening this Admin tab
    LaunchedEffect(Unit) {
        if (githubReleases.isEmpty() && !githubLoading) {
            onFetchGitHubReleases()
        }
    }

    // Automatically select & tick the latest GitHub release by default
    LaunchedEffect(githubReleases) {
        if (selectedRelease == null && githubReleases.isNotEmpty()) {
            val latest = githubReleases.first()
            selectedRelease = latest
            versionInput = latest.displayVersion()
            apkUrlInput = latest.apkUrl
            apkSizeBytes = latest.apkSizeBytes
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Version Overview Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Updates",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Publish updates instantly to all Smilesleep users",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VersionStatChip(
                            label = "Installed",
                            value = "$currentInstalledDisplay (#$currentInstalledCode)",
                            modifier = Modifier.weight(1f),
                        )
                        VersionStatChip(
                            label = "Published",
                            value = activeUpdate?.takeIf { it.isValidForDelivery() }?.displayVersion() ?: "None",
                            highlight = activeUpdate?.isValidForDelivery() == true,
                            modifier = Modifier.weight(1f),
                        )
                        VersionStatChip(
                            label = "GitHub Latest",
                            value = githubReleases.firstOrNull()?.displayVersion() ?: if (githubLoading) "…" else "—",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Mode Switcher: Manual (default) vs Auto (GitHub + AI)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Update Mode",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ModePill(
                            label = "Manual (Default)",
                            selected = currentMode == UPDATE_MODE_MANUAL,
                            onClick = { onSetMode(UPDATE_MODE_MANUAL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_mode_manual"),
                        )
                        ModePill(
                            label = "Auto (GitHub + AI)",
                            selected = currentMode == UPDATE_MODE_AUTO,
                            onClick = { onSetMode(UPDATE_MODE_AUTO) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_mode_auto"),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (currentMode == UPDATE_MODE_AUTO) smile.successSoft else smile.mutedPill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = if (currentMode == UPDATE_MODE_AUTO) Icons.Rounded.AutoAwesome else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (currentMode == UPDATE_MODE_AUTO) smile.successIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (currentMode == UPDATE_MODE_AUTO) {
                                    "Auto Mode is ON. Whenever a newer GitHub Release APK appears, Smilesleep automatically drafts official, secret-free release notes with AI and publishes it to everyone."
                                } else {
                                    "Manual Mode is active. Choose a release version below, customize optional title, description, cover image, or notices, and tap Send Update."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // GitHub Release Auto-Detector & Picker
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GitHub Releases",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Latest release is ticked automatically by default",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onFetchGitHubReleases,
                            enabled = !githubLoading,
                            modifier = Modifier.testTag("admin_refresh_github_releases"),
                        ) {
                            if (githubLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh GitHub releases", tint = primary)
                            }
                        }
                    }

                    if (!githubError.isNullOrBlank()) {
                        val isNoConnection = githubError.contains("connection", ignoreCase = true) ||
                            githubError.contains("connect", ignoreCase = true) ||
                            githubError.contains("timeout", ignoreCase = true) ||
                            githubError.contains("resolve host", ignoreCase = true)
                        val displayError = if (isNoConnection) "No connection" else githubError
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = smile.mutedPill,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (isNoConnection) Icons.Rounded.WifiOff else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (isNoConnection) MaterialTheme.colorScheme.onSurfaceVariant else smile.coralIcon,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayError,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (githubReleases.isNotEmpty()) {
                                            "Showing last loaded releases"
                                        } else {
                                            "Check your internet and tap Retry"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onFetchGitHubReleases,
                                    enabled = !githubLoading,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Retry", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }

                    if (githubReleases.isNotEmpty()) {
                        val shown = if (expandAllReleases) githubReleases else listOfNotNull(selectedRelease ?: githubReleases.firstOrNull())
                        shown.forEach { rel ->
                            val isSelected = selectedRelease?.tagName == rel.tagName
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) smile.blueSoft else smile.mutedPill.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) primary else smile.divider,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedRelease = rel
                                        versionInput = rel.displayVersion()
                                        apkUrlInput = rel.apkUrl
                                        apkSizeBytes = rel.apkSizeBytes
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (isSelected) "Selected" else "Select release",
                                        tint = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = rel.displayVersion(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (rel.isLatest) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = smile.successSoft,
                                                ) {
                                                    Text(
                                                        text = "LATEST",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = smile.successIcon,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${rel.apkName} • ${FormatUtils.formatBytes(rel.apkSizeBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        if (githubReleases.size > 1) {
                            OutlinedButton(
                                onClick = { expandAllReleases = !expandAllReleases },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_browse_other_versions"),
                            ) {
                                Icon(
                                    imageVector = if (expandAllReleases) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (expandAllReleases) "Hide older versions" else "Choose another version (${githubReleases.size})",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    } else if (!githubLoading) {
                        Text(
                            text = "No APK releases found yet. You can still enter a version and HTTPS APK link manually below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Composer Form (Manual or Preview before Sending)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Update Details",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedButton(
                            onClick = {
                                aiDrafting = true
                                feedbackMsg = null
                                onAiDraftNotes(
                                    versionInput.ifBlank { selectedRelease?.tagName.orEmpty() },
                                    selectedRelease?.body.orEmpty(),
                                ) { draft ->
                                    titleInput = draft.title
                                    descriptionInput = draft.description
                                    if (draft.notices.isNotBlank()) {
                                        noticesInput = draft.notices
                                    }
                                    aiDrafting = false
                                    feedbackMsg = true to if (draft.usedAi) {
                                        "AI drafted clean, secret-free release notes."
                                    } else {
                                        "Formatted clean release notes (add GROQ_API_KEY for AI polish)."
                                    }
                                }
                            },
                            enabled = !aiDrafting,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_ai_draft_update_button"),
                        ) {
                            if (aiDrafting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("AI Draft Notes", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    OutlinedTextField(
                        value = versionInput,
                        onValueChange = { versionInput = it },
                        label = { Text("New Version (e.g. v1.0.36)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_version_input"),
                    )

                    OutlinedTextField(
                        value = apkUrlInput,
                        onValueChange = { apkUrlInput = it },
                        label = { Text("APK Download URL (https://…)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_apk_url_input"),
                    )

                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Title (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_title_input"),
                    )

                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text("Description / What's New (optional)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_desc_input"),
                    )

                    OutlinedTextField(
                        value = coverUrlInput,
                        onValueChange = { coverUrlInput = it },
                        label = { Text("Cover Image URL (optional, https://…)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (ReleaseTextSanitizer.isSafePublicHttpsUrl(coverUrlInput)) {
                        AsyncImage(
                            model = coverUrlInput.trim(),
                            contentDescription = "Update cover preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }

                    OutlinedTextField(
                        value = noticesInput,
                        onValueChange = { noticesInput = it },
                        label = { Text("Notices / Post-update warning (optional)") },
                        supportingText = { Text("Shown in an amber alert card if anything is needed after updating.") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Force Update",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "Hides the 'Later' button for critical fixes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = forceUpdate,
                            onCheckedChange = { forceUpdate = it },
                        )
                    }

                    feedbackMsg?.let { (ok, msg) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (ok) smile.successSoft else smile.coralSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (ok) smile.successIcon else smile.coralIcon,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val cleanTag = VersionHelper.normalizeTag(versionInput)
                            val cleanCode = selectedRelease?.takeIf {
                                VersionHelper.normalizeTag(it.tagName) == cleanTag
                            }?.versionCode ?: VersionHelper.extractVersionCode(cleanTag)

                            publishing = true
                            feedbackMsg = null
                            onPublishUpdate(
                                currentMode,
                                cleanTag,
                                cleanTag,
                                cleanCode,
                                apkUrlInput.trim(),
                                apkSizeBytes,
                                titleInput.trim(),
                                descriptionInput.trim(),
                                coverUrlInput.trim().ifBlank { DEFAULT_UPDATE_COVER_IMAGE_URL },
                                noticesInput.trim(),
                                forceUpdate,
                            ) { ok, msg ->
                                publishing = false
                                feedbackMsg = ok to msg
                            }
                        },
                        enabled = !publishing && versionInput.isNotBlank() && apkUrlInput.startsWith("https://"),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_send_update_button"),
                    ) {
                        if (publishing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Send Update to All Users", fontWeight = FontWeight.Bold)
                    }

                    if (activeUpdate?.isValidForDelivery() == true) {
                        OutlinedButton(
                            onClick = onClearActiveUpdate,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Active Update Prompt", color = smile.coralIcon, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Published Update History
        if (updateHistory.isNotEmpty()) {
            item {
                Text(
                    text = "Published Update History (${updateHistory.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }
            items(updateHistory, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (item.mode == UPDATE_MODE_AUTO) smile.successSoft else smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (item.mode == UPDATE_MODE_AUTO) Icons.Rounded.AutoAwesome else Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = if (item.mode == UPDATE_MODE_AUTO) smile.successIcon else primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = item.displayVersion(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = smile.mutedPill,
                                ) {
                                    Text(
                                        text = if (item.mode == UPDATE_MODE_AUTO) "AUTO" else "MANUAL",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = item.effectiveTitle(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.effectiveDescription(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onDeleteHistoryItem(item.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete history entry",
                                tint = smile.coralIcon,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun VersionStatChip(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) smile.successSoft else smile.mutedPill,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) smile.successIcon else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) primary else smile.mutedPill,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable { onClick() },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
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
