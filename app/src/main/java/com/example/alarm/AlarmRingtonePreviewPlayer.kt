package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight preview player for alarm ringtones (built-in chimes, system alarms, and local music).
 * Guarantees only one preview plays at a time and stops cleanly on dialog close.
 */
class AlarmRingtonePreviewPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var chimeTrack: AudioTrack? = null
    private var chimeJob: Job? = null

    private val _playingUri = MutableStateFlow<String?>(null)
    val playingUri: StateFlow<String?> = _playingUri.asStateFlow()

    fun toggle(uriString: String) {
        if (_playingUri.value == uriString) {
            stop()
        } else {
            play(uriString)
        }
    }

    fun play(uriString: String) {
        stop()
        _playingUri.value = uriString

        if (uriString.startsWith("chime:")) {
            startBuiltInChimePreview(uriString)
            return
        }

        val uri = runCatching {
            if (uriString.startsWith("/")) Uri.fromFile(File(uriString)) else Uri.parse(uriString)
        }.getOrNull() ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        val audioUsage = preferredPreviewUsage()
        val mpStarted = runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(audioUsage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(context, uri)
                isLooping = true
                setOnPreparedListener { player ->
                    if (mediaPlayer === player && _playingUri.value == uriString) {
                        runCatching { player.start() }.onFailure {
                            tryRingtoneManagerFallback(uri, uriString)
                        }
                    } else {
                        runCatching { player.release() }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (mediaPlayer != null && _playingUri.value == uriString) {
                        runCatching { mediaPlayer?.release() }
                        mediaPlayer = null
                        tryRingtoneManagerFallback(uri, uriString)
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
            true
        }.getOrDefault(false)

        if (!mpStarted) {
            tryRingtoneManagerFallback(uri, uriString)
        }
    }

    private fun tryRingtoneManagerFallback(uri: Uri?, uriString: String) {
        val played = uri != null && runCatching {
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return@runCatching false
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(preferredPreviewUsage())
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone.play()
            fallbackRingtone = ringtone
            true
        }.getOrDefault(false)

        if (!played && _playingUri.value == uriString) {
            startBuiltInChimePreview("chime:sunrise")
        }
    }

    private fun preferredPreviewUsage(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val alarmVol = runCatching { am?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 1 }.getOrDefault(1)
        return if (alarmVol > 0) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
    }

    private fun startBuiltInChimePreview(chimeKey: String) {
        val sampleRate = 22050
        val notes = when (chimeKey) {
            "chime:bell" -> listOf(523.25, 659.25, 783.99, 1046.5)
            "chime:marimba" -> listOf(392.0, 493.88, 587.33, 783.99, 587.33)
            else -> listOf(440.0, 554.37, 659.25, 880.0)
        }
        val usage = preferredPreviewUsage()
        chimeJob = scope.launch(Dispatchers.Default) {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(usage)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                    .also {
                        it.play()
                        chimeTrack = it
                    }
            }.getOrNull() ?: return@launch

            val noteSamples = (sampleRate * 0.45).toInt()
            val pcm = ShortArray(noteSamples)
            var step = 0
            while (isActive) {
                val freq = notes[step % notes.size]
                for (i in 0 until noteSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = (1.0 - exp(-t * 45.0)) * exp(-t * 5.0)
                    val tone = sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * freq * 2.0 * t) * 0.2
                    pcm[i] = (tone * env * 24000.0).toInt().toShort()
                }
                val written = runCatching { track.write(pcm, 0, noteSamples) }.getOrDefault(-1)
                if (written < 0) break
                step++
                if (step % notes.size == 0) delay(550L)
            }
        }
    }

    fun stop() {
        _playingUri.value = null
        chimeJob?.cancel()
        chimeJob = null
        chimeTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
        chimeTrack = null
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        mediaPlayer = null
        fallbackRingtone?.let { r ->
            runCatching { if (r.isPlaying) r.stop() }
        }
        fallbackRingtone = null
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
