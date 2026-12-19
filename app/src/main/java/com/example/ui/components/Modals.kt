package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stream
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.PlaybackSnapshot
import com.example.data.LoopMode
import com.example.data.UserPreferences
import com.example.data.YouTubeMetadata
import com.example.ui.YouTubeFetchUiState
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerLoopSheet(
    playback: PlaybackSnapshot,
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onStartTimer: (minutes: Int, fadeSec: Int, autoWake: Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    onSelectLoopMode: (LoopMode) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMinutes by remember { mutableIntStateOf(preferences.defaultTimerMinutes) }
    var fadeSeconds by remember { mutableIntStateOf(preferences.defaultFadeOutSeconds) }
    var autoWake by remember { mutableStateOf(preferences.autoWakeAfterTimer) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SmileTheme.colors.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Sleep Timer & Loop",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (playback.isTimerActive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SmileTheme.colors.blueSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Active Countdown", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = FormatUtils.formatTimerCountdown(playback.sleepTimerRemainingMs),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        OutlinedButton(onClick = {
                            onCancelTimer()
                            onDismiss()
                        }) { Text("Cancel Timer") }
                    }
                }
            }

            Text("Repeat / Loop Mode", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LoopMode.entries.forEach { mode ->
                    FilterChip(
                        selected = playback.loopMode == mode,
                        onClick = { onSelectLoopMode(mode) },
                        label = { Text(mode.label) },
                    )
                }
            }

            Text("Stop Playing After", style = MaterialTheme.typography.titleSmall)
            val presets = listOf(15, 30, 45, 60, 90, 120)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.take(3).forEach { m ->
                    FilterChip(
                        selected = selectedMinutes == m,
                        onClick = { selectedMinutes = m },
                        label = { Text("$m min") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.drop(3).forEach { m ->
                    FilterChip(
                        selected = selectedMinutes == m,
                        onClick = { selectedMinutes = m },
                        label = { Text("$m min") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Column {
                Text(
                    text = "Custom length: $selectedMinutes min",
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = selectedMinutes.toFloat(),
                    onValueChange = { selectedMinutes = it.toInt().coerceAtLeast(5) },
                    valueRange = 5f..240f,
                )
            }

            Column {
                Text(
                    text = "Gentle fade-out: ${fadeSeconds}s before stopping",
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = fadeSeconds.toFloat(),
                    onValueChange = { fadeSeconds = it.toInt() },
                    valueRange = 10f..180f,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Set wake alarm when timer ends", style = MaterialTheme.typography.titleSmall)
                    Text("Automatically rings a gentle sunrise chime after $selectedMinutes min.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoWake, onCheckedChange = { autoWake = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onStartTimer(0, fadeSeconds, false)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("Loop ∞")
                }
                Button(
                    onClick = {
                        onStartTimer(selectedMinutes, fadeSeconds, autoWake)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("start_sleep_timer_button"),
                ) {
                    Text("Start $selectedMinutes min")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsSheet(
    permissions: PermissionStatusSummary,
    onDismiss: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestAudio: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestBattery: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val smile = SmileTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Permissions Center", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Grant these permissions so Smilesleep keeps playing with your screen locked and rings alarms on time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            PermissionSheetItem(Icons.Rounded.Notifications, "Notifications", "Media controls & alarm screen", permissions.notificationsGranted, onRequestNotifications)
            PermissionSheetItem(Icons.Rounded.FolderOpen, "Audio Library", "Scan & search songs on device", permissions.audioLibraryGranted, onRequestAudio)
            PermissionSheetItem(Icons.Rounded.Alarm, "Exact Alarms", "Precision wake-up alarm timing", permissions.exactAlarmGranted, onRequestExactAlarm)
            PermissionSheetItem(Icons.Rounded.BatteryChargingFull, "Unrestricted Battery", "Stop OEM sleep killers overnight", permissions.batteryUnrestricted, onRequestBattery)

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(28.dp),
            ) { Text("Done") }
        }
    }
}

@Composable
private fun PermissionSheetItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onEnable: () -> Unit,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (granted) smile.successSoft else smile.alertBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (granted) smile.successIcon else smile.coralIcon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = smile.successIcon)
            } else {
                TextButton(onClick = onEnable) { Text("Enable", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAudioSheet(
    ytState: YouTubeFetchUiState,
    audioPermissionGranted: Boolean,
    onDismiss: () -> Unit,
    onPickFiles: () -> Unit,
    onScanDevice: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onLookupYouTube: (String) -> Unit,
    onSaveYouTube: (YouTubeMetadata, String?) -> Unit,
    onClearYouTube: () -> Unit,
    onStreamDirectUrl: (String, String) -> Unit,
    onDownloadDirectUrl: (String, String, String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val smile = SmileTheme.colors
    var tab by remember { mutableIntStateOf(0) }
    var ytUrl by remember { mutableStateOf("") }
    var optionalAudioUrl by remember { mutableStateOf("") }
    var directUrl by remember { mutableStateOf("") }
    var directTitle by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = {
            onClearYouTube()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Add Music or Audio Link", style = MaterialTheme.typography.headlineMedium)

            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Files") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("YouTube") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Audio URL") })
            }

            when (tab) {
                0 -> {
                    Text(
                        "Pick MP3, M4A, WAV, or OGG files directly from your phone, or scan your entire music library with search.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onPickFiles()
                        },
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose Audio Files")
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            if (audioPermissionGranted) onScanDevice() else onRequestAudioPermission()
                        },
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (audioPermissionGranted) "Scan All Phone Music" else "Allow & Scan Phone Music")
                    }
                }
                1 -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.infoBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Fetches real YouTube title, channel, and thumbnail. Direct MP3 extraction from YouTube is restricted by YouTube's Terms—you can optionally attach a direct HTTPS audio URL or launch YouTube directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = smile.infoText,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    OutlinedTextField(
                        value = ytUrl,
                        onValueChange = { ytUrl = it },
                        label = { Text("YouTube video URL") },
                        placeholder = { Text("https://youtu.be/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onLookupYouTube(ytUrl) },
                        enabled = ytUrl.isNotBlank() && !ytState.isLoading,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        if (ytState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Rounded.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Fetch Title & Thumbnail")
                        }
                    }

                    ytState.error?.let { err ->
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    ytState.preview?.let { meta ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = smile.mutedPill,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = meta.thumbnailUrl,
                                        contentDescription = meta.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(meta.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(meta.authorName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider(color = smile.divider)
                                OutlinedTextField(
                                    value = optionalAudioUrl,
                                    onValueChange = { optionalAudioUrl = it },
                                    label = { Text("Direct audio URL to download offline (MP3/M4A)") },
                                    placeholder = { Text("https://.../audio.mp3") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        if (optionalAudioUrl.trim().startsWith("https://")) {
                                            onDownloadDirectUrl(optionalAudioUrl.trim(), meta.title, meta.thumbnailUrl)
                                        } else {
                                            onSaveYouTube(meta, optionalAudioUrl.takeIf { it.isNotBlank() })
                                        }
                                        ytUrl = ""
                                        optionalAudioUrl = ""
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        if (optionalAudioUrl.trim().startsWith("https://")) {
                                            "Download Offline & Play In-App"
                                        } else {
                                            "Save Bookmark"
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Text(
                        "Paste any direct HTTPS audio link (.mp3, .m4a, .aac, .ogg, .wav) to stream live or download offline for sleep.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = directUrl,
                        onValueChange = { directUrl = it },
                        label = { Text("Direct audio HTTPS URL") },
                        placeholder = { Text("https://example.com/rain.mp3") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = directTitle,
                        onValueChange = { directTitle = it },
                        label = { Text("Track title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onStreamDirectUrl(directUrl, directTitle)
                                onDismiss()
                            },
                            enabled = directUrl.startsWith("https://") || directUrl.startsWith("http://"),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Stream, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stream")
                        }
                        Button(
                            onClick = {
                                onDownloadDirectUrl(directUrl, directTitle, null)
                                onDismiss()
                            },
                            enabled = directUrl.startsWith("https://"),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download")
                        }
                    }
                }
            }
        }
    }
}
