package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.data.TrackSourceType
import com.example.data.UserPreferences
import com.example.data.decodeMixerLevels
import com.example.ui.RingtoneOption
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.OneShotGifPlayer
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.TrackArtworkThumb
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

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

private const val ARABIC_SLEEP_DUA = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا"
private const val ARABIC_SLEEP_TRANSLIT = "Bismika Allahumma amootu wa ahya"
private const val ARABIC_SLEEP_MEANING = "In Your name, O Allah, I sleep and I wake."

private data class SleepAlarmEditorTarget(
    val existing: AlarmEntity?,
    val defaultHour: Int,
    val defaultMinute: Int,
    val isPrimary: Boolean,
    val stageNumber: Int,
)

private data class MonochromeStar(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val phase: Float,
)

private val MONOCHROME_STARS = listOf(
    MonochromeStar(0.12f, 0.14f, 1.8f, 0.1f),
    MonochromeStar(0.28f, 0.08f, 2.4f, 0.4f),
    MonochromeStar(0.47f, 0.16f, 1.5f, 0.7f),
    MonochromeStar(0.71f, 0.11f, 2.2f, 0.25f),
    MonochromeStar(0.86f, 0.19f, 1.9f, 0.85f),
    MonochromeStar(0.19f, 0.34f, 1.4f, 0.55f),
    MonochromeStar(0.62f, 0.29f, 2.0f, 0.9f),
    MonochromeStar(0.88f, 0.41f, 1.6f, 0.35f),
    MonochromeStar(0.10f, 0.58f, 2.1f, 0.65f),
    MonochromeStar(0.38f, 0.66f, 1.3f, 0.15f),
    MonochromeStar(0.78f, 0.61f, 2.2f, 0.45f),
    MonochromeStar(0.24f, 0.82f, 1.7f, 0.75f),
    MonochromeStar(0.69f, 0.86f, 1.9f, 0.05f),
)

@Composable
private fun SleepMonochromeAnimatedCanvas(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "sleep_mono_canvas")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sleep_halo_pulse",
    )
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sleep_star_twinkle",
    )

    Canvas(modifier = modifier) {
        val ringCenter = Offset(size.width * 0.5f, size.height * 0.20f)
        val baseRadius = size.minDimension * (0.28f + 0.04f * pulse)
        val ringColor = if (isDark) Color.White else Color(0xFF09090B)

        drawCircle(
            color = ringColor.copy(alpha = if (isDark) 0.04f else 0.03f),
            radius = baseRadius * 1.45f,
            center = ringCenter,
        )
        drawCircle(
            color = ringColor.copy(alpha = if (isDark) 0.08f else 0.05f),
            radius = baseRadius,
            center = ringCenter,
            style = Stroke(width = 1.5f),
        )
        drawCircle(
            color = ringColor.copy(alpha = if (isDark) 0.05f else 0.04f),
            radius = baseRadius * 0.68f,
            center = ringCenter,
            style = Stroke(width = 1.0f),
        )

        MONOCHROME_STARS.forEach { star ->
            val wave = ((twinkle + star.phase) % 1f)
            val intensity = 1f - kotlin.math.abs(wave * 2f - 1f)
            val alpha = if (isDark) {
                0.15f + 0.55f * intensity
            } else {
                0.05f + 0.10f * intensity
            }
            drawCircle(
                color = ringColor.copy(alpha = alpha),
                radius = star.radius.dp.toPx() * (0.85f + 0.25f * intensity),
                center = Offset(size.width * star.xFraction, size.height * star.yFraction),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepModeScreen(
    preferences: UserPreferences,
    alarms: List<AlarmEntity>,
    exploreTracks: List<CloudExploreTrack>,
    libraryTracks: List<TrackEntity>,
    availableRingtones: List<RingtoneOption>,
    playback: PlaybackSnapshot,
    currentMusicVolume: Float,
    hasForceClosePin: Boolean,
    onSaveAlarmWithChallenge: (AlarmEntity, AlarmChallengeConfig, String?, Boolean, (Long) -> Unit) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onTogglePreviewTrack: (TrackEntity) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onTogglePreviewAmbient: (String, Float) -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onStopPreview: () -> Unit,
    onRestoreTemplateAlarms: (SleepTemplate, (List<Long>) -> Unit) -> Unit,
    onOpenSettingsRoutine: () -> Unit,
    onStartSleepSession: (
        sleepType: String,
        targetMinutes: Int,
        alarmIds: List<Long>,
        selectedTrack: TrackEntity?,
        selectedAmbientLevels: Map<String, Float>,
        musicVolume: Float,
        wakeNote: String,
    ) -> Unit,
    onSaveTemplate: (
        name: String,
        description: String,
        sleepType: String,
        targetMinutes: Int,
        alarmIds: List<Long>,
        alarmLabel: String,
        selectedTrack: TrackEntity?,
        musicVolume: Float,
        ambientLevels: Map<String, Float>,
        wakeNote: String,
    ) -> Unit,
    onDeleteTemplate: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isNight = SmileTheme.colors.isNight

    // Pure White & Black Monochrome Tokens
    val bgBase = if (isNight) Color(0xFF050507) else Color(0xFFFAFAFA)
    val cardSurface = if (isNight) Color(0xFF111115) else Color(0xFFFFFFFF)
    val softSurface = if (isNight) Color.White.copy(alpha = 0.06f) else Color(0xFFF4F4F5)
    val borderSubtle = if (isNight) Color.White.copy(alpha = 0.14f) else Color(0xFFE4E4E7)
    val primaryFill = if (isNight) Color.White else Color(0xFF09090B)
    val primaryOnFill = if (isNight) Color(0xFF09090B) else Color.White
    val inkPrimary = if (isNight) Color.White else Color(0xFF09090B)
    val inkMuted = if (isNight) Color.White.copy(alpha = 0.66f) else Color(0xFF52525B)
    val activeGreen = if (isNight) Color(0xFF22C55E) else Color(0xFF15803D)

    LaunchedEffect(Unit) {
        CosmeticMediaSupport.fetchRawFile(context, URL_SLEEP_GIF_1)
        CosmeticMediaSupport.fetchRawFile(context, URL_SLEEP_GIF_2)
    }

    var transitionStage by remember { mutableIntStateOf(0) } // 0=Setup, 1=Dua+TTS/Countdown, 2=GIF2
    var countdownSeconds by remember { mutableIntStateOf(5) }
    var duaStatusLabel by remember { mutableStateOf("Preparing bedtime Dua…") }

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

    // Multi-stage wake-up alarms: index 0 = Primary Main Alarm, index 1+ = Backup alarms
    var sleepAlarmIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var editorTarget by remember { mutableStateOf<SleepAlarmEditorTarget?>(null) }
    val resolvedAlarms = remember(sleepAlarmIds, alarms) {
        sleepAlarmIds.mapNotNull { id -> alarms.firstOrNull { it.id == id } }
    }

    var audioTab by remember { mutableIntStateOf(0) } // 0=Explore, 1=Library
    var selectedTrack by remember { mutableStateOf<TrackEntity?>(null) }
    val selectedAmbients = remember { mutableStateMapOf<String, Float>() }
    var musicVolume by remember(currentMusicVolume) {
        mutableFloatStateOf(currentMusicVolume.coerceIn(0f, 1f))
    }
    var ambientMasterVolume by remember(playback.ambientVolume) {
        mutableFloatStateOf(playback.ambientVolume.coerceIn(0f, 1f))
    }
    var wakeNote by remember { mutableStateOf("") }

    val missingFields = remember(sleepType, targetMinutes, resolvedAlarms.size, sleepAlarmIds.size) {
        buildList {
            if (sleepType != "MAIN" && sleepType != "NAP") add("sleep type")
            if (targetMinutes <= 0) add("target sleep time")
            if (resolvedAlarms.isEmpty() && sleepAlarmIds.isEmpty()) add("wake-up alarm")
        }
    }
    val canStartSleep = missingFields.isEmpty()

    val launchSleepSessionNow: () -> Unit = {
        transitionStage = 0
        onStartSleepSession(
            sleepType,
            targetMinutes,
            sleepAlarmIds,
            selectedTrack,
            selectedAmbients.toMap(),
            musicVolume,
            wakeNote.trim(),
        )
    }

    // Countdown driver when in NAP mode (skips Arabic Dua & TTS)
    LaunchedEffect(transitionStage, sleepType) {
        if (transitionStage == 1 && sleepType == "NAP") {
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

    // Arabic Bedtime Dua + "Good night" TTS driver ONLY for MAIN Sleep
    if (transitionStage == 1 && sleepType == "MAIN") {
        val mainHandler = remember { Handler(Looper.getMainLooper()) }
        DisposableEffect(Unit) {
            var disposed = false
            var ttsEngine: TextToSpeech? = null
            ttsEngine = TextToSpeech(context) { status ->
                if (disposed) return@TextToSpeech
                if (status != TextToSpeech.SUCCESS) {
                    mainHandler.post {
                        duaStatusLabel = "Starting peaceful sleep…"
                        if (!disposed && transitionStage == 1) transitionStage = 2
                    }
                    return@TextToSpeech
                }
                val engine = ttsEngine ?: return@TextToSpeech
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == "sleep_dua") {
                                duaStatusLabel = "Reciting bedtime Dua…"
                            } else if (utteranceId == "sleep_goodnight") {
                                duaStatusLabel = "Good night…"
                            }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (disposed || transitionStage != 1) return@post
                            if (utteranceId == "sleep_dua") {
                                val enRes = engine.setLanguage(Locale.US)
                                if (enRes != TextToSpeech.LANG_MISSING_DATA && enRes != TextToSpeech.LANG_NOT_SUPPORTED) {
                                    engine.setSpeechRate(0.90f)
                                    engine.speak("Good night", TextToSpeech.QUEUE_FLUSH, null, "sleep_goodnight")
                                } else {
                                    transitionStage = 2
                                }
                            } else {
                                transitionStage = 2
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            if (!disposed && transitionStage == 1) {
                                transitionStage = 2
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post {
                            if (!disposed && transitionStage == 1) {
                                transitionStage = 2
                            }
                        }
                    }
                })

                val arSaudi = Locale("ar", "SA")
                val arFallback = Locale("ar")
                val arRes = engine.setLanguage(arSaudi).let { r ->
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(arFallback)
                    } else {
                        r
                    }
                }
                engine.setSpeechRate(0.86f)
                if (arRes != TextToSpeech.LANG_MISSING_DATA && arRes != TextToSpeech.LANG_NOT_SUPPORTED) {
                    val spoke = engine.speak(ARABIC_SLEEP_DUA, TextToSpeech.QUEUE_FLUSH, null, "sleep_dua")
                    if (spoke == TextToSpeech.ERROR) {
                        mainHandler.post { if (!disposed && transitionStage == 1) transitionStage = 2 }
                    }
                } else {
                    // Graceful fallback if device has no Arabic TTS voice pack installed
                    engine.setLanguage(Locale.US)
                    val spoke = engine.speak(
                        "$ARABIC_SLEEP_TRANSLIT. Good night.",
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "sleep_goodnight",
                    )
                    if (spoke == TextToSpeech.ERROR) {
                        mainHandler.post { if (!disposed && transitionStage == 1) transitionStage = 2 }
                    }
                }
            }
            onDispose {
                disposed = true
                runCatching {
                    ttsEngine?.stop()
                    ttsEngine?.shutdown()
                }
            }
        }
        // Safety timeout so TTS never hangs transition indefinitely
        LaunchedEffect(Unit) {
            delay(10_500L)
            if (transitionStage == 1 && sleepType == "MAIN") {
                transitionStage = 2
            }
        }
    }

    // Safety timeout on Stage 2 in case GIF fails offline
    LaunchedEffect(transitionStage) {
        if (transitionStage == 2) {
            delay(6500L)
            if (transitionStage == 2) {
                launchSleepSessionNow()
            }
        }
    }

    BackHandler(enabled = transitionStage == 0) {
        onStopPreview()
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBase)
            .testTag("sleep_mode_setup_screen"),
    ) {
        SleepMonochromeAnimatedCanvas(
            isDark = isNight,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Minimalist Monochrome Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        onStopPreview()
                        onDismiss()
                    },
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
                        text = "Bedtime preparation & monochrome sanctuary",
                        style = MaterialTheme.typography.bodySmall,
                        color = inkMuted,
                    )
                }
                if (playback.isPlaying || playback.isAmbientPlaying) {
                    TextButton(onClick = onStopPreview) {
                        Text(
                            text = "Stop Preview",
                            color = inkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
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

                // Saved Reusable Sleep Settings (Sleep Type, Target Duration, Wake Alarms, Audio Mix & Wake Note — NEVER Tasks)
                if (savedTemplates.isNotEmpty()) {
                    item(key = "saved_templates_section") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cardSurface,
                            border = BorderStroke(1.dp, borderSubtle),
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
                                        color = primaryFill.copy(alpha = if (isNight) 0.14f else 0.08f),
                                    ) {
                                        Text(
                                            text = "${savedTemplates.size} saved",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = inkPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Tap a preset to load its sleep type, target time, wake alarms, audio, and wake-up note.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkMuted,
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    savedTemplates.forEach { tpl ->
                                        val isSelected = selectedTemplateId == tpl.id
                                        val decodedAmbients = remember(tpl.ambientLevelsJson) {
                                            decodeMixerLevels(tpl.ambientLevelsJson)
                                        }
                                        val alarmCount = tpl.alarmSpecs.size.coerceAtLeast(
                                            if (tpl.alarmId > 0L || tpl.alarmLabel.isNotBlank()) 1 else 0,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) primaryFill.copy(alpha = if (isNight) 0.12f else 0.06f) else softSurface,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.6.dp else 1.dp,
                                                color = if (isSelected) primaryFill else borderSubtle,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    selectedTemplateId = tpl.id
                                                    sleepType = tpl.sleepType
                                                    targetMinutes = tpl.targetMinutes
                                                    wakeNote = tpl.wakeNote
                                                    musicVolume = tpl.musicVolume.coerceIn(0f, 1f)
                                                    selectedAmbients.clear()
                                                    selectedAmbients.putAll(decodedAmbients)
                                                    selectedTrack = resolveTemplateTrack(tpl, exploreTracks, libraryTracks)
                                                    onRestoreTemplateAlarms(tpl) { restoredIds ->
                                                        sleepAlarmIds = restoredIds
                                                    }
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
                                                    tint = if (isSelected) inkPrimary else inkMuted,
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
                                                            if (alarmCount > 0) {
                                                                add(
                                                                    if (tpl.alarmLabel.isNotBlank()) "Alarm: ${tpl.alarmLabel}"
                                                                    else "$alarmCount alarm(s)",
                                                                )
                                                            }
                                                            if (tpl.trackTitle.isNotBlank()) {
                                                                add("Audio: ${tpl.trackTitle}")
                                                            }
                                                            if (decodedAmbients.isNotEmpty()) {
                                                                add("${decodedAmbients.size} ambient")
                                                            }
                                                        }
                                                        pills.forEach { pill ->
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = primaryFill.copy(alpha = if (isNight) 0.14f else 0.08f),
                                                            ) {
                                                                Text(
                                                                    text = pill,
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = FontWeight.SemiBold,
                                                                    ),
                                                                    color = inkPrimary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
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
                                    Button(
                                        onClick = {
                                            validationMessage = null
                                            transitionStage = 1
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = primaryFill,
                                            contentColor = primaryOnFill,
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
                                            text = "Use Selected & Start Sleep",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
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

                // 2. Pre-Sleep Routine Checklist (managed in Settings, NOT stored in Save This Setting)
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
                                    border = BorderStroke(1.dp, borderSubtle),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = inkPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Add Routine in Settings",
                                        color = inkPrimary,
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
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = primaryFill,
                                            selectedLabelColor = primaryOnFill,
                                            containerColor = softSurface,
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
                                        .background(softSurface),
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
                                        text = "Calm rest window",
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
                                        .background(softSurface),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase target time", tint = inkPrimary)
                                }
                            }
                        }
                    }
                }

                // 4. Multi-Stage Wake-Up Alarms (1 Main + N Sequential Backups, synced to phone + cloud account)
                item(key = "wake_alarm") {
                    SleepModeSectionCard(
                        number = "4",
                        title = "Wake-Up Alarms",
                        leadingIconUrl = URL_WAKE_ALARM_ICON,
                        badgeText = when (resolvedAlarms.size) {
                            0 -> "Main alarm required"
                            1 -> "1 alarm armed (saved locally & account)"
                            else -> "${resolvedAlarms.size} sequential alarms (saved locally & account)"
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (resolvedAlarms.isNotEmpty()) {
                                Text(
                                    text = "If you don't wake up on Main, backup alarms ring one by one in order.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkMuted,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    resolvedAlarms.forEachIndexed { idx, alarm ->
                                        val isMain = idx == 0
                                        val timeLabel = FormatUtils.formatAlarmTime(alarm.hour, alarm.minute)
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isMain) activeGreen.copy(alpha = if (isNight) 0.14f else 0.08f) else softSurface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isMain) activeGreen.copy(alpha = 0.55f) else borderSubtle,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sleep_alarm_card_$idx"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (isMain) Icons.Rounded.CheckCircle else Icons.Rounded.Alarm,
                                                    contentDescription = null,
                                                    tint = if (isMain) activeGreen else inkPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (isMain) primaryFill else softSurface,
                                                            border = if (isMain) null else BorderStroke(0.8.dp, borderSubtle),
                                                        ) {
                                                            Text(
                                                                text = if (isMain) "MAIN" else "BACKUP #${idx + 1}",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 10.sp,
                                                                ),
                                                                color = if (isMain) primaryOnFill else inkPrimary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                        Text(
                                                            text = timeLabel,
                                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = inkPrimary,
                                                        )
                                                    }
                                                    Text(
                                                        text = "${alarm.label.ifBlank { "Wake Up" }} • ${alarm.ringtoneTitle}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        editorTarget = SleepAlarmEditorTarget(
                                                            existing = alarm,
                                                            defaultHour = alarm.hour,
                                                            defaultMinute = alarm.minute,
                                                            isPrimary = isMain,
                                                            stageNumber = idx + 1,
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("edit_sleep_alarm_$idx"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Edit alarm $timeLabel",
                                                        tint = inkPrimary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        sleepAlarmIds = sleepAlarmIds.filterNot { it == alarm.id }
                                                        onDeleteAlarm(alarm)
                                                    },
                                                    modifier = Modifier.testTag("remove_sleep_alarm_$idx"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Remove alarm $timeLabel",
                                                        tint = inkMuted,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (resolvedAlarms.isEmpty()) {
                                Button(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, targetMinutes) }
                                        editorTarget = SleepAlarmEditorTarget(
                                            existing = null,
                                            defaultHour = cal.get(Calendar.HOUR_OF_DAY),
                                            defaultMinute = cal.get(Calendar.MINUTE),
                                            isPrimary = true,
                                            stageNumber = 1,
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryFill,
                                        contentColor = primaryOnFill,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sleep_mode_set_alarm_btn"),
                                ) {
                                    Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Set Main Wake-Up Alarm",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        val lastAlarm = resolvedAlarms.last()
                                        val cal = Calendar.getInstance().apply {
                                            set(Calendar.HOUR_OF_DAY, lastAlarm.hour)
                                            set(Calendar.MINUTE, lastAlarm.minute)
                                            add(Calendar.MINUTE, 10)
                                        }
                                        editorTarget = SleepAlarmEditorTarget(
                                            existing = null,
                                            defaultHour = cal.get(Calendar.HOUR_OF_DAY),
                                            defaultMinute = cal.get(Calendar.MINUTE),
                                            isPrimary = false,
                                            stageNumber = resolvedAlarms.size + 1,
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.2.dp, primaryFill.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sleep_mode_add_backup_alarm_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = inkPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Add Backup Alarm",
                                        color = inkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Listen Something While Sleep (Full Explore & Library catalogs + Previews + Per-Channel Volume Mixer)
                item(key = "listen_audio") {
                    SleepModeSectionCard(
                        number = "5",
                        title = "Listen something while sleep?",
                        leadingIconUrl = URL_LISTEN_SLEEP_ICON,
                        badgeText = when {
                            selectedTrack != null && selectedAmbients.isNotEmpty() ->
                                "${selectedTrack!!.title} + ${selectedAmbients.size} ambient"
                            selectedTrack != null -> "Music: ${selectedTrack!!.title}"
                            selectedAmbients.isNotEmpty() -> "${selectedAmbients.size} ambient sound(s)"
                            else -> "Tap ▶ to preview, or choose to use"
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("Explore", "Library").forEachIndexed { idx, tabTitle ->
                                    val selected = audioTab == idx
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) primaryFill else softSurface,
                                        border = BorderStroke(1.dp, if (selected) primaryFill else borderSubtle),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { audioTab = idx },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = tabTitle,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) primaryOnFill else inkPrimary,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedTrack != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = primaryFill.copy(alpha = if (isNight) 0.14f else 0.06f),
                                    border = BorderStroke(1.2.dp, primaryFill),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            TrackArtworkThumb(
                                                track = selectedTrack,
                                                size = 44.dp,
                                                cornerRadius = 10.dp,
                                                showCornerBadge = true,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Selected for sleep",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = inkMuted,
                                                )
                                                Text(
                                                    text = selectedTrack?.title.orEmpty(),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = inkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            IconButton(
                                                onClick = { selectedTrack?.let(onTogglePreviewTrack) },
                                            ) {
                                                val isPlayingThis = playback.isMusicPlaying &&
                                                    playback.activeTrack?.uri == selectedTrack?.uri
                                                Icon(
                                                    imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = "Preview selected music",
                                                    tint = inkPrimary,
                                                )
                                            }
                                            IconButton(onClick = { selectedTrack = null }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear selected track", tint = inkPrimary)
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Music volume",
                                                tint = inkPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "Music ${(musicVolume * 100f).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = inkPrimary,
                                                modifier = Modifier.width(74.dp),
                                            )
                                            Slider(
                                                value = musicVolume,
                                                onValueChange = { vol ->
                                                    musicVolume = vol
                                                    onSetMusicVolume(vol)
                                                },
                                                valueRange = 0f..1f,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = primaryFill,
                                                    activeTrackColor = primaryFill,
                                                    inactiveTrackColor = borderSubtle,
                                                ),
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }

                            val exploreList = remember(exploreTracks) {
                                exploreTracks.filter { it.audioUrl.isNotBlank() }.map { it.toPlayableTrackEntity() }
                            }
                            val libraryList = remember(libraryTracks) {
                                libraryTracks.filter { it.isPlayableInApp }
                            }
                            val activeCatalog = if (audioTab == 0) exploreList else libraryList

                            if (activeCatalog.isEmpty()) {
                                Text(
                                    text = if (audioTab == 0) {
                                        "No cloud sleep tracks loaded yet — you can still preview & mix ambient sounds below."
                                    } else {
                                        "Your local library has no imported tracks yet."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkMuted,
                                )
                            } else {
                                // Bounded scrollable catalog displaying EVERY item with artwork, preview play/pause, & Use toggle
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = softSurface,
                                    border = BorderStroke(1.dp, borderSubtle),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 120.dp, max = 310.dp),
                                        contentPadding = PaddingValues(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(activeCatalog, key = { "${it.id}_${it.uri}" }) { track ->
                                            val isSelected = selectedTrack?.uri == track.uri && selectedTrack?.title == track.title
                                            val isPreviewPlaying = playback.isMusicPlaying &&
                                                playback.activeTrack?.uri == track.uri &&
                                                playback.activeTrack.id == track.id
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) primaryFill.copy(alpha = if (isNight) 0.14f else 0.08f) else cardSurface,
                                                border = BorderStroke(
                                                    if (isSelected) 1.5.dp else 1.dp,
                                                    if (isSelected) primaryFill else borderSubtle,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        selectedTrack = if (isSelected) null else track
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    TrackArtworkThumb(
                                                        track = track,
                                                        size = 46.dp,
                                                        cornerRadius = 10.dp,
                                                        showCornerBadge = true,
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = track.title,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = inkPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = track.artist.ifBlank { if (audioTab == 0) "Explore" else "My Library" },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = inkMuted,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onTogglePreviewTrack(track) },
                                                        modifier = Modifier.testTag("sleep_preview_track_${track.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                            contentDescription = if (isPreviewPlaying) "Pause preview ${track.title}" else "Preview ${track.title}",
                                                            tint = inkPrimary,
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (isSelected) primaryFill else softSurface,
                                                        border = BorderStroke(1.dp, if (isSelected) primaryFill else borderSubtle),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(50))
                                                            .clickable {
                                                                selectedTrack = if (isSelected) null else track
                                                            },
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = null,
                                                                    tint = primaryOnFill,
                                                                    modifier = Modifier.size(14.dp),
                                                                )
                                                            }
                                                            Text(
                                                                text = if (isSelected) "Using" else "Use",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = if (isSelected) primaryOnFill else inkPrimary,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = borderSubtle)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Ambient Nature & Noise Sounds",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = inkPrimary,
                                )
                                if (selectedAmbients.isNotEmpty()) {
                                    Text(
                                        text = "${selectedAmbients.size} selected",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = inkMuted,
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AmbientTemplates.all.forEach { sound ->
                                    val level = selectedAmbients[sound.id] ?: 0f
                                    val on = level > 0.01f
                                    val isAmbientPreviewActive = playback.isAmbientPlaying &&
                                        (playback.activeAmbientLevels[sound.id] ?: 0f) > 0.01f
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (on) primaryFill.copy(alpha = if (isNight) 0.12f else 0.06f) else softSurface,
                                        border = BorderStroke(
                                            if (on) 1.4.dp else 1.dp,
                                            if (on) primaryFill else borderSubtle,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        val targetVol = if (isAmbientPreviewActive) 0f else if (on) level else sound.defaultLevel
                                                        onTogglePreviewAmbient(sound.id, targetVol)
                                                    },
                                                    modifier = Modifier.testTag("sleep_preview_ambient_${sound.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = if (isAmbientPreviewActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = if (isAmbientPreviewActive) "Pause ${sound.title}" else "Preview ${sound.title}",
                                                        tint = inkPrimary,
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = sound.title,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = inkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = sound.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (on) primaryFill else cardSurface,
                                                    border = BorderStroke(1.dp, if (on) primaryFill else borderSubtle),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable {
                                                            if (on) {
                                                                selectedAmbients.remove(sound.id)
                                                            } else {
                                                                selectedAmbients[sound.id] = sound.defaultLevel
                                                            }
                                                        },
                                                ) {
                                                    Text(
                                                        text = if (on) "Using" else "Use",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (on) primaryOnFill else inkPrimary,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    )
                                                }
                                            }
                                            if (on) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.padding(start = 8.dp, end = 6.dp),
                                                ) {
                                                    Text(
                                                        text = "Level ${(level * 100f).roundToInt()}%",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = inkMuted,
                                                        modifier = Modifier.width(66.dp),
                                                    )
                                                    Slider(
                                                        value = level,
                                                        onValueChange = { nextVol ->
                                                            selectedAmbients[sound.id] = nextVol
                                                            if (isAmbientPreviewActive) {
                                                                onTogglePreviewAmbient(sound.id, nextVol)
                                                            }
                                                        },
                                                        valueRange = 0.05f..1f,
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = primaryFill,
                                                            activeTrackColor = primaryFill,
                                                            inactiveTrackColor = borderSubtle,
                                                        ),
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (selectedAmbients.isNotEmpty() || playback.isAmbientPlaying) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Ambient master volume",
                                        tint = inkPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Ambience ${(ambientMasterVolume * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = inkPrimary,
                                        modifier = Modifier.width(92.dp),
                                    )
                                    Slider(
                                        value = ambientMasterVolume,
                                        onValueChange = { v ->
                                            ambientMasterVolume = v
                                            onSetAmbientVolume(v)
                                        },
                                        valueRange = 0.05f..1f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = primaryFill,
                                            activeTrackColor = primaryFill,
                                            inactiveTrackColor = borderSubtle,
                                        ),
                                        modifier = Modifier.weight(1f),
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
                                    text = "e.g., Drink water, pray Fajr, review morning priorities…",
                                    color = inkMuted,
                                )
                            },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = inkPrimary,
                                unfocusedTextColor = inkPrimary,
                                focusedBorderColor = primaryFill,
                                unfocusedBorderColor = borderSubtle,
                                cursorColor = primaryFill,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 7. Start Sleep CTA + Save This Setting (White & Black)
                item(key = "start_sleep_cta") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!canStartSleep) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = softSurface,
                                border = BorderStroke(1.dp, borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sleep_missing_fields_hint"),
                            ) {
                                Text(
                                    text = "Complete required items before starting: ${missingFields.joinToString(", ")}.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = inkPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        } else if (!validationMessage.isNullOrBlank()) {
                            Text(
                                text = validationMessage!!,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = activeGreen,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (canStartSleep) primaryFill else softSurface,
                            shadowElevation = if (canStartSleep) 6.dp else 0.dp,
                            border = BorderStroke(1.4.dp, if (canStartSleep) primaryFill else borderSubtle),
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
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
                                        color = if (canStartSleep) primaryOnFill else inkMuted,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = if (!canStartSleep) {
                                            "Set ${missingFields.joinToString(" & ")} first"
                                        } else if (sleepType == "NAP") {
                                            "Begin your ${FormatUtils.formatMinutesReadable(targetMinutes)} calm nap"
                                        } else {
                                            "Begin with bedtime Dua & enter night sanctuary"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = (if (canStartSleep) primaryOnFill else inkMuted).copy(alpha = 0.84f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = (if (canStartSleep) primaryOnFill else inkMuted).copy(alpha = 0.16f),
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bedtime,
                                            contentDescription = null,
                                            tint = if (canStartSleep) primaryOnFill else inkMuted,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                templateNameDraft = if (sleepType == "NAP") "My Power Nap" else "Nightly Sleep Setting"
                                templateDescDraft = ""
                                showSaveTemplateDialog = true
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.2.dp, primaryFill.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sleep_save_template_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                tint = inkPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Save This Setting",
                                color = inkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        Text(
                            text = if (canStartSleep) {
                                if (sleepType == "MAIN") {
                                    "Recites bedtime Dua before entering Sleep Status"
                                } else {
                                    "Tap Start Sleep to begin your 5-second nap countdown"
                                }
                            } else {
                                "Add at least one wake-up alarm above to unlock Start Sleep"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = inkMuted,
                        )
                    }
                }
            }
        }

        // Monochrome Animated 2-Stage Transition (Main Sleep includes Arabic Dua + TTS; Nap skips directly)
        if (transitionStage > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF070709))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("sleep_mode_transition_overlay"),
                contentAlignment = Alignment.Center,
            ) {
                SleepMonochromeAnimatedCanvas(
                    isDark = true,
                    modifier = Modifier.fillMaxSize(),
                )
                if (transitionStage == 1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 500.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(172.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                OneShotGifPlayer(
                                    url = URL_SLEEP_GIF_1,
                                    onFinished = { /* driven by Dua TTS or Nap countdown */ },
                                    contentDescription = "Sleep transition animation",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        if (sleepType == "MAIN") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xFF111115),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = ARABIC_SLEEP_DUA,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 36.sp,
                                        ),
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = ARABIC_SLEEP_TRANSLIT,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White.copy(alpha = 0.85f),
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = ARABIC_SLEEP_MEANING,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.65f),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            ) {
                                Text(
                                    text = duaStatusLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                            TextButton(
                                onClick = { transitionStage = 2 },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "Skip",
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        } else {
                            Text(
                                text = "Have a peaceful nap",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            ) {
                                Text(
                                    text = "Starting nap in $countdownSeconds second${if (countdownSeconds == 1) "" else "s"}…",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .aspectRatio(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                OneShotGifPlayer(
                                    url = URL_SLEEP_GIF_2,
                                    onFinished = launchSleepSessionNow,
                                    contentDescription = "Entering sleep sanctuary",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        TextButton(
                            onClick = launchSleepSessionNow,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Continue",
                                color = Color.White.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveTemplateDialog) {
        val alarmLabels = resolvedAlarms.joinToString(", ") {
            FormatUtils.formatAlarmTime(it.hour, it.minute)
        }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            containerColor = cardSurface,
            titleContentColor = inkPrimary,
            textContentColor = inkPrimary,
            title = { Text("Save Sleep Setting", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = softSurface,
                        border = BorderStroke(1.dp, borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Saved Items Summary",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = inkMuted,
                            )
                            Text(
                                text = "Type: ${if (sleepType == "NAP") "Nap" else "Main Sleep"} • Target: ${FormatUtils.formatMinutesReadable(targetMinutes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkPrimary,
                            )
                            Text(
                                text = "Alarms: ${alarmLabels.ifBlank { "None" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkPrimary,
                            )
                            if (selectedTrack != null) {
                                Text(
                                    text = "Music: ${selectedTrack?.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (selectedAmbients.isNotEmpty()) {
                                val names = selectedAmbients.keys.mapNotNull { AmbientTemplates.byId(it)?.title }
                                Text(
                                    text = "Ambient: ${names.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (wakeNote.isNotBlank()) {
                                Text(
                                    text = "Note: ${wakeNote.trim()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = templateNameDraft,
                        onValueChange = { templateNameDraft = it.take(60) },
                        label = { Text("Setting Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sleep_template_name_input"),
                    )
                    OutlinedTextField(
                        value = templateDescDraft,
                        onValueChange = { templateDescDraft = it.take(180) },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sleep_template_desc_input"),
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
                                sleepAlarmIds,
                                alarmLabels,
                                selectedTrack,
                                musicVolume,
                                selectedAmbients.toMap(),
                                wakeNote.trim(),
                            )
                            validationMessage = "Saved \"$savedName\" to Saved Settings"
                            showSaveTemplateDialog = false
                        }
                    },
                    enabled = templateNameDraft.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryFill,
                        contentColor = primaryOnFill,
                    ),
                    modifier = Modifier.testTag("sleep_template_confirm_save_btn"),
                ) {
                    Text("Save Setting", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) {
                    Text("Cancel", color = inkPrimary)
                }
            },
        )
    }

    editorTarget?.let { target ->
        val baseAlarm = target.existing ?: AlarmEntity(
            id = 0L,
            hour = target.defaultHour,
            minute = target.defaultMinute,
            label = when {
                !target.isPrimary -> "Backup Wake #${target.stageNumber}"
                sleepType == "NAP" -> "Nap Wake-Up"
                else -> "Main Wake-Up"
            },
            repeatDaysMask = 0,
            isOneShotSleepWake = true,
        )
        AlarmEditorDialog(
            initial = baseAlarm,
            hasForceClosePin = hasForceClosePin,
            ringtones = availableRingtones,
            onDismiss = { editorTarget = null },
            onSave = { edited, cfg, newPin ->
                val sleepAlarm = edited.copy(
                    repeatDaysMask = 0,
                    isOneShotSleepWake = true,
                    enabled = true,
                )
                editorTarget = null
                onSaveAlarmWithChallenge(sleepAlarm, cfg, newPin, true) { savedId ->
                    if (savedId > 0L && savedId !in sleepAlarmIds) {
                        sleepAlarmIds = sleepAlarmIds + savedId
                    }
                }
            },
        )
    }
}

private fun resolveTemplateTrack(
    tpl: SleepTemplate,
    exploreTracks: List<CloudExploreTrack>,
    libraryTracks: List<TrackEntity>,
): TrackEntity? {
    if (tpl.trackUri.isBlank() && tpl.trackTitle.isBlank()) return null
    val fromLibrary = libraryTracks.firstOrNull {
        (tpl.trackId > 0L && it.id == tpl.trackId) ||
            (tpl.trackUri.isNotBlank() && it.uri == tpl.trackUri)
    }
    if (fromLibrary != null) return fromLibrary
    val fromExplore = exploreTracks.firstOrNull {
        (tpl.trackUri.isNotBlank() && it.audioUrl == tpl.trackUri) ||
            (tpl.trackTitle.isNotBlank() && it.title == tpl.trackTitle)
    }
    if (fromExplore != null) return fromExplore.toPlayableTrackEntity()
    if (tpl.trackUri.isBlank()) return null
    return TrackEntity(
        id = tpl.trackId.takeIf { it > 0L } ?: ((tpl.trackUri.hashCode().toLong() and 0x7FFFFFFFL) + 1_000_000L),
        title = tpl.trackTitle.ifBlank { "Sleep Track" },
        artist = tpl.trackArtist.ifBlank { "Smilesleep" },
        sourceType = tpl.trackSourceType.ifBlank { TrackSourceType.STREAM_URL.name },
        uri = tpl.trackUri,
        externalUrl = tpl.trackUri,
        thumbnailUri = tpl.trackThumbUrl.takeIf { it.isNotBlank() },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ActiveSleepModeOverlay(
    preferences: UserPreferences,
    alarms: List<AlarmEntity>,
    playback: PlaybackSnapshot,
    exploreTracks: List<CloudExploreTrack>,
    libraryTracks: List<TrackEntity>,
    onTogglePlayPause: () -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onSetAmbientLevel: (String, Float) -> Unit,
    onSwitchTrack: (TrackEntity?) -> Unit,
    onHide: () -> Unit,
    onWakeUp: () -> Unit,
) {
    val context = LocalContext.current
    var showAudioSheet by remember { mutableStateOf(false) }

    // Absorb accidental hardware back by minimizing cleanly instead of exiting abruptly
    BackHandler { onHide() }

    // Ultra-dim screen brightness while actively viewing Sleep Status; restore on hide or wake up
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        if (window != null) {
            val lp = window.attributes
            lp.screenBrightness = 0.02f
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

    val chainAlarmIds = remember(preferences.sleepModeAlarmId, preferences.sleepModeBackupAlarmIdsCsv) {
        val list = mutableListOf<Long>()
        if (preferences.sleepModeAlarmId > 0L) list.add(preferences.sleepModeAlarmId)
        preferences.sleepModeBackupAlarmIdsCsv
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it > 0L && it !in list }
            .forEach { list.add(it) }
        list
    }
    val chainAlarms = remember(chainAlarmIds, alarms) {
        chainAlarmIds.mapNotNull { id -> alarms.firstOrNull { it.id == id } }
    }

    val activeRingingAlarm by com.example.alarm.AlarmRingingService.activeAlarmState.collectAsState()
    val cardDark = Color(0xFF111115)
    val cardBorder = Color.White.copy(alpha = 0.14f)
    val mutedInk = Color.White.copy(alpha = 0.62f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050507))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("active_sleep_mode_overlay"),
    ) {
        SleepMonochromeAnimatedCanvas(
            isDark = true,
            modifier = Modifier.fillMaxSize(),
        )

        activeRingingAlarm?.let { ringing ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFDC2626),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(context, com.example.alarm.AlarmRingingActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                },
                            )
                        }
                    }
                    .testTag("sleep_status_active_alarm_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = "Alarm ringing",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Alarm Ringing • ${ringing.label}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!ringing.hasChallenge) {
                        Button(
                            onClick = { com.example.alarm.AlarmRingingService.stopRinging(context) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFFDC2626),
                            ),
                            modifier = Modifier.testTag("sleep_status_alarm_stop_btn"),
                        ) {
                            Text(
                                text = "Stop",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(bottom = 68.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = cardDark,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.size(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Sleeping…",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    text = if (preferences.sleepModeType == "NAP") {
                        "Short Daytime Nap • Target ${FormatUtils.formatMinutesReadable(preferences.sleepModeTargetMinutes)}"
                    } else {
                        "Night Sleep • Target ${FormatUtils.formatMinutesReadable(preferences.sleepModeTargetMinutes)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedInk,
                )
            }

            Text(
                text = timerText,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Light,
                    letterSpacing = 2.sp,
                ),
                color = Color.White,
            )

            if (chainAlarms.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    chainAlarms.forEachIndexed { idx, alarm ->
                        val t = FormatUtils.formatAlarmTime(alarm.hour, alarm.minute)
                        val role = if (idx == 0) "Main" else "Backup #${idx + 1}"
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cardDark,
                            border = BorderStroke(1.dp, cardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = if (idx == 0) Color.White else mutedInk,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "$role • $t",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            if (preferences.sleepModeWakeNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardDark,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Wake-Up Note",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = mutedInk,
                        )
                        Text(
                            text = preferences.sleepModeWakeNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            // Live Audio & Volume Mixer Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardDark,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (playback.activeTrack != null) {
                            TrackArtworkThumb(
                                track = playback.activeTrack,
                                size = 42.dp,
                                cornerRadius = 10.dp,
                                showCornerBadge = true,
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playback.activeTrack?.title ?: if (playback.activeAmbientLevels.isNotEmpty()) {
                                    "Ambient Sound Mix (${playback.activeAmbientLevels.size})"
                                } else {
                                    "No audio playing"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = playback.activeTrack?.artist?.takeIf { it.isNotBlank() }
                                    ?: if (playback.activeAmbientLevels.isNotEmpty()) {
                                        playback.activeAmbientLevels.keys.mapNotNull { AmbientTemplates.byId(it)?.title }.joinToString(", ")
                                    } else {
                                        "Tap Change Audio to play sleep sounds"
                                    },
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (playback.activeTrack != null || playback.activeAmbientLevels.isNotEmpty()) {
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.testTag("sleep_status_play_pause_btn"),
                            ) {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "Pause sleep audio" else "Play sleep audio",
                                    tint = Color.White,
                                )
                            }
                        }
                    }

                    if (playback.activeTrack != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Music volume",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Music ${(playback.musicVolume * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.width(74.dp),
                            )
                            Slider(
                                value = playback.musicVolume.coerceIn(0f, 1f),
                                onValueChange = onSetMusicVolume,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (playback.activeAmbientLevels.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Ambient volume",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Ambient ${(playback.ambientVolume * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.width(74.dp),
                            )
                            Slider(
                                value = playback.ambientVolume.coerceIn(0.05f, 1f),
                                onValueChange = onSetAmbientVolume,
                                valueRange = 0.05f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showAudioSheet = true },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sleep_status_change_audio_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Change Audio & Mix",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        // Bottom Dual Action Row: Hide (minimize) + Woke Up?
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onHide,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("sleep_mode_hide_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Hide",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Button(
                onClick = onWakeUp,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF09090B),
                ),
                modifier = Modifier
                    .weight(1.35f)
                    .height(52.dp)
                    .testTag("sleep_mode_woke_up_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = Color(0xFF09090B),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Woke Up?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF09090B),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }

    if (showAudioSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var tabIdx by remember { mutableIntStateOf(0) } // 0=Explore, 1=Library, 2=Ambient
        val exploreList = remember(exploreTracks) {
            exploreTracks.filter { it.audioUrl.isNotBlank() }.map { it.toPlayableTrackEntity() }
        }
        val libraryList = remember(libraryTracks) {
            libraryTracks.filter { it.isPlayableInApp }
        }
        ModalBottomSheet(
            onDismissRequest = { showAudioSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF111115),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Sleep Audio Switcher",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    if (playback.activeTrack != null) {
                        TextButton(onClick = { onSwitchTrack(null) }) {
                            Text("Clear Track", color = Color.White.copy(alpha = 0.78f))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Explore", "Library", "Ambient").forEachIndexed { idx, label ->
                        val selected = tabIdx == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { tabIdx = idx },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    color = if (selected) Color(0xFF09090B) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                when (tabIdx) {
                    0, 1 -> {
                        val list = if (tabIdx == 0) exploreList else libraryList
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 18.dp),
                        ) {
                            items(list, key = { "${it.id}_${it.uri}" }) { tr ->
                                val isActive = playback.activeTrack?.uri == tr.uri
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isActive) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) Color.White else Color.White.copy(alpha = 0.12f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSwitchTrack(tr) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        TrackArtworkThumb(track = tr, size = 44.dp, cornerRadius = 10.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tr.title,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = tr.artist.ifBlank { "Sleep Track" },
                                                color = Color.White.copy(alpha = 0.65f),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isActive && playback.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Select ${tr.title}",
                                            tint = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 18.dp),
                        ) {
                            items(AmbientTemplates.all, key = { it.id }) { sound ->
                                val lvl = playback.activeAmbientLevels[sound.id] ?: 0f
                                val on = lvl > 0.01f
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (on) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(1.dp, if (on) Color.White else Color.White.copy(alpha = 0.12f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onSetAmbientLevel(sound.id, if (on) 0f else sound.defaultLevel)
                                                },
                                        ) {
                                            Text(
                                                text = sound.title,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = if (on) "${(lvl * 100f).roundToInt()}%" else "Off",
                                                color = if (on) Color.White else mutedInk,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }
                                        if (on) {
                                            Slider(
                                                value = lvl,
                                                onValueChange = { onSetAmbientLevel(sound.id, it) },
                                                valueRange = 0.05f..1f,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color.White,
                                                    activeTrackColor = Color.White,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                                                ),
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

@Composable
private fun SleepModeSectionCard(
    number: String,
    title: String,
    leadingIconUrl: String? = null,
    badgeText: String? = null,
    content: @Composable () -> Unit,
) {
    val isNight = SmileTheme.colors.isNight
    val cardColor = if (isNight) Color(0xFF111115) else Color.White
    val cardBorder = if (isNight) Color.White.copy(alpha = 0.14f) else Color(0xFFE4E4E7)
    val badgeBg = if (isNight) Color.White.copy(alpha = 0.12f) else Color(0xFFF4F4F5)
    val titleInk = if (isNight) Color.White else Color(0xFF09090B)
    val subInk = if (isNight) Color.White.copy(alpha = 0.70f) else Color(0xFF52525B)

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
                        color = badgeBg,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = number,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = titleInk,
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
                            color = subInk,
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
    val primaryFill = if (isNight) Color.White else Color(0xFF09090B)
    val bg = when {
        selected && isNight -> Color.White.copy(alpha = 0.14f)
        selected -> Color(0xFF09090B).copy(alpha = 0.06f)
        isNight -> Color.White.copy(alpha = 0.06f)
        else -> Color(0xFFF4F4F5)
    }
    val borderColor = if (selected) primaryFill else if (isNight) Color.White.copy(alpha = 0.16f) else Color(0xFFE4E4E7)
    val inkPrimary = if (isNight) Color.White else Color(0xFF09090B)
    val inkMuted = if (isNight) Color.White.copy(alpha = 0.68f) else Color(0xFF52525B)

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
    val inkPrimary = if (isNight) Color.White else Color(0xFF09090B)
    val inkMuted = if (isNight) Color.White.copy(alpha = 0.68f) else Color(0xFF52525B)

    val decodedBmp = remember(task.coverImageSource) {
        if (task.coverImageSource.startsWith("data:image/")) {
            runCatching {
                val b64 = task.coverImageSource.substringAfter("base64,", "")
                val raw = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(raw, 0, raw.size)
            }.getOrNull()
        } else {
            null
        }
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            checked -> emerald.copy(alpha = if (isNight) 0.14f else 0.08f)
            isNight -> Color.White.copy(alpha = 0.06f)
            else -> Color(0xFFF4F4F5)
        },
        border = BorderStroke(
            0.8.dp,
            if (checked) emerald.copy(alpha = 0.55f) else if (isNight) Color.White.copy(alpha = 0.14f) else Color(0xFFE4E4E7),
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
                    .background(if (isNight) Color.White.copy(alpha = 0.10f) else Color(0xFFE4E4E7)),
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
                        tint = inkPrimary,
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
                    uncheckedColor = if (isNight) Color.White.copy(alpha = 0.65f) else Color(0xFF52525B),
                    checkmarkColor = Color.White,
                ),
            )
        }
    }
}
