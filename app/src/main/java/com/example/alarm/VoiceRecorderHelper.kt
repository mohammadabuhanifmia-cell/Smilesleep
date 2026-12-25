package com.example.alarm

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class VoiceRecordingTrimResult(
    val filePath: String,
    val durationSec: Int,
    val trimmedSilenceMs: Long,
)

/**
 * High-clarity 16kHz mono PCM WAV recorder with:
 * - Real-time mic RMS amplitude & waveform history for live Compose visualization
 * - Automatic leading & trailing silence trimming so only pure spoken voice is saved
 */
class VoiceRecorderHelper {
    companion object {
        const val SAMPLE_RATE = 16_000
        private const val MAX_SECONDS = 90
        private const val MAX_BYTES = SAMPLE_RATE * 2 * MAX_SECONDS
        private const val SILENCE_AMP_THRESHOLD = 460 // ~1.4% full scale — cleanly strips room hum/silence
        private const val EDGE_PAD_SAMPLES = (SAMPLE_RATE * 0.14).toInt() // 140ms cushion around speech
        private const val WAVEFORM_POINTS = 44
    }

    private var audioRecord: AudioRecord? = null
    private var captureJob: Job? = null
    private var outputBuffer: ByteArrayOutputStream? = null
    private var targetFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedSec = MutableStateFlow(0)
    val elapsedSec: StateFlow<Int> = _elapsedSec.asStateFlow()

    private val _waveform = MutableStateFlow(List(WAVEFORM_POINTS) { 0.06f })
    val waveform: StateFlow<List<Float>> = _waveform.asStateFlow()

    private val _currentLevel = MutableStateFlow(0f)
    val currentLevel: StateFlow<Float> = _currentLevel.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start(outFile: File, scope: CoroutineScope): Result<Unit> {
        stopAndDiscard()
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) {
            return Result.failure(IllegalStateException("Microphone is unavailable on this device."))
        }
        val bufSize = max(minBuf * 2, 4096)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufSize,
            )
        }.getOrElse {
            return Result.failure(it)
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder.release() }
            return Result.failure(IllegalStateException("Could not initialize microphone recorder."))
        }

        val bos = ByteArrayOutputStream(SAMPLE_RATE * 2 * 10)
        audioRecord = recorder
        outputBuffer = bos
        targetFile = outFile
        _elapsedSec.value = 0
        _waveform.value = List(WAVEFORM_POINTS) { 0.06f }
        _currentLevel.value = 0f

        return runCatching {
            recorder.startRecording()
            _isRecording.value = true
            captureJob = scope.launch(Dispatchers.IO) {
                val readBuf = ByteArray(1600) // ~50ms chunks at 16kHz 16-bit mono
                val bars = FloatArray(WAVEFORM_POINTS) { 0.06f }
                val startMs = System.currentTimeMillis()
                while (isActive && _isRecording.value) {
                    val read = recorder.read(readBuf, 0, readBuf.size)
                    if (read > 1) {
                        val evenLen = read - (read % 2)
                        synchronized(bos) {
                            if (bos.size() + evenLen <= MAX_BYTES) {
                                bos.write(readBuf, 0, evenLen)
                            }
                        }
                        val rms = computeRmsNormalized(readBuf, evenLen)
                        _currentLevel.value = rms
                        System.arraycopy(bars, 1, bars, 0, bars.size - 1)
                        bars[bars.lastIndex] = rms.coerceIn(0.06f, 1f)
                        _waveform.value = bars.toList()
                        _elapsedSec.value = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                        if (synchronized(bos) { bos.size() } >= MAX_BYTES) {
                            break
                        }
                    }
                }
            }
        }.onFailure {
            stopAndDiscard()
        }
    }

    /**
     * Stops capture, trims leading & trailing silence, writes a clean WAV file,
     * and returns the trimmed duration and milliseconds of silence removed.
     */
    fun stopAndSaveTrimmed(): Result<VoiceRecordingTrimResult> {
        val rec = audioRecord
        val bos = outputBuffer
        val outFile = targetFile
        _isRecording.value = false
        captureJob?.cancel()
        captureJob = null
        audioRecord = null
        outputBuffer = null
        targetFile = null
        _currentLevel.value = 0f

        rec?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        if (bos == null || outFile == null) {
            return Result.failure(IllegalStateException("No active recording to save."))
        }

        val rawBytes = synchronized(bos) { bos.toByteArray() }
        if (rawBytes.size < 4000) {
            return Result.failure(IllegalStateException("Recording was too short. Hold and speak clearly."))
        }

        val totalSamples = rawBytes.size / 2
        val shorts = ShortArray(totalSamples)
        ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)

        // Find first and last non-silent sample indices
        val windowSize = 320 // 20ms frame
        var firstSpeech = -1
        var lastSpeech = -1
        var idx = 0
        while (idx < totalSamples) {
            val end = (idx + windowSize).coerceAtMost(totalSamples)
            var peak = 0
            for (i in idx until end) {
                val v = abs(shorts[i].toInt())
                if (v > peak) peak = v
            }
            if (peak >= SILENCE_AMP_THRESHOLD) {
                if (firstSpeech == -1) firstSpeech = idx
                lastSpeech = end
            }
            idx = end
        }

        val (trimStart, trimEnd) = if (firstSpeech == -1 || lastSpeech <= firstSpeech) {
            // Very soft voice: keep full capture so we never lose user's message
            0 to totalSamples
        } else {
            (firstSpeech - EDGE_PAD_SAMPLES).coerceAtLeast(0) to
                (lastSpeech + EDGE_PAD_SAMPLES).coerceAtMost(totalSamples)
        }

        val keptSamples = (trimEnd - trimStart).coerceAtLeast(1)
        val trimmedOut = shorts.copyOfRange(trimStart, trimEnd)
        val removedSamples = (totalSamples - keptSamples).coerceAtLeast(0)
        val trimmedSilenceMs = (removedSamples * 1000L) / SAMPLE_RATE

        // Subtle 25ms fade-in/out on edges so there is never an audible click
        val fadeLen = (SAMPLE_RATE / 40).coerceAtMost(trimmedOut.size / 4)
        for (i in 0 until fadeLen) {
            val factor = i.toFloat() / fadeLen.coerceAtLeast(1).toFloat()
            trimmedOut[i] = (trimmedOut[i] * factor).toInt().toShort()
            val tailIdx = trimmedOut.lastIndex - i
            trimmedOut[tailIdx] = (trimmedOut[tailIdx] * factor).toInt().toShort()
        }

        return runCatching {
            writeWavFile(outFile, trimmedOut, SAMPLE_RATE)
            val durationSec = ((keptSamples.toDouble() / SAMPLE_RATE) + 0.49).toInt().coerceAtLeast(1)
            VoiceRecordingTrimResult(
                filePath = outFile.absolutePath,
                durationSec = durationSec,
                trimmedSilenceMs = trimmedSilenceMs,
            )
        }
    }

    fun stopAndDiscard() {
        _isRecording.value = false
        captureJob?.cancel()
        captureJob = null
        audioRecord?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        audioRecord = null
        outputBuffer = null
        targetFile = null
        _currentLevel.value = 0f
    }

    private fun computeRmsNormalized(bytes: ByteArray, len: Int): Float {
        var sumSq = 0.0
        val samples = len / 2
        if (samples <= 0) return 0f
        var i = 0
        while (i + 1 < len) {
            val s = ((bytes[i + 1].toInt() shl 8) or (bytes[i].toInt() and 0xFF)).toShort().toDouble()
            sumSq += s * s
            i += 2
        }
        val rms = sqrt(sumSq / samples)
        // Map typical spoken voice RMS (~400..9500) nicely onto 0.08..1.0
        return ((rms - 120.0) / 7200.0).toFloat().coerceIn(0.06f, 1.0f)
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataBytes = pcm.size * 2
        val byteRate = sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // NumChannels = mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcmBuf = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        pcmBuf.asShortBuffer().put(pcm)

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBuf.array())
            fos.flush()
        }
    }
}
