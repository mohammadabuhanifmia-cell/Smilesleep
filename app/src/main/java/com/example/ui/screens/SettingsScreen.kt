package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.claw.DEFAULT_OPENROUTER_MODEL_ID
import com.example.claw.EngineState
import com.example.claw.InstalledModelStatus
import com.example.claw.ModelDownloadState
import com.example.claw.OpenRouterKeyInfo
import com.example.claw.SmileClawModelVariant
import com.example.claw.SmileClawProviderMode
import com.example.data.AppColorPalette
import com.example.data.FREE_AI_CREDITS
import com.example.data.PreSleepTask
import com.example.data.PreSleepTaskCodec
import com.example.data.UserEntitlement
import com.example.data.UserPreferences
import com.example.ui.components.ProvideMonoTextSelection
import com.example.ui.components.SmilesleepNavButton
import com.example.ui.components.SteadyBottomSheetOverlay
import com.example.ui.components.rememberMonoPalette
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.update.UpdateDownloadState
import com.example.update.VersionHelper
import com.example.util.AppIconOption
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary
import com.example.util.PrayerTimeCalculator

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    permissions: PermissionStatusSummary,
    downloadedBytes: Long,
    userDisplayName: String?,
    userEmail: String?,
    userAvatarBase64: String? = null,
    userPhotoUrl: String? = null,
    isSignedIn: Boolean,
    isAdminUser: Boolean,
    isSigningIn: Boolean = false,
    entitlement: UserEntitlement = UserEntitlement(),
    entitlementLoading: Boolean = false,
    onOpenSubscription: () -> Unit = {},
    onOpenPaymentMethods: () -> Unit = {},
    onOpenBugReport: () -> Unit = {},
    onSelectProPalette: (String) -> Unit = {},
    activeAppIcon: AppIconOption? = null,
    onOpenAppIcons: () -> Unit = {},
    onSignInClick: () -> Unit,
    onSignOut: () -> Unit,
    isSigningOut: Boolean = false,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDefaultTimerMinutes: (Int) -> Unit,
    onSetDefaultFadeOutSeconds: (Int) -> Unit,
    onSetPauseOnCall: (Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestAudio: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestBattery: () -> Unit,
    onClearDownloads: () -> Unit,
    onSetBedtimeReminderEnabled: (Boolean) -> Unit,
    onSetBedtimeTime: (Int, Int) -> Unit,
    onSetFajrReminderEnabled: (Boolean) -> Unit,
    onSetAmbientAtmosphereMusicEnabled: (Boolean) -> Unit = {},
    onOpenCredits: () -> Unit,
    onOpenAdmin: () -> Unit,
    onVersionTapHint: (String) -> Unit,
    hasUpdateAvailable: Boolean = false,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onOpenNavDrawer: (() -> Unit)? = null,
    onAddOrUpdatePreSleepTask: (PreSleepTask) -> Unit = {},
    onDeletePreSleepTask: (String) -> Unit = {},
    clawModelStatuses: List<InstalledModelStatus> = emptyList(),
    clawActiveModelId: String = "",
    clawDownloadState: ModelDownloadState = ModelDownloadState.Idle,
    clawEngineState: EngineState = EngineState.Unloaded,
    clawIsImporting: Boolean = false,
    onClawSelectOrDownload: (SmileClawModelVariant) -> Unit = {},
    onClawPauseDownload: () -> Unit = {},
    onClawResumeDownload: () -> Unit = {},
    onClawCancelDownload: () -> Unit = {},
    onClawDeleteModel: (SmileClawModelVariant) -> Unit = {},
    onClawImportLocalGguf: (Uri) -> Unit = {},
    clawProviderMode: SmileClawProviderMode = SmileClawProviderMode.OFFLINE,
    clawOpenRouterModelId: String = DEFAULT_OPENROUTER_MODEL_ID,
    clawOpenRouterKeyInfo: OpenRouterKeyInfo = OpenRouterKeyInfo(),
    clawIsVerifyingKey: Boolean = false,
    clawKeyError: String? = null,
    onClawVerifyAndSaveKey: (String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onClawClearOpenRouterKey: () -> Unit = {},
    onClawSetProviderMode: (SmileClawProviderMode) -> Unit = {},
    openOfflineAiInitially: Boolean = false,
    onConsumedOpenOfflineAi: () -> Unit = {},
) {
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors

    var showClearConfirm by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var editingPreSleepTask by remember { mutableStateOf<PreSleepTask?>(null) }
    var showPreSleepEditor by remember { mutableStateOf(false) }
    var activeSectionSheet by remember { mutableStateOf<String?>(if (openOfflineAiInitially) "offline_ai" else null) }

    var apiKeyDraft by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }

    val ggufPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onClawImportLocalGguf(uri)
        }
    }

    LaunchedEffect(openOfflineAiInitially) {
        if (openOfflineAiInitially) {
            activeSectionSheet = "offline_ai"
            onConsumedOpenOfflineAi()
        }
    }

    val nextFajr = remember { PrayerTimeCalculator.computeNextFajr() }
    val preSleepTasks = remember(preferences.preSleepTasksJson) {
        PreSleepTaskCodec.parse(preferences.preSleepTasksJson)
    }
    val isPro = isSignedIn && entitlement.isProActive()
    val activePalette = remember(preferences.proPaletteId) {
        AppColorPalette.byId(preferences.proPaletteId)
    }
    val modeName = when (preferences.themeMode) {
        ThemeMode.LIGHT -> "Day Light"
        ThemeMode.DIM_NIGHT -> "Dim Night"
        ThemeMode.SYSTEM -> "System"
    }
    val accountSummary = when {
        isSignedIn && !userDisplayName.isNullOrBlank() -> "$userDisplayName • ${preSleepTasks.size} routine step${if (preSleepTasks.size == 1) "" else "s"}"
        isSignedIn -> "Signed in • ${preSleepTasks.size} routine step${if (preSleepTasks.size == 1) "" else "s"}"
        else -> "Sign in & manage your pre-sleep routine"
    }
    val subscriptionSummary = if (isPro) {
        "Pro Active • ${entitlement.aiCredits} AI credits"
    } else {
        "Free Plan • ${entitlement.aiCredits}/$FREE_AI_CREDITS AI credits"
    }
    val appearanceSummary = "$modeName • ${activePalette.title} • Icon & Widgets"
    val bedtimeStr = if (preferences.bedtimeReminderEnabled) {
        "Bedtime ${FormatUtils.formatAlarmTime(preferences.bedtimeHour, preferences.bedtimeMinute)}"
    } else "Bedtime off"
    val remindersSummary = "$bedtimeStr • Timer ${preferences.defaultTimerMinutes}m • Fade ${preferences.defaultFadeOutSeconds}s"
    val grantedCount = listOf(
        permissions.notificationsGranted,
        permissions.audioLibraryGranted,
        permissions.exactAlarmGranted,
        permissions.batteryUnrestricted,
    ).count { it }
    val permissionsSummary = "$grantedCount/4 granted • ${FormatUtils.formatBytes(downloadedBytes)} offline"
    val installedCount = clawModelStatuses.count { it.isInstalled }
    val activeLabel = clawModelStatuses.firstOrNull { it.variant.id == clawActiveModelId }?.variant?.fileName
        ?: "No model selected"
    val offlineAiSummary = when {
        clawProviderMode == SmileClawProviderMode.OPENROUTER && clawOpenRouterKeyInfo.hasKey ->
            "Online • ${clawOpenRouterModelId.substringAfter('/')}"
        clawEngineState is EngineState.Ready -> "Offline Ready • ${clawEngineState.modelName}"
        clawEngineState is EngineState.Loading -> "Loading ${clawEngineState.modelName}..."
        clawEngineState is EngineState.Error -> "Load issue • Tap to manage or retry"
        installedCount > 0 -> "$installedCount offline installed • $activeLabel"
        else -> "Offline LFM2.5/LFM3 or OpenRouter online"
    }

    ProvideMonoTextSelection(mono = mono) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mono.bg),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Appearance, sleep timer defaults & permissions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.muted,
                            )
                        }
                        if (onOpenNavDrawer != null) {
                            SmilesleepNavButton(onClick = onOpenNavDrawer)
                        }
                    }
                }

                // 1. Account & Personal Routine
                item {
                    SettingsSectionLauncherCard(
                        icon = Icons.Rounded.AccountCircle,
                        title = "Account & Personal Routine",
                        subtitle = accountSummary,
                        selected = activeSectionSheet == "account",
                        onClick = { activeSectionSheet = "account" },
                        testTag = "settings_accordion_account",
                    )
                }

                // 2. Subscription & Credits
                item {
                    SettingsSectionLauncherCard(
                        icon = Icons.Rounded.WorkspacePremium,
                        title = "Subscription & Credits",
                        subtitle = subscriptionSummary,
                        selected = activeSectionSheet == "subscription",
                        onClick = { activeSectionSheet = "subscription" },
                        testTag = "settings_accordion_subscription",
                    )
                }

                // 3. Appearance & Home Screen
                item {
                    SettingsSectionLauncherCard(
                        icon = Icons.Rounded.Palette,
                        title = "Appearance & Home Screen",
                        subtitle = appearanceSummary,
                        selected = activeSectionSheet == "appearance",
                        onClick = { activeSectionSheet = "appearance" },
                        testTag = "settings_accordion_appearance",
                    )
                }

                // 4. Daily Sleep, Fajr & Audio Defaults
                item {
                    SettingsSectionLauncherCard(
                        icon = Icons.Rounded.Bedtime,
                        title = "Daily Sleep, Fajr & Audio Defaults",
                        subtitle = remindersSummary,
                        selected = activeSectionSheet == "reminders",
                        onClick = { activeSectionSheet = "reminders" },
                        testTag = "settings_accordion_reminders",
                    )
                }

                // 5. Permissions & Offline Storage
                item {
                    SettingsSectionLauncherCard(
                        icon = Icons.Rounded.Notifications,
                        title = "Permissions & Offline Storage",
                        subtitle = permissionsSummary,
                        selected = activeSectionSheet == "permissions",
                        onClick = { activeSectionSheet = "permissions" },
                        testTag = "settings_accordion_permissions",
                    )
                }

                // 6. Smile Offline Assistant Models
                item {
                    SettingsSectionLauncherCard(
                        icon = Icons.Rounded.Memory,
                        title = "Smile Offline Assistant Models",
                        subtitle = offlineAiSummary,
                        selected = activeSectionSheet == "offline_ai",
                        onClick = { activeSectionSheet = "offline_ai" },
                        testTag = "settings_accordion_offline_ai",
                    )
                }

                // Found a Bug? Report Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenBugReport() }
                            .testTag("settings_found_bug_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(smile.coralSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BugReport,
                                    contentDescription = "Report a bug",
                                    tint = smile.coralIcon,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Found a Bug?",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = "Send a problem report with priority, picture & solution",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mono.muted,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open bug report form",
                                tint = smile.coralIcon,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // About Smilesleep & Credits Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenCredits() }
                            .testTag("settings_credits_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_creator_ismail),
                                contentDescription = "Ismail Mohammed portrait",
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(mono.pill),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Credits & Creator",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = "Created by Ismail Mohammed • Smilesleep v1.0",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mono.muted,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Tap for story, portfolio & contact",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = mono.ink,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open credits",
                                tint = mono.ink,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Check for Updates Card
                item {
                    val installedDisplay = remember { VersionHelper.currentInstalledDisplay() }
                    val isReady = updateDownloadState is UpdateDownloadState.ReadyToInstall
                    val isDownloading = updateDownloadState is UpdateDownloadState.Downloading
                    val highlightUpdate = hasUpdateAvailable || isReady || isDownloading
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            isReady -> smile.successSoft
                            highlightUpdate -> mono.pill
                            else -> mono.card
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isReady -> smile.successIcon.copy(alpha = 0.4f)
                                highlightUpdate -> mono.ink.copy(alpha = 0.35f)
                                else -> mono.divider
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onCheckForUpdates() }
                            .testTag("settings_check_updates_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isReady -> smile.successIcon
                                            highlightUpdate -> mono.accentBg
                                            else -> mono.pill
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "Check for updates",
                                    tint = when {
                                        isReady -> Color.White
                                        highlightUpdate -> mono.accentFg
                                        else -> mono.muted
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isReady -> "Update Ready to Install"
                                        isDownloading -> "Downloading Update (${(updateDownloadState as UpdateDownloadState.Downloading).progressPct}%)"
                                        hasUpdateAvailable -> "New Update Available"
                                        else -> "App Updates"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = when {
                                        isReady -> "Tap to complete installing Smilesleep"
                                        isDownloading -> "Tap to view live download progress"
                                        hasUpdateAvailable -> "Tap to review what's new & update"
                                        else -> "Installed: $installedDisplay • Tap to check"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mono.muted,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    isReady -> smile.successIcon
                                    hasUpdateAvailable -> mono.accentBg
                                    else -> mono.pill
                                },
                            ) {
                                Text(
                                    text = when {
                                        isReady -> "Install"
                                        isDownloading -> "View"
                                        hasUpdateAvailable -> "Update"
                                        else -> "Check"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        isReady -> Color.White
                                        hasUpdateAvailable -> mono.accentFg
                                        else -> mono.ink
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // Secret 10-tap Version Badge (opens Admin Studio)
                item {
                    val installedDisplay = remember { VersionHelper.currentInstalledDisplay() }
                    val installedCode = remember { VersionHelper.currentInstalledCode() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val next = versionTapCount + 1
                                    if (next >= 10) {
                                        versionTapCount = 0
                                        onOpenAdmin()
                                    } else {
                                        versionTapCount = next
                                        if (next >= 6) {
                                            onVersionTapHint("${10 - next} more tap(s) to open Admin Studio")
                                        }
                                    }
                                }
                                .testTag("settings_version_tap_button"),
                        ) {
                            Text(
                                text = "$installedDisplay • Build $installedCode",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = mono.muted,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    val sheetMeta = when (activeSectionSheet) {
        "account" -> Triple(Icons.Rounded.AccountCircle, "Account & Personal Routine", accountSummary)
        "subscription" -> Triple(Icons.Rounded.WorkspacePremium, "Subscription & Credits", subscriptionSummary)
        "appearance" -> Triple(Icons.Rounded.Palette, "Appearance & Home Screen", appearanceSummary)
        "reminders" -> Triple(Icons.Rounded.Bedtime, "Daily Sleep, Fajr & Audio Defaults", remindersSummary)
        "permissions" -> Triple(Icons.Rounded.Notifications, "Permissions & Offline Storage", permissionsSummary)
        "offline_ai" -> Triple(Icons.Rounded.Memory, "Smile Offline Assistant Models", offlineAiSummary)
        else -> null
    }

    if (sheetMeta != null && activeSectionSheet != null) {
        SteadyBottomSheetOverlay(
            visible = true,
            title = sheetMeta.second,
            subtitle = sheetMeta.third,
            headerIcon = sheetMeta.first,
            testTag = "settings_sheet_${activeSectionSheet}",
            closeButtonTestTag = "settings_sheet_close_button",
            onClose = { activeSectionSheet = null },
        ) {
            when (activeSectionSheet) {
                "account" -> SettingsAccountSheetContent(
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    userAvatarBase64 = userAvatarBase64,
                    userPhotoUrl = userPhotoUrl,
                    isSignedIn = isSignedIn,
                    isAdminUser = isAdminUser,
                    isSigningIn = isSigningIn,
                    isSigningOut = isSigningOut,
                    entitlement = entitlement,
                    preSleepTasks = preSleepTasks,
                    onSignInClick = onSignInClick,
                    onSignOut = onSignOut,
                    onOpenPaymentMethods = {
                        activeSectionSheet = null
                        onOpenPaymentMethods()
                    },
                    onEditPreSleepTask = { task ->
                        editingPreSleepTask = task
                        showPreSleepEditor = true
                    },
                    onDeletePreSleepTask = onDeletePreSleepTask,
                )

                "subscription" -> SettingsSubscriptionSheetContent(
                    isSignedIn = isSignedIn,
                    isPro = isPro,
                    entitlement = entitlement,
                    entitlementLoading = entitlementLoading,
                    onSignInClick = {
                        activeSectionSheet = null
                        onSignInClick()
                    },
                    onOpenSubscription = {
                        activeSectionSheet = null
                        onOpenSubscription()
                    },
                )

                "appearance" -> SettingsAppearanceSheetContent(
                    preferences = preferences,
                    isPro = entitlement.isProActive(),
                    activePalette = activePalette,
                    activeAppIcon = activeAppIcon,
                    onSetThemeMode = onSetThemeMode,
                    onSelectProPalette = onSelectProPalette,
                    onOpenSubscription = {
                        activeSectionSheet = null
                        onOpenSubscription()
                    },
                    onOpenAppIcons = {
                        activeSectionSheet = null
                        onOpenAppIcons()
                    },
                    onVersionTapHint = onVersionTapHint,
                )

                "reminders" -> SettingsRemindersSheetContent(
                    preferences = preferences,
                    nextFajr = nextFajr,
                    onSetBedtimeReminderEnabled = onSetBedtimeReminderEnabled,
                    onSetBedtimeTime = onSetBedtimeTime,
                    onSetFajrReminderEnabled = onSetFajrReminderEnabled,
                    onSetDefaultTimerMinutes = onSetDefaultTimerMinutes,
                    onSetDefaultFadeOutSeconds = onSetDefaultFadeOutSeconds,
                    onSetPauseOnCall = onSetPauseOnCall,
                )

                "permissions" -> SettingsPermissionsSheetContent(
                    permissions = permissions,
                    downloadedBytes = downloadedBytes,
                    onRequestNotifications = onRequestNotifications,
                    onRequestAudio = onRequestAudio,
                    onRequestExactAlarm = onRequestExactAlarm,
                    onRequestBattery = onRequestBattery,
                    onRequestClearDownloads = { showClearConfirm = true },
                )

                "offline_ai" -> SettingsOfflineAiSheetContent(
                    clawModelStatuses = clawModelStatuses,
                    clawActiveModelId = clawActiveModelId,
                    clawDownloadState = clawDownloadState,
                    clawEngineState = clawEngineState,
                    clawIsImporting = clawIsImporting,
                    clawProviderMode = clawProviderMode,
                    clawOpenRouterModelId = clawOpenRouterModelId,
                    clawOpenRouterKeyInfo = clawOpenRouterKeyInfo,
                    clawIsVerifyingKey = clawIsVerifyingKey,
                    clawKeyError = clawKeyError,
                    apiKeyDraft = apiKeyDraft,
                    showApiKey = showApiKey,
                    onApiKeyDraftChange = { apiKeyDraft = it },
                    onToggleShowApiKey = { showApiKey = !showApiKey },
                    onPickLocalGguf = { ggufPickerLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                    onClawVerifyAndSaveKey = { key, onDone ->
                        onClawVerifyAndSaveKey(key) { ok ->
                            if (ok) showApiKey = false
                            onDone(ok)
                        }
                    },
                    onClawClearOpenRouterKey = onClawClearOpenRouterKey,
                    onClawSetProviderMode = onClawSetProviderMode,
                    onClawSelectOrDownload = onClawSelectOrDownload,
                    onClawPauseDownload = onClawPauseDownload,
                    onClawResumeDownload = onClawResumeDownload,
                    onClawCancelDownload = onClawCancelDownload,
                    onClawDeleteModel = onClawDeleteModel,
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = mono.card,
            title = { Text("Clear Offline Downloads?", color = mono.ink, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This deletes all downloaded direct audio files (${FormatUtils.formatBytes(downloadedBytes)}). Your phone's original music files and YouTube bookmarks are not affected.",
                    color = mono.muted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearDownloads()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = smile.coralIcon, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                ) { Text("Clear Downloads", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = mono.ink),
                ) { Text("Cancel") }
            },
        )
    }

    if (showPreSleepEditor) {
        PreSleepTaskEditorDialog(
            initial = editingPreSleepTask,
            onSave = { task ->
                onAddOrUpdatePreSleepTask(task)
                showPreSleepEditor = false
                editingPreSleepTask = null
            },
            onDismiss = {
                showPreSleepEditor = false
                editingPreSleepTask = null
            },
        )
    }
}

@Composable
private fun SettingsSectionLauncherCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val mono = rememberMonoPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) mono.pill else mono.card,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) mono.ink else mono.divider,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (selected) mono.accentBg else mono.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) mono.accentFg else mono.ink,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open $title",
                tint = if (selected) mono.ink else mono.muted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
