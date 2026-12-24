package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.alarm.AlarmChallengeConfig
import com.example.alarm.AlarmChallengeGenerator
import com.example.alarm.EmergencyPinHelper
import com.example.alarm.WakeUpChallengeStep
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmChallengeConfigSheet(
    initialConfig: AlarmChallengeConfig,
    hasExistingPin: Boolean,
    onSaveConfig: (AlarmChallengeConfig, newPinOrNull: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var enabled by remember(initialConfig) { mutableStateOf(initialConfig.enabled) }
    var mathEnabled by remember(initialConfig) { mutableStateOf(initialConfig.mathEnabled) }
    var mathCount by remember(initialConfig) { mutableIntStateOf(initialConfig.mathCount.coerceIn(1, 5)) }
    var scrambleEnabled by remember(initialConfig) { mutableStateOf(initialConfig.scrambleEnabled) }
    var scrambleCount by remember(initialConfig) { mutableIntStateOf(initialConfig.scrambleCount.coerceIn(1, 5)) }
    var voiceEnabled by remember(initialConfig) { mutableStateOf(initialConfig.voiceEnabled) }
    var voiceCount by remember(initialConfig) { mutableIntStateOf(initialConfig.voiceCount.coerceIn(1, 3)) }

    var pinDraft by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) voiceEnabled = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Wake-Up Mission",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Complete quick challenges before this alarm stops",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = primary),
                    modifier = Modifier.testTag("alarm_challenge_master_switch"),
                )
            }

            HorizontalDivider(color = smile.divider)

            // Math Challenge Card
            ChallengeOptionCard(
                icon = Icons.Rounded.Calculate,
                title = "Solve Simple Math",
                subtitle = "Quick mental arithmetic (e.g. 14 + 27, 8 × 6)",
                enabled = enabled,
                checked = mathEnabled,
                count = mathCount,
                minCount = 1,
                maxCount = 5,
                countUnit = "problem",
                onToggle = { mathEnabled = it },
                onCountChange = { mathCount = it },
            )

            // Unscramble Word Card
            ChallengeOptionCard(
                icon = Icons.Rounded.Spellcheck,
                title = "Unscramble Words",
                subtitle = "Random morning word shuffled fresh each alarm",
                enabled = enabled,
                checked = scrambleEnabled,
                count = scrambleCount,
                minCount = 1,
                maxCount = 5,
                countUnit = "word",
                onToggle = { scrambleEnabled = it },
                onCountChange = { scrambleCount = it },
            )

            // Voice Sentence Card
            ChallengeOptionCard(
                icon = Icons.Rounded.Mic,
                title = "Speak a Sentence",
                subtitle = "Say a calm morning phrase aloud using your mic",
                enabled = enabled,
                checked = voiceEnabled,
                count = voiceCount,
                minCount = 1,
                maxCount = 3,
                countUnit = "phrase",
                onToggle = { wantOn ->
                    if (wantOn) {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            voiceEnabled = true
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    } else {
                        voiceEnabled = false
                    }
                },
                onCountChange = { voiceCount = it },
            )

            // Emergency Force Close Password Section
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = smile.blueSoft.copy(alpha = if (enabled) 1f else 0.55f),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Emergency Force Close Password",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (hasExistingPin) {
                                    "Saved securely. Leave blank to keep current password."
                                } else {
                                    "Set a backup password to instantly force-close the alarm."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = {
                            pinDraft = it
                            pinError = null
                        },
                        label = { Text(if (hasExistingPin) "New password (optional)" else "Create password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_force_close_pin_input"),
                    )

                    if (pinDraft.isNotBlank()) {
                        OutlinedTextField(
                            value = pinConfirm,
                            onValueChange = {
                                pinConfirm = it
                                pinError = null
                            },
                            label = { Text("Confirm password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            isError = pinError != null,
                            supportingText = {
                                if (pinError != null) Text(pinError!!)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (pinError != null) {
                        Text(
                            text = pinError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmedPin = pinDraft.trim()
                        if (trimmedPin.isNotEmpty()) {
                            if (trimmedPin.length < 4) {
                                pinError = "Password must be at least 4 characters."
                                return@Button
                            }
                            if (trimmedPin != pinConfirm.trim()) {
                                pinError = "Passwords do not match."
                                return@Button
                            }
                        }
                        val effectiveEnabled = enabled && (mathEnabled || scrambleEnabled || voiceEnabled)
                        if (enabled && !effectiveEnabled) {
                            pinError = "Turn on at least one wake-up challenge."
                            return@Button
                        }
                        onSaveConfig(
                            AlarmChallengeConfig(
                                enabled = effectiveEnabled,
                                mathEnabled = mathEnabled,
                                mathCount = mathCount,
                                scrambleEnabled = scrambleEnabled,
                                scrambleCount = scrambleCount,
                                voiceEnabled = voiceEnabled,
                                voiceCount = voiceCount,
                            ),
                            trimmedPin.takeIf { it.isNotEmpty() },
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("alarm_challenge_save_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("Apply Mission")
                }
            }
        }
    }
}

@Composable
private fun ChallengeOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    checked: Boolean,
    count: Int,
    minCount: Int,
    maxCount: Int,
    countUnit: String,
    onToggle: (Boolean) -> Unit,
    onCountChange: (Int) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val active = enabled && checked
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) smile.blueSoft else smile.mutedPill.copy(alpha = if (enabled) 0.7f else 0.4f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) primary.copy(alpha = 0.45f) else smile.divider,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (active) primary else smile.cardSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onToggle,
                    enabled = enabled,
                )
            }

            if (active) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "How many ${countUnit}s?",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = { onCountChange((count - 1).coerceAtLeast(minCount)) },
                            enabled = count > minCount,
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                        ) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                        IconButton(
                            onClick = { onCountChange((count + 1).coerceAtMost(maxCount)) },
                            enabled = count < maxCount,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveAlarmChallengeScreen(
    timeText: String,
    label: String,
    config: AlarmChallengeConfig,
    pinHash: String,
    pinSalt: String,
    onTempMuteAudio: () -> Unit,
    onTempUnmuteAudio: () -> Unit,
    onCompleted: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var steps by remember(config) { mutableStateOf(AlarmChallengeGenerator.buildSessionSteps(config)) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var inputText by remember { mutableStateOf("") }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var showHint by remember { mutableStateOf(false) }

    var showForceCloseDialog by remember { mutableStateOf(false) }
    var forceClosePinInput by remember { mutableStateOf("") }
    var forceCloseError by remember { mutableStateOf<String?>(null) }

    // Speech recognizer state for Voice challenge
    var isListening by remember { mutableStateOf(false) }
    var recognizedText by remember { mutableStateOf("") }
    var voiceStatus by remember { mutableStateOf("Tap the microphone and read the sentence clearly") }

    val recognizerRef = remember { mutableStateOf<SpeechRecognizer?>(null) }
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            voiceStatus = "Microphone permission is off. You can switch this step to Math below."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recognizerRef.value?.cancel() }
            runCatching { recognizerRef.value?.destroy() }
            recognizerRef.value = null
            onTempUnmuteAudio()
        }
    }

    LaunchedEffect(currentIndex) {
        inputText = ""
        feedbackError = null
        showHint = false
        recognizedText = ""
        voiceStatus = "Tap the microphone and read the sentence clearly"
        isListening = false
    }

    val advanceStep: () -> Unit = {
        onTempUnmuteAudio()
        if (currentIndex + 1 >= steps.size) {
            onCompleted()
        } else {
            currentIndex++
        }
    }

    val startVoiceListening: (String) -> Unit = { targetSentence ->
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceStatus = "Speech recognition unavailable on this device. Tap 'Switch to Math' below."
        } else {
            runCatching {
                recognizerRef.value?.destroy()
                onTempMuteAudio()
                isListening = true
                voiceStatus = "Listening… speak clearly now"
                recognizedText = ""
                val sr = SpeechRecognizer.createSpeechRecognizer(context)
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        voiceStatus = "Listening… read the phrase aloud"
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        voiceStatus = "Checking what you said…"
                    }
                    override fun onError(error: Int) {
                        isListening = false
                        onTempUnmuteAudio()
                        voiceStatus = "Didn't catch that clearly — tap mic to try again"
                    }
                    override fun onResults(results: Bundle?) {
                        isListening = false
                        onTempUnmuteAudio()
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val best = matches.firstOrNull().orEmpty()
                        recognizedText = best
                        val matched = matches.any { AlarmChallengeGenerator.fuzzySentenceMatch(it, targetSentence) }
                        if (matched) {
                            voiceStatus = "Great job! Voice matched."
                            advanceStep()
                        } else {
                            feedbackError = if (best.isBlank()) "No speech detected. Try again." else "Heard: \"$best\" — please try reading it again."
                            voiceStatus = "Tap mic to retry"
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (partial.isNotBlank()) recognizedText = partial
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val recIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH.toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                }
                recognizerRef.value = sr
                sr.startListening(recIntent)
            }.onFailure {
                isListening = false
                onTempUnmuteAudio()
                voiceStatus = "Could not start mic. Tap 'Switch to Math' below."
            }
        }
    }

    val currentStep = steps.getOrNull(currentIndex) ?: WakeUpChallengeStep.Math("12 + 15", 27)
    val totalSteps = steps.size.coerceAtLeast(1)
    val progress = (currentIndex.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    val hasConfiguredPin = pinHash.isNotBlank() && pinSalt.isNotBlank()

    val pulse = rememberInfiniteTransition(label = "voice_pulse")
    val micScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mic_scale",
    )

    // Emergency Force Close Password Dialog
    if (showForceCloseDialog) {
        AlertDialog(
            onDismissRequest = {
                showForceCloseDialog = false
                forceClosePinInput = ""
                forceCloseError = null
            },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = primary) },
            title = { Text("Emergency Force Close") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hasConfiguredPin) {
                            "Enter your Emergency Force Close password to stop this alarm right away."
                        } else {
                            "No backup password has been set yet. Complete the wake-up mission or set a password in the alarm editor next time."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hasConfiguredPin) {
                        OutlinedTextField(
                            value = forceClosePinInput,
                            onValueChange = {
                                forceClosePinInput = it
                                forceCloseError = null
                            },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            isError = forceCloseError != null,
                            supportingText = {
                                if (forceCloseError != null) Text(forceCloseError!!)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emergency_force_close_input"),
                        )
                    }
                }
            },
            confirmButton = {
                if (hasConfiguredPin) {
                    Button(
                        onClick = {
                            if (EmergencyPinHelper.verifyPin(forceClosePinInput, pinHash, pinSalt)) {
                                showForceCloseDialog = false
                                onTempUnmuteAudio()
                                onCompleted()
                            } else {
                                forceCloseError = "Incorrect password. Please try again."
                            }
                        },
                        modifier = Modifier.testTag("emergency_force_close_confirm"),
                    ) {
                        Text("Force Close Alarm")
                    }
                } else {
                    TextButton(onClick = { showForceCloseDialog = false }) { Text("Back to Mission") }
                }
            },
            dismissButton = {
                if (hasConfiguredPin) {
                    TextButton(onClick = {
                        showForceCloseDialog = false
                        forceClosePinInput = ""
                        forceCloseError = null
                    }) { Text("Cancel") }
                }
            },
        )
    }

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
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Header with Time & Mission Progress
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                ) {
                    Text(
                        text = "WAKE-UP MISSION • STEP ${currentIndex + 1} OF $totalSteps",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = primary,
                    trackColor = smile.blueSoft,
                )
            }

            // Active Challenge Card
            AnimatedContent(
                targetState = currentStep,
                label = "challenge_step",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 18.dp),
            ) { step ->
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.2.dp, primary.copy(alpha = 0.24f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (step) {
                            is WakeUpChallengeStep.Math -> {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = "Solve to wake up",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${step.prompt} = ?",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = primary,
                                    textAlign = TextAlign.Center,
                                )
                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = {
                                        inputText = it.filter { ch -> ch.isDigit() || ch == '-' }
                                        feedbackError = null
                                    },
                                    label = { Text("Your answer") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (inputText.trim().toIntOrNull() == step.answer) {
                                                advanceStep()
                                            } else {
                                                feedbackError = "Not quite — double check your math!"
                                            }
                                        },
                                    ),
                                    isError = feedbackError != null,
                                    supportingText = {
                                        if (feedbackError != null) Text(feedbackError!!)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("challenge_math_input"),
                                )
                                Button(
                                    onClick = {
                                        if (inputText.trim().toIntOrNull() == step.answer) {
                                            advanceStep()
                                        } else {
                                            feedbackError = "Not quite — double check your math!"
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("challenge_submit_button"),
                                    shape = RoundedCornerShape(18.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Check Answer", style = MaterialTheme.typography.titleMedium)
                                }
                            }

                            is WakeUpChallengeStep.Scramble -> {
                                Icon(
                                    imageVector = Icons.Rounded.Spellcheck,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = "Unscramble this word",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = smile.blueSoft,
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.2f)),
                                ) {
                                    Text(
                                        text = step.scrambled.toCharArray().joinToString("  "),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 2.sp,
                                        ),
                                        color = primary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    )
                                }
                                if (showHint) {
                                    Text(
                                        text = "Hint: ${step.hint}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = smile.amberIcon,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = {
                                        inputText = it.uppercase(Locale.US)
                                        feedbackError = null
                                    },
                                    label = { Text("Type the real word") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (inputText.trim().equals(step.solution, ignoreCase = true)) {
                                                advanceStep()
                                            } else {
                                                feedbackError = "Try rearranging the letters again."
                                            }
                                        },
                                    ),
                                    isError = feedbackError != null,
                                    supportingText = {
                                        if (feedbackError != null) Text(feedbackError!!)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("challenge_word_input"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { showHint = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(16.dp),
                                    ) {
                                        Text("Hint")
                                    }
                                    Button(
                                        onClick = {
                                            if (inputText.trim().equals(step.solution, ignoreCase = true)) {
                                                advanceStep()
                                            } else {
                                                feedbackError = "Try rearranging the letters again."
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1.6f)
                                            .height(50.dp)
                                            .testTag("challenge_submit_button"),
                                        shape = RoundedCornerShape(16.dp),
                                    ) {
                                        Text("Verify Word")
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        val nextWord = AlarmChallengeGenerator.buildSessionSteps(
                                            AlarmChallengeConfig(enabled = true, mathEnabled = false, scrambleEnabled = true, scrambleCount = 1),
                                            seed = System.nanoTime(),
                                        ).firstOrNull()
                                        if (nextWord != null) {
                                            steps = steps.toMutableList().apply { set(currentIndex, nextWord) }
                                            inputText = ""
                                            showHint = false
                                            feedbackError = null
                                        }
                                    },
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("New Random Word")
                                }
                            }

                            is WakeUpChallengeStep.Voice -> {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = "Say this sentence aloud",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = smile.blueSoft,
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                                ) {
                                    Text(
                                        text = "\"${step.targetSentence}\"",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 28.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                                Text(
                                    text = voiceStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isListening) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                if (recognizedText.isNotBlank()) {
                                    Text(
                                        text = "Heard: \"$recognizedText\"",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = primary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                if (feedbackError != null) {
                                    Text(
                                        text = feedbackError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .scale(micScale)
                                        .clip(CircleShape)
                                        .background(if (isListening) Color(0xFFDC2626) else primary)
                                        .clickable {
                                            if (isListening) {
                                                runCatching { recognizerRef.value?.stopListening() }
                                                isListening = false
                                                onTempUnmuteAudio()
                                            } else {
                                                feedbackError = null
                                                startVoiceListening(step.targetSentence)
                                            }
                                        }
                                        .testTag("challenge_voice_mic_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                        contentDescription = "Speak sentence",
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onTempUnmuteAudio()
                                        steps = steps.toMutableList().apply {
                                            set(currentIndex, AlarmChallengeGenerator.generateMath())
                                        }
                                    },
                                ) {
                                    Text("Switch this step to Math")
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Emergency Force Close Button
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .clickable {
                        forceClosePinInput = ""
                        forceCloseError = null
                        showForceCloseDialog = true
                    }
                    .testTag("alarm_emergency_force_close_button"),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Emergency Force Close",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F172A),
                    )
                }
            }
        }
    }
}
