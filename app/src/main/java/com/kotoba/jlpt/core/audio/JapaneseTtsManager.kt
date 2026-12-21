package com.kotoba.jlpt.core.audio

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed interface TtsAvailability {
    data object Initializing : TtsAvailability
    data object Ready : TtsAvailability
    data object MissingJapaneseVoice : TtsAvailability
    data object Unavailable : TtsAvailability
}

/**
 * Native Android TextToSpeech wrapper configured strictly for Locale.JAPAN.
 * Never silently substitutes English pronunciation when Japanese voice data is missing.
 */
class JapaneseTtsManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private val _availability = MutableStateFlow<TtsAvailability>(TtsAvailability.Initializing)
    val availability: StateFlow<TtsAvailability> = _availability.asStateFlow()

    @Volatile
    private var speechRate: Float = 0.9f

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale.JAPAN) ?: TextToSpeech.LANG_NOT_SUPPORTED
                    _availability.value = when (result) {
                        TextToSpeech.LANG_MISSING_DATA, TextToSpeech.LANG_NOT_SUPPORTED ->
                            TtsAvailability.MissingJapaneseVoice
                        else -> {
                            tts?.setSpeechRate(speechRate)
                            TtsAvailability.Ready
                        }
                    }
                } else {
                    _availability.value = TtsAvailability.Unavailable
                }
            }
        } catch (_: Throwable) {
            _availability.value = TtsAvailability.Unavailable
        }
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.5f, 1.5f)
        tts?.setSpeechRate(speechRate)
    }

    fun speak(japaneseText: String): Boolean {
        if (japaneseText.isBlank()) return false
        if (_availability.value != TtsAvailability.Ready) return false
        val engine = tts ?: return false
        engine.setSpeechRate(speechRate)
        val res = engine.speak(japaneseText, TextToSpeech.QUEUE_FLUSH, null, "kotoba_${System.nanoTime()}")
        return res == TextToSpeech.SUCCESS
    }

    fun openVoiceInstallSettings() {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openTtsSettings() {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
