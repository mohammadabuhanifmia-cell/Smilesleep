package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.FREE_AI_CREDITS
import com.example.data.FREE_MAX_ALARMS
import com.example.data.PreSleepTask
import com.example.data.UserEntitlement
import com.example.data.UserPreferences
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.MonoPalette
import com.example.ui.components.ProSvgBadge
import com.example.ui.components.SmilesleepCardSvgIcon
import com.example.ui.components.monoFilterChipColors
import com.example.ui.components.monoSliderColors
import com.example.ui.components.monoSwitchColors
import com.example.ui.components.monoTextFieldColors
import com.example.ui.components.rememberMonoPalette
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.AppIconManager
import com.example.util.AppIconOption
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary
import com.example.util.PrayerTimeCalculator
import com.example.widget.PrayerAdhanWidgetProvider
import com.example.widget.SmilesleepQuickWidgetProvider
import com.example.widget.WidgetSyncHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

@Composable
internal fun SettingsAccountSheetContent(
    userDisplayName: String?,
    userEmail: String?,
    userAvatarBase64: String?,
    userPhotoUrl: String?,
    isSignedIn: Boolean,
    isAdminUser: Boolean,
    isSigningIn: Boolean,
    isSigningOut: Boolean,
    entitlement: UserEntitlement,
    preSleepTasks: List<PreSleepTask>,
    onSignInClick: () -> Unit,
    onSignOut: () -> Unit,
    onOpenPaymentMethods: () -> Unit,
    onEditPreSleepTask: (PreSleepTask?) -> Unit,
    onDeletePreSleepTask: (String) -> Unit,
) {
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors
    val settingsCtx = LocalContext.current
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var isNetworkPoor by remember { mutableStateOf(false) }

    SettingsSectionCard(title = "Account") {
        if (!isSignedIn) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(mono.pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = mono.ink,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Guest Mode",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Sign in to unlock extra sleep audio & live Nightly stories.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSignInClick,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, mono.divider),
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
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = mono.ink,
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
                    ArenaAvatar(
                        displayName = userDisplayName?.takeIf { it.isNotBlank() } ?: "Smilesleep",
                        avatarBase64 = userAvatarBase64,
                        avatarUrl = userPhotoUrl,
                        isPro = entitlement.isProActive(),
                        size = 48.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Smilesleep Listener",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entitlement.isProActive()) {
                                ProSvgBadge(height = 18.dp)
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
                            color = mono.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val cm = settingsCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                        val net = cm?.activeNetwork
                        val caps = net?.let { cm.getNetworkCapabilities(it) }
                        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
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
                    AlertDialog(
                        onDismissRequest = { if (!isSigningOut) showSignOutConfirm = false },
                        containerColor = mono.card,
                        title = {
                            Text(
                                text = if (isSigningOut) "Signing Out…" else "Sign Out?",
                                fontWeight = FontWeight.Bold,
                                color = mono.ink,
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
                                    CircularProgressIndicator(
                                        color = smile.coralIcon,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Text(
                                        text = "Clearing your session safely on this device…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mono.muted,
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
                                        color = mono.muted,
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            if (!isSigningOut) {
                                Button(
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
                                TextButton(
                                    onClick = { showSignOutConfirm = false },
                                    colors = ButtonDefaults.textButtonColors(contentColor = mono.ink),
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
        HorizontalDivider(color = mono.divider)
        Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = mono.pill,
            border = BorderStroke(1.dp, mono.divider),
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
                        .background(mono.card),
                    contentAlignment = Alignment.Center,
                ) {
                    SmilesleepCardSvgIcon(size = 24.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Payment Methods",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = "Smilesleep Credit Card & Sperx wallet",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Payment Methods",
                    tint = mono.muted,
                )
            }
        }
    }

    SettingsSectionCard(title = "Personal Details & Pre-Sleep Routine") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Add custom wind-down steps to check off inside Sleep Mode (starts blank until you add your routine).",
                style = MaterialTheme.typography.bodySmall,
                color = mono.muted,
            )
            if (preSleepTasks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = mono.pill,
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
                            tint = mono.ink,
                        )
                        Text(
                            text = "No pre-sleep tasks added yet.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = mono.muted,
                        )
                    }
                }
            } else {
                preSleepTasks.forEach { task ->
                    PreSleepRoutineTaskRow(
                        task = task,
                        onEdit = { onEditPreSleepTask(task) },
                        onDelete = { onDeletePreSleepTask(task.id) },
                    )
                }
            }
            Button(
                onClick = { onEditPreSleepTask(null) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                ),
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

@Composable
internal fun SettingsSubscriptionSheetContent(
    isSignedIn: Boolean,
    isPro: Boolean,
    entitlement: UserEntitlement,
    entitlementLoading: Boolean,
    onSignInClick: () -> Unit,
    onOpenSubscription: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isPro) mono.pill else mono.card,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPro) mono.ink.copy(alpha = 0.35f) else mono.divider,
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
                            !isSignedIn -> mono.pill
                            isPro -> mono.accentBg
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
                        !isSignedIn -> mono.muted
                        isPro -> mono.accentFg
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
                        color = mono.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isSignedIn) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                        ) {
                            Text(
                                text = "GUEST",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                ),
                                color = mono.muted,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    } else if (isPro) {
                        ProSvgBadge(height = 18.dp)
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
                    color = mono.muted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        !isSignedIn -> "Tap to sign in with Google"
                        isPro -> "Tap to manage plan, buy +100 AI credits, or report an issue"
                        else -> "Watch 5 ads to unlock 1 Month Pro"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open subscription",
                tint = mono.ink,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsAppearanceSheetContent(
    preferences: UserPreferences,
    isPro: Boolean,
    activePalette: AppColorPalette,
    activeAppIcon: AppIconOption?,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSelectProPalette: (String) -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAppIcons: () -> Unit,
    onVersionTapHint: (String) -> Unit,
) {
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors
    val context = LocalContext.current

    SettingsSectionCard(title = "Appearance") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsThemeChip(
                label = "Day Light",
                icon = Icons.Rounded.LightMode,
                selected = preferences.themeMode == ThemeMode.LIGHT,
                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_light_chip"),
            )
            SettingsThemeChip(
                label = "Dim Night",
                icon = Icons.Rounded.DarkMode,
                selected = preferences.themeMode == ThemeMode.DIM_NIGHT,
                onClick = { onSetThemeMode(ThemeMode.DIM_NIGHT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_night_chip"),
            )
            SettingsThemeChip(
                label = "System",
                icon = Icons.Rounded.Bedtime,
                selected = preferences.themeMode == ThemeMode.SYSTEM,
                onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f),
            )
        }

        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = mono.ink,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "App Accent Theme",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = mono.ink,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isPro) mono.pill else smile.amberSoft,
            ) {
                Text(
                    text = if (isPro) "PRO UNLOCKED" else "PRO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = if (isPro) mono.ink else smile.amberIcon,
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
                    color = if (selected) mono.accentBg else mono.pill,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) mono.ink else mono.divider,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (locked) onOpenSubscription() else onSelectProPalette(palette.id)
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
                            color = if (selected) mono.accentFg else mono.ink,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 12.dp))

        val resolvedAppIcon = activeAppIcon ?: remember(context) { AppIconManager.getActiveIcon(context) }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = mono.pill,
            border = BorderStroke(1.dp, mono.divider),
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
                            color = mono.ink,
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
                        color = mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open App Icon picker",
                    tint = mono.muted,
                )
            }
        }
    }

    SettingsSectionCard(title = "Home Screen Widgets") {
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
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = mono.ink,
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
                        color = mono.ink,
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
                    color = mono.muted,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = mono.divider)
        Spacer(Modifier.height(10.dp))

        SettingsWidgetPinRow(
            icon = Icons.Rounded.NightsStay,
            title = "Prayer & Adhan Widget",
            subtitle = "Shows current & next salah countdown",
            isPro = isPro,
            onAction = {
                if (!isPro) {
                    onOpenSubscription()
                } else {
                    val pinned = WidgetSyncHelper.requestPinWidget(context, PrayerAdhanWidgetProvider::class.java)
                    onVersionTapHint(
                        if (pinned) "Confirm adding Prayer & Adhan widget on your home screen."
                        else "Long-press your Home Screen → Widgets → Smilesleep → Prayer & Adhan.",
                    )
                }
            },
            testTag = "pin_prayer_widget_button",
        )

        Spacer(Modifier.height(10.dp))

        SettingsWidgetPinRow(
            icon = Icons.Rounded.Bedtime,
            title = "Quick Sleep & Alarm Widget",
            subtitle = "Shows next wake alarm & 1-tap sleep launch",
            isPro = isPro,
            onAction = {
                if (!isPro) {
                    onOpenSubscription()
                } else {
                    val pinned = WidgetSyncHelper.requestPinWidget(context, SmilesleepQuickWidgetProvider::class.java)
                    onVersionTapHint(
                        if (pinned) "Confirm adding Quick Sleep widget on your home screen."
                        else "Long-press your Home Screen → Widgets → Smilesleep → Quick Sleep.",
                    )
                }
            },
            testTag = "pin_sleep_widget_button",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsRemindersSheetContent(
    preferences: UserPreferences,
    nextFajr: com.example.util.FajrTimeResult,
    onSetBedtimeReminderEnabled: (Boolean) -> Unit,
    onSetBedtimeTime: (Int, Int) -> Unit,
    onSetFajrReminderEnabled: (Boolean) -> Unit,
    onSetDefaultTimerMinutes: (Int) -> Unit,
    onSetDefaultFadeOutSeconds: (Int) -> Unit,
    onSetPauseOnCall: (Boolean) -> Unit,
) {
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors
    val switchColors = monoSwitchColors(mono)
    val chipColors = monoFilterChipColors(mono)
    val sliderColors = monoSliderColors(mono)

    SettingsSectionCard(title = "Daily Sleep & Fajr Reminders") {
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
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = mono.ink,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Bedtime Reminder", style = MaterialTheme.typography.titleSmall, color = mono.ink)
                Text(
                    text = "Daily at ${FormatUtils.formatAlarmTime(preferences.bedtimeHour, preferences.bedtimeMinute)} (local time)",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            Switch(
                checked = preferences.bedtimeReminderEnabled,
                onCheckedChange = onSetBedtimeReminderEnabled,
                colors = switchColors,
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
                        colors = chipColors,
                        label = { Text(text = label, maxLines = 1, softWrap = false) },
                    )
                }
            }
        }

        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 10.dp))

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
                Text("Fajr Wake-Up Reminder", style = MaterialTheme.typography.titleSmall, color = mono.ink)
                Text(
                    text = "Local Fajr: ${FormatUtils.formatAlarmTime(nextFajr.hour, nextFajr.minute)} (${nextFajr.cityHint})",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            Switch(
                checked = preferences.fajrReminderEnabled,
                onCheckedChange = onSetFajrReminderEnabled,
                colors = switchColors,
                modifier = Modifier.testTag("settings_fajr_switch"),
            )
        }
    }

    SettingsSectionCard(title = "Sleep Timer & Audio Defaults") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Default timer length", style = MaterialTheme.typography.titleSmall, color = mono.ink)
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
                    colors = chipColors,
                    label = { Text(text = "${min}m", maxLines = 1, softWrap = false) },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Fade-out duration: ${preferences.defaultFadeOutSeconds}s",
            style = MaterialTheme.typography.titleSmall,
            color = mono.ink,
        )
        Slider(
            value = preferences.defaultFadeOutSeconds.toFloat(),
            onValueChange = { onSetDefaultFadeOutSeconds(it.toInt()) },
            valueRange = 10f..180f,
            colors = sliderColors,
        )
        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Pause on calls", style = MaterialTheme.typography.titleSmall, color = mono.ink)
                Text("Automatically respect Android audio focus", style = MaterialTheme.typography.bodySmall, color = mono.muted)
            }
            Switch(
                checked = preferences.pauseOnCall,
                onCheckedChange = onSetPauseOnCall,
                colors = switchColors,
            )
        }
    }
}

@Composable
internal fun SettingsPermissionsSheetContent(
    permissions: PermissionStatusSummary,
    downloadedBytes: Long,
    onRequestNotifications: () -> Unit,
    onRequestAudio: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestBattery: () -> Unit,
    onRequestClearDownloads: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors

    SettingsSectionCard(title = "Permissions & Background Reliability") {
        SettingsPermissionRow(
            icon = Icons.Rounded.Notifications,
            title = "Notifications & Controls",
            subtitle = "Lock-screen play/pause & alarm alerts",
            granted = permissions.notificationsGranted,
            onEnable = onRequestNotifications,
        )
        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 8.dp))
        SettingsPermissionRow(
            icon = Icons.Rounded.FolderOpen,
            title = "Device Audio Library",
            subtitle = "Show and search songs stored on your phone",
            granted = permissions.audioLibraryGranted,
            onEnable = onRequestAudio,
        )
        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 8.dp))
        SettingsPermissionRow(
            icon = Icons.Rounded.Alarm,
            title = "Exact Wake-Up Alarms",
            subtitle = "Ring precisely at your chosen wake time",
            granted = permissions.exactAlarmGranted,
            onEnable = onRequestExactAlarm,
        )
        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 8.dp))
        SettingsPermissionRow(
            icon = Icons.Rounded.BatteryChargingFull,
            title = "Unrestricted Battery",
            subtitle = "Prevents phone from stopping audio overnight",
            granted = permissions.batteryUnrestricted,
            onEnable = onRequestBattery,
        )
    }

    SettingsSectionCard(title = "Offline Downloads Storage") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.formatBytes(downloadedBytes),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                )
                Text(
                    text = "Used by downloaded direct audio links",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            TextButton(
                onClick = onRequestClearDownloads,
                enabled = downloadedBytes > 0L,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = smile.coralIcon,
                    disabledContentColor = mono.muted,
                ),
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Clear", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun SettingsSectionCard(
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
private fun SettingsThemeChip(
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
private fun SettingsPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onEnable: () -> Unit,
) {
    val mono = rememberMonoPalette()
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
            Text(title, style = MaterialTheme.typography.titleSmall, color = mono.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = mono.muted)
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
            TextButton(
                onClick = onEnable,
                colors = ButtonDefaults.textButtonColors(contentColor = smile.coralIcon),
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Enable", color = smile.coralIcon, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsWidgetPinRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isPro: Boolean,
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
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors
    val importanceTint = when (task.importance) {
        "Essential" -> smile.coralIcon
        "High" -> smile.amberIcon
        "Low" -> mono.muted
        else -> mono.ink
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = mono.pill,
        border = BorderStroke(0.8.dp, mono.divider),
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
                        color = mono.ink,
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
                        color = mono.muted,
                        maxLines = 1,
                    )
                }
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit task", tint = mono.ink)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = smile.coralIcon)
            }
        }
    }
}

@Composable
private fun PreSleepTaskCoverThumb(source: String?) {
    val mono = rememberMonoPalette()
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
            .background(mono.card),
        contentAlignment = Alignment.Center,
    ) {
        when {
            decodedBmp != null -> Image(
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
                tint = mono.ink,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
internal fun PreSleepTaskEditorDialog(
    initial: PreSleepTask?,
    onSave: (PreSleepTask) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mono = rememberMonoPalette()
    val fieldColors = monoTextFieldColors(mono)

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
        containerColor = mono.card,
        title = {
            Text(
                text = if (initial == null) "New Pre-Sleep Task" else "Edit Pre-Sleep Task",
                fontWeight = FontWeight.Bold,
                color = mono.ink,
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
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(240) },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    colors = fieldColors,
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
                        colors = fieldColors,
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
                        Icon(Icons.Rounded.Image, contentDescription = "Pick task photo", tint = mono.ink)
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
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = scheduledTime,
                        onValueChange = { scheduledTime = it.take(30) },
                        label = { Text("Time (e.g. 9:30 PM)") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.1f),
                    )
                }
                Text(
                    text = "Importance",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    importanceOptions.forEach { level ->
                        val selected = importance == level
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) mono.accentBg else mono.pill,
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
                                    color = if (selected) mono.accentFg else mono.muted,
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                ),
                shape = RoundedCornerShape(50),
            ) {
                Text("Save Task", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = mono.ink),
            ) { Text("Cancel") }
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
