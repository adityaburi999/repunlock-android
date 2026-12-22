package com.repunlock.app.coach

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceCoach(context: Context) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val toneGenerator = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 75)
    }.getOrNull()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    var voiceEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(1.08f)
                ttsReady = true
            }
        }
    }

    fun speak(message: String, flush: Boolean = true) {
        if (!voiceEnabled || !ttsReady) return
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(message, mode, null, "repunlock_${System.currentTimeMillis()}")
    }

    fun playRepChime() {
        if (voiceEnabled) {
            runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 90) }
        }
        pulseHaptic(35L)
    }

    fun playCountdownBeep(finalGo: Boolean = false) {
        if (voiceEnabled) {
            val tone = if (finalGo) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
            runCatching { toneGenerator?.startTone(tone, if (finalGo) 180 else 95) }
        }
        pulseHaptic(if (finalGo) 80L else 25L)
    }

    fun playSuccessFanfare() {
        if (voiceEnabled) {
            runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_PROMPT, 260) }
        }
        pulseHaptic(110L)
    }

    fun pulseHaptic(durationMs: Long = 35L) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(durationMs)
        }
    }

    fun release() {
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        runCatching { toneGenerator?.release() }
    }
}
