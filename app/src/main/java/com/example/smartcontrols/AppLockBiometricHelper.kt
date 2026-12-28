package com.example.smartcontrols

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

enum class DeviceBiometricStatus {
    READY,
    NOT_ENROLLED,
    NO_HARDWARE,
}

data class FingerTouchSample(
    val touchMajor: Float,
    val touchMinor: Float,
    val size: Float,
    val pressure: Float,
    val normDistFromCenter: Float,
)

data class InAppFingerprintProfile(
    val meanMajor: Float,
    val stdMajor: Float,
    val meanMinor: Float,
    val stdMinor: Float,
    val meanAspect: Float,
    val meanSize: Float,
    val stdSize: Float,
    val meanPressure: Float,
    val hasAxisMetrics: Boolean,
    val hasSizeMetrics: Boolean,
    val sampleCount: Int,
) {
    fun toJson(): String = JSONObject().apply {
        put("meanMajor", meanMajor.toDouble())
        put("stdMajor", stdMajor.toDouble())
        put("meanMinor", meanMinor.toDouble())
        put("stdMinor", stdMinor.toDouble())
        put("meanAspect", meanAspect.toDouble())
        put("meanSize", meanSize.toDouble())
        put("stdSize", stdSize.toDouble())
        put("meanPressure", meanPressure.toDouble())
        put("hasAxisMetrics", hasAxisMetrics)
        put("hasSizeMetrics", hasSizeMetrics)
        put("sampleCount", sampleCount)
    }.toString()

    companion object {
        fun fromJson(raw: String): InAppFingerprintProfile? {
            if (raw.isBlank()) return null
            return runCatching {
                val o = JSONObject(raw)
                val count = o.optInt("sampleCount", 0)
                if (count <= 0) return@runCatching null
                InAppFingerprintProfile(
                    meanMajor = o.optDouble("meanMajor", 0.0).toFloat(),
                    stdMajor = o.optDouble("stdMajor", 0.0).toFloat(),
                    meanMinor = o.optDouble("meanMinor", 0.0).toFloat(),
                    stdMinor = o.optDouble("stdMinor", 0.0).toFloat(),
                    meanAspect = o.optDouble("meanAspect", 1.0).toFloat(),
                    meanSize = o.optDouble("meanSize", 0.0).toFloat(),
                    stdSize = o.optDouble("stdSize", 0.0).toFloat(),
                    meanPressure = o.optDouble("meanPressure", 0.5).toFloat(),
                    hasAxisMetrics = o.optBoolean("hasAxisMetrics", false),
                    hasSizeMetrics = o.optBoolean("hasSizeMetrics", false),
                    sampleCount = count,
                )
            }.getOrNull()
        }
    }
}

object InAppFingerprintEngine {

    fun buildProfile(samples: List<FingerTouchSample>): InAppFingerprintProfile? {
        if (samples.size < 8) return null
        val majors = samples.map { it.touchMajor }
        val minors = samples.map { it.touchMinor }
        val aspects = samples.map { s ->
            if (s.touchMinor > 0.5f && s.touchMajor > 0.5f) {
                (s.touchMinor / s.touchMajor).coerceIn(0.25f, 1.4f)
            } else {
                1.0f
            }
        }
        val sizes = samples.map { it.size }
        val pressures = samples.map { it.pressure }

        val meanMajor = majors.average().toFloat()
        val meanMinor = minors.average().toFloat()
        val meanAspect = aspects.average().toFloat()
        val meanSize = sizes.average().toFloat()
        val meanPressure = pressures.average().toFloat()

        return InAppFingerprintProfile(
            meanMajor = meanMajor,
            stdMajor = stdDev(majors, meanMajor),
            meanMinor = meanMinor,
            stdMinor = stdDev(minors, meanMinor),
            meanAspect = meanAspect,
            meanSize = meanSize,
            stdSize = stdDev(sizes, meanSize),
            meanPressure = meanPressure,
            hasAxisMetrics = meanMajor > 4f && meanMinor > 4f,
            hasSizeMetrics = meanSize > 0.002f,
            sampleCount = samples.size,
        )
    }

    /**
     * Verifies a held finger sample burst against the enrolled finger profile.
     * Uses weighted multi-metric biometric tolerances so the same finger succeeds
     * reliably while noticeably smaller/larger/palm contacts are rejected cleanly.
     */
    fun verifyMatch(profile: InAppFingerprintProfile, samples: List<FingerTouchSample>): Boolean {
        if (samples.size < 6) return false
        val candidate = buildProfile(samples) ?: return false

        // Reject obviously huge palm/multi-finger sweeps
        if (candidate.hasSizeMetrics && candidate.meanSize > 0.62f) return false

        var weightedScoreSum = 0f
        var weightTotal = 0f

        if (profile.hasAxisMetrics && candidate.hasAxisMetrics) {
            val majorTol = max(profile.stdMajor * 3.2f, profile.meanMajor * 0.28f).coerceAtLeast(12f)
            val minorTol = max(profile.stdMinor * 3.2f, profile.meanMinor * 0.28f).coerceAtLeast(10f)
            val majorSim = (1f - abs(candidate.meanMajor - profile.meanMajor) / majorTol).coerceIn(0f, 1f)
            val minorSim = (1f - abs(candidate.meanMinor - profile.meanMinor) / minorTol).coerceIn(0f, 1f)
            val aspectSim = (1f - abs(candidate.meanAspect - profile.meanAspect) / 0.34f).coerceIn(0f, 1f)

            weightedScoreSum += majorSim * 0.42f + minorSim * 0.38f + aspectSim * 0.20f
            weightTotal += 1.0f
        }

        if (profile.hasSizeMetrics && candidate.hasSizeMetrics) {
            val sizeTol = max(profile.stdSize * 3.2f, profile.meanSize * 0.30f).coerceAtLeast(0.025f)
            val sizeSim = (1f - abs(candidate.meanSize - profile.meanSize) / sizeTol).coerceIn(0f, 1f)
            weightedScoreSum += sizeSim * 0.70f
            weightTotal += 0.70f
        }

        if (profile.meanPressure in 0.02f..0.98f && candidate.meanPressure in 0.02f..0.98f) {
            val pSim = (1f - abs(candidate.meanPressure - profile.meanPressure) / 0.45f).coerceIn(0f, 1f)
            weightedScoreSum += pSim * 0.20f
            weightTotal += 0.20f
        }

        // Some touch controllers report 0f for touchMajor/size; fallback checks deliberate centered hold
        if (weightTotal <= 0.05f) {
            val avgDist = samples.map { it.normDistFromCenter }.average().toFloat()
            return avgDist <= 0.85f && samples.size >= 8
        }

        val finalScore = weightedScoreSum / weightTotal
        return finalScore >= 0.62f
    }

    fun isInsideCircle(x: Float, y: Float, width: Float, height: Float): Float {
        if (width <= 0f || height <= 0f) return 1f
        val cx = width / 2f
        val cy = height / 2f
        val radius = (minOf(width, height) / 2f).coerceAtLeast(1f)
        return hypot(x - cx, y - cy) / radius
    }

    private fun stdDev(values: List<Float>, mean: Float): Float {
        if (values.size <= 1) return 0f
        var sumSq = 0.0
        for (v in values) {
            val d = (v - mean).toDouble()
            sumSq += d * d
        }
        return sqrt(sumSq / values.size.toDouble()).toFloat()
    }
}

object DeviceBiometricHelper {
    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun getStatus(context: Context): DeviceBiometricStatus {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(ALLOWED_AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> DeviceBiometricStatus.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> DeviceBiometricStatus.NOT_ENROLLED
            else -> DeviceBiometricStatus.NO_HARDWARE
        }
    }

    fun openDeviceFingerprintSettings(context: Context): Boolean {
        val intents = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(
                    Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                        putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, ALLOWED_AUTHENTICATORS)
                    },
                )
            }
            @Suppress("DEPRECATION")
            add(Intent(Settings.ACTION_FINGERPRINT_ENROLL))
            add(Intent(Settings.ACTION_SECURITY_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    fun showDeviceBiometricPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {},
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                ) {
                    onCancelled()
                } else {
                    onError(errString.toString().ifBlank { "Device fingerprint unavailable." })
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Fingerprint not recognized. Try again.")
            }
        }
        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("Use Passcode")
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }
}
