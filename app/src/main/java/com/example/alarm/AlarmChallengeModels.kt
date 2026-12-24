package com.example.alarm

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import kotlin.random.Random

@Immutable
data class AlarmChallengeConfig(
    val enabled: Boolean = false,
    val mathEnabled: Boolean = true,
    val mathCount: Int = 2,
    val scrambleEnabled: Boolean = false,
    val scrambleCount: Int = 1,
    val voiceEnabled: Boolean = false,
    val voiceCount: Int = 1,
) {
    val hasActiveMission: Boolean
        get() = enabled && (
            (mathEnabled && mathCount > 0) ||
                (scrambleEnabled && scrambleCount > 0) ||
                (voiceEnabled && voiceCount > 0)
            )

    fun summaryLabel(): String {
        if (!hasActiveMission) return "Off"
        val parts = mutableListOf<String>()
        if (mathEnabled && mathCount > 0) parts += "Math ×$mathCount"
        if (scrambleEnabled && scrambleCount > 0) parts += "Word ×$scrambleCount"
        if (voiceEnabled && voiceCount > 0) parts += "Voice ×$voiceCount"
        return parts.joinToString(" • ")
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled)
        put("mathEnabled", mathEnabled)
        put("mathCount", mathCount.coerceIn(1, 5))
        put("scrambleEnabled", scrambleEnabled)
        put("scrambleCount", scrambleCount.coerceIn(1, 5))
        put("voiceEnabled", voiceEnabled)
        put("voiceCount", voiceCount.coerceIn(1, 3))
    }

    companion object {
        fun fromJson(obj: JSONObject?): AlarmChallengeConfig {
            if (obj == null) return AlarmChallengeConfig()
            return AlarmChallengeConfig(
                enabled = obj.optBoolean("enabled", false),
                mathEnabled = obj.optBoolean("mathEnabled", true),
                mathCount = obj.optInt("mathCount", 2).coerceIn(1, 5),
                scrambleEnabled = obj.optBoolean("scrambleEnabled", false),
                scrambleCount = obj.optInt("scrambleCount", 1).coerceIn(1, 5),
                voiceEnabled = obj.optBoolean("voiceEnabled", false),
                voiceCount = obj.optInt("voiceCount", 1).coerceIn(1, 3),
            )
        }

        fun fromJsonString(json: String?): AlarmChallengeConfig {
            if (json.isNullOrBlank()) return AlarmChallengeConfig()
            return runCatching { fromJson(JSONObject(json)) }.getOrDefault(AlarmChallengeConfig())
        }
    }
}

object AlarmChallengeCodec {
    fun parseMap(json: String): Map<Long, AlarmChallengeConfig> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val id = key.toLongOrNull() ?: continue
                    val cfg = AlarmChallengeConfig.fromJson(root.optJSONObject(key))
                    if (cfg.hasActiveMission) put(id, cfg)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun configForAlarm(json: String, alarmId: Long): AlarmChallengeConfig =
        parseMap(json)[alarmId] ?: AlarmChallengeConfig()

    fun updateAlarmConfig(json: String, alarmId: Long, config: AlarmChallengeConfig): String {
        val root = runCatching { JSONObject(json.ifBlank { "{}" }) }.getOrElse { JSONObject() }
        if (config.hasActiveMission) {
            root.put(alarmId.toString(), config.toJson())
        } else {
            root.remove(alarmId.toString())
        }
        return root.toString()
    }

    fun removeAlarmConfig(json: String, alarmId: Long): String {
        val root = runCatching { JSONObject(json.ifBlank { "{}" }) }.getOrElse { JSONObject() }
        root.remove(alarmId.toString())
        return root.toString()
    }
}

sealed class WakeUpChallengeStep {
    data class Math(val prompt: String, val answer: Int) : WakeUpChallengeStep()
    data class Scramble(val scrambled: String, val solution: String, val hint: String) : WakeUpChallengeStep()
    data class Voice(val targetSentence: String) : WakeUpChallengeStep()
}

object AlarmChallengeGenerator {
    private val wordBank = listOf(
        "MORNING" to "Start of the day",
        "SUNRISE" to "Light over the horizon",
        "BREATHE" to "Take in fresh air",
        "ENERGY" to "Strength to move",
        "PEACEFUL" to "Calm and quiet",
        "CLARITY" to "Clear focused mind",
        "GRATITUDE" to "Feeling thankful",
        "BALANCE" to "Steady harmony",
        "AWAKE" to "No longer sleeping",
        "BRIGHT" to "Full of sunlight",
        "SERENE" to "Gentle and tranquil",
        "PURPOSE" to "Reason to rise",
        "FRESH" to "Clean and new",
        "SMILE" to "Happy expression",
        "FOCUSED" to "Sharp attention",
        "COURAGE" to "Bravery within",
    )

    private val voiceSentences = listOf(
        "I am awake and ready for a peaceful day",
        "Good morning I will rise with calm energy",
        "Today is a fresh start and I am thankful",
        "I am wide awake and my mind is clear",
        "Let me begin this morning with focus and joy",
        "Rise and shine every new morning is a gift",
    )

    fun buildSessionSteps(config: AlarmChallengeConfig, seed: Long = System.currentTimeMillis()): List<WakeUpChallengeStep> {
        val rng = Random(seed)
        val steps = mutableListOf<WakeUpChallengeStep>()
        if (config.mathEnabled) {
            repeat(config.mathCount.coerceIn(1, 5)) {
                steps += generateMath(rng)
            }
        }
        if (config.scrambleEnabled) {
            val shuffledWords = wordBank.shuffled(rng)
            repeat(config.scrambleCount.coerceIn(1, 5)) { idx ->
                val (word, hint) = shuffledWords[idx % shuffledWords.size]
                steps += WakeUpChallengeStep.Scramble(
                    scrambled = scrambleWord(word, rng),
                    solution = word,
                    hint = hint,
                )
            }
        }
        if (config.voiceEnabled) {
            val shuffledSentences = voiceSentences.shuffled(rng)
            repeat(config.voiceCount.coerceIn(1, 3)) { idx ->
                steps += WakeUpChallengeStep.Voice(shuffledSentences[idx % shuffledSentences.size])
            }
        }
        return steps
    }

    fun generateMath(rng: Random = Random.Default): WakeUpChallengeStep.Math {
        return when (rng.nextInt(3)) {
            0 -> {
                val a = rng.nextInt(12, 48)
                val b = rng.nextInt(9, 36)
                WakeUpChallengeStep.Math("$a + $b", a + b)
            }
            1 -> {
                val a = rng.nextInt(25, 75)
                val b = rng.nextInt(8, a - 5)
                WakeUpChallengeStep.Math("$a − $b", a - b)
            }
            else -> {
                val a = rng.nextInt(3, 12)
                val b = rng.nextInt(3, 10)
                WakeUpChallengeStep.Math("$a × $b", a * b)
            }
        }
    }

    fun scrambleWord(word: String, rng: Random = Random.Default): String {
        if (word.length <= 2) return word.reversed()
        val chars = word.toCharArray().toList()
        var candidate = word
        var attempts = 0
        while (candidate == word && attempts < 12) {
            candidate = chars.shuffled(rng).joinToString("")
            attempts++
        }
        return if (candidate == word) word.reversed() else candidate
    }

    /**
     * Fuzzy word-overlap matcher so minor SpeechRecognizer punctuation or accent variations pass cleanly.
     */
    fun fuzzySentenceMatch(spoken: String, target: String): Boolean {
        val norm = { s: String ->
            s.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9\\s]"), " ")
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
        }
        val targetWords = norm(target)
        val spokenWords = norm(spoken).toSet()
        if (targetWords.isEmpty() || spokenWords.isEmpty()) return false
        val matches = targetWords.count { it in spokenWords }
        val ratio = matches.toFloat() / targetWords.size.toFloat()
        return ratio >= 0.72f
    }
}

object EmergencyPinHelper {
    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val clean = pin.trim()
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$clean".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(enteredPin: String, storedHash: String, storedSalt: String): Boolean {
        if (storedHash.isBlank() || storedSalt.isBlank() || enteredPin.isBlank()) return false
        val candidateHash = hashPin(enteredPin, storedSalt)
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8),
        )
    }
}
