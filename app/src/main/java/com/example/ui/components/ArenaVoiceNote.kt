package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import com.example.data.ArenaMessageDeliveryState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private const val MAX_VOICE_NOTE_SECONDS = 30
private const val MAX_VOICE_BASE64_BYTES = 275_000
private const val MIN_RECORD_MS = 450L

private fun createMediaRecorder(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
    } else {
        @Suppress("DEPRECATION")
        MediaRecorder()
    }

private fun startRecorderWithFallback(context: Context, cacheDir: File): Pair<MediaRecorder, File>? {
    // Attempt 1: Compact MPEG-4 / AAC mono (best quality/size ratio)
    val aacFile = File(cacheDir, "arena_rec_${System.currentTimeMillis()}.m4a")
    val aacMr = runCatching {
        createMediaRecorder(context).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioChannels(1)
            setAudioSamplingRate(22_050)
            setAudioEncodingBitRate(32_000)
            setMaxDuration(MAX_VOICE_NOTE_SECONDS * 1000)
            setOutputFile(aacFile.absolutePath)
            prepare()
            start()
        }
    }.getOrNull()
    if (aacMr != null) return aacMr to aacFile
    runCatching { aacFile.delete() }

    // Attempt 2: Universal 3GPP / AMR-NB mono (works on virtually every Android device & emulator)
    val amrFile = File(cacheDir, "arena_rec_${System.currentTimeMillis()}.3gp")
    val amrMr = runCatching {
        createMediaRecorder(context).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            setAudioChannels(1)
            setAudioSamplingRate(8_000)
            setAudioEncodingBitRate(12_200)
            setMaxDuration(MAX_VOICE_NOTE_SECONDS * 1000)
            setOutputFile(amrFile.absolutePath)
            prepare()
            start()
        }
    }.getOrNull()
    if (amrMr != null) return amrMr to amrFile
    runCatching { amrFile.delete() }
    return null
}

/**
 * Reliable dual-codec voice note recorder bar (AAC with AMR-NB fallback).
 * Encodes audio off the main thread and guards short taps so sending never silently fails.
 */
@Composable
fun VoiceNoteRecorderBar(
    onSendVoice: (base64: String, durationSec: Int) -> Unit,
    onCancel: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var elapsedSec by remember { mutableIntStateOf(0) }
    var startedAtMs by remember { mutableLongStateOf(0L) }
    var activeFile by remember { mutableStateOf<File?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var liveAmp by remember { mutableFloatStateOf(0.35f) }
    var handedOffToSend by remember { mutableStateOf(false) }

    fun releaseRecorderNoThrow(mr: MediaRecorder?) {
        if (mr == null) return
        runCatching { mr.stop() }
        runCatching { mr.reset() }
        runCatching { mr.release() }
    }

    fun finishAndSend() {
        if (isSending) return
        val mr = recorder
        val file = activeFile
        if (mr == null || file == null) {
            onError("Microphone was not ready yet. Please try again.")
            onCancel()
            return
        }
        isSending = true
        handedOffToSend = true
        val startMs = startedAtMs
        recorder = null
        isRecording = false

        scope.launch {
            // Ensure at least MIN_RECORD_MS elapsed so MediaRecorder always flushes valid audio frames
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed < MIN_RECORD_MS) {
                delay(MIN_RECORD_MS - elapsed)
            }
            val finalDurationSec = ((System.currentTimeMillis() - startMs) / 1000L)
                .toInt()
                .coerceIn(1, MAX_VOICE_NOTE_SECONDS)

            val encoded = withContext(Dispatchers.IO) {
                runCatching { mr.stop() }
                runCatching { mr.reset() }
                runCatching { mr.release() }
                if (!file.exists() || file.length() <= 32L) {
                    runCatching { file.delete() }
                    return@withContext Result.failure<String>(
                        IllegalStateException("Recording was too short. Hold and speak briefly."),
                    )
                }
                val bytes = runCatching { file.readBytes() }.getOrNull()
                runCatching { file.delete() }
                if (bytes == null || bytes.isEmpty()) {
                    return@withContext Result.failure<String>(
                        IllegalStateException("Could not read voice recording."),
                    )
                }
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                if (b64.length > MAX_VOICE_BASE64_BYTES) {
                    return@withContext Result.failure<String>(
                        IllegalStateException("Voice note is slightly too long. Keep it under 25 seconds."),
                    )
                }
                Result.success(b64)
            }

            encoded.onSuccess { b64 ->
                onSendVoice(b64, finalDurationSec)
            }.onFailure { err ->
                isSending = false
                handedOffToSend = false
                onError(err.message ?: "Could not send voice note.")
                onCancel()
            }
        }
    }

    DisposableEffect(Unit) {
        val started = startRecorderWithFallback(context, context.cacheDir)
        if (started != null) {
            recorder = started.first
            activeFile = started.second
            startedAtMs = System.currentTimeMillis()
            isRecording = true
        } else {
            onError("Could not start microphone. Check audio permission and try again.")
            onCancel()
        }
        onDispose {
            if (!handedOffToSend) {
                releaseRecorderNoThrow(recorder)
                recorder = null
                activeFile?.let { runCatching { it.delete() } }
            }
        }
    }

    // Live timer + real mic amplitude sampling for responsive sound wave animation
    LaunchedEffect(isRecording) {
        var tickMs = 0L
        while (isRecording) {
            delay(120L)
            tickMs += 120L
            val maxAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            liveAmp = (maxAmp / 12_000f).coerceIn(0.22f, 1f)
            val sec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt()
            if (sec != elapsedSec) {
                elapsedSec = sec
            }
            if (tickMs >= MAX_VOICE_NOTE_SECONDS * 1000L || elapsedSec >= MAX_VOICE_NOTE_SECONDS) {
                finishAndSend()
                break
            }
        }
    }

    val pulseAlpha by rememberInfiniteTransition(label = "rec_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "rec_alpha",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("arena_voice_recorder_bar"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    if (!isSending) {
                        val mr = recorder
                        recorder = null
                        isRecording = false
                        releaseRecorderNoThrow(mr)
                        activeFile?.let { runCatching { it.delete() } }
                        onCancel()
                    }
                },
                modifier = Modifier.testTag("voice_cancel_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Cancel recording",
                    tint = MaterialTheme.colorScheme.error,
                )
            }

            Box(
                modifier = Modifier
                    .size(10.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error),
            )
            Spacer(Modifier.width(8.dp))

            Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(10.dp))

            VoiceWaveformBars(
                isRecording = isRecording && !isSending,
                amplitude = liveAmp,
                modifier = Modifier.weight(1f),
                barColor = MaterialTheme.colorScheme.primary,
            )

            Spacer(Modifier.width(8.dp))

            Surface(
                onClick = { finishAndSend() },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("voice_send_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = isSending,
                        label = "voice_send_anim",
                    ) { sending ->
                        if (sending) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send voice note",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated undulating multi-bar sound wave visualizer responding to live microphone amplitude.
 */
@Composable
fun VoiceWaveformBars(
    isRecording: Boolean,
    amplitude: Float = 0.65f,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_anim")
    val animations = listOf(
        infiniteTransition.animateFloat(0.25f, 0.95f, infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "w1"),
        infiniteTransition.animateFloat(0.4f, 1f, infiniteRepeatable(tween(430), RepeatMode.Reverse), label = "w2"),
        infiniteTransition.animateFloat(0.2f, 0.85f, infiniteRepeatable(tween(290), RepeatMode.Reverse), label = "w3"),
        infiniteTransition.animateFloat(0.45f, 1f, infiniteRepeatable(tween(480), RepeatMode.Reverse), label = "w4"),
        infiniteTransition.animateFloat(0.25f, 0.75f, infiniteRepeatable(tween(390), RepeatMode.Reverse), label = "w5"),
        infiniteTransition.animateFloat(0.35f, 0.95f, infiniteRepeatable(tween(350), RepeatMode.Reverse), label = "w6"),
        infiniteTransition.animateFloat(0.2f, 0.9f, infiniteRepeatable(tween(460), RepeatMode.Reverse), label = "w7"),
        infiniteTransition.animateFloat(0.35f, 1f, infiniteRepeatable(tween(410), RepeatMode.Reverse), label = "w8"),
        infiniteTransition.animateFloat(0.2f, 0.75f, infiniteRepeatable(tween(310), RepeatMode.Reverse), label = "w9"),
        infiniteTransition.animateFloat(0.3f, 0.9f, infiniteRepeatable(tween(370), RepeatMode.Reverse), label = "w10"),
    )

    Row(
        modifier = modifier.height(26.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        animations.forEach { anim ->
            val factor = if (isRecording) (anim.value * (0.45f + amplitude * 0.55f)).coerceIn(0.18f, 1f) else 0.22f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(6.dp + (20.dp * factor))
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor),
            )
        }
    }
}

/**
 * Playable voice note bubble decoding AAC (.m4a) or AMR-NB (.3gp) base64 on demand.
 */
@Composable
fun ArenaVoiceNoteBubble(
    messageId: String,
    voiceBase64: String?,
    durationSec: Int,
    accentColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    senderDisplayName: String = "",
    senderAvatarBase64: String? = null,
    isOwn: Boolean = true,
    isNight: Boolean = false,
    timeLabel: String = "",
    deliveryState: ArenaMessageDeliveryState? = null,
) {
    val context = LocalContext.current
    var isPlaying by remember(messageId) { mutableStateOf(false) }
    var progress by remember(messageId) { mutableFloatStateOf(0f) }
    var currentSec by remember(messageId) { mutableIntStateOf(0) }
    var player by remember(messageId) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(messageId) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val mp = player ?: break
            val dur = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(1)
            val pos = runCatching { mp.currentPosition }.getOrDefault(0).coerceAtLeast(0)
            progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            currentSec = pos / 1000
            delay(90L)
        }
    }

    fun togglePlayback() {
        val existing = player
        if (existing != null) {
            if (isPlaying) {
                runCatching { existing.pause() }
                isPlaying = false
            } else {
                runCatching { existing.start() }
                isPlaying = true
            }
            return
        }
        val b64 = voiceBase64 ?: return
        val audioFile = decodeVoiceToTempFile(context, messageId, b64) ?: return
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
        }
        runCatching {
            mp.setDataSource(audioFile.absolutePath)
            mp.setOnCompletionListener {
                isPlaying = false
                progress = 0f
                currentSec = 0
                runCatching { mp.seekTo(0) }
            }
            mp.prepare()
            mp.start()
            player = mp
            isPlaying = true
        }.onFailure {
            runCatching { mp.release() }
        }
    }

    val totalSec = durationSec.coerceAtLeast(1)
    val displaySec = if (isPlaying || currentSec > 0) currentSec else totalSec
    val iconTint = if (isNight) Color(0xFFAEBAC1) else Color(0xFF54656F)
    val subTint = if (isNight) Color(0xFF8696A0) else Color(0xFF667781)
    val playedColor = Color(0xFF53BDEB)
    val unplayedColor = if (isNight) Color(0xFF5D6B73) else Color(0xFFB3BFC7)
    val micBadgeColor = if (isOwn) Color(0xFF53BDEB) else Color(0xFF25D366)
    val barHeights = remember(messageId) {
        val seed = messageId.hashCode()
        List(28) { idx ->
            val v = kotlin.math.abs((seed * 31 + idx * 17) xor (idx * 73)) % 100
            (0.24f + (v / 100f) * 0.76f).coerceIn(0.24f, 1f)
        }
    }

    @Composable
    fun AvatarWithMic() {
        Box(modifier = Modifier.size(44.dp)) {
            ArenaAvatar(
                displayName = senderDisplayName.ifBlank { "Member" },
                avatarBase64 = senderAvatarBase64,
                size = 42.dp,
                modifier = Modifier.align(Alignment.Center),
            )
            Surface(
                shape = CircleShape,
                color = if (isNight) Color(0xFF005C4B) else if (isOwn) Color(0xFFD9FDD3) else Color.White,
                modifier = Modifier
                    .align(if (isOwn) Alignment.BottomEnd else Alignment.BottomStart)
                    .size(18.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = micBadgeColor,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }

    Row(
        modifier = modifier
            .widthIn(min = 232.dp, max = 278.dp)
            .padding(top = 2.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (isOwn) {
            AvatarWithMic()
        }

        IconButton(
            onClick = { togglePlayback() },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                tint = iconTint,
                modifier = Modifier.size(30.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val activeBarCount = (progress * barHeights.size).toInt()
                    barHeights.forEachIndexed { idx, factor ->
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(4.dp + (18.dp * factor))
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (idx < activeBarCount) playedColor else unplayedColor),
                        )
                    }
                }
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                ) {
                    val dotX = (size.width * progress).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                    drawCircle(
                        color = playedColor,
                        radius = 4.8.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(dotX, size.height / 2f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = String.format(Locale.getDefault(), "%d:%02d", displaySec / 60, displaySec % 60),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.Medium,
                    ),
                    color = subTint,
                )
                if (timeLabel.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                            ),
                            color = subTint,
                        )
                        if (isOwn && deliveryState != null) {
                            ArenaMessageStatusTicks(
                                state = deliveryState,
                                tintDefault = subTint,
                            )
                        }
                    }
                }
            }
        }

        if (!isOwn) {
            Spacer(Modifier.width(4.dp))
            AvatarWithMic()
        }
    }
}

private fun decodeVoiceToTempFile(context: Context, messageId: String, base64: String): File? {
    val safeName = messageId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(40)
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val isAmr = bytes.size >= 6 &&
            bytes[0] == '#'.code.toByte() &&
            bytes[1] == '!'.code.toByte() &&
            bytes[2] == 'A'.code.toByte()
        val ext = if (isAmr) "3gp" else "m4a"
        val file = File(context.cacheDir, "arena_play_$safeName.$ext")
        if (!file.exists() || file.length() != bytes.size.toLong()) {
            file.writeBytes(bytes)
        }
        file
    }.getOrNull()
}
