package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserPreferences
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    permissions: PermissionStatusSummary,
    downloadedBytes: Long,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDefaultTimerMinutes: (Int) -> Unit,
    onSetDefaultFadeOutSeconds: (Int) -> Unit,
    onSetPauseOnCall: (Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestAudio: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestBattery: () -> Unit,
    onClearDownloads: () -> Unit,
    onOpenCredits: () -> Unit,
) {
    val smile = SmileTheme.colors
    var showClearConfirm by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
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
            }

            // Appearance Card (Light matching screenshot vs Dim Night Mode)
            item {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(15, 30, 45, 60, 90).forEach { min ->
                            FilterChip(
                                selected = preferences.defaultTimerMinutes == min,
                                onClick = { onSetDefaultTimerMinutes(min) },
                                label = { Text("${min}m") },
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
