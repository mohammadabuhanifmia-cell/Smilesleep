package com.example.smartcontrols

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.claw.DOUBLE_TAP_PREVIEW_VIDEO_URL
import com.example.claw.PinShortcutResult
import com.example.claw.SMART_CONTROLS_ICON_URL
import com.example.claw.SmileClawShortcutHelper
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoubleTapScreenOffSheet(
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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
    val serviceRunning by SmartControlsService.serviceRunning.collectAsStateWithLifecycle()
    var hasOverlayAccess by remember {
        mutableStateOf(SmartControlsPermissions.hasOverlayPermission(context))
    }
    var hasDeviceAdmin by remember {
        mutableStateOf(SmartControlsPermissions.isDeviceAdminActive(context))
    }
    var hasUsageAccess by remember {
        mutableStateOf(SmartControlsPermissions.hasUsageStatsAccess(context))
    }
    var adminPopupAttempted by remember { mutableStateOf(false) }
    var showCustomZonePlacer by remember { mutableStateOf(false) }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        val active = SmartControlsPermissions.isDeviceAdminActive(context)
        hasDeviceAdmin = active
        SmartControlsService.syncFromPrefs(context)
        if (active) {
            Toast.makeText(context, "Screen Lock (Device Admin) enabled!", Toast.LENGTH_SHORT).show()
        } else if (adminPopupAttempted) {
            Toast.makeText(
                context,
                "If that screen closed right away, tap 'Open Device Admin List' below.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun launchDeviceAdmin() {
        adminPopupAttempted = true
        runCatching {
            deviceAdminLauncher.launch(SmartControlsPermissions.buildDeviceAdminPromptIntent(context))
        }.onFailure {
            if (!SmartControlsPermissions.openDeviceAdminSettings(context)) {
                Toast.makeText(context, "Could not open Device Admin settings.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        SmartScreenOffPrefs.load(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
                hasDeviceAdmin = SmartControlsPermissions.isDeviceAdminActive(context)
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                SmartControlsService.syncFromPrefs(context)
                SmartControlsService.refreshOverlayFromPrefs()
                SmartControlsService.refreshWakeSensorFromPrefs()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isOffActive = config.enabled && hasOverlayAccess && hasDeviceAdmin
    val isTurnOnActive = config.doubleTapTurnOnEnabled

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
                        contentDescription = "Close Double-Tap Screen Off & Turn On",
                        tint = inkPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Double-Tap Screen Off & Turn On",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        ),
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            isOffActive && isTurnOnActive -> "Screen Off & Turn On active"
                            isOffActive -> "Double-Tap Screen Off active"
                            isTurnOnActive -> "Knock Turn On active"
                            config.enabled -> "Grant permissions below to activate"
                            else -> "Ready • Configure below"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if ((isOffActive || isTurnOnActive) && serviceRunning) Color(0xFF0F7B3F) else inkSecondary,
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            val res = SmileClawShortcutHelper.pinAppPageShortcut(
                                context = context,
                                shortcutId = "shortcut_double_tap",
                                shortLabel = "Double-Tap",
                                longLabel = "Double-Tap Screen Off",
                                pageKey = "double_tap",
                                iconUrl = SMART_CONTROLS_ICON_URL,
                            )
                            val msg = when (res) {
                                PinShortcutResult.Requested -> "Shortcut request sent to Home Screen."
                                PinShortcutResult.NotSupportedByLauncher -> "Home Screen shortcuts aren't supported on this launcher."
                                is PinShortcutResult.Failed -> res.message
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("double_tap_add_shortcut_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddToHomeScreen,
                        contentDescription = "Add Double-Tap Screen Off to Home Screen",
                        tint = inkPrimary,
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
                // Hero preview: video top-left, badge & title beside it, full-width description cleanly below
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        PortraitFitLoopingVideoPlayer(
                            videoUrl = remember(context) {
                                ExploreModuleManager.resolveVideoSource(context, "double_tap_screen_off", DOUBLE_TAP_PREVIEW_VIDEO_URL)
                            },
                            playPauseTestTag = "double_tap_video_play_pause",
                            modifier = Modifier
                                .width(116.dp)
                                .clip(RoundedCornerShape(14.dp))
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
                                        text = "Off & Turn On",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = inkPrimary,
                                    )
                                }
                            }
                            Text(
                                text = "Double-tap to turn your screen off or wake it back on",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                ),
                                color = inkPrimary,
                            )
                            Text(
                                text = "Works across apps with Smart Video Protection.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = inkSecondary,
                            )
                        }
                    }
                    Text(
                        text = "Turn off your screen by double-tapping your quick-lock zone (it automatically pauses during videos like YouTube). When the screen is off, double-tap or knock gently to wake it straight back on with the built-in motion wake sensor.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = inkSecondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Setup Card (Play-Protect-safe: Display Overlay + Device Admin Screen Lock + Optional Usage Guard)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surfaceSubtle,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (hasOverlayAccess && hasDeviceAdmin) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                                contentDescription = null,
                                tint = if (hasOverlayAccess && hasDeviceAdmin) Color(0xFF0F7B3F) else inkPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasOverlayAccess && hasDeviceAdmin) "Double-Tap Lock Ready" else "Enable Screen Lock Permissions",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = inkPrimary,
                                )
                                Text(
                                    text = "Works across apps using Display Overlay and Android Device Admin lock — safe for Google Play Protect.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkSecondary,
                                )
                            }
                        }

                        DoubleTapPermRow(
                            title = "1. Display Over Other Apps",
                            subtitle = "Places your customizable double-tap quick-lock zone",
                            granted = hasOverlayAccess,
                            onAllow = {
                                if (!SmartControlsPermissions.openOverlaySettings(context)) {
                                    Toast.makeText(context, "Could not open Overlay settings.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            testTag = "double_tap_overlay_perm_button",
                        )

                        DoubleTapPermRow(
                            title = "2. Screen Lock (Device Admin)",
                            subtitle = "Locks & turns off the screen immediately on double-tap",
                            granted = hasDeviceAdmin,
                            onAllow = { launchDeviceAdmin() },
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            testTag = "double_tap_admin_perm_button",
                        )

                        if (!hasDeviceAdmin) {
                            OutlinedButton(
                                onClick = {
                                    if (!SmartControlsPermissions.openDeviceAdminSettings(context)) {
                                        Toast.makeText(context, "Could not open Device Admin Apps list.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, dividerColor),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("double_tap_admin_list_fallback_button"),
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Open Device Admin List",
                                    color = inkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        DoubleTapPermRow(
                            title = "3. Usage Access (Smart Video Guard)",
                            subtitle = "Detects YouTube, Netflix & TikTok so liking never locks screen",
                            granted = hasUsageAccess,
                            onAllow = {
                                if (!SmartControlsPermissions.openUsageAccessSettings(context)) {
                                    Toast.makeText(context, "Could not open Usage Access settings.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            testTag = "double_tap_usage_perm_button",
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!hasDeviceAdmin) {
                                        launchDeviceAdmin()
                                    } else if (!SmartControlsService.triggerTestLock(context)) {
                                        Toast.makeText(context, "Enable Device Admin to lock screen.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, dividerColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("double_tap_test_lock_button"),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Test Off", color = inkPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!hasDeviceAdmin) {
                                        launchDeviceAdmin()
                                    } else {
                                        val ok = SmartControlsService.triggerTestWakeAfterDelay(context, 3_000L)
                                        Toast.makeText(
                                            context,
                                            if (ok) "Screen locked — waking back on in 3s…" else "Enable Device Admin first.",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, dividerColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("double_tap_test_wake_button"),
                            ) {
                                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Test Off & On", color = inkPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }

                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "Could not open Display settings.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("double_tap_accessibility_button"),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = inkSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Phone Display & Gestures Settings",
                                color = inkSecondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // SECTION: Turn Off
                Text(
                    text = "TURN SCREEN OFF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = inkSecondary,
                )

                SettingSwitchRow(
                    title = "Enable Double-Tap Screen Off Zone",
                    subtitle = "Shows a discreet double-tap zone that turns off & locks your screen from anywhere",
                    checked = config.enabled,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    testTag = "double_tap_enable_switch",
                    onCheckedChange = { checked ->
                        SmartScreenOffPrefs.update(context) { it.copy(enabled = checked) }
                        if (checked && !hasOverlayAccess) {
                            Toast.makeText(context, "Allow Display Over Other Apps to place the tap zone.", Toast.LENGTH_SHORT).show()
                        } else if (checked && !hasDeviceAdmin) {
                            Toast.makeText(context, "Enable Screen Lock (Device Admin) above to turn off screen.", Toast.LENGTH_SHORT).show()
                        }
                    },
                )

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

                // SECTION: Turn On
                Text(
                    text = "TURN SCREEN ON",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = inkSecondary,
                )

                SettingSwitchRow(
                    title = "Enable Double-Tap / Knock to Turn On",
                    subtitle = "Detects gentle double-taps while the screen is off and wakes your display",
                    checked = config.doubleTapTurnOnEnabled,
                    leadingIcon = Icons.Rounded.PowerSettingsNew,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    testTag = "double_tap_turn_on_switch",
                    onCheckedChange = { checked ->
                        SmartScreenOffPrefs.update(context) { it.copy(doubleTapTurnOnEnabled = checked) }
                    },
                )

                if (config.doubleTapTurnOnEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Wake Tap Sensitivity",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = inkPrimary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(1 to "Gentle", 2 to "Balanced", 3 to "Firm").forEach { (level, label) ->
                                val selected = config.wakeSensitivity == level
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) accentDark else surfaceSubtle,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            SmartScreenOffPrefs.update(context) { it.copy(wakeSensitivity = level) }
                                        }
                                        .testTag("wake_sensitivity_$level"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) accentOnDark else inkPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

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
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        SmartScreenOffPrefs.update(context) { it.copy(zonePosition = pos) }
                                        if (pos == TapZonePosition.CUSTOM) {
                                            showCustomZonePlacer = true
                                        }
                                    }
                                    .testTag("double_tap_pos_${pos.id}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = pos.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) accentOnDark else inkPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showCustomZonePlacer = true },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, dividerColor),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("double_tap_place_anywhere_button"),
                    ) {
                        Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (config.zonePosition == TapZonePosition.CUSTOM) {
                                "Adjust Custom Zone (${config.customWidthDp}×${config.customHeightDp} dp)"
                            } else {
                                "Place Zone Anywhere on Screen"
                            },
                            color = inkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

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

    if (showCustomZonePlacer) {
        CustomLockZonePlacementDialog(
            initialXFraction = config.customXFraction,
            initialYFraction = config.customYFraction,
            initialWidthDp = config.customWidthDp,
            initialHeightDp = config.customHeightDp,
            onDismiss = { showCustomZonePlacer = false },
            onSave = { xf, yf, w, h ->
                showCustomZonePlacer = false
                SmartScreenOffPrefs.update(context) {
                    it.copy(
                        zonePosition = TapZonePosition.CUSTOM,
                        customXFraction = xf,
                        customYFraction = yf,
                        customWidthDp = w,
                        customHeightDp = h,
                    )
                }
                Toast.makeText(context, "Custom quick-lock zone saved!", Toast.LENGTH_SHORT).show()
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
private fun DoubleTapPermRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAllow: () -> Unit,
    inkPrimary: Color,
    inkSecondary: Color,
    testTag: String,
) {
    val smile = SmileTheme.colors
    val cardColor = if (smile.isNight) smile.cardSurface else Color.White
    val defaultBorder = if (smile.isNight) smile.divider else Color(0xFFE5E5E5)
    val buttonBg = if (smile.isNight) Color.White else inkPrimary
    val buttonFg = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardColor,
        border = BorderStroke(
            1.dp,
            if (granted) Color(0xFF0F7B3F).copy(alpha = 0.25f) else defaultBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (granted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Permission granted",
                        tint = Color(0xFF0F7B3F),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Allowed",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF0F7B3F),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            } else {
                Button(
                    onClick = onAllow,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonBg,
                        contentColor = buttonFg,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(testTag),
                ) {
                    Text(
                        text = "Allow",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

