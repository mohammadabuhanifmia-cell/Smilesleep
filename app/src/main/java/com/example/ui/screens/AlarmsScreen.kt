package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.alarm.AlarmScheduler
import com.example.alarm.VoiceRecorderHelper
import com.example.data.AlarmEntity
import com.example.data.CallReminderEntity
import com.example.data.FREE_MAX_ALARMS
import com.example.data.FREE_MAX_CALL_REMINDERS
import com.example.ui.RingtoneOption
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun AlarmsScreen(
    alarms: List<AlarmEntity>,
    callReminders: List<CallReminderEntity> = emptyList(),
    exactAlarmGranted: Boolean,
    notificationsGranted: Boolean,
    availableRingtones: List<RingtoneOption>,
    isProActive: Boolean = false,
    alarmChallengesJson: String = "{}",
    hasForceClosePin: Boolean = false,
    alarmVolumePercent: Int = 90,
    onChangeAlarmVolumePercent: (Int) -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onOpenCallSubscription: () -> Unit = onOpenSubscription,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onSaveAlarmWithChallenge: ((AlarmEntity, com.example.alarm.AlarmChallengeConfig, String?) -> Unit)? = null,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onTestAlarm: (AlarmEntity) -> Unit,
    onSaveCallReminder: (CallReminderEntity) -> Unit = {},
    onToggleCallReminder: (CallReminderEntity, Boolean) -> Unit = { _, _ -> },
    onDeleteCallReminder: (CallReminderEntity) -> Unit = {},
    onTestCallReminder: (CallReminderEntity) -> Unit = {},
    onOpenSleepTimerSheet: () -> Unit,
    onOpenNavDrawer: (() -> Unit)? = null,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Wake-Up Alarms, 1 = Call Reminder
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var editingCallReminder by remember { mutableStateOf<CallReminderEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Header row + Nav drawer button
            val regularCount = remember(alarms) { alarms.count { !it.isOneShotSleepWake } }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeTab == 0) "Wake-Up Alarms" else "Call Reminder",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (activeTab == 0) {
                            "Wake gently after sleep with custom ringtones"
                        } else {
                            "Schedule incoming call reminders with voice or speech"
                        },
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
                            .clickable {
                                if (activeTab == 0) onOpenSubscription() else onOpenCallSubscription()
                            }
                            .testTag("alarms_tier_pill"),
                    ) {
                        Text(
                            text = if (isProActive) {
                                "Pro • Unlimited"
                            } else if (activeTab == 0) {
                                "$regularCount/$FREE_MAX_ALARMS Free"
                            } else {
                                "${callReminders.size}/$FREE_MAX_CALL_REMINDERS Free"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isProActive) primary else smile.amberIcon,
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

            // Segmented Switch: Wake-Up Alarms | Call Reminder
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Wake-Up Alarms", "Call Reminder").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) primary else smile.mutedPill,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { activeTab = idx }
                            .testTag("alarms_section_tab_$idx"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (idx == 0) Icons.Rounded.Alarm else Icons.Rounded.Call,
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
            ) {
                if (!exactAlarmGranted || !notificationsGranted) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = smile.alertBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                                        text = "Ensures your alarm or call reminder rings right on the minute over the lock screen.",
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

                if (activeTab == 0) {
                    // In-App Alarm Ring Volume control card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("alarm_volume_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VolumeUp,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Alarm Ring Volume",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = smile.blueSoft,
                                    ) {
                                        Text(
                                            text = "$alarmVolumePercent%",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Automatically sets your alarm loudness when an alarm or Adhan rings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Slider(
                                    value = alarmVolumePercent.toFloat(),
                                    onValueChange = { onChangeAlarmVolumePercent(it.toInt().coerceIn(15, 100)) },
                                    valueRange = 15f..100f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("alarm_volume_slider"),
                                )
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
                                .padding(horizontal = 16.dp, vertical = 6.dp)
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
                                        .background(primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = primary)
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
                                        textAlign = TextAlign.Center,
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
                } else {
                    // Call Reminder Tier Banner
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isProActive) smile.blueSoft else smile.amberSoft,
                            border = BorderStroke(
                                1.dp,
                                if (isProActive) primary.copy(alpha = 0.25f) else smile.amberIcon.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { if (!isProActive) onOpenCallSubscription() },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (isProActive) Icons.Rounded.WorkspacePremium else Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = if (isProActive) primary else smile.amberIcon,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isProActive) {
                                            "Pro Active • Unlimited Call Reminders"
                                        } else {
                                            "Free plan: ${callReminders.size}/$FREE_MAX_CALL_REMINDERS Call Reminders"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isProActive) primary else smile.amberIcon,
                                    )
                                    Text(
                                        text = if (isProActive) {
                                            "Create as many incoming voice or TTS call reminders as you wish."
                                        } else {
                                            "Free allows up to $FREE_MAX_CALL_REMINDERS call reminders • Pro unlocks Unlimited."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!isProActive) {
                                    Text(
                                        text = "Unlock",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = smile.amberIcon,
                                    )
                                }
                            }
                        }
                    }

                    if (callReminders.isEmpty()) {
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
                                            .background(smile.blueSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, tint = primary, modifier = Modifier.size(30.dp))
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text("No call reminders yet", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Tap + to schedule a scheduled call that speaks your text or plays your recorded voice when you answer.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        items(callReminders, key = { it.id }) { reminder ->
                            CallReminderCard(
                                reminder = reminder,
                                onEdit = { editingCallReminder = reminder },
                                onToggle = { onToggleCallReminder(reminder, it) },
                                onTest = { onTestCallReminder(reminder) },
                                onDelete = { onDeleteCallReminder(reminder) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (activeTab == 0) {
                    val regularCount = alarms.count { !it.isOneShotSleepWake }
                    if (!isProActive && regularCount >= FREE_MAX_ALARMS) {
                        onOpenSubscription()
                    } else {
                        editingAlarm = AlarmEntity(hour = 7, minute = 0, label = "Wake Up")
                    }
                } else {
                    if (!isProActive && callReminders.size >= FREE_MAX_CALL_REMINDERS) {
                        onOpenCallSubscription()
                    } else {
                        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 15) }
                        editingCallReminder = CallReminderEntity(
                            callerName = "Bedtime Check-In",
                            scheduledDateMillis = cal.timeInMillis,
                            hour = cal.get(Calendar.HOUR_OF_DAY),
                            minute = cal.get(Calendar.MINUTE),
                            repeatDaysMask = 0,
                            contentType = "TEXT",
                            messageText = "Time to wind down and prepare for peaceful sleep.",
                        )
                    }
                }
            },
            containerColor = primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .testTag(if (activeTab == 0) "add_alarm_fab" else "add_call_reminder_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = if (activeTab == 0) "Create new alarm" else "Create new call reminder",
            )
        }
    }

    editingAlarm?.let { alarmToEdit ->
        val initialChallenge = remember(alarmToEdit.id, alarmChallengesJson) {
            if (alarmToEdit.id > 0L) {
                com.example.alarm.AlarmChallengeCodec.configForAlarm(alarmChallengesJson, alarmToEdit.id)
            } else {
                com.example.alarm.AlarmChallengeConfig()
            }
        }
        AlarmEditorDialog(
            initial = alarmToEdit,
            initialChallenge = initialChallenge,
            hasForceClosePin = hasForceClosePin,
            ringtones = availableRingtones,
            onDismiss = { editingAlarm = null },
            onSave = { updated, challengeCfg, newPin ->
                if (onSaveAlarmWithChallenge != null) {
                    onSaveAlarmWithChallenge(updated, challengeCfg, newPin)
                } else {
                    onSaveAlarm(updated)
                }
                editingAlarm = null
            },
        )
    }

    editingCallReminder?.let { callToEdit ->
        CallReminderEditorDialog(
            initial = callToEdit,
            onDismiss = { editingCallReminder = null },
            onSave = { updated ->
                onSaveCallReminder(updated)
                editingCallReminder = null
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

@Composable
private fun CallReminderCard(
    reminder: CallReminderEntity,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val nextMs = if (reminder.enabled) AlarmScheduler.computeNextCallReminderTriggerMillis(reminder) else null
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onEdit() }
            .testTag("call_reminder_card_${reminder.id}"),
        shape = RoundedCornerShape(20.dp),
        color = smile.cardSurface,
        border = BorderStroke(
            width = if (reminder.enabled) 1.5.dp else 1.dp,
            color = if (reminder.enabled) primary.copy(alpha = 0.4f) else smile.divider,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = FormatUtils.formatAlarmTime(reminder.hour, reminder.minute),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (reminder.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (reminder.contentType == "VOICE") smile.successSoft else smile.blueSoft,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (reminder.contentType == "VOICE") Icons.Rounded.Mic else Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = if (reminder.contentType == "VOICE") smile.successIcon else primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (reminder.contentType == "VOICE") "Voice ${reminder.voiceDurationSec.coerceAtLeast(1)}s" else "TTS Call",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (reminder.contentType == "VOICE") smile.successIcon else primary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = reminder.callerName.ifBlank { "Sleep Call Reminder" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            if (reminder.repeatDaysMask == 0) {
                                append("1 Time • ${dateFmt.format(Date(reminder.scheduledDateMillis))}")
                            } else {
                                append(FormatUtils.formatRepeatMask(reminder.repeatDaysMask))
                            }
                            if (nextMs != null) {
                                append(" • ${FormatUtils.timeUntilMillisText(nextMs)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (reminder.enabled) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = reminder.enabled,
                    onCheckedChange = onToggle,
                )
            }
            if (reminder.contentType != "VOICE" && reminder.messageText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "“${reminder.messageText}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = smile.divider)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onTest,
                    modifier = Modifier.testTag("test_call_reminder_${reminder.id}"),
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Test Call")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete call reminder", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlarmEditorDialog(
    initial: AlarmEntity,
    initialChallenge: com.example.alarm.AlarmChallengeConfig = com.example.alarm.AlarmChallengeConfig(),
    hasForceClosePin: Boolean = false,
    ringtones: List<RingtoneOption>,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity, com.example.alarm.AlarmChallengeConfig, String?) -> Unit,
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
    var challengeConfig by remember(initialChallenge) { mutableStateOf(initialChallenge) }
    var pendingNewPin by remember { mutableStateOf<String?>(null) }
    var showChallengeSheet by remember { mutableStateOf(false) }

    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    val previewContext = LocalContext.current
    val previewPlayer = remember { com.example.alarm.AlarmRingtonePreviewPlayer(previewContext) }
    val previewPlayingUri by previewPlayer.playingUri.collectAsState()

    DisposableEffect(Unit) {
        onDispose { previewPlayer.release() }
    }

    if (showChallengeSheet) {
        com.example.ui.components.AlarmChallengeConfigSheet(
            initialConfig = challengeConfig,
            hasExistingPin = hasForceClosePin || !pendingNewPin.isNullOrBlank(),
            onSaveConfig = { cfg, newPin ->
                challengeConfig = cfg
                if (!newPin.isNullOrBlank()) pendingNewPin = newPin
                showChallengeSheet = false
            },
            onDismiss = { showChallengeSheet = false },
        )
    }

    if (showRingtonePicker) {
        var draftUri by remember(showRingtonePicker) { mutableStateOf(ringtoneUri) }
        var draftTitle by remember(showRingtonePicker) { mutableStateOf(ringtoneTitle) }

        DisposableEffect(showRingtonePicker) {
            onDispose { previewPlayer.stop() }
        }

        AlertDialog(
            onDismissRequest = {
                previewPlayer.stop()
                showRingtonePicker = false
            },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Choose & Preview Ringtone")
                    Text(
                        text = "Tap any tone to listen before saving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ringtones.forEach { option ->
                        val selected = option.uri == draftUri
                        val isPlaying = previewPlayingUri == option.uri
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    draftUri = option.uri
                                    draftTitle = option.title
                                    previewPlayer.play(option.uri)
                                }
                                .testTag("ringtone_option_${option.uri}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = option.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (selected || isPlaying) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isPlaying) "${option.category} • Playing preview…" else option.category,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        draftUri = option.uri
                                        draftTitle = option.title
                                        previewPlayer.toggle(option.uri)
                                    },
                                    modifier = Modifier.testTag("ringtone_preview_btn_${option.uri}"),
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Stop preview of ${option.title}" else "Play preview of ${option.title}",
                                        tint = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        ringtoneUri = draftUri
                        ringtoneTitle = draftTitle
                        previewPlayer.stop()
                        showRingtonePicker = false
                    },
                    modifier = Modifier.testTag("ringtone_picker_save_btn"),
                ) {
                    Text("Use Sound")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        previewPlayer.stop()
                        showRingtonePicker = false
                    },
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    AlertDialog(
        onDismissRequest = {
            previewPlayer.stop()
            onDismiss()
        },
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            previewPlayer.stop()
                            showRingtonePicker = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("alarm_editor_change_ringtone_btn"),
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
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    val isInlinePlaying = previewPlayingUri == ringtoneUri
                    FilledTonalIconButton(
                        onClick = { previewPlayer.toggle(ringtoneUri) },
                        modifier = Modifier.testTag("alarm_editor_preview_ringtone_btn"),
                    ) {
                        Icon(
                            imageVector = if (isInlinePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isInlinePlaying) "Stop alarm ringtone preview" else "Listen to alarm ringtone preview",
                            tint = if (isInlinePlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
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

                // Active Wake-Up Mission Card (Math / Unscramble Words / Speak Sentence + Emergency Force Close PIN)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (challengeConfig.hasActiveMission) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (challengeConfig.hasActiveMission) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showChallengeSheet = true }
                        .testTag("alarm_mission_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active Wake-Up Mission",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (challengeConfig.hasActiveMission) {
                                    challengeConfig.summaryLabel()
                                } else {
                                    "Optional: Math, word puzzle, or voice sentence"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (challengeConfig.hasActiveMission) "Edit" else "Set",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    previewPlayer.stop()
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
                        challengeConfig,
                        pendingNewPin,
                    )
                },
            ) {
                Text("Save Alarm")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    previewPlayer.stop()
                    onDismiss()
                },
            ) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CallReminderEditorDialog(
    initial: CallReminderEntity,
    onDismiss: () -> Unit,
    onSave: (CallReminderEntity) -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val timeState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = false,
    )
    var callerName by remember { mutableStateOf(initial.callerName) }
    var selectedDateMillis by remember { mutableLongStateOf(initial.scheduledDateMillis) }
    var repeatMask by remember { mutableIntStateOf(initial.repeatDaysMask) }
    var contentType by remember { mutableStateOf(initial.contentType) } // "TEXT" or "VOICE"
    var messageText by remember { mutableStateOf(initial.messageText) }
    var voiceFilePath by remember { mutableStateOf(initial.voiceFilePath) }
    var voiceDurationSec by remember { mutableIntStateOf(initial.voiceDurationSec) }
    var showDatePicker by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val voiceRecorder = remember { VoiceRecorderHelper() }
    val isRecording by voiceRecorder.isRecording.collectAsState()
    val recordingSec by voiceRecorder.elapsedSec.collectAsState()
    val waveform by voiceRecorder.waveform.collectAsState()
    val currentLevel by voiceRecorder.currentLevel.collectAsState()

    var isPreviewPlaying by remember { mutableStateOf(false) }
    var recorderError by remember { mutableStateOf<String?>(null) }
    var trimmedInfoText by remember { mutableStateOf<String?>(null) }
    var isProcessingTrim by remember { mutableStateOf(false) }

    val previewPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }
    val ttsReady = remember { mutableStateOf(false) }
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }

    fun stopRecorderAndTrim() {
        if (!isRecording) return
        isProcessingTrim = true
        recorderError = null
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                voiceRecorder.stopAndSaveTrimmed()
            }
            isProcessingTrim = false
            result.onSuccess { res ->
                voiceFilePath = res.filePath
                voiceDurationSec = res.durationSec
                trimmedInfoText = if (res.trimmedSilenceMs >= 300L) {
                    val sec = String.format(Locale.US, "%.1fs", res.trimmedSilenceMs / 1000f)
                    "Trimmed $sec of silence automatically"
                } else {
                    "Clean voice saved"
                }
            }.onFailure { err ->
                recorderError = err.message ?: "Could not save voice recording."
            }
        }
    }

    fun startRecordingInternal() {
        recorderError = null
        trimmedInfoText = null
        runCatching {
            previewPlayerRef.value?.stop()
            previewPlayerRef.value?.release()
        }
        previewPlayerRef.value = null
        isPreviewPlaying = false

        val dir = File(context.filesDir, "call_reminders").apply { mkdirs() }
        val outFile = File(dir, "call_${System.currentTimeMillis()}.wav")
        voiceRecorder.start(outFile, coroutineScope)
            .onFailure { err ->
                recorderError = err.message ?: "Could not start microphone recording."
            }
    }

    val recordAudioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startRecordingInternal()
        } else {
            recorderError = "Microphone permission is needed to record your voice."
        }
    }

    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching { engine?.language = Locale.getDefault() }
                ttsReady.value = true
            }
        }
        ttsRef.value = engine
        onDispose {
            voiceRecorder.stopAndDiscard()
            runCatching { previewPlayerRef.value?.stop() }
            runCatching { previewPlayerRef.value?.release() }
            previewPlayerRef.value = null
            runCatching { engine.stop() }
            runCatching { engine.shutdown() }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    if (showDatePicker) {
        val initialUtcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            val local = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcCal.timeInMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMs ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMs }
                            val localCal = Calendar.getInstance().apply {
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    0,
                                    0,
                                    0,
                                )
                                set(Calendar.MILLISECOND, 0)
                            }
                            selectedDateMillis = localCal.timeInMillis
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Select Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val hasValidVoice = contentType != "VOICE" || (voiceFilePath.isNotBlank() && File(voiceFilePath).exists())
    val hasValidText = contentType != "TEXT" || messageText.trim().isNotEmpty()
    val canSave = !isRecording && !isProcessingTrim && hasValidVoice && hasValidText

    AlertDialog(
        onDismissRequest = {
            voiceRecorder.stopAndDiscard()
            onDismiss()
        },
        title = {
            Text(
                text = if (initial.id == 0L) "New Call Reminder" else "Edit Call Reminder",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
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
                    value = callerName,
                    onValueChange = { callerName = it },
                    label = { Text("Caller / Reminder Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Date Picker Row (used when Repeat is 1 Time)
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Date: ${dateFormatter.format(Date(selectedDateMillis))}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Repeat selector: 1 Time vs Every Day (zero truncation)
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = repeatMask == 0,
                            onClick = { repeatMask = 0 },
                            label = {
                                Text("1 Time", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = repeatMask == 0b1111111,
                            onClick = { repeatMask = if (repeatMask == 0b1111111) 0 else 0b1111111 },
                            label = {
                                Text("Every Day", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = if (repeatMask == 0) "Rings once on the selected date" else "Repeats: ${FormatUtils.formatRepeatMask(repeatMask)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        dayLetters.forEachIndexed { idx, letter ->
                            val active = (repeatMask and (1 shl idx)) != 0
                            Surface(
                                shape = CircleShape,
                                color = if (active) primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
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
                }

                // Content Mode Selector: Text (TTS) vs Voice Note (zero clipping)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = contentType == "TEXT",
                        onClick = {
                            if (isRecording) stopRecorderAndTrim()
                            contentType = "TEXT"
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text("Speech", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = smile.blueSoft,
                            selectedLabelColor = primary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = contentType == "VOICE",
                        onClick = { contentType = "VOICE" },
                        leadingIcon = {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text("Voice", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = smile.successSoft,
                            selectedLabelColor = smile.successIcon,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (contentType == "TEXT") {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        label = { Text("Spoken reminder text") },
                        placeholder = { Text("What should the caller say when you answer?") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            val txt = messageText.trim().ifBlank { "This is your Smilesleep reminder." }
                            if (ttsReady.value) {
                                runCatching { ttsRef.value?.speak(txt, TextToSpeech.QUEUE_FLUSH, null, "preview_tts") }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Preview Spoken Voice (TTS)")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isRecording) Color(0xFFFEF2F2) else smile.blueSoft,
                        border = BorderStroke(
                            1.dp,
                            if (isRecording) Color(0xFFEF4444).copy(alpha = 0.45f) else primary.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = when {
                                    isProcessingTrim -> "Trimming silence…"
                                    isRecording -> "Recording voice • ${recordingSec}s"
                                    voiceFilePath.isNotBlank() && File(voiceFilePath).exists() ->
                                        "Voice ready (${voiceDurationSec.coerceAtLeast(1)}s)"
                                    else -> "Tap Record and speak clearly"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isRecording) Color(0xFFB91C1C) else primary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            // Live interactive animated waveform curve driven by mic RMS amplitude
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isRecording) Color(0xFFFEE2E2).copy(alpha = 0.7f)
                                        else Color.White.copy(alpha = if (smile.isNight) 0.08f else 0.72f),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val waveColor = if (isRecording) Color(0xFFDC2626) else primary
                                val waveGlow = if (isRecording) Color(0xFFF87171) else primary.copy(alpha = 0.4f)
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val midY = size.height / 2f
                                    val pts = waveform
                                    val stepX = if (pts.size > 1) size.width / (pts.size - 1).toFloat() else size.width

                                    // Smooth curved amplitude envelope + mirrored lower wave
                                    val upperPath = Path()
                                    val lowerPath = Path()
                                    pts.forEachIndexed { i, amp ->
                                        val x = i * stepX
                                        val activeBoost = if (isRecording) 0.92f + currentLevel * 0.25f else 0.35f
                                        val yOff = (amp * midY * 0.88f * activeBoost).coerceAtLeast(2.dp.toPx())
                                        if (i == 0) {
                                            upperPath.moveTo(x, midY - yOff)
                                            lowerPath.moveTo(x, midY + yOff)
                                        } else {
                                            val prevX = (i - 1) * stepX
                                            val cx = (prevX + x) / 2f
                                            val prevAmp = (pts[i - 1] * midY * 0.88f * activeBoost).coerceAtLeast(2.dp.toPx())
                                            upperPath.quadraticTo(prevX, midY - prevAmp, cx, (midY - prevAmp + midY - yOff) / 2f)
                                            lowerPath.quadraticTo(prevX, midY + prevAmp, cx, (midY + prevAmp + midY + yOff) / 2f)
                                        }
                                    }
                                    val lastYOff = (pts.lastOrNull() ?: 0.06f) * midY * 0.85f
                                    upperPath.lineTo(size.width, midY - lastYOff)
                                    lowerPath.lineTo(size.width, midY + lastYOff)

                                    drawLine(
                                        color = waveGlow.copy(alpha = 0.35f),
                                        start = Offset(0f, midY),
                                        end = Offset(size.width, midY),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                    drawPath(
                                        path = upperPath,
                                        brush = Brush.horizontalGradient(listOf(waveGlow, waveColor, waveGlow)),
                                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                                    )
                                    drawPath(
                                        path = lowerPath,
                                        brush = Brush.horizontalGradient(listOf(waveGlow.copy(alpha = 0.55f), waveColor.copy(alpha = 0.65f), waveGlow.copy(alpha = 0.55f))),
                                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                                    )

                                    // Vertical rounded amplitude bars for crisp visual rhythm
                                    val barCount = pts.size.coerceAtMost(32)
                                    val barStride = size.width / barCount.toFloat()
                                    for (b in 0 until barCount) {
                                        val sampleIdx = (b * pts.size) / barCount
                                        val amp = pts[sampleIdx]
                                        val halfH = (amp * midY * if (isRecording) 0.72f else 0.30f).coerceAtLeast(1.5.dp.toPx())
                                        val bx = b * barStride + barStride / 2f
                                        drawLine(
                                            color = waveColor.copy(alpha = if (isRecording) 0.55f else 0.28f),
                                            start = Offset(bx, midY - halfH),
                                            end = Offset(bx, midY + halfH),
                                            strokeWidth = 2.4.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                            }

                            if (!trimmedInfoText.isNullOrBlank() && !isRecording) {
                                Text(
                                    text = trimmedInfoText!!,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = smile.successIcon,
                                    textAlign = TextAlign.Center,
                                )
                            } else {
                                Text(
                                    text = "Silence at start & end is trimmed automatically",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    enabled = !isProcessingTrim,
                                    onClick = {
                                        if (isRecording) {
                                            stopRecorderAndTrim()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                startRecordingInternal()
                                            } else {
                                                recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecording) Color(0xFFDC2626) else primary,
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isRecording -> "Stop"
                                            voiceFilePath.isNotBlank() -> "Re-record"
                                            else -> "Record"
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }

                                if (!isRecording && !isProcessingTrim && voiceFilePath.isNotBlank() && File(voiceFilePath).exists()) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isPreviewPlaying) {
                                                runCatching { previewPlayerRef.value?.stop() }
                                                runCatching { previewPlayerRef.value?.release() }
                                                previewPlayerRef.value = null
                                                isPreviewPlaying = false
                                            } else {
                                                runCatching {
                                                    val mp = MediaPlayer().apply {
                                                        setDataSource(voiceFilePath)
                                                        setOnPreparedListener { p ->
                                                            isPreviewPlaying = true
                                                            p.start()
                                                        }
                                                        setOnCompletionListener {
                                                            isPreviewPlaying = false
                                                            runCatching { it.release() }
                                                            previewPlayerRef.value = null
                                                        }
                                                        prepareAsync()
                                                    }
                                                    previewPlayerRef.value = mp
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isPreviewPlaying) "Stop" else "Play", maxLines = 1, softWrap = false)
                                    }
                                }
                            }

                            if (!recorderError.isNullOrBlank()) {
                                Text(
                                    text = recorderError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDC2626),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        initial.copy(
                            callerName = callerName.trim().ifBlank { "Sleep Call Reminder" },
                            scheduledDateMillis = selectedDateMillis,
                            hour = timeState.hour,
                            minute = timeState.minute,
                            repeatDaysMask = repeatMask,
                            contentType = contentType,
                            messageText = messageText.trim(),
                            voiceFilePath = if (contentType == "VOICE") voiceFilePath else "",
                            voiceDurationSec = if (contentType == "VOICE") voiceDurationSec.coerceAtLeast(1) else 0,
                            enabled = true,
                        ),
                    )
                },
            ) {
                Text("Save Call")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    voiceRecorder.stopAndDiscard()
                    onDismiss()
                },
            ) {
                Text("Cancel")
            }
        },
    )
}
