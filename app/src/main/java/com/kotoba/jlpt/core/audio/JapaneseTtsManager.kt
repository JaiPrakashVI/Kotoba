package com.kotoba.jlpt.core.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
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
 * Native Android TextToSpeech wrapper configured for Japanese (Locale.JAPAN with Locale.JAPANESE fallback).
 * Never silently substitutes English pronunciation when Japanese voice data is missing.
 */
class JapaneseTtsManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private val _availability = MutableStateFlow<TtsAvailability>(TtsAvailability.Initializing)
    val availability: StateFlow<TtsAvailability> = _availability.asStateFlow()

    @Volatile
    private var speechRate: Float = 0.9f

    @Volatile
    private var isInitializing: Boolean = false

    private val speechAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    init {
        initialize()
    }

    @Synchronized
    fun initialize() {
        if (isInitializing) return
        isInitializing = true
        _availability.value = TtsAvailability.Initializing
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null

        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                isInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine == null) {
                        _availability.value = TtsAvailability.Unavailable
                        return@TextToSpeech
                    }
                    runCatching { engine.setAudioAttributes(speechAttributes) }
                    val resolved = resolveJapaneseLanguage(engine)
                    _availability.value = if (resolved) {
                        engine.setSpeechRate(speechRate)
                        TtsAvailability.Ready
                    } else {
                        TtsAvailability.MissingJapaneseVoice
                    }
                } else {
                    _availability.value = TtsAvailability.Unavailable
                }
            }
        } catch (_: Throwable) {
            isInitializing = false
            _availability.value = TtsAvailability.Unavailable
        }
    }

    /**
     * Re-checks or re-binds TTS when the user returns from Android Settings after installing a voice pack.
     */
    fun refreshAvailability() {
        val engine = tts
        if (engine == null || _availability.value == TtsAvailability.Unavailable) {
            initialize()
            return
        }
        if (_availability.value == TtsAvailability.Initializing) return
        val resolved = resolveJapaneseLanguage(engine)
        _availability.value = if (resolved) {
            runCatching {
                engine.setAudioAttributes(speechAttributes)
                engine.setSpeechRate(speechRate)
            }
            TtsAvailability.Ready
        } else {
            TtsAvailability.MissingJapaneseVoice
        }
    }

    private fun resolveJapaneseLanguage(engine: TextToSpeech): Boolean {
        val locales = listOf(Locale.JAPAN, Locale.JAPANESE)
        for (locale in locales) {
            val res = runCatching { engine.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return true
            }
        }
        return false
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.5f, 1.5f)
        tts?.setSpeechRate(speechRate)
    }

    fun speak(japaneseText: String): Boolean {
        val cleaned = sanitizeForSpeech(japaneseText)
        if (cleaned.isBlank()) return false
        if (_availability.value != TtsAvailability.Ready) return false
        val engine = tts ?: return false
        runCatching { engine.setAudioAttributes(speechAttributes) }
        engine.setSpeechRate(speechRate)
        val res = engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "kotoba_${System.nanoTime()}")
        return res == TextToSpeech.SUCCESS
    }

    fun openVoiceInstallSettings() {
        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(installIntent) }.isSuccess
        if (!opened) {
            openTtsSettings()
        }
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
        isInitializing = false
    }

    companion object {
        /**
         * Strips KANJIDIC2 okurigana/affix markers (., -, ・, whitespace) so TTS reads readings naturally
         * while preserving Japanese kanji, hiragana, katakana, and long vowel marks (ー).
         */
        fun sanitizeForSpeech(raw: String): String {
            return raw
                .replace(".", "")
                .replace("-", "")
                .replace("・", "")
                .replace("／", " ")
                .replace("/", " ")
                .trim()
        }
    }
}
