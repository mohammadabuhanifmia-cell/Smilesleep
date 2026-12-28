package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.SmileTheme
import com.example.update.AppUpdateRelease
import com.example.update.ReleaseTextSanitizer
import com.example.update.UpdateDownloadState
import com.example.update.VersionHelper
import com.example.util.FormatUtils

/**
 * Persistent top banner shown inside MainActivity while an update is downloading
 * in the background or waiting to be installed after download completes.
 */
@Composable
fun AppUpdateTopBanner(
    downloadState: UpdateDownloadState,
    onOpenSheet: () -> Unit,
    onInstallNow: () -> Unit,
    onRetry: (UpdateDownloadState.Failed) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    val visible = downloadState !is UpdateDownloadState.Idle
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        when (downloadState) {
            is UpdateDownloadState.Downloading -> {
                val label = VersionHelper.formatDisplayVersion(downloadState.releaseTag, downloadState.versionCode)
                val progress by animateFloatAsState(
                    targetValue = (downloadState.progressPct / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(260),
                    label = "banner_dl_progress",
                )
                Surface(
                    color = smile.blueSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSheet() }
                        .testTag("update_downloading_banner"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Downloading update",
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Downloading update $label • ${downloadState.progressPct}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = primary,
                            trackColor = primary.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                        )
                    }
                }
            }

            is UpdateDownloadState.ReadyToInstall -> {
                val label = VersionHelper.formatDisplayVersion(downloadState.releaseTag, downloadState.versionCode)
                Surface(
                    color = smile.successSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSheet() }
                        .testTag("update_ready_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "Update ready",
                            tint = smile.successIcon,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Complete installing the update",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$label downloaded & ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = smile.successIcon,
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = onInstallNow,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_banner_install_button"),
                        ) {
                            Text(
                                text = "Install",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            is UpdateDownloadState.Failed -> {
                Surface(
                    color = smile.coralSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSheet() }
                        .testTag("update_failed_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Download paused",
                            tint = smile.coralIcon,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Update download paused",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = smile.coralIcon,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { onRetry(downloadState) },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(
                                text = "Retry",
                                color = smile.coralIcon,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            UpdateDownloadState.Idle -> Unit
        }
    }
}

/**
 * Celebratory welcome pill shown once after the user upgrades to a newer installed version.
 */
@Composable
fun WhatsNewUpdatedPill(
    versionLabel: String,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = smile.blueSoft,
        border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("whats_new_updated_pill"),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Updated to $versionLabel",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Welcome to the latest Smilesleep experience.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss updated banner",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Full-screen bottom-up illustrated modal for discovering, downloading, and installing
 * Smilesleep app updates cleanly without ever getting stuck.
 */
@Composable
fun AppUpdateFullScreenModal(
    release: AppUpdateRelease,
    downloadState: UpdateDownloadState,
    history: List<AppUpdateRelease>,
    hasNotificationPermission: Boolean,
    hasInstallPermission: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRetryDownload: (UpdateDownloadState.Failed) -> Unit,
    onInstallNow: () -> Unit,
    onLater: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val installedDisplay = remember { VersionHelper.currentInstalledDisplay() }
    val targetDisplay = release.displayVersion()
    val isDownloading = downloadState is UpdateDownloadState.Downloading
    val isReady = downloadState is UpdateDownloadState.ReadyToInstall
    val isFailed = downloadState is UpdateDownloadState.Failed
    var showHistory by remember { mutableStateOf(false) }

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
                .widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Hero Cover Image or Illustrated Canvas Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp),
                ) {
                    val coverUrl = release.effectiveCoverImageUrl()
                    val hasCover = ReleaseTextSanitizer.isSafePublicHttpsUrl(coverUrl)
                    val ctx = LocalContext.current
                    if (hasCover) {
                        val imgReq = remember(coverUrl) {
                            ImageRequest.Builder(ctx)
                                .data(coverUrl)
                                .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
                                .crossfade(true)
                                .build()
                        }
                        SubcomposeAsyncImage(
                            model = imgReq,
                            contentDescription = "Update cover artwork",
                            contentScale = ContentScale.Crop,
                            loading = { IllustratedUpdateHeroCanvas(modifier = Modifier.fillMaxSize()) },
                            error = { IllustratedUpdateHeroCanvas(modifier = Modifier.fillMaxSize()) },
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.2f),
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                                        ),
                                    ),
                                ),
                        )
                    } else {
                        IllustratedUpdateHeroCanvas(modifier = Modifier.fillMaxSize())
                    }

                    // Close icon in top-right (hidden when forceUpdate & idle)
                    if (!release.forceUpdate || isDownloading) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.36f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onLater() }
                                .testTag("update_modal_close_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close update window",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    // Version Upgrade Pill anchored bottom-left
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.cardSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.3f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = installedDisplay,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = targetDisplay,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = primary,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Title + Optional badges
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (release.forceUpdate) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = smile.coralSoft,
                                ) {
                                    Text(
                                        text = "IMPORTANT UPDATE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = smile.coralIcon,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (release.apkSizeBytes > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = smile.mutedPill,
                                ) {
                                    Text(
                                        text = FormatUtils.formatBytes(release.apkSizeBytes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = release.effectiveTitle(),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    // Live Download Progress Card (when downloading / ready / failed)
                    when (downloadState) {
                        is UpdateDownloadState.Downloading -> {
                            val animatedProgress by animateFloatAsState(
                                targetValue = (downloadState.progressPct / 100f).coerceIn(0f, 1f),
                                animationSpec = tween(250),
                                label = "modal_dl_progress",
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = smile.blueSoft,
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_progress_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Downloading update…",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${downloadState.progressPct}%",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = primary,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { animatedProgress },
                                        color = primary,
                                        trackColor = primary.copy(alpha = 0.16f),
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50)),
                                    )
                                    val sizeLine = if (downloadState.totalBytes > 0L) {
                                        "${FormatUtils.formatBytes(downloadState.downloadedBytes)} / ${FormatUtils.formatBytes(downloadState.totalBytes)}"
                                    } else {
                                        "${FormatUtils.formatBytes(downloadState.downloadedBytes)} downloaded"
                                    }
                                    val speedLine = if (downloadState.speedBytesPerSec > 0L) {
                                        " • ${FormatUtils.formatBytes(downloadState.speedBytesPerSec)}/s"
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = "$sizeLine$speedLine",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "You can safely close the app — downloading continues in the background with live progress.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        is UpdateDownloadState.ReadyToInstall -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = smile.successSoft,
                                border = BorderStroke(1.dp, smile.successIcon.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = smile.successIcon,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Ready to install ($targetDisplay)",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Verified APK (${FormatUtils.formatBytes(downloadState.fileSizeBytes)}). Tap Install below to finish.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        is UpdateDownloadState.Failed -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = smile.coralSoft,
                                border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = smile.coralIcon,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Download paused",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = smile.coralIcon,
                                        )
                                        Text(
                                            text = downloadState.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        UpdateDownloadState.Idle -> Unit
                    }

                    // What's New Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "What's New",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = release.effectiveDescription(),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Optional Warning / Post-Update Notice Card
                    if (release.notices.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = smile.amberSoft,
                            border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Important notice",
                                    tint = smile.amberIcon,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Notice After Updating",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = smile.amberIcon,
                                    )
                                    Text(
                                        text = release.notices,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Permission Checklist (notifications or install unknown apps permission)
                    if (!hasNotificationPermission || !hasInstallPermission) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Update Permissions",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!hasInstallPermission) {
                                    PermissionMiniRow(
                                        icon = Icons.Rounded.Security,
                                        title = "Allow installing updates",
                                        subtitle = "Required by Android so Smilesleep can install updates directly inside the app.",
                                        granted = false,
                                        onEnable = onRequestInstallPermission,
                                    )
                                }
                                if (!hasNotificationPermission) {
                                    PermissionMiniRow(
                                        icon = Icons.Rounded.NotificationsActive,
                                        title = "Update notifications",
                                        subtitle = "Receive alerts & live download progress when new releases are ready.",
                                        granted = false,
                                        onEnable = onRequestNotifications,
                                    )
                                }
                            }
                        }
                    }

                    // Expandable Release History / Changelog
                    val olderItems = remember(history, release.releaseTag) {
                        history.filter { it.apkUrl.isNotBlank() && it.releaseTag != release.releaseTag }.take(6)
                    }
                    if (olderItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showHistory = !showHistory }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Previous Releases (${olderItems.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = if (showHistory) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                AnimatedVisibility(visible = showHistory) {
                                    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                                        olderItems.forEachIndexed { idx, old ->
                                            if (idx > 0) HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 8.dp))
                                            Text(
                                                text = "${old.displayVersion()} • ${old.effectiveTitle()}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = old.effectiveDescription(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
            }

            // Bottom Fixed Action Bar
            Surface(
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when {
                        isReady -> {
                            Button(
                                onClick = onInstallNow,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("update_install_button"),
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Install Update", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                            }
                            if (!release.forceUpdate) {
                                TextButton(
                                    onClick = onLater,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text("Later", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        isDownloading -> {
                            Button(
                                onClick = onLater,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                Text("Continue in Background", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onCancelDownload,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("update_cancel_button"),
                            ) {
                                Text("Cancel Download", color = smile.coralIcon, fontWeight = FontWeight.Bold)
                            }
                        }

                        isFailed -> {
                            Button(
                                onClick = { onRetryDownload(downloadState as UpdateDownloadState.Failed) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("update_retry_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Retry Download", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                            if (!release.forceUpdate) {
                                TextButton(
                                    onClick = onLater,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text("Later", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        else -> {
                            Button(
                                onClick = onStartDownload,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("update_now_button"),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Update", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                            if (!release.forceUpdate) {
                                OutlinedButton(
                                    onClick = onLater,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("update_later_button"),
                                ) {
                                    Text("Later", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionMiniRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onEnable: () -> Unit,
) {
    val smile = SmileTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (granted) smile.successSoft else smile.amberSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) smile.successIcon else smile.amberIcon,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!granted) {
            TextButton(onClick = onEnable, modifier = Modifier.height(48.dp)) {
                Text("Allow", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IllustratedUpdateHeroCanvas(modifier: Modifier = Modifier) {
    val bgBottom = MaterialTheme.colorScheme.background
    val transition = rememberInfiniteTransition(label = "update_hero_pulse")
    val floatY by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_y",
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F1D3A),
                        Color(0xFF1D4E89),
                        Color(0xFF2B6CB0),
                        bgBottom,
                    ),
                ),
            )

            // Twinkling stars
            val stars = listOf(
                Offset(0.12f, 0.20f) to 3.2f,
                Offset(0.24f, 0.34f) to 2.2f,
                Offset(0.38f, 0.16f) to 2.8f,
                Offset(0.72f, 0.18f) to 3.4f,
                Offset(0.84f, 0.29f) to 2.4f,
                Offset(0.65f, 0.38f) to 2.0f,
                Offset(0.18f, 0.52f) to 2.4f,
                Offset(0.88f, 0.50f) to 2.9f,
            )
            stars.forEach { (pt, r) ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f + (glowAlpha * 0.4f)),
                    radius = r * density,
                    center = Offset(pt.x * w, pt.y * h),
                )
            }

            // Soft aurora ring around rising arrow badge
            val cx = w * 0.5f
            val cy = h * 0.42f + (floatY * density)
            drawCircle(
                color = Color(0xFF93C5FD).copy(alpha = glowAlpha),
                radius = 66f * density,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = 48f * density,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f * density),
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF60A5FA), Color(0xFF3B82F6)),
                ),
                radius = 38f * density,
                center = Offset(cx, cy),
            )

            // Crisp upward update arrow inside circle
            val arrowPath = Path().apply {
                moveTo(cx, cy - 17f * density)
                lineTo(cx + 15f * density, cy - 1f * density)
                lineTo(cx + 6f * density, cy - 1f * density)
                lineTo(cx + 6f * density, cy + 16f * density)
                lineTo(cx - 6f * density, cy + 16f * density)
                lineTo(cx - 6f * density, cy - 1f * density)
                lineTo(cx - 15f * density, cy - 1f * density)
                close()
            }
            drawPath(arrowPath, color = Color.White)

            // Subtle crescent shimmer on top right
            drawCircle(
                color = Color(0xFFFDE68A).copy(alpha = 0.22f),
                radius = 28f * density,
                center = Offset(w * 0.80f, h * 0.22f),
            )
            drawCircle(
                color = Color(0xFFFEF3C7).copy(alpha = 0.90f),
                radius = 15f * density,
                center = Offset(w * 0.80f, h * 0.22f),
            )
            drawCircle(
                color = Color(0xFF152D59),
                radius = 13f * density,
                center = Offset(w * 0.80f + 6f * density, h * 0.22f - 4f * density),
            )
        }
    }
}
