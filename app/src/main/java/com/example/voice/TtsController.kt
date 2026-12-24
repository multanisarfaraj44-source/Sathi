package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.SpeechLanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "TtsController"

class TtsController(
    context: Context,
    private val onSpeechFinished: () -> Unit
) {
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    tts?.setSpeechRate(0.96f)
                    tts?.setPitch(1.02f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            onSpeechFinished()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun speak(text: String, preferredMode: SpeechLanguageMode) {
        if (!isInitialized) return
        val cleaned = cleanForSpeech(text)
        if (cleaned.isBlank()) return

        val locale = detectLocale(cleaned, preferredMode)
        try {
            val engine = tts ?: return
            val availability = engine.isLanguageAvailable(locale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = locale
            } else {
                engine.language = Locale.forLanguageTag("hi-IN")
            }
            val utteranceId = "saathi_${System.currentTimeMillis()}"
            engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            _isSpeaking.value = true
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak failed", e)
            _isSpeaking.value = false
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        } finally {
            _isSpeaking.value = false
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isInitialized = false
            _isSpeaking.value = false
        }
    }

    private fun detectLocale(text: String, mode: SpeechLanguageMode): Locale {
        val gujaratiCount = text.count { it in '\u0A80'..'\u0AFF' }
        val devanagariCount = text.count { it in '\u0900'..'\u097F' }
        return when {
            gujaratiCount >= 2 -> Locale.forLanguageTag("gu-IN")
            devanagariCount >= 2 -> Locale.forLanguageTag("hi-IN")
            mode == SpeechLanguageMode.GUJARATI -> Locale.forLanguageTag("gu-IN")
            mode == SpeechLanguageMode.HINDI -> Locale.forLanguageTag("hi-IN")
            else -> Locale.forLanguageTag("en-IN")
        }
    }

    private fun cleanForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("https?://\\S+"), " ")
            .replace(Regex("[*_#`~>]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(550)
    }
}
