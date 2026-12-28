package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.SmilesleepApplication
import com.example.ui.components.ActiveAlarmChallengeScreen
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.SmilesleepTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.PrayerName
import com.example.util.PrayerTimeCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.util.Calendar

class AlarmRingingActivity : ComponentActivity() {
    private val alarmIdState = mutableStateOf(-1L)
    private val labelState = mutableStateOf("Good Morning")
    private val snoozeMinutesState = mutableIntStateOf(9)
    private val isAiReminderState = mutableStateOf(false)
    private val reminderBodyState = mutableStateOf("")
    private val isPrayerAdhanState = mutableStateOf(false)
    private val prayerKeyState = mutableStateOf("")
    private val prayerTimeTextState = mutableStateOf("")
    private val prayerLocationState = mutableStateOf("")
    private val prayerHijriState = mutableStateOf("")
    private val reciterNameState = mutableStateOf("")
    private val isCallReminderState = mutableStateOf(false)
    private val callContentTypeState = mutableStateOf("TEXT")
    private val callMessageTextState = mutableStateOf("")
    private val callVoicePathState = mutableStateOf("")
    private val callVoiceSecState = mutableIntStateOf(0)
    private val autoAnswerCallState = mutableStateOf(false)

    private val autoCloseReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmRingingService.ACTION_PRAYER_AUTO_CLOSED && isPrayerAdhanState.value) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            )
        }
        enableEdgeToEdge()
        applyIntentExtras(intent)
        ContextCompat.registerReceiver(
            this,
            autoCloseReceiver,
            IntentFilter(AlarmRingingService.ACTION_PRAYER_AUTO_CLOSED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        setContent {
            SmilesleepTheme(themeMode = ThemeMode.LIGHT) {
                var timeText by remember {
                    val cal = Calendar.getInstance()
                    mutableStateOf(
                        FormatUtils.formatAlarmTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)),
                    )
                }
                LaunchedEffect(Unit) {
                    while (true) {
                        val cal = Calendar.getInstance()
                        timeText = FormatUtils.formatAlarmTime(
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                        )
                        delay(1000L)
                    }
                }

                val activeServiceAlarm by AlarmRingingService.activeAlarmState.collectAsStateWithLifecycle()
                var sawServiceActive by remember { mutableStateOf(false) }
                LaunchedEffect(activeServiceAlarm) {
                    if (activeServiceAlarm != null) {
                        sawServiceActive = true
                    } else if (sawServiceActive) {
                        finish()
                    }
                }

                val onDismissAction = {
                    AlarmRingingService.cancelSystemVibration(this@AlarmRingingActivity)
                    startService(
                        Intent(this@AlarmRingingActivity, AlarmRingingService::class.java).apply {
                            action = AlarmRingingService.ACTION_STOP_RINGING
                        },
                    )
                    finish()
                }

                val onSnoozeAction = {
                    AlarmRingingService.cancelSystemVibration(this@AlarmRingingActivity)
                    startService(
                        Intent(this@AlarmRingingActivity, AlarmRingingService::class.java).apply {
                            action = AlarmRingingService.ACTION_SNOOZE_RINGING
                        },
                    )
                    finish()
                }

                var challengeConfig by remember { mutableStateOf(AlarmChallengeConfig()) }
                var pinHash by remember { mutableStateOf("") }
                var pinSalt by remember { mutableStateOf("") }
                LaunchedEffect(alarmIdState.value, isPrayerAdhanState.value, isAiReminderState.value, isCallReminderState.value) {
                    val aid = alarmIdState.value
                    if (aid > 0L && !isPrayerAdhanState.value && !isAiReminderState.value && !isCallReminderState.value) {
                        val repo = (applicationContext as? SmilesleepApplication)?.repository
                        val prefs = runCatching { repo?.preferencesFlow?.first() }.getOrNull()
                        if (prefs != null) {
                            challengeConfig = AlarmChallengeCodec.configForAlarm(prefs.alarmChallengesJson, aid)
                            pinHash = prefs.alarmForceClosePinHash
                            pinSalt = prefs.alarmForceClosePinSalt
                        }
                    } else {
                        challengeConfig = AlarmChallengeConfig()
                    }
                }

                // Never allow hardware Back to close the screen while leaving background vibration running
                BackHandler(enabled = true) {
                    if (challengeConfig.hasActiveMission) {
                        android.widget.Toast.makeText(
                            this@AlarmRingingActivity,
                            "Complete your wake-up mission or use Emergency PIN to stop.",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        onDismissAction()
                    }
                }

                when {
                    isCallReminderState.value -> IncomingCallReminderScreen(
                        callerName = labelState.value,
                        contentType = callContentTypeState.value,
                        messageText = callMessageTextState.value,
                        voiceFilePath = callVoicePathState.value,
                        voiceDurationSec = callVoiceSecState.intValue,
                        autoAnswer = autoAnswerCallState.value,
                        onAnswerSignalService = {
                            startService(
                                Intent(this@AlarmRingingActivity, AlarmRingingService::class.java).apply {
                                    action = AlarmRingingService.ACTION_ANSWER_CALL_REMINDER
                                },
                            )
                        },
                        onDeclineOrEnd = onDismissAction,
                    )
                    isPrayerAdhanState.value -> PrayerAdhanRingingScreen(
                        currentTimeText = timeText,
                        prayer = PrayerName.fromKey(prayerKeyState.value) ?: PrayerName.FAJR,
                        prayerTimeText = prayerTimeTextState.value.ifBlank { timeText },
                        locationLabel = prayerLocationState.value,
                        hijriText = prayerHijriState.value,
                        reciterName = reciterNameState.value,
                        onClose = onDismissAction,
                    )
                    isAiReminderState.value -> AiReminderNoticeScreen(
                        timeText = timeText,
                        title = labelState.value,
                        message = reminderBodyState.value,
                        snoozeMinutes = snoozeMinutesState.intValue,
                        onDismiss = onDismissAction,
                        onSnooze = onSnoozeAction,
                    )
                    challengeConfig.hasActiveMission -> ActiveAlarmChallengeScreen(
                        timeText = timeText,
                        label = labelState.value,
                        config = challengeConfig,
                        pinHash = pinHash,
                        pinSalt = pinSalt,
                        onTempMuteAudio = {
                            startService(
                                Intent(this@AlarmRingingActivity, AlarmRingingService::class.java).apply {
                                    action = AlarmRingingService.ACTION_TEMP_MUTE_RINGING
                                },
                            )
                        },
                        onTempUnmuteAudio = {
                            startService(
                                Intent(this@AlarmRingingActivity, AlarmRingingService::class.java).apply {
                                    action = AlarmRingingService.ACTION_TEMP_UNMUTE_RINGING
                                },
                            )
                        },
                        onCompleted = onDismissAction,
                    )
                    else -> WakeUpAlarmScreen(
                        timeText = timeText,
                        label = labelState.value,
                        snoozeMinutes = snoozeMinutesState.intValue,
                        onStop = onDismissAction,
                        onSnooze = onSnoozeAction,
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(autoCloseReceiver) }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntentExtras(intent)
    }

    private fun applyIntentExtras(intent: Intent?) {
        alarmIdState.value = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        val isCall = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_CALL_REMINDER, false) ?: false
        val isPrayer = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, false) ?: false
        val isReminder = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, false) ?: false
        isCallReminderState.value = isCall
        isPrayerAdhanState.value = isPrayer && !isCall
        isAiReminderState.value = isReminder && !isPrayer && !isCall
        callContentTypeState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE) ?: "TEXT"
        callMessageTextState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT).orEmpty()
        callVoicePathState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH).orEmpty()
        callVoiceSecState.intValue = intent?.getIntExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, 0) ?: 0
        autoAnswerCallState.value = intent?.getBooleanExtra(AlarmRingingService.EXTRA_AUTO_ANSWER_CALL, false) ?: false
        prayerKeyState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY).orEmpty()
        prayerTimeTextState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT).orEmpty()
        prayerLocationState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION).orEmpty()
        prayerHijriState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI).orEmpty()
        reciterNameState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_RECITER_NAME).orEmpty()

        labelState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL)
            ?.takeIf { it.isNotBlank() }
            ?: when {
                isCall -> "Sleep Call Reminder"
                isPrayer -> "${PrayerName.fromKey(prayerKeyState.value)?.englishName ?: "Prayer"} Adhan"
                isReminder -> "Scheduled Sleep Notice"
                else -> "Good Morning"
            }
        snoozeMinutesState.intValue = intent?.getIntExtra(
            AlarmScheduler.EXTRA_SNOOZE_MIN,
            when {
                isPrayer -> 5
                isReminder -> 10
                else -> 9
            },
        ) ?: if (isPrayer) 5 else if (isReminder) 10 else 9
        reminderBodyState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_REMINDER_BODY).orEmpty()
    }
}

@Composable
private fun PrayerAdhanRingingScreen(
    currentTimeText: String,
    prayer: PrayerName,
    prayerTimeText: String,
    locationLabel: String,
    hijriText: String,
    reciterName: String,
    onClose: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val hijriFallback = remember { PrayerTimeCalculator.getHijriDate() }
    val pulse = rememberInfiniteTransition(label = "adhan_pulse")
    val artScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "adhan_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE5F0FF),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "HAYYA 'ALA AS-SALAH • ADHAN",
                            color = primary,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .scale(artScale)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = primary.copy(alpha = 0.2f),
                            spotColor = primary.copy(alpha = 0.25f),
                        )
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_prayer_hero),
                        contentDescription = "Mosque Adhan illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xAA06152B)),
                                ),
                            ),
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.92f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = reciterName.ifBlank { "Adhan Reciter" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (locationLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xCC0C2447),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = locationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "${prayer.englishName} • ${prayer.arabicName}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = currentTimeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = primary,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${prayer.englishName} Time: $prayerTimeText  •  ${hijriText.ifBlank { hijriFallback.formattedEnglish }}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.2.dp, primary.copy(alpha = 0.22f)),
                    shadowElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = smile.successSoft,
                        ) {
                            Text(
                                text = prayer.rakaatInfo,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = smile.successIcon,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = smile.divider)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = prayer.reminderReflection,
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            Button(
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.16f),
                    )
                    .testTag("prayer_adhan_close_button"),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0F172A),
                ),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = Color(0xFF0F172A),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Close",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun AiReminderNoticeScreen(
    timeText: String,
    title: String,
    message: String,
    snoozeMinutes: Int,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val pulse = rememberInfiniteTransition(label = "ai_reminder_pulse")
    val artScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ai_reminder_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE7F1FF),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header Pill with AI Avatar
                Surface(
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.example.ui.components.CachedLogoImage(
                            url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                            contentDescription = "Smilesleep AI",
                            shape = CircleShape,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape),
                        )
                        Text(
                            text = "Smilesleep AI Notice",
                            color = primary,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bespoke Illustrated Celestial Bell Hero Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .scale(artScale)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = primary.copy(alpha = 0.2f),
                            spotColor = primary.copy(alpha = 0.25f),
                        )
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_reminder_hero),
                        contentDescription = "Smilesleep AI Notice illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0x660B1D36)),
                                ),
                            ),
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "SCHEDULED REMINDER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Notice Title & Detailed Note Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.2.dp, primary.copy(alpha = 0.22f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = smile.divider)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = message.ifBlank { "It's time for your scheduled Smilesleep notice." },
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("ai_reminder_dismiss_button"),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Dismiss Notice",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ai_reminder_snooze_button"),
                    shape = RoundedCornerShape(28.dp),
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Remind Me in $snoozeMinutes min",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun WakeUpAlarmScreen(
    timeText: String,
    label: String,
    snoozeMinutes: Int,
    onStop: () -> Unit,
    onSnooze: () -> Unit,
) {
    val pulse = rememberInfiniteTransition(label = "alarm_pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "Smilesleep Wake-Up Alarm",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                Spacer(modifier = Modifier.height(36.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(138.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(Color.White),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.smilesleep_logo),
                        contentDescription = "Smilesleep logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape),
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.Rounded.AlarmOff, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.size(10.dp))
                    Text("Stop Alarm", style = MaterialTheme.typography.titleMedium)
                }

                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(28.dp),
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Snooze ($snoozeMinutes min)", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun IncomingCallReminderScreen(
    callerName: String,
    contentType: String,
    messageText: String,
    voiceFilePath: String,
    voiceDurationSec: Int,
    autoAnswer: Boolean,
    onAnswerSignalService: () -> Unit,
    onDeclineOrEnd: () -> Unit,
) {
    val context = LocalContext.current
    var answered by remember(autoAnswer) { mutableStateOf(autoAnswer) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var isSpeakingOrPlaying by remember { mutableStateOf(false) }
    var playbackStatus by remember { mutableStateOf("Connecting audio…") }
    var replayTrigger by remember { mutableIntStateOf(0) }

    val activePlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    val ttsReady = remember { mutableStateOf(false) }
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching { engine?.language = java.util.Locale.getDefault() }
                ttsReady.value = true
            }
        }
        ttsRef.value = engine
        onDispose {
            runCatching { activePlayer.value?.stop() }
            runCatching { activePlayer.value?.release() }
            activePlayer.value = null
            runCatching { engine.stop() }
            runCatching { engine.shutdown() }
        }
    }

    LaunchedEffect(answered) {
        if (answered) {
            onAnswerSignalService()
            while (true) {
                delay(1000L)
                elapsedSec++
            }
        }
    }

    LaunchedEffect(answered, replayTrigger, ttsReady.value) {
        if (!answered) return@LaunchedEffect
        val hasVoiceFile = contentType == "VOICE" &&
            voiceFilePath.isNotBlank() &&
            java.io.File(voiceFilePath).exists()

        if (hasVoiceFile) {
            runCatching { activePlayer.value?.stop() }
            runCatching { activePlayer.value?.release() }
            activePlayer.value = null
            runCatching {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    setDataSource(voiceFilePath)
                    setOnPreparedListener { p ->
                        isSpeakingOrPlaying = true
                        playbackStatus = "Playing your recorded voice"
                        p.start()
                    }
                    setOnCompletionListener {
                        isSpeakingOrPlaying = false
                        playbackStatus = "Voice message finished • Tap Replay"
                    }
                    setOnErrorListener { _, _, _ ->
                        isSpeakingOrPlaying = false
                        playbackStatus = "Could not play voice clip"
                        true
                    }
                    prepareAsync()
                }
                activePlayer.value = mp
            }.onFailure {
                isSpeakingOrPlaying = false
                playbackStatus = "Could not load voice file"
            }
        } else {
            val spoken = messageText.trim().ifBlank { "Hello! This is your Smilesleep call reminder from $callerName." }
            if (ttsReady.value) {
                isSpeakingOrPlaying = true
                playbackStatus = "Speaking reminder message…"
                runCatching {
                    ttsRef.value?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "call_rem_$replayTrigger")
                }
            } else {
                playbackStatus = "Preparing voice speech…"
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "call_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "call_ring_scale",
    )

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF071525),
            Color(0xFF0D213B),
            Color(0xFF07111E),
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (answered) Color(0xFF10B981).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (answered) Color(0xFF34D399).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.24f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (contentType == "VOICE") Icons.Rounded.Mic else Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (answered) Color(0xFF6EE7B7) else Color(0xFF93C5FD),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (answered) {
                                "CONNECTED • ${String.format(java.util.Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)}"
                            } else {
                                "INCOMING CALL REMINDER"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(34.dp))

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(146.dp)
                            .scale(if (answered && isSpeakingOrPlaying) ringScale else if (!answered) ringScale else 1f)
                            .clip(CircleShape)
                            .background(
                                (if (answered) Color(0xFF10B981) else Color(0xFF3B82F6)).copy(alpha = 0.22f),
                            ),
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (answered) Color(0xFF0F766E) else Color(0xFF1D4ED8),
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.4f)),
                        modifier = Modifier.size(112.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (answered) Icons.Rounded.GraphicEq else Icons.Rounded.Call,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(46.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(26.dp))

                Text(
                    text = callerName,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = when {
                        !answered && contentType == "VOICE" -> "Recorded Voice Call • ${voiceDurationSec.coerceAtLeast(1)}s"
                        !answered -> "Spoken Message Call (TTS)"
                        else -> playbackStatus
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBFDBFE),
                    textAlign = TextAlign.Center,
                )

                if (answered && contentType != "VOICE" && messageText.isNotBlank()) {
                    Spacer(Modifier.height(22.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "“$messageText”",
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            }

            if (!answered) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = onDeclineOrEnd,
                            shape = CircleShape,
                            color = Color(0xFFEF4444),
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("call_reminder_decline_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = "Decline call",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Decline", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelLarge)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { answered = true },
                            shape = CircleShape,
                            color = Color(0xFF10B981),
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("call_reminder_answer_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Answer call",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Answer", color = Color(0xFF6EE7B7), style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { replayTrigger++ },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("call_reminder_replay_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = "Replay message",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Replay", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = {
                                runCatching { activePlayer.value?.stop() }
                                runCatching { ttsRef.value?.stop() }
                                onDeclineOrEnd()
                            },
                            shape = CircleShape,
                            color = Color(0xFFEF4444),
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("call_reminder_end_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = "End call",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("End Call", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
