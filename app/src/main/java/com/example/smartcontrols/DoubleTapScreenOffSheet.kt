package com.example.smartcontrols

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.claw.DOUBLE_TAP_PREVIEW_VIDEO_URL
import com.example.ui.theme.SmileTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoubleTapScreenOffSheet(
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val smile = SmileTheme.colors

    val sheetBg = if (smile.isNight) smile.cardSurface else Color.White
    val inkPrimary = if (smile.isNight) MaterialTheme.colorScheme.onSurface else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF606060)
    val dividerColor = if (smile.isNight) smile.divider else Color(0xFFE5E5E5)
    val surfaceSubtle = if (smile.isNight) smile.mutedPill else Color(0xFFF2F2F2)
    val accentDark = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentOnDark = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    val config by SmartScreenOffPrefs.config.collectAsStateWithLifecycle()
    val serviceRunning by SmartScreenOffAccessibilityService.serviceRunning.collectAsStateWithLifecycle()
    var systemEnabled by remember {
        mutableStateOf(SmartScreenOffAccessibilityService.isEnabledInSystemSettings(context))
    }
    var showDisclosureDialog by remember { mutableStateOf(false) }

    DisposableEffect(context, lifecycleOwner) {
        SmartScreenOffPrefs.load(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemEnabled = SmartScreenOffAccessibilityService.isEnabledInSystemSettings(context)
                SmartScreenOffAccessibilityService.refreshOverlayFromPrefs()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isFullyActive = (systemEnabled || serviceRunning) && config.enabled
    val supportsGlobalLock = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    Surface(
        color = sheetBg,
        modifier = Modifier
            .fillMaxSize()
            .testTag("double_tap_screen_off_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("double_tap_sheet_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Double-Tap Screen Off",
                        tint = inkPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Double-Tap Screen Off",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        ),
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            isFullyActive -> "Active • Ready to lock"
                            systemEnabled || serviceRunning -> "Permission granted • Switch is off"
                            else -> "Setup required"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFullyActive) Color(0xFF0F7B3F) else inkSecondary,
                    )
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Hero preview row: Looping video player + clear description beside it
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoopingPreviewVideoPlayer(
                        videoUrl = DOUBLE_TAP_PREVIEW_VIDEO_URL,
                        modifier = Modifier
                            .width(136.dp)
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(16.dp))
                            .testTag("double_tap_preview_video"),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = surfaceSubtle,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = inkPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Smart Lock Zone",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = inkPrimary,
                                )
                            }
                        }
                        Text(
                            text = "Lock & turn off your screen with a quick double-tap",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 20.sp,
                            ),
                            color = inkPrimary,
                        )
                        Text(
                            text = "This feature locks and turns off your phone when you double-tap your chosen quick-lock zone. While watching videos (like YouTube), it smartly pauses so double-tapping to like a video never turns off your screen.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                lineHeight = 18.sp,
                            ),
                            color = inkSecondary,
                        )
                    }
                }

                // Android version warning if below Android 9
                if (!supportsGlobalLock) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF4E5),
                        border = BorderStroke(1.dp, Color(0xFFFFD8A8)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                            )
                            Text(
                                text = "Screen locking without root requires Android 9 (Pie) or newer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7C2D12),
                            )
                        }
                    }
                }

                // Status & Permission card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surfaceSubtle,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (systemEnabled || serviceRunning) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                                contentDescription = null,
                                tint = if (systemEnabled || serviceRunning) Color(0xFF0F7B3F) else inkPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (systemEnabled || serviceRunning) {
                                        "Accessibility Service Enabled"
                                    } else {
                                        "Enable Accessibility Permission"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = inkPrimary,
                                )
                                Text(
                                    text = if (systemEnabled || serviceRunning) {
                                        "Ready to lock your screen when the quick-lock zone is enabled below."
                                    } else {
                                        "Required by Android to turn off your screen safely while keeping fingerprint unlock working."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkSecondary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (systemEnabled || serviceRunning) {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                        }
                                    } else {
                                        showDisclosureDialog = true
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentDark,
                                    contentColor = accentOnDark,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("double_tap_accessibility_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (systemEnabled || serviceRunning) "Service Settings" else "Enable Service",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                            if (systemEnabled || serviceRunning) {
                                OutlinedButton(
                                    onClick = {
                                        val ok = SmartScreenOffAccessibilityService.triggerTestLock()
                                        if (!ok) {
                                            Toast.makeText(
                                                context,
                                                "Re-enable the service in Accessibility settings to test.",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, dividerColor),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("double_tap_test_lock_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = inkPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Test",
                                        color = inkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Toggle
                SettingSwitchRow(
                    title = "Enable Double-Tap Screen Off",
                    subtitle = "Shows a subtle quick-lock zone you can double-tap anytime to sleep your screen",
                    checked = config.enabled,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    testTag = "double_tap_enable_switch",
                    onCheckedChange = { checked ->
                        SmartScreenOffPrefs.update(context) { it.copy(enabled = checked) }
                        if (checked && !(systemEnabled || serviceRunning)) {
                            showDisclosureDialog = true
                        }
                    },
                )
                HorizontalDivider(color = dividerColor)

                // Smart Video Protection Toggle
                SettingSwitchRow(
                    title = "Smart Video Protection",
                    subtitle = "Automatically pauses screen-off in YouTube, Netflix, TikTok, Reels, VLC & gallery players so liking a video never locks your phone",
                    checked = config.smartVideoProtection,
                    leadingIcon = Icons.Rounded.SmartDisplay,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    testTag = "double_tap_video_guard_switch",
                    onCheckedChange = { checked ->
                        SmartScreenOffPrefs.update(context) { it.copy(smartVideoProtection = checked) }
                    },
                )
                HorizontalDivider(color = dividerColor)

                // Zone Position selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick-Lock Zone Position",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = inkPrimary,
                    )
                    Text(
                        text = config.zonePosition.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TapZonePosition.entries.forEach { pos ->
                            val selected = config.zonePosition == pos
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) accentDark else surfaceSubtle,
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        SmartScreenOffPrefs.update(context) { it.copy(zonePosition = pos) }
                                    }
                                    .testTag("double_tap_pos_${pos.id}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = pos.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) accentOnDark else inkPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = dividerColor)

                // Zone Size slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Zone Size",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = inkPrimary,
                        )
                        Text(
                            text = "${config.zoneSizeDp} dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = inkSecondary,
                        )
                    }
                    Slider(
                        value = config.zoneSizeDp.toFloat(),
                        onValueChange = { v ->
                            SmartScreenOffPrefs.update(context) { it.copy(zoneSizeDp = v.toInt()) }
                        },
                        valueRange = 36f..96f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentDark,
                            activeTrackColor = accentDark,
                            inactiveTrackColor = dividerColor,
                        ),
                        modifier = Modifier.testTag("double_tap_size_slider"),
                    )
                }

                // Double-tap speed slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Double-Tap Speed Window",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = inkPrimary,
                        )
                        Text(
                            text = "${config.doubleTapWindowMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = inkSecondary,
                        )
                    }
                    Slider(
                        value = config.doubleTapWindowMs.toFloat(),
                        onValueChange = { v ->
                            SmartScreenOffPrefs.update(context) { it.copy(doubleTapWindowMs = v.toInt()) }
                        },
                        valueRange = 220f..550f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentDark,
                            activeTrackColor = accentDark,
                            inactiveTrackColor = dividerColor,
                        ),
                        modifier = Modifier.testTag("double_tap_speed_slider"),
                    )
                }

                HorizontalDivider(color = dividerColor)

                SettingSwitchRow(
                    title = "Show Subtle Zone Outline",
                    subtitle = "Displays a faint border so you can easily see where to double-tap",
                    checked = config.showZoneOutline,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    testTag = "double_tap_outline_switch",
                    onCheckedChange = { checked ->
                        SmartScreenOffPrefs.update(context) { it.copy(showZoneOutline = checked) }
                    },
                )

                SettingSwitchRow(
                    title = "Haptic Tick on Lock",
                    subtitle = "Gentle vibration feedback when a double-tap locks the screen",
                    checked = config.hapticFeedback,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    testTag = "double_tap_haptic_switch",
                    onCheckedChange = { checked ->
                        SmartScreenOffPrefs.update(context) { it.copy(hapticFeedback = checked) }
                    },
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showDisclosureDialog) {
        AlertDialog(
            onDismissRequest = { showDisclosureDialog = false },
            containerColor = sheetBg,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = inkPrimary,
                )
            },
            title = {
                Text(
                    text = "Accessibility Permission Disclosure",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = inkPrimary,
                )
            },
            text = {
                Text(
                    text = "Smilesleep uses the Android AccessibilityService API strictly for two purposes:\n\n" +
                        "1. To lock and turn off your screen when you double-tap your optional quick-lock zone.\n" +
                        "2. To check the current app name on-device so locking automatically pauses while watching videos (such as YouTube).\n\n" +
                        "This feature never reads screen content, keystrokes, or personal data, and never sends any information off your device.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = inkSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisclosureDialog = false
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }.onFailure {
                            Toast.makeText(context, "Could not open Accessibility settings.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentDark,
                        contentColor = accentOnDark,
                    ),
                    modifier = Modifier.testTag("double_tap_disclosure_accept_button"),
                ) {
                    Text("Agree & Open Settings")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisclosureDialog = false },
                    modifier = Modifier.testTag("double_tap_disclosure_cancel_button"),
                ) {
                    Text("Not Now", color = inkSecondary)
                }
            },
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    testTag: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = inkPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = inkPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = inkSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF0F0F0F),
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun LoopingPreviewVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }

    val exoPlayer = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) hasError = false
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                isBuffering = false
                hasError = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable {
                if (hasError) {
                    hasError = false
                    isBuffering = true
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                } else if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                } else {
                    exoPlayer.play()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            exoPlayer.setVideoSurfaceHolder(holder)
                        }

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                            exoPlayer.setVideoSurfaceHolder(holder)
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            exoPlayer.clearVideoSurfaceHolder(holder)
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isBuffering && !hasError) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp),
            )
        } else if (hasError) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Retry video preview",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = "Tap to retry",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }

        // Play / Pause corner control button
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(36.dp)
                .clickable {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }
                .testTag("double_tap_video_play_pause"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause preview video" else "Play preview video",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
