package com.example.smartcontrols

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import com.example.claw.PinShortcutResult
import com.example.claw.SMART_CONTROLS_ICON_URL
import com.example.claw.SmileClawShortcutHelper
import kotlinx.coroutines.launch
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.claw.FOCUS_MODE_PREVIEW_VIDEO_URL
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

private data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val iconBitmap: ImageBitmap?,
    val isSimDialer: Boolean,
    val isSimSms: Boolean,
)

private fun drawableToImageBitmap(drawable: Drawable?, sizePx: Int = 96): ImageBitmap? {
    if (drawable == null) return null
    return runCatching {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true).asImageBitmap()
        } else {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }
    }.getOrNull()
}

private fun formatClockTime(hour: Int, minute: Int): String {
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val amPm = if (hour < 12) "AM" else "PM"
    return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusModeSheet(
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

    val config by FocusModePrefs.config.collectAsStateWithLifecycle()
    val vaultConfig by SmartVaultPrefs.config.collectAsStateWithLifecycle()

    var usageAccessGranted by remember {
        mutableStateOf(SmartControlsPermissions.hasUsageStatsAccess(context))
    }
    var overlayAccessGranted by remember {
        mutableStateOf(SmartControlsPermissions.hasOverlayPermission(context))
    }
    var dndAccessGranted by remember {
        mutableStateOf(SmartControlsPermissions.hasDndPolicyAccess(context))
    }

    var draftTitle by remember(config.sessionTitle) { mutableStateOf(config.sessionTitle) }
    var appSearchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isActive = config.isEffectivelyActive(nowMs)

    LaunchedEffect(isActive) {
        if (isActive) {
            while (true) {
                delay(1000L)
                nowMs = System.currentTimeMillis()
                FocusModePrefs.load(context)
            }
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        FocusModePrefs.load(context)
        SmartVaultPrefs.load(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                usageAccessGranted = SmartControlsPermissions.hasUsageStatsAccess(context)
                overlayAccessGranted = SmartControlsPermissions.hasOverlayPermission(context)
                dndAccessGranted = SmartControlsPermissions.hasDndPolicyAccess(context)
                FocusModePrefs.load(context)
                SmartVaultPrefs.load(context)
                SmartControlsService.syncFromPrefs(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Load installed launchable apps off the main thread
    LaunchedEffect(context) {
        loadingApps = true
        installedApps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, 0)
                }
            }.getOrDefault(emptyList())

            val seen = HashSet<String>()
            resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val icon = runCatching { drawableToImageBitmap(info.loadIcon(pm), 84) }.getOrNull()
                InstalledAppEntry(
                    packageName = pkg,
                    label = label,
                    iconBitmap = icon,
                    isSimDialer = FocusModePrefs.isSimDialerPackage(context, pkg),
                    isSimSms = FocusModePrefs.isSimSmsPackage(context, pkg),
                )
            }.sortedWith(
                compareByDescending<InstalledAppEntry> { it.packageName in config.blockedPackages }
                    .thenBy { it.label.lowercase(Locale.US) },
            )
        }
        loadingApps = false
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && FocusModePrefs.get(context).isEffectivelyActive()) {
            FocusNotificationHelper.showActiveNotification(context, FocusModePrefs.get(context))
        }
    }

    fun startFocusWithOptionalDuration(durationMinutes: Int? = null) {
        val current = FocusModePrefs.get(context).copy(
            sessionTitle = draftTitle.trim().ifBlank { "Deep Focus" },
            loopUntilTurnedOff = if (durationMinutes != null) false else config.loopUntilTurnedOff,
        )
        FocusModePrefs.startFocus(context, current, durationMinutesOverride = durationMinutes)
        nowMs = System.currentTimeMillis()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPostNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPostNotif) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        Toast.makeText(
            context,
            if (current.loopUntilTurnedOff) "Focus Mode started until you turn it off."
            else "Focus Mode active!",
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun openTimePicker(initialHour: Int, initialMinute: Int, onPicked: (Int, Int) -> Unit) {
        val cal = Calendar.getInstance()
        TimePickerDialog(
            context,
            { _, h, m -> onPicked(h, m) },
            initialHour.coerceIn(0, 23),
            initialMinute.coerceIn(0, 59),
            false,
        ).apply {
            setTitle("Select time")
        }.show()
        // keep cal reference unused guard minimal
        cal.timeInMillis
    }

    val filteredApps = remember(installedApps, appSearchQuery, vaultConfig.hiddenAppPackages, vaultConfig.hideAppsFromSearch) {
        val q = appSearchQuery.trim().lowercase(Locale.US)
        val hidden = if (vaultConfig.hideAppsFromSearch) vaultConfig.hiddenAppPackages else emptySet()
        installedApps.filter { entry ->
            entry.packageName !in hidden && (
                q.isEmpty() ||
                    entry.label.lowercase(Locale.US).contains(q) ||
                    entry.packageName.lowercase(Locale.US).contains(q)
                )
        }
    }

    val remainingText = remember(config, nowMs, isActive) {
        if (!isActive) return@remember ""
        val rem = config.remainingMillis(nowMs)
        if (rem < 0L) {
            "Running until you turn it off"
        } else {
            val totalSec = rem / 1000L
            val h = totalSec / 3600L
            val m = (totalSec % 3600L) / 60L
            val s = totalSec % 60L
            if (h > 0) String.format(Locale.US, "%dh %02dm %02ds left", h, m, s)
            else String.format(Locale.US, "%02d:%02d left", m, s)
        }
    }

    // Permissions readiness state tracked via usageAccessGranted, overlayAccessGranted, dndAccessGranted

    Surface(
        color = sheetBg,
        modifier = Modifier
            .fillMaxSize()
            .testTag("focus_mode_sheet"),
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
                    modifier = Modifier.testTag("focus_mode_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Focus Mode",
                        tint = inkPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Focus Mode",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        ),
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isActive) remainingText else "Block distracting apps & mute notifications",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) Color(0xFF0F7B3F) else inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val shortcutScope = rememberCoroutineScope()
                IconButton(
                    onClick = {
                        shortcutScope.launch {
                            val res = SmileClawShortcutHelper.pinAppPageShortcut(
                                context = context,
                                shortcutId = "shortcut_focus_mode",
                                shortLabel = "Focus Mode",
                                longLabel = "Smilesleep Focus Mode",
                                pageKey = "focus_mode",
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
                    modifier = Modifier.testTag("focus_mode_add_shortcut_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddToHomeScreen,
                        contentDescription = "Add Focus Mode to Home Screen",
                        tint = inkPrimary,
                    )
                }
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFE6F4EA),
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Text(
                            text = "ON",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF0F7B3F),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero: video top-left, badge & title beside it, full-width description cleanly below
                item(key = "hero_preview") {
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
                                    ExploreModuleManager.resolveVideoSource(context, "focus_mode", FOCUS_MODE_PREVIEW_VIDEO_URL)
                                },
                                playPauseTestTag = "focus_mode_video_play_pause",
                                modifier = Modifier
                                    .width(116.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .testTag("focus_mode_preview_video"),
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
                                            imageVector = Icons.Rounded.SelfImprovement,
                                            contentDescription = null,
                                            tint = inkPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Deep Focus",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = inkPrimary,
                                        )
                                    }
                                }
                                Text(
                                    text = "Silence distractions & stay locked in",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        lineHeight = 22.sp,
                                    ),
                                    color = inkPrimary,
                                )
                                Text(
                                    text = "Only SIM calls and SIM SMS still reach you.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = inkSecondary,
                                )
                            }
                        }
                        Text(
                            text = "Choose specific apps or block all apps on a schedule or until you turn Focus off. Non-SIM notifications stay muted while your session runs.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = inkSecondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Active Status Banner
                if (isActive) {
                    item(key = "active_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (smile.isNight) Color(0xFF0E291C) else Color(0xFFE6F4EA),
                            border = BorderStroke(1.dp, Color(0xFF0F7B3F).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("focus_mode_active_banner"),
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
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF0F7B3F),
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Focus Mode is Active: ${config.sessionTitle}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (smile.isNight) Color(0xFF86EFAC) else Color(0xFF0B532B),
                                        )
                                        Text(
                                            text = "$remainingText • Swipe down anytime to tap Turn Off in the notification.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (smile.isNight) Color(0xFFBBF7D0) else Color(0xFF166534),
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        FocusModePrefs.stopFocus(context)
                                        Toast.makeText(context, "Focus Mode turned off.", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626),
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("focus_mode_turn_off_button"),
                                ) {
                                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Turn Off Focus Mode",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Permissions for real Focus Mode enforcement (Play-Protect-safe)
                item(key = "permissions_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Focus Protection Permissions",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = inkPrimary,
                        )
                        PermissionStatusRow(
                            icon = Icons.Rounded.Apps,
                            title = "1. App Usage Access",
                            subtitle = "Detects when a paused app opens so Focus Mode can block it.",
                            granted = usageAccessGranted,
                            actionLabel = "Allow",
                            onAction = {
                                if (!SmartControlsPermissions.openUsageAccessSettings(context)) {
                                    Toast.makeText(context, "Could not open Usage Access settings.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            subtleBg = surfaceSubtle,
                            accentDark = accentDark,
                            accentOnDark = accentOnDark,
                            testTag = "focus_perm_usage_button",
                        )
                        PermissionStatusRow(
                            icon = Icons.Rounded.WarningAmber,
                            title = "2. Display Over Other Apps",
                            subtitle = "Brings up the Focus blocker immediately when opening paused apps.",
                            granted = overlayAccessGranted,
                            actionLabel = "Allow",
                            onAction = {
                                if (!SmartControlsPermissions.openOverlaySettings(context)) {
                                    Toast.makeText(context, "Could not open Overlay settings.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            subtleBg = surfaceSubtle,
                            accentDark = accentDark,
                            accentOnDark = accentOnDark,
                            testTag = "focus_perm_overlay_button",
                        )
                        PermissionStatusRow(
                            icon = Icons.Rounded.NotificationsOff,
                            title = "3. Do Not Disturb Access",
                            subtitle = "Automatically silences non-SIM notifications during focus while keeping SIM calls & SMS.",
                            granted = dndAccessGranted,
                            actionLabel = "Allow",
                            onAction = {
                                if (!SmartControlsPermissions.openDndPolicySettings(context)) {
                                    Toast.makeText(context, "Could not open Do Not Disturb settings.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            subtleBg = surfaceSubtle,
                            accentDark = accentDark,
                            accentOnDark = accentOnDark,
                            testTag = "focus_perm_notification_button",
                        )
                    }
                }

                // Session Name & Schedule
                item(key = "schedule_section") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = surfaceSubtle,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Focus Schedule",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = inkPrimary,
                                )
                            }

                            OutlinedTextField(
                                value = draftTitle,
                                onValueChange = {
                                    draftTitle = it.take(40)
                                    FocusModePrefs.update(context) { c -> c.copy(sessionTitle = draftTitle.ifBlank { "Deep Focus" }) }
                                },
                                label = { Text("Session Label") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentDark,
                                    unfocusedBorderColor = dividerColor,
                                    focusedTextColor = inkPrimary,
                                    unfocusedTextColor = inkPrimary,
                                    cursorColor = inkPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("focus_session_title_input"),
                            )

                            // Loop until turned off switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AllInclusive,
                                    contentDescription = null,
                                    tint = inkPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Loop until I turn it off",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = inkPrimary,
                                    )
                                    Text(
                                        text = "Stay in Focus Mode continuously without an automatic end time",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkSecondary,
                                    )
                                }
                                Switch(
                                    checked = config.loopUntilTurnedOff,
                                    onCheckedChange = { checked ->
                                        FocusModePrefs.update(context) { it.copy(loopUntilTurnedOff = checked) }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = accentOnDark,
                                        checkedTrackColor = accentDark,
                                    ),
                                    modifier = Modifier.testTag("focus_loop_switch"),
                                )
                            }

                            if (!config.loopUntilTurnedOff) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    TimeWindowCard(
                                        label = "From",
                                        timeText = formatClockTime(config.startHour, config.startMinute),
                                        onClick = {
                                            openTimePicker(config.startHour, config.startMinute) { h, m ->
                                                FocusModePrefs.update(context) { it.copy(startHour = h, startMinute = m) }
                                            }
                                        },
                                        bg = sheetBg,
                                        inkPrimary = inkPrimary,
                                        inkSecondary = inkSecondary,
                                        borderColor = dividerColor,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("focus_from_time_button"),
                                    )
                                    TimeWindowCard(
                                        label = "To",
                                        timeText = formatClockTime(config.endHour, config.endMinute),
                                        onClick = {
                                            openTimePicker(config.endHour, config.endMinute) { h, m ->
                                                FocusModePrefs.update(context) { it.copy(endHour = h, endMinute = m) }
                                            }
                                        },
                                        bg = sheetBg,
                                        inkPrimary = inkPrimary,
                                        inkSecondary = inkSecondary,
                                        borderColor = dividerColor,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("focus_to_time_button"),
                                    )
                                }

                                Text(
                                    text = "Quick start presets",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = inkSecondary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(25 to "25m", 45 to "45m", 60 to "1h", 120 to "2h").forEach { (mins, label) ->
                                        OutlinedButton(
                                            onClick = { startFocusWithOptionalDuration(mins) },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, dividerColor),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("focus_preset_${mins}m"),
                                        ) {
                                            Text(
                                                text = "Start $label",
                                                color = inkPrimary,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Calls, SMS & Notifications Options
                item(key = "options_section") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = surfaceSubtle,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Exceptions & Protection",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = inkPrimary,
                            )
                            FocusOptionToggleRow(
                                icon = Icons.Rounded.Call,
                                title = "Allow SIM Phone Calls",
                                subtitle = "Incoming carrier phone calls always ring and stay visible",
                                checked = config.allowSimCalls,
                                onCheckedChange = { v -> FocusModePrefs.update(context) { it.copy(allowSimCalls = v) } },
                                inkPrimary = inkPrimary,
                                inkSecondary = inkSecondary,
                                accentDark = accentDark,
                                accentOnDark = accentOnDark,
                                testTag = "focus_allow_calls_switch",
                            )
                            FocusOptionToggleRow(
                                icon = Icons.Rounded.Sms,
                                title = "Allow SIM SMS Messages",
                                subtitle = "Default carrier SMS app remains allowed during focus",
                                checked = config.allowSimSms,
                                onCheckedChange = { v -> FocusModePrefs.update(context) { it.copy(allowSimSms = v) } },
                                inkPrimary = inkPrimary,
                                inkSecondary = inkSecondary,
                                accentDark = accentDark,
                                accentOnDark = accentOnDark,
                                testTag = "focus_allow_sms_switch",
                            )
                            FocusOptionToggleRow(
                                icon = Icons.Rounded.NotificationsActive,
                                title = "Block Other Notifications",
                                subtitle = "Mute alerts from social, chat, games, and other apps",
                                checked = config.blockNotifications,
                                onCheckedChange = { v -> FocusModePrefs.update(context) { it.copy(blockNotifications = v) } },
                                inkPrimary = inkPrimary,
                                inkSecondary = inkSecondary,
                                accentDark = accentDark,
                                accentOnDark = accentOnDark,
                                testTag = "focus_block_notifs_switch",
                            )
                            FocusOptionToggleRow(
                                icon = Icons.Rounded.WarningAmber,
                                title = "Show Full-Screen Warning",
                                subtitle = "Warn you if you try to open a blocked app while focusing",
                                checked = config.showWarningOverlay,
                                onCheckedChange = { v -> FocusModePrefs.update(context) { it.copy(showWarningOverlay = v) } },
                                inkPrimary = inkPrimary,
                                inkSecondary = inkSecondary,
                                accentDark = accentDark,
                                accentOnDark = accentOnDark,
                                testTag = "focus_warning_overlay_switch",
                            )
                        }
                    }
                }

                // Apps to Pause Header + Block All Switch + Search
                item(key = "apps_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Apps to Pause",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (config.blockAllApps) "All apps" else "${config.blockedPackages.size} selected",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = inkSecondary,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = surfaceSubtle,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Block All Apps",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = inkPrimary,
                                    )
                                    Text(
                                        text = "Smilesleep, your Home launcher, SIM Phone, and SIM SMS stay allowed automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkSecondary,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = config.blockAllApps,
                                    onCheckedChange = { checked ->
                                        FocusModePrefs.update(context) { it.copy(blockAllApps = checked) }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = accentOnDark,
                                        checkedTrackColor = accentDark,
                                    ),
                                    modifier = Modifier.testTag("focus_block_all_apps_switch"),
                                )
                            }
                        }

                        if (!config.blockAllApps) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = surfaceSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = inkSecondary, modifier = Modifier.size(18.dp))
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                        if (appSearchQuery.isEmpty()) {
                                            Text("Search installed apps...", style = MaterialTheme.typography.bodySmall, color = inkSecondary)
                                        }
                                        BasicTextField(
                                            value = appSearchQuery,
                                            onValueChange = { appSearchQuery = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = inkPrimary),
                                            cursorBrush = SolidColor(inkPrimary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("focus_apps_search_input"),
                                        )
                                    }
                                    if (appSearchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { appSearchQuery = "" },
                                            modifier = Modifier.testTag("focus_apps_search_clear"),
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear app search", tint = inkSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!config.blockAllApps) {
                    if (loadingApps) {
                        item(key = "apps_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(color = inkPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                    Text("Loading installed apps...", style = MaterialTheme.typography.bodySmall, color = inkSecondary)
                                }
                            }
                        }
                    } else if (filteredApps.isEmpty()) {
                        item(key = "apps_empty") {
                            Text(
                                text = "No matching apps found.",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkSecondary,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val isProtected = (app.isSimDialer && config.allowSimCalls) || (app.isSimSms && config.allowSimSms)
                            val checked = !isProtected && app.packageName in config.blockedPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isProtected) {
                                        FocusModePrefs.update(context) { cur ->
                                            val nextSet = cur.blockedPackages.toMutableSet()
                                            if (app.packageName in nextSet) nextSet.remove(app.packageName)
                                            else nextSet.add(app.packageName)
                                            cur.copy(blockedPackages = nextSet)
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("focus_app_row_${app.packageName}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (app.iconBitmap != null) {
                                    Image(
                                        bitmap = app.iconBitmap,
                                        contentDescription = "${app.label} icon",
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(surfaceSubtle),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = inkSecondary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isProtected) inkSecondary else inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = when {
                                            app.isSimDialer && config.allowSimCalls -> "Allowed automatically (SIM calls)"
                                            app.isSimSms && config.allowSimSms -> "Allowed automatically (SIM SMS)"
                                            else -> app.packageName
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = if (isProtected) Color(0xFF0F7B3F) else inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    enabled = !isProtected,
                                    onCheckedChange = { isChecked ->
                                        FocusModePrefs.update(context) { cur ->
                                            val nextSet = cur.blockedPackages.toMutableSet()
                                            if (isChecked) nextSet.add(app.packageName) else nextSet.remove(app.packageName)
                                            cur.copy(blockedPackages = nextSet)
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = accentDark,
                                        checkmarkColor = accentOnDark,
                                    ),
                                )
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") { Spacer(Modifier.height(12.dp)) }
            }

            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            // Bottom Primary CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sheetBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Button(
                    onClick = {
                        if (isActive) {
                            FocusModePrefs.stopFocus(context)
                            Toast.makeText(context, "Focus Mode turned off.", Toast.LENGTH_SHORT).show()
                        } else {
                            startFocusWithOptionalDuration(null)
                        }
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActive) Color(0xFFDC2626) else accentDark,
                        contentColor = if (isActive) Color.White else accentOnDark,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("focus_mode_primary_cta"),
                ) {
                    Text(
                        text = when {
                            isActive -> "Turn Off Focus Mode"
                            config.loopUntilTurnedOff -> "Start Focus Mode (Until Turned Off)"
                            else -> "Start Focus Mode (Until ${formatClockTime(config.endHour, config.endMinute)})"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

}

@Composable
private fun PermissionStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    inkPrimary: Color,
    inkSecondary: Color,
    subtleBg: Color,
    accentDark: Color,
    accentOnDark: Color,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = subtleBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (granted) Color(0xFFE6F4EA) else Color.White.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (granted) Color(0xFF0F7B3F) else Color(0xFF0F0F0F),
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = inkPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = inkSecondary,
                )
            }
            if (!granted) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = accentDark, contentColor = accentOnDark),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(testTag),
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun TimeWindowCard(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    bg: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = inkSecondary)
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = inkPrimary,
            )
        }
    }
}

@Composable
private fun FocusOptionToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    inkPrimary: Color,
    inkSecondary: Color,
    accentDark: Color,
    accentOnDark: Color,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = inkPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                color = inkSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = accentOnDark,
                checkedTrackColor = accentDark,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
