package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserPreferences
import com.example.ui.components.rememberMonoPalette
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary
import com.example.util.PrayerTimeCalculator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppColorPalette
import com.example.data.FREE_AI_CREDITS
import com.example.data.FREE_MAX_ALARMS
import com.example.data.PRO_MONTHLY_AI_CREDITS
import com.example.data.PreSleepTask
import com.example.data.PreSleepTaskCodec
import com.example.data.UserEntitlement
import com.example.util.AppIconManager
import com.example.util.AppIconOption
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import android.content.Intent
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.claw.DEFAULT_OPENROUTER_MODEL_ID
import com.example.claw.EngineState
import com.example.claw.InstalledModelStatus
import com.example.claw.ModelDownloadState
import com.example.claw.OpenRouterKeyInfo
import com.example.claw.SmileClawModelVariant
import com.example.claw.SmileClawProviderMode
import com.example.claw.formatByteSize
import com.example.update.UpdateDownloadState
import com.example.update.VersionHelper
import com.example.widget.PrayerAdhanWidgetProvider
import com.example.widget.SmilesleepQuickWidgetProvider
import com.example.widget.WidgetSyncHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    permissions: PermissionStatusSummary,
    downloadedBytes: Long,
    userDisplayName: String?,
    userEmail: String?,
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
    val smile = SmileTheme.colors
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var editingPreSleepTask by remember { mutableStateOf<PreSleepTask?>(null) }
    var showPreSleepEditor by remember { mutableStateOf(false) }
    var expandedGroup by remember { mutableStateOf<String?>(if (openOfflineAiInitially) "offline_ai" else null) }
    LaunchedEffect(openOfflineAiInitially) {
        if (openOfflineAiInitially) {
            expandedGroup = "offline_ai"
            onConsumedOpenOfflineAi()
        }
    }
    val nextFajr = remember { PrayerTimeCalculator.computeNextFajr() }
    val preSleepTasks = remember(preferences.preSleepTasksJson) {
        PreSleepTaskCodec.parse(preferences.preSleepTasksJson)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rememberMonoPalette().bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        val mono = rememberMonoPalette()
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
                        com.example.ui.components.SmilesleepNavButton(onClick = onOpenNavDrawer)
                    }
                }
            }

            // 1. Account & Personal Routine Accordion
            item {
                val accountSummary = when {
                    isSignedIn && !userDisplayName.isNullOrBlank() -> "$userDisplayName • ${preSleepTasks.size} routine step${if (preSleepTasks.size == 1) "" else "s"}"
                    isSignedIn -> "Signed in • ${preSleepTasks.size} routine step${if (preSleepTasks.size == 1) "" else "s"}"
                    else -> "Sign in & manage your pre-sleep routine"
                }
                SettingsAccordionHeader(
                    icon = Icons.Rounded.AccountCircle,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBg = smile.mutedPill,
                    title = "Account & Personal Routine",
                    subtitle = accountSummary,
                    expanded = expandedGroup == "account",
                    onToggle = { expandedGroup = if (expandedGroup == "account") null else "account" },
                    testTag = "settings_accordion_account",
                )
                AnimatedVisibility(
                    visible = expandedGroup == "account",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                    SettingsSectionCard(title = "Account") {
                    if (!isSignedIn) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(smile.mutedPill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Guest Mode",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Sign in to unlock extra sleep audio & live Nightly stories.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onSignInClick,
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, smile.divider),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF1F2937),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_sign_in_button"),
                            ) {
                                if (isSigningIn) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Signing in…", fontWeight = FontWeight.Bold)
                                } else {
                                    GoogleLogoIcon(size = 19.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Continue with Google", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(smile.mutedPill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Signed in Google account",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Smilesleep Listener",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (entitlement.isProActive()) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primary,
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        if (isAdminUser) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = smile.successSoft,
                                            ) {
                                                Text(
                                                    text = "ADMIN",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = smile.successIcon,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = userEmail ?: "Signed in with Google",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            var showSignOutConfirm by remember { mutableStateOf(false) }
                            var isNetworkPoor by remember { mutableStateOf(false) }
                            val settingsCtx = LocalContext.current

                            androidx.compose.material3.OutlinedButton(
                                onClick = {
                                    val cm = settingsCtx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                                    val net = cm?.activeNetwork
                                    val caps = net?.let { cm.getNetworkCapabilities(it) }
                                    val hasInternet = caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                                        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                                    isNetworkPoor = !hasInternet
                                    showSignOutConfirm = true
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = smile.coralSoft.copy(alpha = 0.45f),
                                    contentColor = smile.coralIcon,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_sign_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = smile.coralIcon,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Sign Out",
                                    color = smile.coralIcon,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            if (showSignOutConfirm || isSigningOut) {
                                androidx.compose.material3.AlertDialog(
                                    onDismissRequest = { if (!isSigningOut) showSignOutConfirm = false },
                                    containerColor = smile.cardSurface,
                                    title = {
                                        Text(
                                            text = if (isSigningOut) "Signing Out…" else "Sign Out?",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    text = {
                                        if (isSigningOut) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp),
                                            ) {
                                                androidx.compose.material3.CircularProgressIndicator(
                                                    color = smile.coralIcon,
                                                    strokeWidth = 2.5.dp,
                                                    modifier = Modifier.size(24.dp),
                                                )
                                                Text(
                                                    text = "Clearing your session safely on this device…",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                if (isNetworkPoor) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = smile.amberSoft,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Text(
                                                            text = "Poor or no internet connection detected. You will be signed out on this device immediately without waiting for the network.",
                                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                            color = smile.amberIcon,
                                                            modifier = Modifier.padding(10.dp),
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "Your cloud sleep data, server, and account settings stay safely backed up in your Google account.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        if (!isSigningOut) {
                                            androidx.compose.material3.Button(
                                                onClick = {
                                                    showSignOutConfirm = false
                                                    onSignOut()
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = smile.coralIcon,
                                                    contentColor = Color.White,
                                                ),
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.testTag("settings_confirm_sign_out_button"),
                                            ) {
                                                Text("Sign Out", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                            }
                                        }
                                    },
                                    dismissButton = {
                                        if (!isSigningOut) {
                                            androidx.compose.material3.TextButton(
                                                onClick = { showSignOutConfirm = false },
                                            ) {
                                                Text("Cancel")
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = smile.divider.copy(alpha = 0.7f))
                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.mutedPill.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenPaymentMethods)
                            .testTag("settings_payment_methods_row"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (smile.isNight) Color.White else Color(0xFF111111)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = "Payment Methods",
                                    tint = if (smile.isNight) Color(0xFF111111) else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Payment Methods",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Smilesleep Credit Card & Sperx wallet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open Payment Methods",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    }
                    // Personal Details & Pre-Sleep Routine Checklist
                    SettingsSectionCard(title = "Personal Details & Pre-Sleep Routine") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Add custom wind-down steps to check off inside Sleep Mode (starts blank until you add your routine).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (preSleepTasks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.mutedPill.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SelfImprovement,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "No pre-sleep tasks added yet.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            preSleepTasks.forEach { task ->
                                PreSleepRoutineTaskRow(
                                    task = task,
                                    onEdit = {
                                        editingPreSleepTask = task
                                        showPreSleepEditor = true
                                    },
                                    onDelete = { onDeletePreSleepTask(task.id) },
                                )
                            }
                        }
                        Button(
                            onClick = {
                                editingPreSleepTask = null
                                showPreSleepEditor = true
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_add_presleep_task_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Pre-Sleep Task", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                    }
                    }
                }
            }

            // 2. Subscription & Credits Accordion
            item {
                val isPro = isSignedIn && entitlement.isProActive()
                SettingsAccordionHeader(
                    icon = Icons.Rounded.WorkspacePremium,
                    iconTint = if (isPro) MaterialTheme.colorScheme.primary else smile.amberIcon,
                    iconBg = if (isPro) smile.mutedPill else smile.amberSoft,
                    title = "Subscription & Credits",
                    subtitle = if (isPro) "Pro Active • ${entitlement.aiCredits} AI credits" else "Free Plan • ${entitlement.aiCredits}/$FREE_AI_CREDITS AI credits",
                    expanded = expandedGroup == "subscription",
                    onToggle = { expandedGroup = if (expandedGroup == "subscription") null else "subscription" },
                    testTag = "settings_accordion_subscription",
                )
                AnimatedVisibility(
                    visible = expandedGroup == "subscription",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Box(modifier = Modifier.padding(top = 10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isPro) smile.mutedPill else smile.cardSurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isPro) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else smile.divider,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (!isSignedIn) onSignInClick() else onOpenSubscription()
                        }
                        .testTag("settings_subscription_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !isSignedIn -> smile.mutedPill
                                        isPro -> MaterialTheme.colorScheme.primary
                                        else -> smile.amberSoft
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when {
                                    !isSignedIn -> Icons.Rounded.AccountCircle
                                    isPro -> Icons.Rounded.WorkspacePremium
                                    else -> Icons.Rounded.AutoAwesome
                                },
                                contentDescription = "Smilesleep Pro plan",
                                tint = when {
                                    !isSignedIn -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isPro -> Color.White
                                    else -> smile.amberIcon
                                },
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = when {
                                        !isSignedIn -> "Guest Plan • Sign In"
                                        entitlementLoading -> "Loading your plan…"
                                        isPro -> "Subscribed • Pro Active"
                                        else -> entitlement.planDisplayLabel()
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!isSignedIn) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = smile.mutedPill,
                                    ) {
                                        Text(
                                            text = "GUEST",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                } else if (isPro) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = "PRO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    !isSignedIn -> "Sign in with Google to sync Pro status, credits, and Arena."
                                    entitlementLoading -> "Syncing your subscription & AI credits..."
                                    isPro -> "${entitlement.aiCredits} AI credits • ${entitlement.remainingProDays()}d left • Multi-alarm & Themes"
                                    else -> "${entitlement.aiCredits}/$FREE_AI_CREDITS AI credits • Up to $FREE_MAX_ALARMS alarms"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    !isSignedIn -> "Tap to sign in with Google"
                                    isPro -> "Tap to manage plan, buy +100 AI credits, or report an issue"
                                    else -> "Watch 5 ads to unlock 1 Month Pro"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open subscription",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                    }
                }
            }

            // 3. Appearance & Home Screen Accordion
            item {
                val isPro = entitlement.isProActive()
                val activePalette = remember(preferences.proPaletteId) {
                    AppColorPalette.byId(preferences.proPaletteId)
                }
                val modeName = if (preferences.themeMode == ThemeMode.LIGHT) "Day Light" else "Dim Night"
                val paletteName = activePalette.title
                SettingsAccordionHeader(
                    icon = Icons.Rounded.Palette,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBg = smile.mutedPill,
                    title = "Appearance & Home Screen",
                    subtitle = "$modeName • $paletteName • Icon & Widgets",
                    expanded = expandedGroup == "appearance",
                    onToggle = { expandedGroup = if (expandedGroup == "appearance") null else "appearance" },
                    testTag = "settings_accordion_appearance",
                )
                AnimatedVisibility(
                    visible = expandedGroup == "appearance",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                    SettingsSectionCard(title = "Appearance") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeOptionChip(
                            label = "Day Light",
                            icon = Icons.Rounded.LightMode,
                            selected = preferences.themeMode == ThemeMode.LIGHT,
                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_light_chip"),
                        )
                        ThemeOptionChip(
                            label = "Dim Night",
                            icon = Icons.Rounded.DarkMode,
                            selected = preferences.themeMode == ThemeMode.DIM_NIGHT,
                            onClick = { onSetThemeMode(ThemeMode.DIM_NIGHT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_night_chip"),
                        )
                        ThemeOptionChip(
                            label = "System",
                            icon = Icons.Rounded.Bedtime,
                            selected = preferences.themeMode == ThemeMode.SYSTEM,
                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "App Accent Theme",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isPro) smile.mutedPill else smile.amberSoft,
                        ) {
                            Text(
                                text = if (isPro) "PRO UNLOCKED" else "PRO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = if (isPro) MaterialTheme.colorScheme.primary else smile.amberIcon,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppColorPalette.entries.forEach { palette ->
                            val selected = activePalette == palette
                            val locked = !isPro && palette != AppColorPalette.OCEAN_BLUE
                            val swatchColor = if (smile.isNight) Color(palette.darkPrimaryHex) else Color(palette.lightPrimaryHex)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) smile.mutedPill else smile.mutedPill,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else smile.divider,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        if (locked) {
                                            onOpenSubscription()
                                        } else {
                                            onSelectProPalette(palette.id)
                                        }
                                    }
                                    .testTag("palette_chip_${palette.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        } else if (locked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = palette.title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    // Dynamic App Icon Switcher (Telegram-style)
                    HorizontalDivider(
                        color = smile.divider,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    val resolvedAppIcon = activeAppIcon ?: remember(context) {
                        AppIconManager.getActiveIcon(context)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = smile.mutedPill,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenAppIcons)
                            .testTag("settings_app_icon_row"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(id = resolvedAppIcon.previewRes),
                                contentDescription = "${resolvedAppIcon.title} app icon",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "App Icon",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (!isPro) {
                                        Surface(shape = RoundedCornerShape(50), color = smile.amberSoft) {
                                            Text(
                                                text = "PRO",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                ),
                                                color = smile.amberIcon,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Current: ${resolvedAppIcon.title} · Tap to customize",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open App Icon picker",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                    // Pro Home Screen Widgets (Prayer & Adhan + Quick Sleep & Alarm)
                    SettingsSectionCard(title = "Home Screen Widgets") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(smile.mutedPill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Glanceable Android Widgets",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!isPro) {
                                    Surface(shape = RoundedCornerShape(50), color = smile.amberSoft) {
                                        Text(
                                            text = "PRO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                            ),
                                            color = smile.amberIcon,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Pin live Prayer times and one-tap Sleep & Alarm controls to your Android home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = smile.divider)
                    Spacer(Modifier.height(10.dp))

                    WidgetPinRow(
                        icon = Icons.Rounded.NightsStay,
                        title = "Prayer & Adhan Widget",
                        subtitle = "Shows current & next salah countdown",
                        isPro = isPro,
                        iconBg = smile.successSoft,
                        iconTint = smile.successIcon,
                        onAction = {
                            if (!isPro) {
                                onOpenSubscription()
                            } else {
                                val pinned = WidgetSyncHelper.requestPinWidget(context, PrayerAdhanWidgetProvider::class.java)
                                if (pinned) {
                                    onVersionTapHint("Confirm adding Prayer & Adhan widget on your home screen.")
                                } else {
                                    onVersionTapHint("Long-press your Home Screen → Widgets → Smilesleep → Prayer & Adhan.")
                                }
                            }
                        },
                        testTag = "pin_prayer_widget_button",
                    )

                    Spacer(Modifier.height(10.dp))

                    WidgetPinRow(
                        icon = Icons.Rounded.Bedtime,
                        title = "Quick Sleep & Alarm Widget",
                        subtitle = "Shows next wake alarm & 1-tap sleep launch",
                        isPro = isPro,
                        iconBg = smile.mutedPill,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onAction = {
                            if (!isPro) {
                                onOpenSubscription()
                            } else {
                                val pinned = WidgetSyncHelper.requestPinWidget(context, SmilesleepQuickWidgetProvider::class.java)
                                if (pinned) {
                                    onVersionTapHint("Confirm adding Quick Sleep widget on your home screen.")
                                } else {
                                    onVersionTapHint("Long-press your Home Screen → Widgets → Smilesleep → Quick Sleep.")
                                }
                            }
                        },
                        testTag = "pin_sleep_widget_button",
                    )
                }
                    }
                }
            }

            // 4. Daily Sleep, Fajr & Audio Defaults Accordion
            item {
                val bedtimeStr = if (preferences.bedtimeReminderEnabled) {
                    "Bedtime ${FormatUtils.formatAlarmTime(preferences.bedtimeHour, preferences.bedtimeMinute)}"
                } else "Bedtime off"
                SettingsAccordionHeader(
                    icon = Icons.Rounded.Bedtime,
                    iconTint = smile.infoBadge,
                    iconBg = smile.infoBg,
                    title = "Daily Sleep, Fajr & Audio Defaults",
                    subtitle = "$bedtimeStr • Timer ${preferences.defaultTimerMinutes}m • Fade ${preferences.defaultFadeOutSeconds}s",
                    expanded = expandedGroup == "reminders",
                    onToggle = { expandedGroup = if (expandedGroup == "reminders") null else "reminders" },
                    testTag = "settings_accordion_reminders",
                )
                AnimatedVisibility(
                    visible = expandedGroup == "reminders",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                    SettingsSectionCard(title = "Daily Sleep & Fajr Reminders") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(smile.infoBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = smile.infoBadge,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bedtime Reminder", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Daily at ${FormatUtils.formatAlarmTime(preferences.bedtimeHour, preferences.bedtimeMinute)} (local time)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.bedtimeReminderEnabled,
                            onCheckedChange = onSetBedtimeReminderEnabled,
                            modifier = Modifier.testTag("settings_bedtime_switch"),
                        )
                    }
                    if (preferences.bedtimeReminderEnabled) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(21 to 30, 22 to 0, 22 to 30, 23 to 0).forEach { (h, m) ->
                                val label = FormatUtils.formatAlarmTime(h, m).removePrefix("0")
                                FilterChip(
                                    selected = preferences.bedtimeHour == h && preferences.bedtimeMinute == m,
                                    onClick = { onSetBedtimeTime(h, m) },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(smile.amberSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbTwilight,
                                contentDescription = null,
                                tint = smile.amberIcon,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fajr Wake-Up Reminder", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Local Fajr: ${FormatUtils.formatAlarmTime(nextFajr.hour, nextFajr.minute)} (${nextFajr.cityHint})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.fajrReminderEnabled,
                            onCheckedChange = onSetFajrReminderEnabled,
                            modifier = Modifier.testTag("settings_fajr_switch"),
                        )
                    }
                    }
                    // Sleep Timer & Playback Defaults
                    SettingsSectionCard(title = "Sleep Timer & Audio Defaults") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Default timer length", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(15, 30, 45, 60, 90).forEach { min ->
                                FilterChip(
                                    selected = preferences.defaultTimerMinutes == min,
                                    onClick = { onSetDefaultTimerMinutes(min) },
                                    label = {
                                        Text(
                                            text = "${min}m",
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Fade-out duration: ${preferences.defaultFadeOutSeconds}s",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Slider(
                            value = preferences.defaultFadeOutSeconds.toFloat(),
                            onValueChange = { onSetDefaultFadeOutSeconds(it.toInt()) },
                            valueRange = 10f..180f,
                        )
                        HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pause on calls", style = MaterialTheme.typography.titleSmall)
                                Text("Automatically respect Android audio focus", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = preferences.pauseOnCall, onCheckedChange = onSetPauseOnCall)
                        }
                    }
                    }
                }
            }

            // 5. Permissions & Offline Storage Accordion
            item {
                val grantedCount = listOf(
                    permissions.notificationsGranted,
                    permissions.audioLibraryGranted,
                    permissions.exactAlarmGranted,
                    permissions.batteryUnrestricted,
                ).count { it }
                SettingsAccordionHeader(
                    icon = Icons.Rounded.Notifications,
                    iconTint = smile.amberIcon,
                    iconBg = smile.amberSoft,
                    title = "Permissions & Offline Storage",
                    subtitle = "$grantedCount/4 granted • ${FormatUtils.formatBytes(downloadedBytes)} offline",
                    expanded = expandedGroup == "permissions",
                    onToggle = { expandedGroup = if (expandedGroup == "permissions") null else "permissions" },
                    testTag = "settings_accordion_permissions",
                )
                AnimatedVisibility(
                    visible = expandedGroup == "permissions",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                    SettingsSectionCard(title = "Permissions & Background Reliability") {
                    PermissionRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Notifications & Controls",
                        subtitle = "Lock-screen play/pause & alarm alerts",
                        granted = permissions.notificationsGranted,
                        onEnable = onRequestNotifications,
                    )
                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 8.dp))
                    PermissionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Device Audio Library",
                        subtitle = "Show and search songs stored on your phone",
                        granted = permissions.audioLibraryGranted,
                        onEnable = onRequestAudio,
                    )
                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 8.dp))
                    PermissionRow(
                        icon = Icons.Rounded.Alarm,
                        title = "Exact Wake-Up Alarms",
                        subtitle = "Ring precisely at your chosen wake time",
                        granted = permissions.exactAlarmGranted,
                        onEnable = onRequestExactAlarm,
                    )
                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 8.dp))
                    PermissionRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Unrestricted Battery",
                        subtitle = "Prevents phone from stopping audio overnight",
                        granted = permissions.batteryUnrestricted,
                        onEnable = onRequestBattery,
                    )
                }
                    // Downloads Storage Manager
                    SettingsSectionCard(title = "Offline Downloads Storage") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = FormatUtils.formatBytes(downloadedBytes),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Used by downloaded direct audio links",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { showClearConfirm = true },
                            enabled = downloadedBytes > 0L,
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear")
                        }
                    }
                }
                    }
                }
            }

            // 6. Smile Claw AI Models (Offline & Online) Accordion
            item {
                val installedCount = clawModelStatuses.count { it.isInstalled }
                val activeLabel = clawModelStatuses.firstOrNull { it.variant.id == clawActiveModelId }?.variant?.fileName
                    ?: "No model selected"
                val offlineAiSummary = when {
                    clawProviderMode == SmileClawProviderMode.OPENROUTER && clawOpenRouterKeyInfo.hasKey ->
                        "Online • ${clawOpenRouterModelId.substringAfter('/')}"
                    clawEngineState is EngineState.Ready -> "Offline Ready • ${(clawEngineState as EngineState.Ready).modelName}"
                    clawEngineState is EngineState.Loading -> "Loading ${(clawEngineState as EngineState.Loading).modelName}..."
                    clawEngineState is EngineState.Error -> "Load issue • Tap to manage or retry"
                    installedCount > 0 -> "$installedCount offline installed • $activeLabel"
                    else -> "Offline LFM2.5/LFM3 or OpenRouter online"
                }
                val ggufPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    if (uri != null) {
                        onClawImportLocalGguf(uri)
                    }
                }
                var apiKeyDraft by remember { mutableStateOf("") }
                var showApiKey by remember { mutableStateOf(false) }

                SettingsAccordionHeader(
                    icon = Icons.Rounded.Memory,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBg = smile.mutedPill,
                    title = "Smile Offline Assistant Models",
                    subtitle = offlineAiSummary,
                    expanded = expandedGroup == "offline_ai",
                    onToggle = { expandedGroup = if (expandedGroup == "offline_ai") null else "offline_ai" },
                    testTag = "settings_accordion_offline_ai",
                )
                AnimatedVisibility(
                    visible = expandedGroup == "offline_ai",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SettingsSectionCard(title = "OpenRouter Online AI (Free & Paid Models)") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (clawOpenRouterKeyInfo.hasKey) {
                                                "Connected (${clawOpenRouterKeyInfo.maskedKey})"
                                            } else {
                                                "Connect OpenRouter API Key"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (clawOpenRouterKeyInfo.hasKey) {
                                                buildString {
                                                    append(if (clawOpenRouterKeyInfo.isVerified) "Verified" else "Saved")
                                                    append(
                                                        if (clawOpenRouterKeyInfo.syncedToAccount) {
                                                            " • Synced to Google account"
                                                        } else {
                                                            " • Encrypted on device"
                                                        },
                                                    )
                                                    clawOpenRouterKeyInfo.limitRemainingText?.takeIf { it.isNotBlank() }?.let {
                                                        append(" • $it")
                                                    }
                                                }
                                            } else {
                                                "Access free online models like liquid/lfm-3-1.7b:free directly in Smile Offline Assistant."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (clawOpenRouterKeyInfo.hasKey) smile.successIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (clawOpenRouterKeyInfo.hasKey) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = smile.successSoft,
                                        ) {
                                            Text(
                                                text = "READY",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = smile.successIcon,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = smile.mutedPill.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "How to get your free OpenRouter API key:",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "1. Tap \"Get Free API Key\" below and sign in to OpenRouter.\n2. Tap \"Create Key\", name it Smile Offline Assistant, and copy it (starts with sk-or-).\n3. Paste it below and tap \"Verify & Save Key\". Your key is encrypted on your device and saved privately to your account only.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://openrouter.ai/keys"))
                                            context.startActivity(openIntent)
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_get_openrouter_key_button"),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Get Free API Key (openrouter.ai/keys)", fontWeight = FontWeight.Bold)
                                }

                                OutlinedTextField(
                                    value = apiKeyDraft,
                                    onValueChange = { apiKeyDraft = it },
                                    label = { Text("OpenRouter API Key") },
                                    placeholder = { Text("sk-or-v1-...") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { showApiKey = !showApiKey }) {
                                            Icon(
                                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                                            )
                                        }
                                    },
                                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_openrouter_key_input"),
                                )

                                if (!clawKeyError.isNullOrBlank()) {
                                    Text(
                                        text = clawKeyError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = smile.coralIcon,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            onClawVerifyAndSaveKey(apiKeyDraft) { ok ->
                                                if (ok) {
                                                    apiKeyDraft = ""
                                                    showApiKey = false
                                                }
                                            }
                                        },
                                        enabled = !clawIsVerifyingKey && apiKeyDraft.isNotBlank(),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_verify_openrouter_key_button"),
                                    ) {
                                        if (clawIsVerifyingKey) {
                                            androidx.compose.material3.CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Checking...")
                                        } else {
                                            Text("Verify & Save Key", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (clawOpenRouterKeyInfo.hasKey) {
                                        OutlinedButton(
                                            onClick = onClawClearOpenRouterKey,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("settings_remove_openrouter_key_button"),
                                        ) {
                                            Text("Remove", color = smile.coralIcon)
                                        }
                                    }
                                }

                                if (clawOpenRouterKeyInfo.hasKey) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val isOnline = clawProviderMode == SmileClawProviderMode.OPENROUTER
                                        OutlinedButton(
                                            onClick = { onClawSetProviderMode(SmileClawProviderMode.OPENROUTER) },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(
                                                if (isOnline) 1.6.dp else 1.dp,
                                                if (isOnline) MaterialTheme.colorScheme.primary else smile.divider,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("settings_use_online_mode_button"),
                                        ) {
                                            Text(
                                                text = if (isOnline) "Online Active" else "Use Online",
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onClawSetProviderMode(SmileClawProviderMode.OFFLINE) },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(
                                                if (!isOnline) 1.6.dp else 1.dp,
                                                if (!isOnline) MaterialTheme.colorScheme.primary else smile.divider,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("settings_use_offline_mode_button"),
                                        ) {
                                            Text(
                                                text = if (!isOnline) "Offline Active" else "Use Offline",
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Selected online model: $clawOpenRouterModelId",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        SettingsSectionCard(title = "Local GGUF Engine & Import") {
                            val activeStatus = clawModelStatuses.firstOrNull { it.variant.id == clawActiveModelId }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (clawEngineState) {
                                            is EngineState.Ready -> clawEngineState.modelName
                                            is EngineState.Loading -> "Loading ${clawEngineState.modelName}..."
                                            is EngineState.Error -> clawEngineState.modelName
                                            EngineState.Unloaded -> activeStatus?.variant?.fileName ?: "No Offline Model Loaded"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = when (clawEngineState) {
                                            is EngineState.Ready -> "Engine loaded in memory and ready offline"
                                            is EngineState.Loading -> "Initializing native GGUF weights..."
                                            is EngineState.Error -> clawEngineState.message
                                            EngineState.Unloaded -> "Download LiquidAI LFM3-1.7B below or import a local .gguf file"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (clawEngineState is EngineState.Error) {
                                            smile.coralIcon
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when (clawEngineState) {
                                        is EngineState.Ready -> smile.successSoft
                                        is EngineState.Loading -> smile.mutedPill
                                        is EngineState.Error -> smile.coralSoft
                                        EngineState.Unloaded -> smile.mutedPill
                                    },
                                ) {
                                    Text(
                                        text = when (clawEngineState) {
                                            is EngineState.Ready -> "READY"
                                            is EngineState.Loading -> "LOADING"
                                            is EngineState.Error -> "ERROR"
                                            EngineState.Unloaded -> "IDLE"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = when (clawEngineState) {
                                            is EngineState.Ready -> smile.successIcon
                                            is EngineState.Loading -> MaterialTheme.colorScheme.primary
                                            is EngineState.Error -> smile.coralIcon
                                            EngineState.Unloaded -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            if (clawEngineState is EngineState.Error && activeStatus != null && activeStatus.isInstalled) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onClawSelectOrDownload(activeStatus.variant) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_retry_load_model_button"),
                                ) {
                                    Text("Retry Loading Model", fontWeight = FontWeight.Bold)
                                }
                            }

                            when (val dl = clawDownloadState) {
                                is ModelDownloadState.Downloading -> {
                                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "Downloading ${dl.fileName}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "${dl.percent}%",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { dl.progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50)),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "${formatByteSize(dl.bytesDownloaded)} / ${formatByteSize(dl.totalBytes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                TextButton(onClick = onClawPauseDownload) {
                                                    Icon(Icons.Rounded.Pause, contentDescription = "Pause download", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Pause")
                                                }
                                                TextButton(onClick = onClawCancelDownload) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Cancel", color = smile.coralIcon)
                                                }
                                            }
                                        }
                                    }
                                }

                                is ModelDownloadState.Paused -> {
                                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (dl.waitingForNetwork) {
                                                "Paused (waiting for network) • ${dl.fileName} (${dl.percent}%)"
                                            } else {
                                                "Paused • ${dl.fileName} (${dl.percent}%)"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                        LinearProgressIndicator(
                                            progress = { dl.progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50)),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                        ) {
                                            TextButton(onClick = onClawCancelDownload) {
                                                Text("Cancel", color = smile.coralIcon)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = onClawResumeDownload,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Resume (${dl.percent}%)")
                                            }
                                        }
                                    }
                                }

                                is ModelDownloadState.Error -> {
                                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Download failed (${dl.fileName}): ${dl.message}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = smile.coralIcon,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                        ) {
                                            TextButton(onClick = onClawCancelDownload) {
                                                Text("Dismiss")
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = onClawResumeDownload,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("Retry Download")
                                            }
                                        }
                                    }
                                }

                                else -> Unit
                            }

                            HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 12.dp))

                            androidx.compose.material3.OutlinedButton(
                                onClick = { ggufPickerLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                                enabled = !clawIsImporting,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_import_gguf_button"),
                            ) {
                                if (clawIsImporting) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Importing .gguf model...", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Import Local .gguf File", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (clawModelStatuses.isNotEmpty()) {
                            SettingsSectionCard(title = "Offline GGUF Models (LFM2.5-1.2B & LFM3-1.7B)") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    clawModelStatuses.forEach { status ->
                                        val variant = status.variant
                                        val isActive = variant.id == clawActiveModelId && status.isInstalled
                                        val isDownloadingThis = clawDownloadState is ModelDownloadState.Downloading &&
                                            clawDownloadState.modelId == variant.id
                                        val isPausedThis = clawDownloadState is ModelDownloadState.Paused &&
                                            clawDownloadState.modelId == variant.id
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isActive) smile.mutedPill else smile.mutedPill.copy(alpha = 0.65f),
                                            border = BorderStroke(
                                                width = if (isActive) 1.4.dp else 1.dp,
                                                color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else smile.divider,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    when {
                                                        isDownloadingThis -> onClawPauseDownload()
                                                        isPausedThis -> onClawResumeDownload()
                                                        else -> onClawSelectOrDownload(variant)
                                                    }
                                                }
                                                .testTag("settings_claw_model_${variant.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Text(
                                                        text = variant.displayLabel,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        itemVerticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = if (status.isInstalled) {
                                                                formatByteSize(status.actualSizeBytes)
                                                            } else {
                                                                variant.sizeLabel
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        if (variant.isLighter) {
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = smile.successSoft,
                                                            ) {
                                                                Text(
                                                                    text = "Lighter",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                                    color = smile.successIcon,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                        if (variant.isRecommended) {
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = smile.mutedPill,
                                                            ) {
                                                                Text(
                                                                    text = "Recommended",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                        if (variant.isMemoryTight) {
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = smile.coralSoft,
                                                            ) {
                                                                Text(
                                                                    text = "Memory tight",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                                    color = smile.coralIcon,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                        if (variant.isImported) {
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = smile.amberSoft,
                                                            ) {
                                                                Text(
                                                                    text = "Imported",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                                    color = smile.amberIcon,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                        if (isActive) {
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = smile.successSoft,
                                                            ) {
                                                                Text(
                                                                    text = "Active",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                                    color = smile.successIcon,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (status.isInstalled) {
                                                    if (!isActive) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier
                                                                .height(48.dp)
                                                                .clip(RoundedCornerShape(50))
                                                                .clickable { onClawSelectOrDownload(variant) },
                                                        ) {
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                            ) {
                                                                Text(
                                                                    text = "Use",
                                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                    color = Color.White,
                                                                )
                                                            }
                                                        }
                                                    }
                                                    IconButton(onClick = { onClawDeleteModel(variant) }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Delete ${variant.fileName}",
                                                            tint = smile.coralIcon,
                                                        )
                                                    }
                                                } else if (isDownloadingThis) {
                                                    IconButton(onClick = onClawPauseDownload) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Pause,
                                                            contentDescription = "Pause download",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                } else if (isPausedThis) {
                                                    IconButton(onClick = onClawResumeDownload) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PlayArrow,
                                                            contentDescription = "Resume download",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                } else {
                                                    IconButton(onClick = { onClawSelectOrDownload(variant) }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Download,
                                                            contentDescription = "Download ${variant.fileName}",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Found a Bug? Report Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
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
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Found a Bug?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Send a problem report with priority, picture & solution",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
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
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_creator_ismail),
                            contentDescription = "Ismail Mohammed portrait",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(smile.mutedPill),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Credits & Creator",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Created by Ismail Mohammed • Smilesleep v1.0",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Tap for story, portfolio & contact",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open credits",
                            tint = MaterialTheme.colorScheme.primary,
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
                        highlightUpdate -> smile.mutedPill
                        else -> smile.cardSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isReady -> smile.successIcon.copy(alpha = 0.4f)
                            highlightUpdate -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else -> smile.divider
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
                                        highlightUpdate -> MaterialTheme.colorScheme.primary
                                        else -> smile.mutedPill
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Check for updates",
                                tint = if (highlightUpdate) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = when {
                                    isReady -> "Tap to complete installing Smilesleep"
                                    isDownloading -> "Tap to view live download progress"
                                    hasUpdateAvailable -> "Tap to review what's new & update"
                                    else -> "Installed: $installedDisplay • Tap to check"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                isReady -> smile.successIcon
                                hasUpdateAvailable -> MaterialTheme.colorScheme.primary
                                else -> smile.mutedPill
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
                                color = if (highlightUpdate && !isDownloading) Color.White else MaterialTheme.colorScheme.onSurface,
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
                        color = smile.mutedPill,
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Offline Downloads?") },
            text = { Text("This deletes all downloaded direct audio files (${FormatUtils.formatBytes(downloadedBytes)}). Your phone's original music files and YouTube bookmarks are not affected.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearDownloads()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Clear Downloads") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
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
private fun SettingsAccordionHeader(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    val mono = rememberMonoPalette()
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "accordion_arrow")
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (expanded) mono.pill else mono.card,
        border = BorderStroke(
            width = if (expanded) 1.4.dp else 1.dp,
            color = if (expanded) mono.ink else mono.divider,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle)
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
                    .background(if (expanded) mono.accentBg else mono.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (expanded) mono.accentFg else mono.ink,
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
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = if (expanded) mono.ink else mono.muted,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(rotation),
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val mono = rememberMonoPalette()
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = mono.muted,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = rememberMonoPalette()
    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) mono.accentBg else mono.pill,
        border = BorderStroke(
            width = if (selected) 0.dp else 1.dp,
            color = if (selected) Color.Transparent else mono.divider,
        ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) mono.accentFg else mono.muted,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) mono.accentFg else mono.muted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onEnable: () -> Unit,
) {
    val smile = SmileTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (granted) smile.successSoft else smile.coralSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) smile.successIcon else smile.coralIcon,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = smile.successIcon,
                modifier = Modifier.size(22.dp),
            )
        } else {
            TextButton(onClick = onEnable) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Enable", color = smile.coralIcon, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WidgetPinRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isPro: Boolean,
    iconBg: Color,
    iconTint: Color,
    onAction: () -> Unit,
    testTag: String,
) {
    val mono = rememberMonoPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(mono.pill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = mono.ink,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = mono.ink,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = mono.muted,
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isPro) mono.accentBg else mono.pill,
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .clickable { onAction() }
                .testTag(testTag),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (!isPro) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = if (isPro) "Add Widget" else "Pro",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isPro) mono.accentFg else mono.ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun PreSleepRoutineTaskRow(
    task: PreSleepTask,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val importanceTint = when (task.importance) {
        "Essential" -> Color(0xFFDC2626)
        "High" -> smile.amberIcon
        "Low" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> primary
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = smile.mutedPill.copy(alpha = 0.55f),
        border = BorderStroke(0.8.dp, smile.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreSleepTaskCoverThumb(source = task.coverImageSource)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = importanceTint.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = task.importance,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = importanceTint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
                val meta = buildList {
                    if (task.timeTakenText.isNotBlank()) add(task.timeTakenText)
                    if (task.scheduledTimeText.isNotBlank()) add(task.scheduledTimeText)
                }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit task", tint = primary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = smile.coralIcon)
            }
        }
    }
}

@Composable
private fun PreSleepTaskCoverThumb(source: String?) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val decodedBmp = remember(source) {
        if (source?.startsWith("data:image/") == true) {
            runCatching {
                val b64 = source.substringAfter("base64,", "")
                val raw = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(raw, 0, raw.size)
            }.getOrNull()
        } else null
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(smile.mutedPill),
        contentAlignment = Alignment.Center,
    ) {
        when {
            decodedBmp != null -> androidx.compose.foundation.Image(
                bitmap = decodedBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            source?.startsWith("https://") == true -> AsyncImage(
                model = source,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            else -> Icon(
                imageVector = Icons.Rounded.SelfImprovement,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PreSleepTaskEditorDialog(
    initial: PreSleepTask?,
    onSave: (PreSleepTask) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var coverSource by remember(initial) { mutableStateOf(initial?.coverImageSource.orEmpty()) }
    var timeTakenText by remember(initial) { mutableStateOf(initial?.timeTakenText ?: "10 min") }
    var scheduledTime by remember(initial) { mutableStateOf(initial?.scheduledTimeText ?: "") }
    var importance by remember(initial) { mutableStateOf(initial?.importance ?: "Normal") }
    val importanceOptions = listOf("Essential", "High", "Normal", "Low")

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = compressCoverUriToDataUri(context, uri)
                if (compressed != null) {
                    coverSource = compressed
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = smile.cardSurface,
        title = {
            Text(
                text = if (initial == null) "New Pre-Sleep Task" else "Edit Pre-Sleep Task",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Task Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(240) },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PreSleepTaskCoverThumb(source = coverSource.ifBlank { null })
                    OutlinedTextField(
                        value = if (coverSource.startsWith("data:image/")) "Uploaded image ready" else coverSource,
                        onValueChange = { next ->
                            if (!coverSource.startsWith("data:image/") || next.isBlank()) {
                                coverSource = next.take(500)
                            }
                        },
                        label = { Text("Cover URL or upload") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Pick task photo", tint = primary)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = timeTakenText,
                        onValueChange = { timeTakenText = it.take(30) },
                        label = { Text("Duration (e.g. 10 min)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = scheduledTime,
                        onValueChange = { scheduledTime = it.take(30) },
                        label = { Text("Time (e.g. 9:30 PM)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.1f),
                    )
                }
                Text(
                    text = "Importance",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    importanceOptions.forEach { level ->
                        val selected = importance == level
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) primary else smile.mutedPill,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { importance = level },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = level,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    onSave(
                        PreSleepTask(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            description = description.trim(),
                            coverImageSource = coverSource.trim(),
                            timeTakenText = timeTakenText.trim(),
                            scheduledTimeText = scheduledTime.trim(),
                            importance = importance,
                            createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                        ),
                    )
                },
                shape = RoundedCornerShape(50),
            ) {
                Text("Save Task", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private suspend fun compressCoverUriToDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxOrig / sample > 400) sample *= 2
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        val ratio = 192f / maxOf(raw.width, raw.height).coerceAtLeast(1)
        val thumb = if (ratio < 1f) {
            Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt().coerceAtLeast(1), (raw.height * ratio).toInt().coerceAtLeast(1), true)
        } else raw
        val baos = ByteArrayOutputStream()
        thumb.compress(Bitmap.CompressFormat.JPEG, 76, baos)
        "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}


