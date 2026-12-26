package com.arballcompass.sensor

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import com.arballcompass.model.AppLanguage
import java.util.Locale

/**
 * Self-contained Audio / Sonar Bearing Guidance & Bilingual Voice Readout engine (#9).
 * Uses Android's built-in [ToneGenerator] for zero-latency sonar alignment pips and
 * [TextToSpeech] for English & Arabic spoken heading/target readouts.
 */
class AudioGuidanceEngine(context: Context) {

    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 62)
    }.getOrNull()

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private val appContext = context.applicationContext

    private fun ensureTtsInitialized(onReady: (() -> Unit)? = null) {
        if (tts != null) {
            if (ttsReady) onReady?.invoke()
            return
        }
        tts = TextToSpeech(appContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) onReady?.invoke()
        }
    }

    /**
     * Emits a crisp sonar beep. When [isAligned] is true (<= 3° error), emits a distinct
     * high confirmation pip; otherwise emits a subtle proximity radar pip.
     */
    fun playSonarPip(isAligned: Boolean) {
        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 62).also { toneGenerator = it }
            if (isAligned) {
                tg.startTone(ToneGenerator.TONE_PROP_ACK, 95)
            } else {
                tg.startTone(ToneGenerator.TONE_PROP_BEEP, 55)
            }
        }
    }

    /**
     * Plays a pleasant arrival chime when reaching a Multi-Stop Route waypoint.
     */
    fun playArrivalChime() {
        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 68).also { toneGenerator = it }
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
        }
    }

    /**
     * Speaks the provided navigation guidance text in English or Arabic.
     */
    fun speak(text: String, appLang: AppLanguage) {
        if (text.isBlank()) return
        ensureTtsInitialized {
            runCatching {
                val engine = tts ?: return@runCatching
                val desiredLocale = if (appLang == AppLanguage.ARABIC) Locale("ar") else Locale.US
                val res = engine.setLanguage(desiredLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ar_compass_guidance")
            }
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }
}
