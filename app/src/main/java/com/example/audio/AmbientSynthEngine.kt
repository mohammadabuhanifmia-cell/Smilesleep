package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Gapless real-time 16-bit PCM synthesizer for all 8 built-in offline sleep sound templates.
 * Runs strictly on a background dispatcher thread with zero loop seams and soft tanh limiting.
 */
class AmbientSynthEngine {

    private val sampleRate = 22050
    private val bufferSamples = 2048
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val levelsRef = AtomicReference<Map<String, Float>>(emptyMap())

    @Volatile
    private var masterFadeGain: Float = 1.0f

    @Volatile
    private var ambientMasterVolume: Float = 1.0f

    @Volatile
    private var paused: Boolean = false

    @Volatile
    private var running: Boolean = false

    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun setChannelLevels(levels: Map<String, Float>) {
        val active = levels.filterValues { it > 0.01f }.mapValues { it.value.coerceIn(0f, 1f) }
        levelsRef.set(active)
    }

    fun setMasterFadeGain(gain: Float) {
        masterFadeGain = gain.coerceIn(0f, 1f)
    }

    fun setMasterVolume(volume: Float) {
        ambientMasterVolume = volume.coerceIn(0f, 1f)
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun hasActiveChannels(): Boolean = levelsRef.get().isNotEmpty()

    fun startIfNeeded() {
        if (running && synthJob?.isActive == true) {
            paused = false
            return
        }
        paused = false
        running = true
        synthJob = scope.launch {
            runLoop()
        }
    }

    fun stop() {
        running = false
        paused = false
        synthJob?.cancel()
        synthJob = null
        releaseTrack()
    }

    private fun ensureTrack(): AudioTrack? {
        audioTrack?.let { if (it.state == AudioTrack.STATE_INITIALIZED) return it }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(bufferSamples * 4)

        return runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                    audioTrack = it
                }
        }.getOrNull()
    }

    private fun releaseTrack() {
        audioTrack?.let { track ->
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                }
                track.release()
            }
        }
        audioTrack = null
    }

    private fun CoroutineScope.runLoop() {
        val pcm = ShortArray(bufferSamples)
        val rng = Random(System.nanoTime())

        // Filter states
        var brownState = 0.0
        var pinkB0 = 0.0
        var pinkB1 = 0.0
        var pinkB2 = 0.0
        var pinkB3 = 0.0
        var pinkB4 = 0.0
        var pinkB5 = 0.0
        var pinkB6 = 0.0
        var rainLp = 0.0
        var whiteLp = 0.0
        var stormLp = 0.0
        var thunderEnv = 0.0
        var thunderCooldown = sampleRate * 8
        var oceanPhase = 0.0
        var fanPhase = 0.0
        var fanLfoPhase = 0.0
        var crackleEnv = 0.0
        var fireRumble = 0.0
        var rainDropEnv = 0.0
        var rainDropFreqPhase = 0.0

        val smoothedLevels = mutableMapOf<String, Float>()

        while (isActive && running) {
            val targetLevels = levelsRef.get()
            if (paused || targetLevels.isEmpty()) {
                releaseTrack()
                try {
                    Thread.sleep(100)
                } catch (_: InterruptedException) {
                    break
                }
                continue
            }

            val track = ensureTrack() ?: break
            val fadeGain = masterFadeGain.toDouble() * ambientMasterVolume.toDouble()

            val rainT = targetLevels["rain"] ?: 0f
            val stormT = targetLevels["storm"] ?: 0f
            val brownT = targetLevels["brown"] ?: 0f
            val pinkT = targetLevels["pink"] ?: 0f
            val whiteT = targetLevels["white"] ?: 0f
            val oceanT = targetLevels["ocean"] ?: 0f
            val fanT = targetLevels["fan"] ?: 0f
            val fireT = targetLevels["fireplace"] ?: 0f

            val rainL = smooth(smoothedLevels, "rain", rainT)
            val stormL = smooth(smoothedLevels, "storm", stormT)
            val brownL = smooth(smoothedLevels, "brown", brownT)
            val pinkL = smooth(smoothedLevels, "pink", pinkT)
            val whiteL = smooth(smoothedLevels, "white", whiteT)
            val oceanL = smooth(smoothedLevels, "ocean", oceanT)
            val fanL = smooth(smoothedLevels, "fan", fanT)
            val fireL = smooth(smoothedLevels, "fireplace", fireT)

            for (i in 0 until bufferSamples) {
                val white = rng.nextDouble() * 2.0 - 1.0
                var mix = 0.0

                // Pink filter (shared by pink, ocean, rain, storm)
                if (pinkL > 0.002 || oceanL > 0.002 || rainL > 0.002 || stormL > 0.002) {
                    pinkB0 = 0.99886 * pinkB0 + white * 0.0555179
                    pinkB1 = 0.99332 * pinkB1 + white * 0.0750759
                    pinkB2 = 0.96900 * pinkB2 + white * 0.1538520
                    pinkB3 = 0.86650 * pinkB3 + white * 0.3104856
                    pinkB4 = 0.55000 * pinkB4 + white * 0.5329522
                    pinkB5 = -0.7616 * pinkB5 - white * 0.0168980
                    val pink = (pinkB0 + pinkB1 + pinkB2 + pinkB3 + pinkB4 + pinkB5 + pinkB6 + white * 0.5362) * 0.09
                    pinkB6 = white * 0.115926

                    if (pinkL > 0.002) {
                        mix += pink * pinkL * 1.15
                    }
                    if (rainL > 0.002) {
                        rainLp += 0.24 * (white - rainLp)
                        if (rainDropEnv < 0.01 && rng.nextDouble() < 0.00055) {
                            rainDropEnv = 0.25 + rng.nextDouble() * 0.35
                        }
                        rainDropEnv *= 0.994
                        rainDropFreqPhase += 2.0 * PI * 920.0 / sampleRate
                        val drop = sin(rainDropFreqPhase) * rainDropEnv * 0.18
                        mix += (pink * 0.65 + rainLp * 0.62 + drop) * rainL
                    }
                    if (oceanL > 0.002) {
                        oceanPhase += (2.0 * PI) / (sampleRate * 9.5) // ~9.5s slow wave cycle
                        if (oceanPhase > 2.0 * PI) oceanPhase -= 2.0 * PI
                        val waveEnv = 0.28 + 0.72 * ((sin(oceanPhase) + 1.0) * 0.5).let { it * it }
                        mix += (pink * 1.18 * waveEnv) * oceanL
                    }
                }

                // Brown noise (shared by brown, storm, fireplace)
                if (brownL > 0.002 || stormL > 0.002 || fireL > 0.002) {
                    brownState = (brownState + (0.024 * white)) / 1.024
                    val brown = (brownState * 3.1).coerceIn(-1.0, 1.0)
                    if (brownL > 0.002) {
                        mix += brown * brownL * 0.92
                    }
                    if (stormL > 0.002) {
                        stormLp += 0.06 * (white - stormLp)
                        if (thunderCooldown-- <= 0 && thunderEnv < 0.02) {
                            thunderEnv = 0.85 + rng.nextDouble() * 0.3
                            thunderCooldown = sampleRate * (9 + rng.nextInt(12))
                        }
                        thunderEnv *= 0.999935
                        val rumble = brown * (0.45 + thunderEnv * 1.15)
                        mix += (stormLp * 0.9 + rumble * 0.7) * stormL
                    }
                    if (fireL > 0.002) {
                        fireRumble += 0.03 * (brown - fireRumble)
                        if (crackleEnv < 0.01 && rng.nextDouble() < 0.0014) {
                            crackleEnv = 0.45 + rng.nextDouble() * 0.55
                        }
                        crackleEnv *= 0.962
                        val crackle = (if (rng.nextBoolean()) 1.0 else -1.0) * crackleEnv * 0.65
                        mix += (fireRumble * 0.85 + crackle * 0.75) * fireL
                    }
                }

                // White noise gently softened so it isn't harsh on earbuds
                if (whiteL > 0.002) {
                    whiteLp += 0.48 * (white - whiteLp)
                    mix += whiteLp * 0.52 * whiteL
                }

                // Bedroom Fan (steady low hum + gentle airflow modulation)
                if (fanL > 0.002) {
                    fanPhase += 2.0 * PI * 62.0 / sampleRate
                    if (fanPhase > 2.0 * PI) fanPhase -= 2.0 * PI
                    fanLfoPhase += 2.0 * PI * 0.45 / sampleRate
                    if (fanLfoPhase > 2.0 * PI) fanLfoPhase -= 2.0 * PI
                    val lfo = 0.86 + 0.14 * sin(fanLfoPhase)
                    val blade = sin(fanPhase) * 0.16 + sin(fanPhase * 2.0) * 0.07
                    val airflow = (brownState * 1.9 + white * 0.14) * 0.55
                    mix += (blade + airflow) * lfo * fanL
                }

                val limited = tanh(mix * 0.72 * fadeGain)
                pcm[i] = (limited * 28000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            if (running && !paused) {
                runCatching { track.write(pcm, 0, bufferSamples) }
            }
        }
        releaseTrack()
    }

    private fun smooth(map: MutableMap<String, Float>, key: String, target: Float): Double {
        val current = map[key] ?: 0f
        val next = current + (target - current) * 0.28f
        map[key] = next
        return next.toDouble()
    }
}
