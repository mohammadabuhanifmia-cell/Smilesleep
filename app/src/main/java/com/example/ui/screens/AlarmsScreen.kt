package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

private data class MonoPalette(
    val isNight: Boolean,
    val bg: Color,
    val card: Color,
    val pill: Color,
    val ink: Color,
    val muted: Color,
    val divider: Color,
    val accentBg: Color,
    val accentFg: Color,
)

@Composable
private fun rememberMonoPalette(): MonoPalette {
    val isNight = SmileTheme.colors.isNight
    return remember(isNight) {
        if (isNight) {
            MonoPalette(
                isNight = true,
                bg = Color(0xFF0B0B0D),
                card = Color(0xFF151518),
                pill = Color(0xFF222226),
                ink = Color(0xFFFFFFFF),
                muted = Color(0xFF9E9EA6),
                divider = Color(0xFF2A2A2F),
                accentBg = Color(0xFFFFFFFF),
                accentFg = Color(0xFF0B0B0D),
            )
        } else {
            MonoPalette(
                isNight = false,
                bg = Color(0xFFFFFFFF),
                card = Color(0xFFFFFFFF),
                pill = Color(0xFFF3F3F5),
                ink = Color(0xFF0F0F12),
                muted = Color(0xFF6B6B73),
                divider = Color(0xFFE6E6EA),
                accentBg = Color(0xFF0F0F12),
                accentFg = Color(0xFFFFFFFF),
            )
        }
    }
}

@Composable
private fun monoSwitchColors(p: MonoPalette) = SwitchDefaults.colors(
    checkedThumbColor = p.accentFg,
    checkedTrackColor = p.accentBg,
    uncheckedThumbColor = p.muted,
    uncheckedTrackColor = p.pill,
    uncheckedBorderColor = p.divider,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun monoTimePickerColors(p: MonoPalette) = TimePickerDefaults.colors(
    clockDialColor = p.pill,
    clockDialSelectedContentColor = p.accentFg,
    clockDialUnselectedContentColor = p.ink,
    selectorColor = p.accentBg,
    containerColor = p.card,
    periodSelectorBorderColor = p.divider,
    periodSelectorSelectedContainerColor = p.accentBg,
    periodSelectorUnselectedContainerColor = p.pill,
    periodSelectorSelectedContentColor = p.accentFg,
    periodSelectorUnselectedContentColor = p.ink,
    timeSelectorSelectedContainerColor = p.accentBg,
    timeSelectorUnselectedContainerColor = p.pill,
    timeSelectorSelectedContentColor = p.accentFg,
    timeSelectorUnselectedContentColor = p.ink,
)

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
    val p = rememberMonoPalette()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Alarms, 1 = Calls
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var editingCallReminder by remember { mutableStateOf<CallReminderEntity?>(null) }
    var showVolumeDialog by remember { mutableStateOf(false) }

    val regularCount = remember(alarms) { alarms.count { !it.isOneShotSleepWake } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Minimalist clean header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (activeTab == 0) "Alarms" else "Calls",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = p.ink,
                    maxLines = 1,
                    softWrap = false,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = p.pill,
                        border = BorderStroke(1.dp, p.divider),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                if (activeTab == 0) onOpenSubscription() else onOpenCallSubscription()
                            }
                            .testTag("alarms_tier_pill"),
                    ) {
                        Text(
                            text = if (isProActive) {
                                "Pro"
                            } else if (activeTab == 0) {
                                "$regularCount/$FREE_MAX_ALARMS Free"
                            } else {
                                "${callReminders.size}/$FREE_MAX_CALL_REMINDERS Free"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = p.ink,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }

                    IconButton(
                        onClick = { showVolumeDialog = true },
                        modifier = Modifier.testTag("alarm_volume_icon_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Alarm ring volume",
                            tint = p.ink,
                        )
                    }

                    if (onOpenNavDrawer != null) {
                        com.example.ui.components.SmilesleepNavButton(onClick = onOpenNavDrawer)
                    }
                }
            }

            // Clean Monochrome Segmented Switch
            Surface(
                shape = CircleShape,
                color = p.pill,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("Alarms", "Calls").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Surface(
                            shape = CircleShape,
                            color = if (selected) p.accentBg else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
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
                                    tint = if (selected) p.accentFg else p.muted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) p.accentFg else p.muted,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
            ) {
                if (!exactAlarmGranted || !notificationsGranted) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = p.pill,
                            border = BorderStroke(1.dp, p.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (!exactAlarmGranted) "Allow exact alarms" else "Allow notifications",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.ink,
                                    )
                                    Text(
                                        text = "Required so reminders ring right on time.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.muted,
                                    )
                                }
                                TextButton(
                                    onClick = { if (!exactAlarmGranted) onRequestExactAlarm() else onRequestNotifications() },
                                ) {
                                    Text("Enable", color = p.ink, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (activeTab == 0) {
                    if (alarms.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = p.card,
                                border = BorderStroke(1.dp, p.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 34.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(p.pill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = p.ink, modifier = Modifier.size(26.dp))
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        "No alarms yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.ink,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tap + to add an alarm.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.muted,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        items(alarms, key = { it.id }) { alarm ->
                            AlarmCard(
                                alarm = alarm,
                                p = p,
                                onEdit = { editingAlarm = alarm },
                                onToggle = { onToggleAlarm(alarm, it) },
                                onTest = { onTestAlarm(alarm) },
                                onDelete = { onDeleteAlarm(alarm) },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            )
                        }
                    }
                } else {
                    // Subtle single-line tier note (no bulky banner, no exaggerated wording)
                    item {
                        Text(
                            text = if (isProActive) {
                                "Pro active"
                            } else {
                                "Free: ${callReminders.size}/$FREE_MAX_CALL_REMINDERS • Pro adds more reminders"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isProActive) { onOpenCallSubscription() }
                                .padding(horizontal = 22.dp, vertical = 6.dp)
                                .testTag("call_tier_caption"),
                        )
                    }

                    if (callReminders.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = p.card,
                                border = BorderStroke(1.dp, p.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 34.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(p.pill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, tint = p.ink, modifier = Modifier.size(26.dp))
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        "No call reminders yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.ink,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tap + to schedule a voice or speech reminder.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.muted,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        items(callReminders, key = { it.id }) { reminder ->
                            CallReminderCard(
                                reminder = reminder,
                                p = p,
                                onEdit = { editingCallReminder = reminder },
                                onToggle = { onToggleCallReminder(reminder, it) },
                                onTest = { onTestCallReminder(reminder) },
                                onDelete = { onDeleteCallReminder(reminder) },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (activeTab == 0) {
                    val count = alarms.count { !it.isOneShotSleepWake }
                    if (!isProActive && count >= FREE_MAX_ALARMS) {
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
            containerColor = p.accentBg,
            contentColor = p.accentFg,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 18.dp)
                .testTag(if (activeTab == 0) "add_alarm_fab" else "add_call_reminder_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = if (activeTab == 0) "Create new alarm" else "Create new call reminder",
            )
        }
    }

    if (showVolumeDialog) {
        AlertDialog(
            onDismissRequest = { showVolumeDialog = false },
            containerColor = p.card,
            titleContentColor = p.ink,
            textContentColor = p.ink,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Ring Volume",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = p.ink,
                    )
                    Text(
                        text = "$alarmVolumePercent%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = p.ink,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sets loudness automatically when an alarm rings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.muted,
                    )
                    Slider(
                        value = alarmVolumePercent.toFloat(),
                        onValueChange = { onChangeAlarmVolumePercent(it.toInt().coerceIn(15, 100)) },
                        valueRange = 15f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = p.accentBg,
                            activeTrackColor = p.accentBg,
                            inactiveTrackColor = p.divider,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_volume_slider"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showVolumeDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.accentBg,
                        contentColor = p.accentFg,
                    ),
                    shape = CircleShape,
                ) {
                    Text("Done", maxLines = 1, softWrap = false)
                }
            },
        )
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
    p: MonoPalette,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nextMs = if (alarm.enabled) AlarmScheduler.computeNextTriggerMillis(alarm) else null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onEdit() },
        shape = RoundedCornerShape(18.dp),
        color = p.card,
        border = BorderStroke(
            width = if (alarm.enabled) 1.2.dp else 1.dp,
            color = if (alarm.enabled) p.ink.copy(alpha = 0.28f) else p.divider,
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
                        color = if (alarm.enabled) p.ink else p.muted,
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
                        color = p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = onToggle,
                    colors = monoSwitchColors(p),
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = p.divider)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = p.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = alarm.ringtoneTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onTest) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Test", color = p.ink, maxLines = 1, softWrap = false)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete alarm", tint = p.muted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CallReminderCard(
    reminder: CallReminderEntity,
    p: MonoPalette,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nextMs = if (reminder.enabled) AlarmScheduler.computeNextCallReminderTriggerMillis(reminder) else null
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onEdit() }
            .testTag("call_reminder_card_${reminder.id}"),
        shape = RoundedCornerShape(18.dp),
        color = p.card,
        border = BorderStroke(
            width = if (reminder.enabled) 1.2.dp else 1.dp,
            color = if (reminder.enabled) p.ink.copy(alpha = 0.28f) else p.divider,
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
                            color = if (reminder.enabled) p.ink else p.muted,
                        )
                        Surface(
                            shape = CircleShape,
                            color = p.pill,
                            border = BorderStroke(1.dp, p.divider),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (reminder.contentType == "VOICE") Icons.Rounded.Mic else Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = p.ink,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = if (reminder.contentType == "VOICE") "Voice ${reminder.voiceDurationSec.coerceAtLeast(1)}s" else "Speech",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = p.ink,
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
                        color = p.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            if (reminder.repeatDaysMask == 0) {
                                append("Once • ${dateFmt.format(Date(reminder.scheduledDateMillis))}")
                            } else {
                                append(FormatUtils.formatRepeatMask(reminder.repeatDaysMask))
                            }
                            if (nextMs != null) {
                                append(" • ${FormatUtils.timeUntilMillisText(nextMs)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = reminder.enabled,
                    onCheckedChange = onToggle,
                    colors = monoSwitchColors(p),
                )
            }
            if (reminder.contentType != "VOICE" && reminder.messageText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "“${reminder.messageText}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = p.divider)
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
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Test", color = p.ink, maxLines = 1, softWrap = false)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete call reminder", tint = p.muted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun FullScreenEditorShell(
    title: String,
    saveLabel: String,
    saveEnabled: Boolean,
    p: MonoPalette,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    val slideOffset = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        slideOffset.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            color = p.bg,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = slideOffset.value * size.height
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // Top Bar: X | Title | Save pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = p.ink,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = p.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Button(
                        onClick = onSave,
                        enabled = saveEnabled,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accentBg,
                            contentColor = p.accentFg,
                            disabledContainerColor = p.pill,
                            disabledContentColor = p.muted,
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 40.dp).minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = saveLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                HorizontalDivider(color = p.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    content()
                    Spacer(Modifier.height(24.dp))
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
    val p = rememberMonoPalette()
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
            containerColor = p.card,
            titleContentColor = p.ink,
            textContentColor = p.ink,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ringtone", fontWeight = FontWeight.Bold, color = p.ink)
                    Text(
                        text = "Tap a sound to preview before saving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.muted,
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
                            color = if (selected) p.pill else Color.Transparent,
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
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = p.accentBg,
                                        unselectedColor = p.muted,
                                    ),
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = option.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (selected || isPlaying) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = p.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isPlaying) "${option.category} • Playing…" else option.category,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isPlaying) p.ink else p.muted,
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
                                        tint = p.ink,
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.accentBg,
                        contentColor = p.accentFg,
                    ),
                    shape = CircleShape,
                    modifier = Modifier.testTag("ringtone_picker_save_btn"),
                ) {
                    Text("Use Sound", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        previewPlayer.stop()
                        showRingtonePicker = false
                    },
                ) {
                    Text("Cancel", color = p.muted)
                }
            },
        )
    }

    FullScreenEditorShell(
        title = if (initial.id == 0L) "New Alarm" else "Edit Alarm",
        saveLabel = "Save",
        saveEnabled = true,
        p = p,
        onDismiss = {
            previewPlayer.stop()
            onDismiss()
        },
        onSave = {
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
        TimePicker(
            state = timeState,
            colors = monoTimePickerColors(p),
        )

        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Label") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.ink,
                unfocusedBorderColor = p.divider,
                focusedLabelColor = p.ink,
                unfocusedLabelColor = p.muted,
                focusedTextColor = p.ink,
                unfocusedTextColor = p.ink,
                cursorColor = p.ink,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        // Repeat days row
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Repeat",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = p.ink,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                dayLetters.forEachIndexed { idx, letter ->
                    val active = (repeatMask and (1 shl idx)) != 0
                    Surface(
                        shape = CircleShape,
                        color = if (active) p.accentBg else p.pill,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                repeatMask = repeatMask xor (1 shl idx)
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letter,
                                color = if (active) p.accentFg else p.muted,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }

        // Ringtone picker row with inline preview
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
                border = BorderStroke(1.dp, p.divider),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = p.ink),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("alarm_editor_change_ringtone_btn"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = p.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = ringtoneTitle,
                    color = p.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = p.ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            val isInlinePlaying = previewPlayingUri == ringtoneUri
            Surface(
                shape = CircleShape,
                color = if (isInlinePlaying) p.accentBg else p.pill,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .clickable { previewPlayer.toggle(ringtoneUri) }
                    .testTag("alarm_editor_preview_ringtone_btn"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isInlinePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isInlinePlaying) "Stop alarm ringtone preview" else "Listen to alarm ringtone preview",
                        tint = if (isInlinePlaying) p.accentFg else p.ink,
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Fade-in", style = MaterialTheme.typography.labelLarge, color = p.ink)
                Text(
                    "${fadeInSeconds}s",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = p.muted,
                )
            }
            Slider(
                value = fadeInSeconds.toFloat(),
                onValueChange = { fadeInSeconds = it.toInt() },
                valueRange = 0f..90f,
                colors = SliderDefaults.colors(
                    thumbColor = p.accentBg,
                    activeTrackColor = p.accentBg,
                    inactiveTrackColor = p.divider,
                ),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Snooze", style = MaterialTheme.typography.labelLarge, color = p.ink)
            Spacer(Modifier.width(4.dp))
            listOf(5, 9, 15).forEach { mins ->
                FilterChip(
                    selected = snoozeMinutes == mins,
                    onClick = { snoozeMinutes = mins },
                    label = { Text("${mins}m", maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = p.accentBg,
                        selectedLabelColor = p.accentFg,
                        containerColor = p.pill,
                        labelColor = p.ink,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = snoozeMinutes == mins,
                        borderColor = p.divider,
                        selectedBorderColor = p.accentBg,
                    ),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Vibrate", style = MaterialTheme.typography.titleSmall, color = p.ink)
            Switch(
                checked = vibrate,
                onCheckedChange = { vibrate = it },
                colors = monoSwitchColors(p),
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = p.pill,
            border = BorderStroke(
                1.dp,
                if (challengeConfig.hasActiveMission) p.ink.copy(alpha = 0.45f) else p.divider,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { showChallengeSheet = true }
                .testTag("alarm_mission_row"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wake-Up Mission",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = p.ink,
                    )
                    Text(
                        text = if (challengeConfig.hasActiveMission) {
                            challengeConfig.summaryLabel()
                        } else {
                            "Optional math, word puzzle, or voice sentence"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (challengeConfig.hasActiveMission) "Edit" else "Set",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = p.ink,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CallReminderEditorDialog(
    initial: CallReminderEntity,
    onDismiss: () -> Unit,
    onSave: (CallReminderEntity) -> Unit,
) {
    val context = LocalContext.current
    val p = rememberMonoPalette()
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
                    "Trimmed $sec of silence"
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
                    Text("Select Date", color = p.ink)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = p.muted) }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val hasValidVoice = contentType != "VOICE" || (voiceFilePath.isNotBlank() && File(voiceFilePath).exists())
    val hasValidText = contentType != "TEXT" || messageText.trim().isNotEmpty()
    val canSave = !isRecording && !isProcessingTrim && hasValidVoice && hasValidText

    FullScreenEditorShell(
        title = if (initial.id == 0L) "New Call" else "Edit Call",
        saveLabel = "Save",
        saveEnabled = canSave,
        p = p,
        onDismiss = {
            voiceRecorder.stopAndDiscard()
            onDismiss()
        },
        onSave = {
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
        TimePicker(
            state = timeState,
            colors = monoTimePickerColors(p),
        )

        OutlinedTextField(
            value = callerName,
            onValueChange = { callerName = it },
            label = { Text("Caller title") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.ink,
                unfocusedBorderColor = p.divider,
                focusedLabelColor = p.ink,
                unfocusedLabelColor = p.muted,
                focusedTextColor = p.ink,
                unfocusedTextColor = p.ink,
                cursorColor = p.ink,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
            onClick = { showDatePicker = true },
            border = BorderStroke(1.dp, p.divider),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = p.ink),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = p.ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Date: ${dateFormatter.format(Date(selectedDateMillis))}",
                color = p.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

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
                        Text("Once", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = p.accentBg,
                        selectedLabelColor = p.accentFg,
                        containerColor = p.pill,
                        labelColor = p.ink,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = repeatMask == 0,
                        borderColor = p.divider,
                        selectedBorderColor = p.accentBg,
                    ),
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = repeatMask == 0b1111111,
                    onClick = { repeatMask = if (repeatMask == 0b1111111) 0 else 0b1111111 },
                    label = {
                        Text("Every Day", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = p.accentBg,
                        selectedLabelColor = p.accentFg,
                        containerColor = p.pill,
                        labelColor = p.ink,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = repeatMask == 0b1111111,
                        borderColor = p.divider,
                        selectedBorderColor = p.accentBg,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = if (repeatMask == 0) "Rings once on the selected date" else "Repeats: ${FormatUtils.formatRepeatMask(repeatMask)}",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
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
                        color = if (active) p.accentBg else p.pill,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                repeatMask = repeatMask xor (1 shl idx)
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letter,
                                color = if (active) p.accentFg else p.muted,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }

        // Speech vs Voice selector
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
                    selectedContainerColor = p.accentBg,
                    selectedLabelColor = p.accentFg,
                    selectedLeadingIconColor = p.accentFg,
                    containerColor = p.pill,
                    labelColor = p.ink,
                    iconColor = p.ink,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = contentType == "TEXT",
                    borderColor = p.divider,
                    selectedBorderColor = p.accentBg,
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
                    selectedContainerColor = p.accentBg,
                    selectedLabelColor = p.accentFg,
                    selectedLeadingIconColor = p.accentFg,
                    containerColor = p.pill,
                    labelColor = p.ink,
                    iconColor = p.ink,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = contentType == "VOICE",
                    borderColor = p.divider,
                    selectedBorderColor = p.accentBg,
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
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.ink,
                    unfocusedBorderColor = p.divider,
                    focusedLabelColor = p.ink,
                    unfocusedLabelColor = p.muted,
                    focusedTextColor = p.ink,
                    unfocusedTextColor = p.ink,
                    cursorColor = p.ink,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    val txt = messageText.trim().ifBlank { "This is your Smilesleep reminder." }
                    if (ttsReady.value) {
                        runCatching { ttsRef.value?.speak(txt, TextToSpeech.QUEUE_FLUSH, null, "preview_tts") }
                    }
                },
                border = BorderStroke(1.dp, p.divider),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = p.ink),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = p.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Preview Speech", color = p.ink)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isRecording) Color(0xFFFEF2F2) else p.pill,
                border = BorderStroke(
                    1.dp,
                    if (isRecording) Color(0xFFEF4444).copy(alpha = 0.5f) else p.divider,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = when {
                            isProcessingTrim -> "Trimming silence…"
                            isRecording -> "Recording • ${recordingSec}s"
                            voiceFilePath.isNotBlank() && File(voiceFilePath).exists() ->
                                "Voice ready (${voiceDurationSec.coerceAtLeast(1)}s)"
                            else -> "Tap Record and speak clearly"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isRecording) Color(0xFFB91C1C) else p.ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isRecording) Color(0xFFFEE2E2).copy(alpha = 0.7f)
                                else p.card,
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val waveColor = if (isRecording) Color(0xFFDC2626) else p.ink
                        val waveGlow = if (isRecording) Color(0xFFF87171) else p.muted.copy(alpha = 0.5f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val midY = size.height / 2f
                            val pts = waveform
                            val stepX = if (pts.size > 1) size.width / (pts.size - 1).toFloat() else size.width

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

                    Text(
                        text = if (!trimmedInfoText.isNullOrBlank() && !isRecording) {
                            trimmedInfoText!!
                        } else {
                            "Silence at start & end is trimmed automatically"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                        textAlign = TextAlign.Center,
                    )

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
                                containerColor = if (isRecording) Color(0xFFDC2626) else p.accentBg,
                                contentColor = if (isRecording) Color.White else p.accentFg,
                            ),
                            shape = CircleShape,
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
                                                setOnPreparedListener { pr ->
                                                    isPreviewPlaying = true
                                                    pr.start()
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
                                border = BorderStroke(1.dp, p.divider),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = p.ink),
                                shape = CircleShape,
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
}
