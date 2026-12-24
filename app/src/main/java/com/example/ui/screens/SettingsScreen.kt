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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary
import com.example.util.PrayerTimeCalculator

import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.example.data.AppColorPalette
import com.example.data.FREE_AI_CREDITS
import com.example.data.FREE_MAX_ALARMS
import com.example.data.PRO_MONTHLY_AI_CREDITS
import com.example.data.UserEntitlement
import com.example.util.AppIconManager
import com.example.util.AppIconOption
import androidx.compose.material.icons.rounded.SystemUpdate
import com.example.update.UpdateDownloadState
import com.example.update.VersionHelper
import com.example.widget.PrayerAdhanWidgetProvider
import com.example.widget.SmilesleepQuickWidgetProvider
import com.example.widget.WidgetSyncHelper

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
    onOpenBugReport: () -> Unit = {},
    onSelectProPalette: (String) -> Unit = {},
    activeAppIcon: AppIconOption? = null,
    onOpenAppIcons: () -> Unit = {},
    onSignInClick: () -> Unit,
    onSignOut: () -> Unit,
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
    onOpenCredits: () -> Unit,
    onOpenAdmin: () -> Unit,
    onVersionTapHint: (String) -> Unit,
    hasUpdateAvailable: Boolean = false,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onOpenNavDrawer: (() -> Unit)? = null,
) {
    val smile = SmileTheme.colors
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    val nextFajr = remember { PrayerTimeCalculator.computeNextFajr() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Appearance, sleep timer defaults & permissions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onOpenNavDrawer != null) {
                        com.example.ui.components.SmilesleepNavButton(onClick = onOpenNavDrawer)
                    }
                }
            }

            // Google Account & Cloud Sync Card
            item {
                SettingsSectionCard(title = "Account") {
                    if (!isSignedIn) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(smile.blueSoft),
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
                                        .background(smile.blueSoft),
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
                            androidx.compose.material3.OutlinedButton(
                                onClick = onSignOut,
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
                        }
                    }
                }
            }

            // Smilesleep Pro Plan & AI Credits Card
            item {
                val isPro = isSignedIn && entitlement.isProActive()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isPro) smile.blueSoft else smile.cardSurface,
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

            // Appearance Card (Light vs Dim Night Mode + Pro Color Palettes)
            item {
                val isPro = entitlement.isProActive()
                val activePalette = remember(preferences.proPaletteId) {
                    AppColorPalette.byId(preferences.proPaletteId)
                }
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
                            color = if (isPro) smile.blueSoft else smile.amberSoft,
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
                                color = if (selected) smile.blueSoft else smile.mutedPill,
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
            }

            // Pro Home Screen Widgets (Prayer & Adhan + Quick Sleep & Alarm)
            item {
                val isPro = entitlement.isProActive()
                SettingsSectionCard(title = "Home Screen Widgets") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(smile.blueSoft),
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
                        iconBg = smile.blueSoft,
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

            // Daily Bedtime (10 PM) & Local Fajr Wake-Up Reminders
            item {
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
            }

            // Permissions & Background Reliability Hub
            item {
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
            }

            // Sleep Timer & Playback Defaults
            item {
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

            // Downloads Storage Manager
            item {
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
                                .background(smile.blueSoft),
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
                        highlightUpdate -> smile.blueSoft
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
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val smile = SmileTheme.colors
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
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
    val smile = SmileTheme.colors
    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) smile.blueSoft else smile.mutedPill,
        border = BorderStroke(
            width = if (selected) 2.dp else 0.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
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
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
    val smile = SmileTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isPro) smile.blueSoft else smile.amberSoft,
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
                        tint = smile.amberIcon,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = if (isPro) "Add Widget" else "Pro",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isPro) MaterialTheme.colorScheme.primary else smile.amberIcon,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

