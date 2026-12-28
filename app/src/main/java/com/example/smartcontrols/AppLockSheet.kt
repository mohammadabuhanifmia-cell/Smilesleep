package com.example.smartcontrols

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.claw.PinShortcutResult
import com.example.claw.SMART_CONTROLS_ICON_URL
import com.example.claw.SmileClawShortcutHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private data class LockableAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isSystemSettings: Boolean = false,
)

@Composable
fun AppLockSheet(
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val config by AppLockPrefs.config.collectAsStateWithLifecycle()
    val serviceRunning by SmartControlsService.serviceRunning.collectAsStateWithLifecycle()
    var hasUsageAccess by remember {
        mutableStateOf(SmartControlsPermissions.hasUsageStatsAccess(context))
    }
    var hasOverlayAccess by remember {
        mutableStateOf(SmartControlsPermissions.hasOverlayPermission(context))
    }

    val sheetBg = Color.White
    val inkPrimary = Color(0xFF0F0F0F)
    val inkSecondary = Color(0xFF606060)
    val dividerColor = Color(0xFFE5E5E5)
    val surfaceSubtle = Color(0xFFF3F3F3)

    var showSecretDialogFor by remember { mutableStateOf<AppLockType?>(null) }
    var showSecurityQDialog by remember { mutableStateOf(false) }
    var showFaceEnrollDialog by remember { mutableStateOf(false) }
    var showFingerprintSetupDialog by remember { mutableStateOf(false) }
    var showIntruderDialog by remember { mutableStateOf(false) }
    var intruderPhotos by remember { mutableStateOf<List<IntruderPhotoItem>>(emptyList()) }
    var pendingCameraAction by remember { mutableStateOf<String?>(null) }

    var installedApps by remember { mutableStateOf<List<LockableAppInfo>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }
    var appSearchQuery by remember { mutableStateOf("") }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            when (pendingCameraAction) {
                "intruder" -> {
                    AppLockPrefs.update(context) { it.copy(intruderSelfieEnabled = true) }
                    Toast.makeText(context, "Intruder Selfie enabled.", Toast.LENGTH_SHORT).show()
                }
                "face" -> {
                    showFaceEnrollDialog = true
                }
            }
        } else {
            Toast.makeText(context, "Camera permission is needed for this feature.", Toast.LENGTH_SHORT).show()
        }
        pendingCameraAction = null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val saved = AppLockPrefs.saveCustomWallpaperFromUri(context, uri)
            if (saved != null) {
                Toast.makeText(context, "Lock wallpaper updated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not load selected image.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        AppLockPrefs.load(context)
        intruderPhotos = AppLockPrefs.listIntruderPhotos(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
                SmartControlsService.syncFromPrefs(context)
                intruderPhotos = AppLockPrefs.listIntruderPhotos(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        launch(Dispatchers.IO) {
            AppLockPrefs.ensureDefaultWallpaperDownloaded(context)
        }
        loadingApps = true
        installedApps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            val seen = HashSet<String>()
            val list = ArrayList<LockableAppInfo>(resolved.size + 1)

            // Explicitly include Android System Settings near the top so users can lock Phone Settings
            val settingsPkg = "com.android.settings"
            runCatching {
                val ai = pm.getApplicationInfo(settingsPkg, 0)
                val label = pm.getApplicationLabel(ai).toString().ifBlank { "Settings" }
                val icon = runCatching { pm.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                seen.add(settingsPkg)
                list.add(LockableAppInfo(settingsPkg, "$label (Phone Settings)", icon, isSystemSettings = true))
            }

            resolved.forEach { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@forEach
                if (pkg == context.packageName || !seen.add(pkg)) return@forEach
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val icon = runCatching { ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                list.add(LockableAppInfo(pkg, label, icon))
            }

            list.sortedWith(
                compareByDescending<LockableAppInfo> { it.isSystemSettings }
                    .thenBy { it.label.lowercase(Locale.US) },
            )
        }
        loadingApps = false
    }

    val vaultConfig by SmartVaultPrefs.config.collectAsStateWithLifecycle()
    val filteredApps = remember(installedApps, appSearchQuery, vaultConfig.hiddenAppPackages, vaultConfig.hideAppsFromSearch) {
        val visibleBase = if (vaultConfig.hideAppsFromSearch && vaultConfig.hiddenAppPackages.isNotEmpty()) {
            installedApps.filterNot { it.packageName in vaultConfig.hiddenAppPackages }
        } else {
            installedApps
        }
        val q = appSearchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) visibleBase
        else visibleBase.filter {
            it.label.lowercase(Locale.US).contains(q) || it.packageName.lowercase(Locale.US).contains(q)
        }
    }

    val isPermissionReady = hasUsageAccess && hasOverlayAccess
    val isServiceReady = isPermissionReady && serviceRunning
    val customWallBmp = remember(config.customWallpaperPath) {
        if (config.customWallpaperPath.isNotBlank()) {
            val f = File(config.customWallpaperPath)
            if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull() else null
        } else null
    }

    Surface(
        color = sheetBg,
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_lock_sheet"),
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
                    modifier = Modifier.testTag("app_lock_close_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close App Lock", tint = inkPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Lock",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                        color = inkPrimary,
                    )
                    Text(
                        text = when {
                            config.isReadyToLock && isServiceReady -> "Active • ${config.lockedPackages.size} app(s) protected"
                            !config.hasSecret -> "Set a PIN, Pattern, or Password to begin"
                            !hasUsageAccess -> "Allow Usage Access below to detect locked apps"
                            !hasOverlayAccess -> "Allow Display Over Other Apps below"
                            config.isReadyToLock -> "Protection active"
                            else -> "Select apps below and turn on App Lock"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (config.isReadyToLock && isPermissionReady) Color(0xFF0F7B3F) else inkSecondary,
                    )
                }
                val shortcutScope = rememberCoroutineScope()
                IconButton(
                    onClick = {
                        shortcutScope.launch {
                            val res = SmileClawShortcutHelper.pinAppPageShortcut(
                                context = context,
                                shortcutId = "shortcut_app_lock",
                                shortLabel = "App Lock",
                                longLabel = "Smilesleep App Lock",
                                pageKey = "app_lock",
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
                    modifier = Modifier.testTag("app_lock_add_shortcut_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddToHomeScreen,
                        contentDescription = "Add App Lock to Home Screen",
                        tint = inkPrimary,
                    )
                }
            }
            HorizontalDivider(color = dividerColor)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero: video top-left, badge & title beside it, full-width description underneath
                item(key = "hero") {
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
                                videoUrl = APP_LOCK_PREVIEW_VIDEO_URL,
                                playPauseTestTag = "app_lock_video_play_pause",
                                modifier = Modifier
                                    .width(116.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .testTag("app_lock_preview_video"),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = surfaceSubtle) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Privacy Shield",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = inkPrimary,
                                        )
                                    }
                                }
                                Text(
                                    text = "Lock any app or Phone Settings instantly",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        lineHeight = 22.sp,
                                    ),
                                    color = inkPrimary,
                                )
                                Text(
                                    text = "Zero-delay protection with PIN, Pattern, Password & Face Unlock.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = inkSecondary,
                                )
                            }
                        }
                        Text(
                            text = "Protect private chats, galleries, banking apps, and even Android System Settings. Features optional Intruder Selfie capture, custom wallpapers from your device, haptic feedback, and a security question for recovery.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = inkSecondary,
                        )
                    }
                }

                // Protection Setup & Test Lock Card (Play-Protect-safe: Usage Access + Display Over Other Apps)
                item(key = "service_status") {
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
                                    imageVector = if (isPermissionReady && config.hasSecret) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = if (isPermissionReady && config.hasSecret) Color(0xFF0F7B3F) else inkPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isPermissionReady && config.isReadyToLock -> "Protection Service Active"
                                            isPermissionReady -> "Permissions Granted"
                                            else -> "2 Quick Permissions Needed"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = inkPrimary,
                                    )
                                    Text(
                                        text = if (isPermissionReady) {
                                            "Ready to lock selected apps and Phone Settings as soon as they open."
                                        } else {
                                            "Grant Usage Access and Display Over Other Apps so App Lock works across all installed apps."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkSecondary,
                                    )
                                }
                            }

                            AppLockPermissionRow(
                                title = "1. App Usage Access",
                                subtitle = "Detects when a locked app opens",
                                granted = hasUsageAccess,
                                onAllow = {
                                    if (!SmartControlsPermissions.openUsageAccessSettings(context)) {
                                        Toast.makeText(context, "Could not open Usage Access settings.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                inkPrimary = inkPrimary,
                                inkSecondary = inkSecondary,
                                testTag = "app_lock_usage_perm_button",
                            )

                            AppLockPermissionRow(
                                title = "2. Display Over Other Apps",
                                subtitle = "Shows the lock screen immediately on top",
                                granted = hasOverlayAccess,
                                onAllow = {
                                    if (!SmartControlsPermissions.openOverlaySettings(context)) {
                                        Toast.makeText(context, "Could not open Overlay settings.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                inkPrimary = inkPrimary,
                                inkSecondary = inkSecondary,
                                testTag = "app_lock_overlay_perm_button",
                            )

                            OutlinedButton(
                                onClick = {
                                    if (!config.hasSecret) {
                                        Toast.makeText(context, "Set your ${config.lockType.label} first.", Toast.LENGTH_SHORT).show()
                                        showSecretDialogFor = config.lockType
                                    } else {
                                        val testIntent = Intent(context, AppLockActivity::class.java).apply {
                                            putExtra(AppLockActivity.EXTRA_TEST_MODE, true)
                                        }
                                        context.startActivity(testIntent)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                border = BorderStroke(1.dp, dividerColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("app_lock_test_button"),
                            ) {
                                Text(
                                    text = "Test Lock",
                                    color = inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Master Toggle & Lock Type
                item(key = "lock_type") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppLockToggleRow(
                            title = "Enable App Lock",
                            subtitle = "Automatically lock selected apps as soon as they open",
                            checked = config.enabled,
                            icon = Icons.Rounded.Lock,
                            testTag = "app_lock_master_switch",
                            onCheckedChange = { checked ->
                                if (checked && !config.hasSecret) {
                                    showSecretDialogFor = config.lockType
                                } else {
                                    AppLockPrefs.update(context) { it.copy(enabled = checked) }
                                }
                            },
                        )
                        HorizontalDivider(color = dividerColor)
                        Text(
                            text = "LOCK METHOD",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                            color = inkSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppLockType.entries.forEach { type ->
                                val selected = config.lockType == type && config.hasSecret
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) inkPrimary else surfaceSubtle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showSecretDialogFor = type }
                                        .testTag("app_lock_type_${type.id}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = type.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) Color.White else inkPrimary,
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { showSecurityQDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            border = BorderStroke(1.dp, dividerColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("app_lock_security_question_button"),
                        ) {
                            Text(
                                text = if (config.hasSecurityQuestion) {
                                    "Update Security Question (Set)"
                                } else {
                                    "Set Security Question for Recovery"
                                },
                                color = inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Controls & Security toggles
                item(key = "security_toggles") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = dividerColor)
                        Text(
                            text = "PRIVACY & EXTRAS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                            color = inkSecondary,
                        )
                        AppLockToggleRow(
                            title = "Show PIN / Pattern / Password",
                            subtitle = "Turn off to hide typed characters and drawn pattern lines on setup and lock screen",
                            checked = config.visibilityEnabled,
                            icon = Icons.Rounded.Visibility,
                            testTag = "app_lock_visibility_switch",
                            onCheckedChange = { checked ->
                                AppLockPrefs.update(context) { it.copy(visibilityEnabled = checked) }
                            },
                        )
                        AppLockToggleRow(
                            title = "Sound & Vibration",
                            subtitle = "Tactile click and vibration feedback when pressing lock keys",
                            checked = config.hapticSoundEnabled,
                            icon = Icons.Rounded.Vibration,
                            testTag = "app_lock_haptic_switch",
                            onCheckedChange = { checked ->
                                AppLockPrefs.update(context) { it.copy(hapticSoundEnabled = checked) }
                            },
                        )
                        AppLockToggleRow(
                            title = "Intruder Selfie",
                            subtitle = "Capture a front-camera photo only when a wrong PIN, pattern, or password is entered",
                            checked = config.intruderSelfieEnabled,
                            icon = Icons.Rounded.CameraAlt,
                            testTag = "app_lock_intruder_switch",
                            onCheckedChange = { checked ->
                                if (checked && !AppLockCameraHelper.hasCameraPermission(context)) {
                                    pendingCameraAction = "intruder"
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    AppLockPrefs.update(context) { it.copy(intruderSelfieEnabled = checked) }
                                }
                            },
                        )
                        TextButton(
                            onClick = {
                                AppLockPrefs.clearUnreadIntruderCount(context)
                                intruderPhotos = AppLockPrefs.listIntruderPhotos(context)
                                showIntruderDialog = true
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("app_lock_view_intruders_button"),
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "View Intruder Photos (${intruderPhotos.size})",
                                color = inkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                            if (config.unreadIntruderCount > 0) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFDC2626),
                                ) {
                                    Text(
                                        text = config.unreadIntruderCount.coerceAtMost(99).toString(),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        AppLockToggleRow(
                            title = "Smart Face Unlock",
                            subtitle = if (config.hasFaceTemplate) {
                                "1 face enrolled — automatically recognizes your face on lock open"
                            } else {
                                "Enroll your face to unlock apps automatically with Apple-style Face ID"
                            },
                            checked = config.faceUnlockEnabled && config.hasFaceTemplate,
                            icon = Icons.Rounded.Face,
                            testTag = "app_lock_face_switch",
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (!AppLockCameraHelper.hasCameraPermission(context)) {
                                        pendingCameraAction = "face"
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    } else {
                                        showFaceEnrollDialog = true
                                    }
                                } else {
                                    AppLockPrefs.update(context) { it.copy(faceUnlockEnabled = false) }
                                }
                            },
                        )
                        if (config.hasFaceTemplate) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(start = 34.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFE6F4EA),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF0F7B3F),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "${config.enrolledFaceCount} face recognized",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF0F7B3F),
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        if (!AppLockCameraHelper.hasCameraPermission(context)) {
                                            pendingCameraAction = "face"
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        } else {
                                            showFaceEnrollDialog = true
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        text = "Re-enroll Face",
                                        color = inkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        // Fingerprint Unlock (directly under Smart Face Unlock)
                        AppLockToggleRow(
                            title = "Fingerprint Unlock",
                            subtitle = when {
                                config.fingerprintUnlockEnabled && config.fingerprintMode == AppLockFingerprintMode.DEVICE ->
                                    "Phone system fingerprint active on lock screen"
                                config.hasInAppFingerprint ->
                                    "1 fingerprint enrolled — scan on the bottom transparent pad"
                                else ->
                                    "Scan in-app on any phone or link your phone's fingerprint sensor"
                            },
                            checked = config.fingerprintUnlockEnabled && config.hasFingerprintConfigured,
                            icon = Icons.Rounded.Fingerprint,
                            testTag = "app_lock_fingerprint_switch",
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (config.hasFingerprintConfigured) {
                                        AppLockPrefs.update(context) { it.copy(fingerprintUnlockEnabled = true) }
                                    } else {
                                        showFingerprintSetupDialog = true
                                    }
                                } else {
                                    AppLockPrefs.update(context) { it.copy(fingerprintUnlockEnabled = false) }
                                }
                            },
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(start = 34.dp),
                        ) {
                            if (config.hasFingerprintConfigured) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFE6F4EA),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF0F7B3F),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (config.fingerprintMode == AppLockFingerprintMode.DEVICE) {
                                                "Phone sensor active"
                                            } else {
                                                "${config.enrolledFingerprintCount} fingerprint recognized"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF0F7B3F),
                                        )
                                    }
                                }
                            }
                            TextButton(
                                onClick = { showFingerprintSetupDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("app_lock_configure_fingerprint_button"),
                            ) {
                                Text(
                                    text = if (config.hasFingerprintConfigured) "Change / Re-enroll" else "Add Fingerprint",
                                    color = inkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Wallpaper Picker
                item(key = "wallpapers") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = dividerColor)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "LOCK SCREEN WALLPAPER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                                color = inkSecondary,
                            )
                            TextButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                modifier = Modifier.testTag("app_lock_pick_wallpaper_button"),
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pick Photo", color = inkPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (customWallBmp != null) {
                                val selected = config.wallpaperId == "custom"
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) inkPrimary else dividerColor),
                                    modifier = Modifier
                                        .size(width = 74.dp, height = 96.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            AppLockPrefs.update(context) {
                                                it.copy(wallpaperId = "custom", wallpaperUserSelected = true)
                                            }
                                        },
                                ) {
                                    Box {
                                        Image(customWallBmp, contentDescription = "Custom wallpaper", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        Text(
                                            text = "Device",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.55f))
                                                .padding(vertical = 3.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            APP_LOCK_WALLPAPERS.forEach { preset ->
                                val selected = config.wallpaperId == preset.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) inkPrimary else dividerColor),
                                    modifier = Modifier
                                        .size(width = 74.dp, height = 96.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            AppLockPrefs.update(context) {
                                                it.copy(wallpaperId = preset.id, wallpaperUserSelected = true)
                                            }
                                        }
                                        .testTag("app_lock_wall_${preset.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color(preset.startHex), Color(preset.endHex)))),
                                    ) {
                                        if (preset.imageUrl != null) {
                                            val cachedFile = remember { AppLockPrefs.defaultWallpaperCacheFile(context) }
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(if (cachedFile.exists()) cachedFile else preset.imageUrl)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = "${preset.label} wallpaper",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .background(Color.Black.copy(alpha = 0.55f))
                                                    .padding(vertical = 3.dp),
                                                maxLines = 1,
                                            )
                                        } else {
                                            Text(
                                                text = preset.label.split(" ").first(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (preset.isLightSurface) Color(0xFF0F0F0F) else Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Apps Header + Search
                item(key = "apps_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = dividerColor)
                        Text(
                            text = "LOCKED APPS (${config.lockedPackages.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                            color = inkSecondary,
                        )
                        OutlinedTextField(
                            value = appSearchQuery,
                            onValueChange = { appSearchQuery = it },
                            placeholder = { Text("Search installed apps or Settings…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (appSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { appSearchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_lock_search_input"),
                        )
                    }
                }

                if (loadingApps) {
                    item(key = "apps_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = inkPrimary)
                        }
                    }
                } else {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val locked = app.packageName in config.lockedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    AppLockPrefs.update(context) { cur ->
                                        val nextSet = cur.lockedPackages.toMutableSet()
                                        if (locked) nextSet.remove(app.packageName) else nextSet.add(app.packageName)
                                        cur.copy(lockedPackages = nextSet)
                                    }
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                .testTag("app_lock_row_${app.packageName}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = "${app.label} icon",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(surfaceSubtle),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = inkPrimary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (app.isSystemSettings) "Protect phone settings from tampering" else app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(
                                checked = locked,
                                onCheckedChange = { checked ->
                                    AppLockPrefs.update(context) { cur ->
                                        val nextSet = cur.lockedPackages.toMutableSet()
                                        if (checked) nextSet.add(app.packageName) else nextSet.remove(app.packageName)
                                        cur.copy(lockedPackages = nextSet)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = inkPrimary,
                                ),
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }

    showSecretDialogFor?.let { targetType ->
        AppLockSecretSetupDialog(
            lockType = targetType,
            showInput = config.visibilityEnabled,
            hapticSoundEnabled = config.hapticSoundEnabled,
            onDismiss = { showSecretDialogFor = null },
            onSave = { secret ->
                AppLockPrefs.saveSecret(context, targetType, secret)
                showSecretDialogFor = null
                Toast.makeText(context, "${targetType.label} lock saved!", Toast.LENGTH_SHORT).show()
                if (!config.hasSecurityQuestion) {
                    showSecurityQDialog = true
                }
            },
        )
    }

    if (showSecurityQDialog) {
        AppLockSecurityQuestionDialog(
            initialQuestion = config.securityQuestion,
            onDismiss = { showSecurityQDialog = false },
            onSave = { q, a ->
                AppLockPrefs.saveSecurityQuestion(context, q, a)
                showSecurityQDialog = false
                Toast.makeText(context, "Security question saved!", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showFaceEnrollDialog) {
        AppLockFaceEnrollDialog(
            onDismiss = { showFaceEnrollDialog = false },
            onEnrolled = { samples ->
                AppLockPrefs.saveFaceTemplates(context, samples)
                Toast.makeText(context, "1 face recognized & saved!", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showFingerprintSetupDialog) {
        AppLockFingerprintSetupDialog(
            initialMode = config.fingerprintMode,
            hasInAppFingerprint = config.hasInAppFingerprint,
            onSaveInAppFingerprint = { profile ->
                AppLockPrefs.saveInAppFingerprint(context, profile)
                Toast.makeText(context, "1 fingerprint recognized & saved!", Toast.LENGTH_SHORT).show()
            },
            onEnableDeviceFingerprint = {
                AppLockPrefs.enableDeviceFingerprint(context)
                Toast.makeText(context, "Phone fingerprint enabled!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showFingerprintSetupDialog = false },
        )
    }

    if (showIntruderDialog) {
        IntruderPhotosDialog(
            photos = intruderPhotos,
            onDelete = { file ->
                AppLockPrefs.deleteIntruderPhoto(file)
                intruderPhotos = AppLockPrefs.listIntruderPhotos(context)
            },
            onClearAll = {
                AppLockPrefs.clearIntruderPhotos(context)
                intruderPhotos = emptyList()
            },
            onDismiss = { showIntruderDialog = false },
        )
    }
}

@Composable
private fun AppLockToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    icon: ImageVector,
    testTag: String,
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
        Icon(icon, contentDescription = null, tint = Color(0xFF0F0F0F), modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFF0F0F0F))
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp), color = Color(0xFF606060))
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
private fun AppLockPermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAllow: () -> Unit,
    inkPrimary: Color,
    inkSecondary: Color,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(
            1.dp,
            if (granted) Color(0xFF0F7B3F).copy(alpha = 0.25f) else Color(0xFFE5E5E5),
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
                        containerColor = inkPrimary,
                        contentColor = Color.White,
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

