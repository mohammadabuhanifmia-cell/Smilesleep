package com.example.claw

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class SmileClawTtsController(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var ready = false
    private var pendingSpeak: Pair<Long, String>? = null
    private var preferredLocaleTag: String = "auto"

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    _speakingMessageId.value = null
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _speakingMessageId.value = null
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _speakingMessageId.value = null
                }
            })
            pendingSpeak?.let { (id, text) ->
                pendingSpeak = null
                speak(id, text, preferredLocaleTag)
            }
        }
    }

    fun speak(messageId: Long, rawText: String, localeTag: String = preferredLocaleTag) {
        preferredLocaleTag = localeTag
        val cleanText = stripMarkdownForSpeech(rawText)
        if (cleanText.isBlank()) return

        if (_speakingMessageId.value == messageId) {
            stop()
            return
        }

        if (!ready) {
            pendingSpeak = messageId to cleanText
            return
        }

        val targetLocale = when (localeTag) {
            "ar" -> Locale("ar")
            "en" -> Locale.US
            else -> if (detectTextDirection(cleanText) == LayoutDirection.Rtl) Locale("ar") else Locale.US
        }

        runCatching {
            val langResult = tts?.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.getDefault())
            }
            _speakingMessageId.value = messageId
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "smile_claw_$messageId")
        }.onFailure {
            _speakingMessageId.value = null
        }
    }

    fun stop() {
        pendingSpeak = null
        _speakingMessageId.value = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        pendingSpeak = null
        _speakingMessageId.value = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }

    private fun stripMarkdownForSpeech(text: String): String {
        return text
            .replace(Regex("""```[\s\S]*?```"""), " code block ")
            .replace(Regex("""`([^`]*)`"""), "$1")
            .replace(Regex("""\*\*(.*?)\*\*"""), "$1")
            .replace(Regex("""\*(.*?)\*"""), "$1")
            .replace(Regex("""^#+\s*""", RegexOption.MULTILINE), "")
            .replace("•", "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
