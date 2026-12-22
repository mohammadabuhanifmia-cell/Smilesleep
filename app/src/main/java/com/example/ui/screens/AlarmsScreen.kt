package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.ui.RingtoneOption
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils

import com.example.data.FREE_MAX_ALARMS

@Composable
fun AlarmsScreen(
    alarms: List<AlarmEntity>,
    exactAlarmGranted: Boolean,
    notificationsGranted: Boolean,
    availableRingtones: List<RingtoneOption>,
    isProActive: Boolean = false,
    onOpenSubscription: () -> Unit = {},
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onTestAlarm: (AlarmEntity) -> Unit,
    onOpenSleepTimerSheet: () -> Unit,
    onOpenNavDrawer: (() -> Unit)? = null,
) {
    val smile = SmileTheme.colors
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }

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
            contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp),
        ) {
            item {
                val regularCount = remember(alarms) { alarms.count { !it.isOneShotSleepWake } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wake-Up Alarms",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Wake gently after sleep with custom ringtones",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isProActive) smile.blueSoft else smile.amberSoft,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenSubscription() }
                                .testTag("alarms_tier_pill"),
                        ) {
                            Text(
                                text = if (isProActive) "Pro • Active" else "$regularCount/$FREE_MAX_ALARMS Free",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isProActive) MaterialTheme.colorScheme.primary else smile.amberIcon,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                        if (onOpenNavDrawer != null) {
                            com.example.ui.components.SmilesleepNavButton(onClick = onOpenNavDrawer)
                        }
                    }
                }
            }

            if (!exactAlarmGranted || !notificationsGranted) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.alertBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!exactAlarmGranted) "Allow Exact Alarms" else "Allow Notifications",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = smile.alertText,
                                )
                                Text(
                                    text = "Ensures your wake-up alarm rings right on the minute over the lock screen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = smile.alertText.copy(alpha = 0.85f),
                                )
                            }
                            TextButton(
                                onClick = { if (!exactAlarmGranted) onRequestExactAlarm() else onRequestNotifications() },
                            ) {
                                Text("Enable", color = smile.alertBadge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Sleep timer + auto-wake shortcut card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.infoBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenSleepTimerSheet() },
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wake up after sleep timer ends",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = smile.infoText,
                            )
                            Text(
                                text = "Set a countdown timer with auto-wake alarm in one tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = smile.infoText.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            if (alarms.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(smile.coralSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("No wake-up alarms yet", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Tap + to pick your wake time, repeat days, and a gentle ringtone or song.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onEdit = { editingAlarm = alarm },
                        onToggle = { onToggleAlarm(alarm, it) },
                        onTest = { onTestAlarm(alarm) },
                        onDelete = { onDeleteAlarm(alarm) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val regularCount = alarms.count { !it.isOneShotSleepWake }
                if (!isProActive && regularCount >= FREE_MAX_ALARMS) {
                    onOpenSubscription()
                } else {
                    editingAlarm = AlarmEntity(hour = 7, minute = 0, label = "Wake Up")
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 92.dp)
                .testTag("add_alarm_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create new alarm")
        }
    }

    editingAlarm?.let { alarmToEdit ->
        AlarmEditorDialog(
            initial = alarmToEdit,
            ringtones = availableRingtones,
            onDismiss = { editingAlarm = null },
            onSave = { updated ->
                onSaveAlarm(updated)
                editingAlarm = null
            },
        )
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val nextMs = if (alarm.enabled) AlarmScheduler.computeNextTriggerMillis(alarm) else null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onEdit() },
        shape = RoundedCornerShape(20.dp),
        color = smile.cardSurface,
        border = BorderStroke(
            width = if (alarm.enabled) 1.5.dp else 1.dp,
            color = if (alarm.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else smile.divider,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.formatAlarmTime(alarm.hour, alarm.minute),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = buildString {
                            append(alarm.label)
                            append(" • ")
                            append(FormatUtils.formatRepeatMask(alarm.repeatDaysMask))
                            if (nextMs != null) {
                                append(" • ${FormatUtils.timeUntilMillisText(nextMs)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (alarm.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = onToggle,
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = smile.divider)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = alarm.ringtoneTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onTest) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Test")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete alarm", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorDialog(
    initial: AlarmEntity,
    ringtones: List<RingtoneOption>,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
) {
    val timeState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = false,
    )
    var label by remember { mutableStateOf(initial.label) }
    var repeatMask by remember { mutableIntStateOf(initial.repeatDaysMask) }
    var ringtoneUri by remember { mutableStateOf(initial.ringtoneUri) }
    var ringtoneTitle by remember { mutableStateOf(initial.ringtoneTitle) }
    var fadeInSeconds by remember { mutableIntStateOf(initial.fadeInSeconds) }
    var snoozeMinutes by remember { mutableIntStateOf(initial.snoozeMinutes) }
    var vibrate by remember { mutableStateOf(initial.vibrate) }
    var showRingtonePicker by remember { mutableStateOf(false) }

    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    if (showRingtonePicker) {
        AlertDialog(
            onDismissRequest = { showRingtonePicker = false },
            title = { Text("Choose Ringtone") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ringtones.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    ringtoneUri = option.uri
                                    ringtoneTitle = option.title
                                    showRingtonePicker = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = option.uri == ringtoneUri, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(option.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(option.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRingtonePicker = false }) { Text("Close") } },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "New Wake-Up Alarm" else "Edit Alarm") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TimePicker(state = timeState)

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Alarm label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Weekday pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    dayLetters.forEachIndexed { idx, letter ->
                        val active = (repeatMask and (1 shl idx)) != 0
                        Surface(
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    repeatMask = repeatMask xor (1 shl idx)
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = letter,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showRingtonePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ringtoneTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Gentle fade-in: ${fadeInSeconds}s",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = fadeInSeconds.toFloat(),
                        onValueChange = { fadeInSeconds = it.toInt() },
                        valueRange = 0f..90f,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Snooze:", style = MaterialTheme.typography.labelLarge)
                    listOf(5, 9, 15).forEach { mins ->
                        FilterChip(
                            selected = snoozeMinutes == mins,
                            onClick = { snoozeMinutes = mins },
                            label = { Text("${mins}m") },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Vibrate", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            label = label.trim().ifBlank { "Wake Up" },
                            hour = timeState.hour,
                            minute = timeState.minute,
                            repeatDaysMask = repeatMask,
                            enabled = true,
                            ringtoneUri = ringtoneUri,
                            ringtoneTitle = ringtoneTitle,
                            fadeInSeconds = fadeInSeconds,
                            snoozeMinutes = snoozeMinutes,
                            vibrate = vibrate,
                        ),
                    )
                },
            ) {
                Text("Save Alarm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
