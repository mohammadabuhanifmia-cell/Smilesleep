package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private const val MAX_VOICE_NOTE_SECONDS = 30
private const val MAX_VOICE_BASE64_BYTES = 260_000

/**
 * Compact live AAC/M4A voice note recorder bar shown in place of the composer pill.
 * Keeps audio bitrate compact (32 kbps mono, 16 kHz) so 30s fits cleanly inside Firestore.
 */
@Composable
fun VoiceNoteRecorderBar(
    onSendVoice: (base64: String, durationSec: Int) -> Unit,
    onCancel: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var elapsedSec by remember { mutableIntStateOf(0) }
    var activeFile by remember { mutableStateOf<File?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }

    fun releaseRecorderSafely() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        isRecording = false
    }

    fun finishAndSend() {
        if (isSending) return
        isSending = true
        val file = activeFile
        val duration = elapsedSec.coerceAtLeast(1)
        releaseRecorderSafely()
        if (file == null || !file.exists() || file.length() <= 100L) {
            isSending = false
            onError("Recording was too short. Speak clearly and try again.")
            onCancel()
            return
        }
        val bytes = runCatching { file.readBytes() }.getOrNull()
        runCatching { file.delete() }
        if (bytes == null || bytes.isEmpty()) {
            isSending = false
            onError("Could not process voice note.")
            onCancel()
            return
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        if (b64.length > MAX_VOICE_BASE64_BYTES) {
            isSending = false
            onError("Voice note slightly exceeded limit. Please record under 25 seconds.")
            onCancel()
            return
        }
        onSendVoice(b64, duration)
    }

    DisposableEffect(Unit) {
        val outFile = File(context.cacheDir, "arena_rec_${System.currentTimeMillis()}.m4a")
        activeFile = outFile
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        val started = runCatching {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioChannels(1)
            mr.setAudioSamplingRate(16_000)
            mr.setAudioEncodingBitRate(32_000)
            mr.setMaxDuration(MAX_VOICE_NOTE_SECONDS * 1000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            true
        }.getOrElse { err ->
            runCatching { mr.release() }
            runCatching { outFile.delete() }
            onError(err.message ?: "Microphone unavailable.")
            onCancel()
            false
        }
        if (started) {
            recorder = mr
            isRecording = true
        }
        onDispose {
            releaseRecorderSafely()
            runCatching { outFile.delete() }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1_000L)
            elapsedSec += 1
            if (elapsedSec >= MAX_VOICE_NOTE_SECONDS) {
                finishAndSend()
                break
            }
        }
    }

    val pulseAlpha by rememberInfiniteTransition(label = "rec_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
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
                        releaseRecorderSafely()
                        runCatching { activeFile?.delete() }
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

            // Dynamic live animated sound wave bars
            VoiceWaveformBars(
                isRecording = isRecording && !isSending,
                modifier = Modifier.weight(1f),
                barColor = MaterialTheme.colorScheme.primary,
            )

            Spacer(Modifier.width(8.dp))

            // Animated Send Button with smooth transition
            Surface(
                onClick = { finishAndSend() },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("voice_send_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = isSending,
                        label = "voice_send_anim",
                    ) { sending ->
                        if (sending) {
                            androidx.compose.material3.CircularProgressIndicator(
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
 * Animated undulating multi-bar sound wave visualizer shown while recording.
 */
@Composable
fun VoiceWaveformBars(
    isRecording: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_anim")
    val animations = listOf(
        infiniteTransition.animateFloat(0.2f, 0.95f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "w1"),
        infiniteTransition.animateFloat(0.35f, 1f, infiniteRepeatable(tween(460), RepeatMode.Reverse), label = "w2"),
        infiniteTransition.animateFloat(0.25f, 0.8f, infiniteRepeatable(tween(320), RepeatMode.Reverse), label = "w3"),
        infiniteTransition.animateFloat(0.4f, 1f, infiniteRepeatable(tween(510), RepeatMode.Reverse), label = "w4"),
        infiniteTransition.animateFloat(0.2f, 0.7f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "w5"),
        infiniteTransition.animateFloat(0.35f, 0.95f, infiniteRepeatable(tween(360), RepeatMode.Reverse), label = "w6"),
        infiniteTransition.animateFloat(0.25f, 0.85f, infiniteRepeatable(tween(490), RepeatMode.Reverse), label = "w7"),
        infiniteTransition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(440), RepeatMode.Reverse), label = "w8"),
        infiniteTransition.animateFloat(0.2f, 0.75f, infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "w9"),
    )

    Row(
        modifier = modifier.height(24.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        animations.forEach { anim ->
            val factor = if (isRecording) anim.value else 0.25f
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(6.dp + (18.dp * factor))
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor),
            )
        }
    }
}

/**
 * Playable voice note bubble decoding AAC/M4A base64 to a cached temp file on demand.
 */
@Composable
fun ArenaVoiceNoteBubble(
    messageId: String,
    voiceBase64: String?,
    durationSec: Int,
    accentColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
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
            delay(150L)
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

    Row(
        modifier = modifier
            .widthIn(min = 188.dp, max = 240.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = { togglePlayback() },
            shape = CircleShape,
            color = accentColor,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accentColor,
                trackColor = contentColor.copy(alpha = 0.22f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Voice note",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.78f),
                )
                Text(
                    text = String.format(Locale.getDefault(), "%d:%02d", displaySec / 60, displaySec % 60),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
        }
    }
}

private fun decodeVoiceToTempFile(context: Context, messageId: String, base64: String): File? {
    val safeName = messageId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(40)
    val file = File(context.cacheDir, "arena_play_$safeName.m4a")
    if (file.exists() && file.length() > 100L) return file
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        file.writeBytes(bytes)
        file
    }.getOrNull()
}
