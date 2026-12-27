package com.example.ui.screens

import android.app.Activity
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.alarm.AlarmChallengeConfig
import com.example.audio.PlaybackSnapshot
import com.example.data.AlarmEntity
import com.example.data.AmbientTemplates
import com.example.data.CloudExploreTrack
import com.example.data.PreSleepTask
import com.example.data.PreSleepTaskCodec
import com.example.data.SleepTemplate
import com.example.data.SleepTemplateCodec
import com.example.data.TrackEntity
import com.example.data.UserPreferences
import com.example.ui.RingtoneOption
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.OneShotGifPlayer
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val URL_SLEEP_BACKDROP =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqHS662aqtvohC1dHYk3OMSRZzXDUPWric9gmV"
private const val URL_MAIN_SLEEP_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqraKsb11mWciqIZQVvbCauFk7L4lej1rx9G3p"
private const val URL_NAP_SLEEP_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqiDICtsaSsTve7rY5GZpPXFR8zbLo6NdEikH3"
private const val URL_TARGET_TIME_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqmGkZjyiOknezFduUQawPLNtb0C6J5fRAqimp"
private const val URL_WAKE_ALARM_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqdlkFUonk5IFexAZGVLOfm06Q7ta8TWnCvyps"
private const val URL_LISTEN_SLEEP_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqqhbEzDwWyB3fYlF26CTtdLv4mkp7DXM09Pxi"
private const val URL_WAKE_NOTES_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq7fufqhc6sCxtTEpAcRP2jhXSvfOZ1J74Dqgr"
private const val URL_START_SLEEP_BTN =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq2plb8C3gtomPyehYG7OfDUERSZA2CsvMW53q"
private const val URL_SLEEP_GIF_1 =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqgk7WmmUMbLumVWclYkPXf4ivdJSET1hrq6eO"
private const val URL_SLEEP_GIF_2 =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqeOL4Z6PL2npbFZHYi74gc93jvEGk8VzfDIul"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepModeScreen(
    preferences: UserPreferences,
    exploreTracks: List<CloudExploreTrack>,
    libraryTracks: List<TrackEntity>,
    availableRingtones: List<RingtoneOption>,
    hasForceClosePin: Boolean,
    onSaveAlarmWithChallenge: (AlarmEntity, AlarmChallengeConfig, String?, (Long) -> Unit) -> Unit,
    onOpenSettingsRoutine: () -> Unit,
    onStartSleepSession: (
        sleepType: String,
        targetMinutes: Int,
        alarmId: Long,
        selectedTrack: TrackEntity?,
        selectedAmbientLevels: Map<String, Float>,
        wakeNote: String,
    ) -> Unit,
    onSaveTemplate: (
        name: String,
        description: String,
        sleepType: String,
        targetMinutes: Int,
        alarmId: Long,
        alarmLabel: String,
        wakeNote: String,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteTemplate: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val isNight = smile.isNight
    val accent = if (isNight) Color(0xFF60A5FA) else MaterialTheme.colorScheme.primary
    val emerald = if (isNight) Color(0xFF22C55E) else Color(0xFF15803D)
    val inkPrimary = if (isNight) Color.White else Color(0xFF0F172A)
    val inkMuted = if (isNight) Color.White.copy(alpha = 0.72f) else Color(0xFF475569)
    val chipBg = if (isNight) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0).copy(alpha = 0.72f)
    val chipSelectedFg = if (isNight) Color(0xFF071022) else Color.White

    // Prefetch both transition GIFs immediately so stage 1 & 2 never stall
    LaunchedEffect(Unit) {
        CosmeticMediaSupport.fetchRawFile(context, URL_SLEEP_GIF_1)
        CosmeticMediaSupport.fetchRawFile(context, URL_SLEEP_GIF_2)
    }

    var transitionStage by remember { mutableIntStateOf(0) } // 0=Setup, 1=Countdown+GIF1, 2=GIF2
    var countdownSeconds by remember { mutableIntStateOf(5) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var templateNameDraft by remember { mutableStateOf("") }
    var templateDescDraft by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    var sleepType by remember { mutableStateOf("MAIN") } // MAIN vs NAP
    var targetMinutes by remember { mutableIntStateOf(480) }
    val preSleepTasks = remember(preferences.preSleepTasksJson) {
        PreSleepTaskCodec.parse(preferences.preSleepTasksJson)
    }
    val savedTemplates = remember(preferences.sleepTemplatesJson) {
        SleepTemplateCodec.parse(preferences.sleepTemplatesJson)
    }
    var selectedTemplateId by remember { mutableStateOf<String?>(null) }
    var pendingSelectTemplateName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(savedTemplates, pendingSelectTemplateName) {
        val pendingName = pendingSelectTemplateName
        if (!pendingName.isNullOrBlank()) {
            val match = savedTemplates.lastOrNull { it.name == pendingName }
            if (match != null) {
                selectedTemplateId = match.id
                pendingSelectTemplateName = null
            }
        } else if (selectedTemplateId != null && savedTemplates.none { it.id == selectedTemplateId }) {
            selectedTemplateId = null
        }
    }
    val completedTaskIds = remember { mutableStateMapOf<String, Boolean>() }

    var showAlarmEditor by remember { mutableStateOf(false) }
    var activeAlarmId by remember { mutableLongStateOf(0L) }
    var activeAlarmTimeLabel by remember { mutableStateOf<String?>(null) }

    var audioTab by remember { mutableIntStateOf(0) } // 0=Explore, 1=Library
    var selectedTrack by remember { mutableStateOf<TrackEntity?>(null) }
    val selectedAmbients = remember { mutableStateMapOf<String, Float>() }
    var wakeNote by remember { mutableStateOf("") }

    val missingFields = remember(sleepType, targetMinutes, activeAlarmId, activeAlarmTimeLabel) {
        buildList {
            if (sleepType != "MAIN" && sleepType != "NAP") add("sleep type")
            if (targetMinutes <= 0) add("target sleep time")
            if (activeAlarmId <= 0L && activeAlarmTimeLabel.isNullOrBlank()) add("wake-up alarm")
        }
    }
    val canStartSleep = missingFields.isEmpty()

    LaunchedEffect(transitionStage) {
        if (transitionStage == 1) {
            countdownSeconds = 5
            while (countdownSeconds > 1 && transitionStage == 1) {
                delay(1000L)
                countdownSeconds -= 1
            }
            if (transitionStage == 1) {
                delay(900L)
                transitionStage = 2
            }
        }
    }

    BackHandler(enabled = transitionStage == 0) {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isNight) Color(0xFF060B18) else MaterialTheme.colorScheme.background)
            .testTag("sleep_mode_setup_screen"),
    ) {
        // Atmospheric portrait backdrop image with theme-aware frosted veil
        SubcomposeAsyncImage(
            model = URL_SLEEP_BACKDROP,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = {
                ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp))
            },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isNight) {
                        Brush.verticalGradient(
                            listOf(Color(0xBB050A17), Color(0xD6070E20), Color(0xEA050812)),
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color(0xE8F8FAFC), Color(0xF0EFF6FF), Color(0xF5F8FAFC)),
                        )
                    },
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sleep_mode_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = inkPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep Mode",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = inkPrimary,
                    )
                    Text(
                        text = "Bedtime preparation & quiet sanctuary",
                        style = MaterialTheme.typography.bodySmall,
                        color = inkMuted,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "header_greeting") {
                    Text(
                        text = "Want to sleep? Great decision! So:",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 30.sp,
                        ),
                        color = inkPrimary,
                    )
                }

                // Saved Reusable Sleep Templates — Clean vertical selectable list
                if (savedTemplates.isNotEmpty()) {
                    item(key = "saved_templates_section") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (isNight) Color(0xCC0F172A) else Color.White.copy(alpha = 0.95f),
                            border = BorderStroke(
                                1.dp,
                                if (isNight) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Saved Settings",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = inkPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accent.copy(alpha = if (isNight) 0.22f else 0.12f),
                                    ) {
                                        Text(
                                            text = "${savedTemplates.size} saved",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Select a preset below to load its sleep type, duration, alarm, and morning note.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkMuted,
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    savedTemplates.forEach { tpl ->
                                        val isSelected = selectedTemplateId == tpl.id
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = when {
                                                isSelected -> accent.copy(alpha = if (isNight) 0.18f else 0.08f)
                                                isNight -> Color.White.copy(alpha = 0.05f)
                                                else -> Color(0xFFF8FAFC)
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = when {
                                                    isSelected -> accent
                                                    isNight -> Color.White.copy(alpha = 0.12f)
                                                    else -> Color(0xFFE2E8F0)
                                                },
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    selectedTemplateId = tpl.id
                                                    sleepType = tpl.sleepType
                                                    targetMinutes = tpl.targetMinutes
                                                    if (tpl.alarmId > 0L) {
                                                        activeAlarmId = tpl.alarmId
                                                    }
                                                    activeAlarmTimeLabel = tpl.alarmLabel.ifBlank { null }
                                                    wakeNote = tpl.wakeNote
                                                    validationMessage = "Loaded \"${tpl.name}\""
                                                }
                                                .testTag("sleep_template_card_${tpl.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) {
                                                        Icons.Rounded.CheckCircle
                                                    } else {
                                                        Icons.Rounded.RadioButtonUnchecked
                                                    },
                                                    contentDescription = if (isSelected) "Selected" else "Select template ${tpl.name}",
                                                    tint = if (isSelected) accent else inkMuted,
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(22.dp),
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = tpl.name,
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        color = inkPrimary,
                                                    )
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        val pills = buildList {
                                                            add(if (tpl.sleepType == "NAP") "Nap" else "Main Sleep")
                                                            add(FormatUtils.formatMinutesReadable(tpl.targetMinutes))
                                                            if (tpl.alarmLabel.isNotBlank()) add("Alarm ${tpl.alarmLabel}")
                                                        }
                                                        pills.forEach { pill ->
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = if (isNight) Color.White.copy(alpha = 0.09f) else Color(0xFFEFF6FF),
                                                            ) {
                                                                Text(
                                                                    text = pill,
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = FontWeight.SemiBold,
                                                                    ),
                                                                    color = if (isNight) Color(0xFF93C5FD) else accent,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (tpl.description.isNotBlank()) {
                                                        Text(
                                                            text = tpl.description,
                                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                                            color = inkMuted,
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (selectedTemplateId == tpl.id) selectedTemplateId = null
                                                        onDeleteTemplate(tpl.id)
                                                    },
                                                    modifier = Modifier.testTag("delete_sleep_template_${tpl.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete template ${tpl.name}",
                                                        tint = inkMuted,
                                                        modifier = Modifier.size(19.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedTemplateId != null && canStartSleep) {
                                    val selName = savedTemplates.firstOrNull { it.id == selectedTemplateId }?.name.orEmpty()
                                    Button(
                                        onClick = {
                                            validationMessage = null
                                            transitionStage = 1
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = chipSelectedFg,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("sleep_use_selected_template_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bedtime,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (selName.isNotBlank()) "Use Selected & Start Sleep" else "Start Sleep",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Sleep Kind (Main vs Nap)
                item(key = "sleep_kind") {
                    SleepModeSectionCard(
                        number = "1",
                        title = "What kind of sleep are you about to get?",
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SleepKindOptionCard(
                                title = "Main Sleep",
                                subtitle = "Night Sleep",
                                iconUrl = URL_MAIN_SLEEP_ICON,
                                selected = sleepType == "MAIN",
                                onClick = {
                                    sleepType = "MAIN"
                                    if (targetMinutes < 180) targetMinutes = 480
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sleep_kind_main"),
                            )
                            SleepKindOptionCard(
                                title = "Nap",
                                subtitle = "Short Daytime Sleep",
                                iconUrl = URL_NAP_SLEEP_ICON,
                                selected = sleepType == "NAP",
                                onClick = {
                                    sleepType = "NAP"
                                    if (targetMinutes > 180) targetMinutes = 30
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sleep_kind_nap"),
                            )
                        }
                    }
                }

                // 2. Pre-Sleep Routine Checklist
                item(key = "presleep_checklist") {
                    val doneCount = preSleepTasks.count { completedTaskIds[it.id] == true }
                    SleepModeSectionCard(
                        number = "2",
                        title = "Did you complete the following before sleep?",
                        badgeText = when {
                            preSleepTasks.isEmpty() -> null
                            sleepType == "NAP" -> "Optional for nap"
                            else -> "$doneCount of ${preSleepTasks.size} tasks done"
                        },
                    ) {
                        if (preSleepTasks.isEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "You haven't added any custom pre-sleep routine steps yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkMuted,
                                )
                                OutlinedButton(
                                    onClick = onOpenSettingsRoutine,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                    modifier = Modifier.height(44.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Add Routine in Settings",
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                preSleepTasks.forEach { task ->
                                    val checked = completedTaskIds[task.id] == true
                                    SleepChecklistRow(
                                        task = task,
                                        checked = checked,
                                        onToggle = { completedTaskIds[task.id] = !checked },
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Target Sleep Time
                item(key = "target_time") {
                    val presets = if (sleepType == "MAIN") {
                        listOf(360, 420, 450, 480, 540)
                    } else {
                        listOf(20, 30, 45, 60, 90)
                    }
                    val wakePreview = remember(targetMinutes) {
                        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, targetMinutes) }
                        SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
                    }
                    SleepModeSectionCard(
                        number = "3",
                        title = "How much sleep time is your target?",
                        leadingIconUrl = URL_TARGET_TIME_ICON,
                        badgeText = "Target wake ~$wakePreview",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                presets.forEach { mins ->
                                    val selected = targetMinutes == mins
                                    FilterChip(
                                        selected = selected,
                                        onClick = { targetMinutes = mins },
                                        label = {
                                            Text(
                                                text = FormatUtils.formatMinutesReadable(mins),
                                                fontWeight = FontWeight.Bold,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent,
                                            selectedLabelColor = chipSelectedFg,
                                            containerColor = chipBg,
                                            labelColor = inkPrimary,
                                        ),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(
                                    onClick = {
                                        val step = if (sleepType == "MAIN") 15 else 5
                                        targetMinutes = (targetMinutes - step).coerceAtLeast(10)
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(chipBg),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease target time", tint = inkPrimary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = FormatUtils.formatMinutesReadable(targetMinutes),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = inkPrimary,
                                    )
                                    Text(
                                        text = "Recommended calm window",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkMuted,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val step = if (sleepType == "MAIN") 15 else 5
                                        targetMinutes = (targetMinutes + step).coerceAtMost(720)
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(chipBg),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase target time", tint = inkPrimary)
                                }
                            }
                        }
                    }
                }

                // 4. Wake-Up Alarm
                item(key = "wake_alarm") {
                    SleepModeSectionCard(
                        number = "4",
                        title = "Wake-Up Alarm",
                        leadingIconUrl = URL_WAKE_ALARM_ICON,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (activeAlarmTimeLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = emerald.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, emerald.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = emerald,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Alarm Active • $activeAlarmTimeLabel",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = inkPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { showAlarmEditor = true },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeAlarmTimeLabel != null) chipBg else accent,
                                    contentColor = if (activeAlarmTimeLabel != null) inkPrimary else chipSelectedFg,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sleep_mode_set_alarm_btn"),
                            ) {
                                Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (activeAlarmTimeLabel != null) "Adjust Wake-Up Alarm" else "Set Wake-Up Alarm",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // 5. Listen something while sleep?
                item(key = "listen_audio") {
                    SleepModeSectionCard(
                        number = "5",
                        title = "Listen something while sleep?",
                        leadingIconUrl = URL_LISTEN_SLEEP_ICON,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("Explore", "Library").forEachIndexed { idx, tabTitle ->
                                    val selected = audioTab == idx
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) accent else chipBg,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { audioTab = idx },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = tabTitle,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) chipSelectedFg else inkPrimary,
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedTrack != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = accent.copy(alpha = if (isNight) 0.18f else 0.12f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Selected: ${selectedTrack?.title}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = { selectedTrack = null }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear selected track", tint = inkPrimary)
                                        }
                                    }
                                }
                            }

                            if (audioTab == 0) {
                                val playableExplore = remember(exploreTracks) {
                                    exploreTracks.filter { it.audioUrl.isNotBlank() }.take(12)
                                }
                                if (playableExplore.isEmpty()) {
                                    Text(
                                        text = "No cloud sleep tracks loaded yet — you can mix ambient nature sounds below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkMuted,
                                    )
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(playableExplore, key = { it.id }) { item ->
                                            val isSelected = selectedTrack?.uri == item.audioUrl || selectedTrack?.title == item.title
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) accent.copy(alpha = if (isNight) 0.28f else 0.16f) else chipBg,
                                                border = BorderStroke(1.dp, if (isSelected) accent else if (isNight) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)),
                                                modifier = Modifier
                                                    .width(150.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        selectedTrack = if (isSelected) null else item.toPlayableTrackEntity()
                                                    },
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        text = item.title,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = inkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = item.artist.ifBlank { item.category },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                val playableLib = remember(libraryTracks) {
                                    libraryTracks.filter { it.isPlayableInApp }.take(12)
                                }
                                if (playableLib.isEmpty()) {
                                    Text(
                                        text = "Your local library has no imported tracks yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkMuted,
                                    )
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(playableLib, key = { it.id }) { tr ->
                                            val isSelected = selectedTrack?.id == tr.id
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) accent.copy(alpha = if (isNight) 0.28f else 0.16f) else chipBg,
                                                border = BorderStroke(1.dp, if (isSelected) accent else if (isNight) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)),
                                                modifier = Modifier
                                                    .width(150.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        selectedTrack = if (isSelected) null else tr
                                                    },
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        text = tr.title,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = inkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = tr.artist.ifBlank { "My Library" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Optional calm ambient sounds:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = inkMuted,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AmbientTemplates.all.take(6).forEach { sound ->
                                    val on = (selectedAmbients[sound.id] ?: 0f) > 0f
                                    FilterChip(
                                        selected = on,
                                        onClick = {
                                            if (on) selectedAmbients.remove(sound.id)
                                            else selectedAmbients[sound.id] = 0.55f
                                        },
                                        label = { Text(sound.title, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = emerald.copy(alpha = 0.9f),
                                            selectedLabelColor = if (isNight) Color(0xFF061024) else Color.White,
                                            containerColor = chipBg,
                                            labelColor = inkPrimary,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Notes for wake-up notice
                item(key = "wake_notes") {
                    SleepModeSectionCard(
                        number = "6",
                        title = "Any notes for wake-up notice?",
                        leadingIconUrl = URL_WAKE_NOTES_ICON,
                    ) {
                        OutlinedTextField(
                            value = wakeNote,
                            onValueChange = { wakeNote = it.take(300) },
                            placeholder = {
                                Text(
                                    text = "e.g., Drink water, pray Fajr, check morning notes…",
                                    color = inkMuted,
                                )
                            },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = inkPrimary,
                                unfocusedTextColor = inkPrimary,
                                focusedBorderColor = accent,
                                unfocusedBorderColor = if (isNight) Color.White.copy(alpha = 0.25f) else Color(0xFFCBD5E1),
                                cursorColor = accent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 7. Start Sleep CTA + Save This Setting + Validation Hint
                item(key = "start_sleep_cta") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!canStartSleep) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFEF3C7).copy(alpha = if (isNight) 0.16f else 0.95f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth().testTag("sleep_missing_fields_hint"),
                            ) {
                                Text(
                                    text = "Complete required items before starting: ${missingFields.joinToString(", ")}.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isNight) Color(0xFFFCD34D) else Color(0xFF92400E),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        } else if (!validationMessage.isNullOrBlank()) {
                            Text(
                                text = validationMessage!!,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = emerald,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            shadowElevation = if (canStartSleep) 8.dp else 1.dp,
                            border = BorderStroke(
                                1.5.dp,
                                when {
                                    !canStartSleep -> inkMuted.copy(alpha = 0.35f)
                                    isNight -> Color(0xFF60A5FA).copy(alpha = 0.55f)
                                    else -> Color(0xFF1D4ED8).copy(alpha = 0.35f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 78.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(enabled = canStartSleep) {
                                    validationMessage = null
                                    transitionStage = 1
                                }
                                .testTag("sleep_mode_start_btn"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (canStartSleep) {
                                            Brush.horizontalGradient(
                                                if (isNight) listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF38BDF8))
                                                else listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF0EA5E9)),
                                            )
                                        } else {
                                            Brush.horizontalGradient(
                                                if (isNight) listOf(Color(0xFF334155), Color(0xFF475569))
                                                else listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1)),
                                            )
                                        },
                                    )
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    SubcomposeAsyncImage(
                                        model = URL_START_SLEEP_BTN,
                                        contentDescription = "Start Sleep",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                        loading = {
                                            ShimmerSkeletonBox(
                                                modifier = Modifier.fillMaxSize(),
                                                shape = RoundedCornerShape(14.dp),
                                            )
                                        },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Start Sleep",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = if (!canStartSleep) {
                                                "Set ${missingFields.joinToString(" & ")} first"
                                            } else if (sleepType == "NAP") {
                                                "Begin your ${FormatUtils.formatMinutesReadable(targetMinutes)} calming nap"
                                            } else {
                                                "Dim screen & begin your peaceful night rest"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.90f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.22f),
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Bedtime,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                templateNameDraft = if (sleepType == "NAP") "My Power Nap" else "Nightly Sleep Routine"
                                templateDescDraft = ""
                                showSaveTemplateDialog = true
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sleep_save_template_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Save This Setting",
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        Text(
                            text = if (canStartSleep) {
                                "Tap Start Sleep to begin your 5-second calm countdown"
                            } else {
                                "Fill required steps above to unlock Start Sleep"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = inkMuted,
                        )
                    }
                }
            }
        }

        // Non-looping 2-Stage Pure White Screen Transition Animations
        if (transitionStage > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .testTag("sleep_mode_transition_overlay"),
                contentAlignment = Alignment.Center,
            ) {
                if (transitionStage == 1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OneShotGifPlayer(
                            url = URL_SLEEP_GIF_1,
                            onFinished = { /* driven by 5s countdown */ },
                            contentDescription = "Sleep transition part 1",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(220.dp),
                        )
                        Text(
                            text = "Have a good dream",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                        ) {
                            Text(
                                text = "Sleep session is starting in $countdownSeconds second${if (countdownSeconds == 1) "" else "s"}...",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1D4ED8),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }
                } else {
                    OneShotGifPlayer(
                        url = URL_SLEEP_GIF_2,
                        onFinished = {
                            transitionStage = 0
                            onStartSleepSession(
                                sleepType,
                                targetMinutes,
                                activeAlarmId,
                                selectedTrack,
                                selectedAmbients.toMap(),
                                wakeNote.trim(),
                            )
                        },
                        contentDescription = "Sleep transition part 2",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .aspectRatio(1f),
                    )
                }
            }
        }
    }

    if (showSaveTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Save Sleep Setting", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Summary",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Type: ${if (sleepType == "NAP") "Nap" else "Main Sleep"} • Duration: ${FormatUtils.formatMinutesReadable(targetMinutes)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "Alarm: ${activeAlarmTimeLabel ?: "Not set"}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (wakeNote.isNotBlank()) {
                                Text(
                                    text = "Note: ${wakeNote.trim()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = templateNameDraft,
                        onValueChange = { templateNameDraft = it.take(60) },
                        label = { Text("Template Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sleep_template_name_input"),
                    )
                    OutlinedTextField(
                        value = templateDescDraft,
                        onValueChange = { templateDescDraft = it.take(180) },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("sleep_template_desc_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (templateNameDraft.trim().isNotEmpty()) {
                            val savedName = templateNameDraft.trim()
                            pendingSelectTemplateName = savedName
                            onSaveTemplate(
                                savedName,
                                templateDescDraft.trim(),
                                sleepType,
                                targetMinutes,
                                activeAlarmId,
                                activeAlarmTimeLabel.orEmpty(),
                                wakeNote.trim(),
                            )
                            validationMessage = "Saved \"$savedName\" to Saved Settings"
                            showSaveTemplateDialog = false
                        }
                    },
                    enabled = templateNameDraft.trim().isNotEmpty(),
                    modifier = Modifier.testTag("sleep_template_confirm_save_btn"),
                ) {
                    Text("Save Template")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAlarmEditor) {
        val defaultWakeCal = remember(targetMinutes) {
            Calendar.getInstance().apply { add(Calendar.MINUTE, targetMinutes) }
        }
        AlarmEditorDialog(
            initial = AlarmEntity(
                id = activeAlarmId,
                hour = defaultWakeCal.get(Calendar.HOUR_OF_DAY),
                minute = defaultWakeCal.get(Calendar.MINUTE),
                label = if (sleepType == "NAP") "Nap Wake-Up" else "Sleep Wake-Up",
                repeatDaysMask = 0,
                isOneShotSleepWake = true,
            ),
            hasForceClosePin = hasForceClosePin,
            ringtones = availableRingtones,
            onDismiss = { showAlarmEditor = false },
            onSave = { edited, cfg, newPin ->
                val sleepAlarm = edited.copy(
                    repeatDaysMask = 0,
                    isOneShotSleepWake = true,
                    enabled = true,
                )
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, sleepAlarm.hour)
                    set(Calendar.MINUTE, sleepAlarm.minute)
                }
                activeAlarmTimeLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
                showAlarmEditor = false
                onSaveAlarmWithChallenge(sleepAlarm, cfg, newPin) { savedId ->
                    activeAlarmId = savedId
                }
            },
        )
    }
}

@Composable
fun ActiveSleepModeOverlay(
    preferences: UserPreferences,
    alarms: List<AlarmEntity>,
    playback: PlaybackSnapshot,
    onTogglePlayPause: () -> Unit,
    onWakeUp: () -> Unit,
) {
    val context = LocalContext.current

    // Gently absorb unintended back presses while sleeping cleanly without throwing errors
    BackHandler { }

    // Ultra-dim screen brightness while asleep, automatically restoring prior window brightness on exit
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        if (window != null) {
            val lp = window.attributes
            lp.screenBrightness = 0.01f
            window.attributes = lp
        }
        onDispose {
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = originalBrightness
                window.attributes = lp
            }
        }
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val startedAt = preferences.sleepModeStartedAtMs.takeIf { it > 0L } ?: nowMs
    val elapsedSec = ((nowMs - startedAt) / 1000L).coerceAtLeast(0L)
    val hrs = elapsedSec / 3600L
    val mins = (elapsedSec % 3600L) / 60L
    val secs = elapsedSec % 60L
    val timerText = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)

    val linkedAlarm = remember(preferences.sleepModeAlarmId, alarms) {
        if (preferences.sleepModeAlarmId > 0L) alarms.firstOrNull { it.id == preferences.sleepModeAlarmId } else null
    }
    val alarmTimeText = remember(linkedAlarm) {
        linkedAlarm?.let { a ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, a.hour)
                set(Calendar.MINUTE, a.minute)
            }
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020408))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("active_sleep_mode_overlay"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF0F172A),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = Color(0xFF60A5FA).copy(alpha = 0.78f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Sleeping…",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                    text = if (preferences.sleepModeType == "NAP") {
                        "Short Daytime Nap • Target ${FormatUtils.formatMinutesReadable(preferences.sleepModeTargetMinutes)}"
                    } else {
                        "Night Sleep • Target ${FormatUtils.formatMinutesReadable(preferences.sleepModeTargetMinutes)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.50f),
                )
            }

            Text(
                text = timerText,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Light,
                    letterSpacing = 2.sp,
                ),
                color = Color.White.copy(alpha = 0.78f),
            )

            if (alarmTimeText != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF0F172A),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = Color(0xFF60A5FA).copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Wake-Up Alarm: $alarmTimeText",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }

            if (preferences.sleepModeWakeNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0A101E),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Wake-up note",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF60A5FA).copy(alpha = 0.75f),
                        )
                        Text(
                            text = preferences.sleepModeWakeNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }

            if (playback.activeTrack != null || playback.activeAmbientLevels.isNotEmpty()) {
                OutlinedButton(
                    onClick = onTogglePlayPause,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier.height(44.dp),
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (playback.isPlaying) "Pause Audio" else "Resume Audio",
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Button(
            onClick = onWakeUp,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1E293B),
                contentColor = Color.White,
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .height(54.dp)
                .testTag("sleep_mode_woke_up_btn"),
        ) {
            Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = Color(0xFFFDE047),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Woke Up?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SleepModeSectionCard(
    number: String,
    title: String,
    leadingIconUrl: String? = null,
    badgeText: String? = null,
    content: @Composable () -> Unit,
) {
    val isNight = SmileTheme.colors.isNight
    val cardColor = if (isNight) Color(0x990D162B) else Color.White.copy(alpha = 0.90f)
    val cardBorder = if (isNight) Color.White.copy(alpha = 0.14f) else Color(0xFFDBEAFE)
    val accent = if (isNight) Color(0xFF93C5FD) else MaterialTheme.colorScheme.primary
    val titleInk = if (isNight) Color.White else Color(0xFF0F172A)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardColor,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = if (isNight) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!leadingIconUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = leadingIconUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        loading = {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(10.dp))
                        },
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = if (isNight) 0.22f else 0.14f),
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = number,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$number. $title",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = titleInk,
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent,
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun SleepKindOptionCard(
    title: String,
    subtitle: String,
    iconUrl: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isNight = SmileTheme.colors.isNight
    val accent = if (isNight) Color(0xFF60A5FA) else MaterialTheme.colorScheme.primary
    val bg = when {
        selected && isNight -> accent.copy(alpha = 0.22f)
        selected -> accent.copy(alpha = 0.12f)
        isNight -> Color.White.copy(alpha = 0.08f)
        else -> Color(0xFFF1F5F9)
    }
    val borderColor = if (selected) accent else if (isNight) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)
    val inkPrimary = if (isNight) Color.White else Color(0xFF0F172A)
    val inkMuted = if (isNight) Color.White.copy(alpha = 0.72f) else Color(0xFF475569)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubcomposeAsyncImage(
                model = iconUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp)),
                loading = {
                    ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(14.dp))
                },
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = inkPrimary,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SleepChecklistRow(
    task: PreSleepTask,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val isNight = SmileTheme.colors.isNight
    val emerald = if (isNight) Color(0xFF22C55E) else Color(0xFF15803D)
    val inkPrimary = if (isNight) Color.White else Color(0xFF0F172A)
    val inkMuted = if (isNight) Color.White.copy(alpha = 0.70f) else Color(0xFF475569)

    val decodedBmp = remember(task.coverImageSource) {
        if (task.coverImageSource.startsWith("data:image/")) {
            runCatching {
                val b64 = task.coverImageSource.substringAfter("base64,", "")
                val raw = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(raw, 0, raw.size)
            }.getOrNull()
        } else null
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            checked -> emerald.copy(alpha = if (isNight) 0.16f else 0.11f)
            isNight -> Color.White.copy(alpha = 0.08f)
            else -> Color(0xFFF1F5F9)
        },
        border = BorderStroke(
            0.8.dp,
            if (checked) emerald.copy(alpha = 0.5f) else if (isNight) Color.White.copy(alpha = 0.14f) else Color(0xFFCBD5E1),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isNight) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    decodedBmp != null -> Image(
                        bitmap = decodedBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    task.coverImageSource.startsWith("https://") -> SubcomposeAsyncImage(
                        model = task.coverImageSource,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(10.dp))
                        },
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.SelfImprovement,
                        contentDescription = null,
                        tint = if (isNight) Color(0xFF93C5FD) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = listOfNotNull(
                    task.importance.takeIf { it.isNotBlank() },
                    task.timeTakenText.takeIf { it.isNotBlank() },
                    task.scheduledTimeText.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = emerald,
                    uncheckedColor = if (isNight) Color.White.copy(alpha = 0.65f) else Color(0xFF64748B),
                    checkmarkColor = if (isNight) Color(0xFF061024) else Color.White,
                ),
            )
        }
    }
}
