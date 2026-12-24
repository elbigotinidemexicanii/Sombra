package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.example.core.AppLanguage
import com.example.core.VoiceSpeaker
import java.util.Locale

/**
 * Offline multi-language narrated voice using on-device TextToSpeech with distinct
 * character voice profiles (Narrador, Sombra, Luis, Monstruo).
 */
class VoiceNarrator(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var currentLanguage = AppLanguage.ES

    @Volatile var enabled: Boolean = true
    @Volatile var volume: Float = 0.85f

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Throwable) {
            ready = false
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            applyLocale(currentLanguage)
        }
    }

    fun setLanguage(language: AppLanguage) {
        currentLanguage = language
        if (ready) {
            applyLocale(language)
        }
    }

    private fun applyLocale(language: AppLanguage) {
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(language.localeTag)
        try {
            val result = engine.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale(language.code))
            }
        } catch (_: Throwable) {
        }
    }

    fun speak(text: String, speaker: VoiceSpeaker, flush: Boolean = true) {
        if (!enabled || !ready || volume <= 0.02f || text.isBlank()) return
        val engine = tts ?: return
        try {
            when (speaker) {
                VoiceSpeaker.NARRATOR -> {
                    engine.setPitch(0.86f)
                    engine.setSpeechRate(0.90f)
                }
                VoiceSpeaker.SOMBRA -> {
                    engine.setPitch(0.76f)
                    engine.setSpeechRate(0.94f)
                }
                VoiceSpeaker.LUIS -> {
                    engine.setPitch(1.24f)
                    engine.setSpeechRate(1.02f)
                }
                VoiceSpeaker.MONSTRUO -> {
                    engine.setPitch(0.55f)
                    engine.setSpeechRate(0.72f)
                }
            }
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
            }
            val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(text, mode, params, "sombra_${System.nanoTime()}")
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        ready = false
    }
}
