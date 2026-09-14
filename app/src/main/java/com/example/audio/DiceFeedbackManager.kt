package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DiceFeedbackManager(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Exception) {
        null
    }

    private val scope = CoroutineScope(Dispatchers.Default)

    fun playRollFeedback(isVibrationEnabled: Boolean, isSoundEnabled: Boolean) {
        if (isVibrationEnabled) {
            triggerRollVibration()
        }
        if (isSoundEnabled) {
            playRollSounds()
        }
    }

    fun playSettleFeedback(isVibrationEnabled: Boolean, isSoundEnabled: Boolean) {
        if (isVibrationEnabled) {
            triggerSettleVibration()
        }
        if (isSoundEnabled) {
            playSettleSound()
        }
    }

    private fun triggerRollVibration() {
        try {
            vibrator?.let { v ->
                if (!v.hasVibrator()) return@let
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0, 35, 45, 35, 45, 50)
                    val amplitudes = intArrayOf(0, 180, 0, 200, 0, 255)
                    v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(120)
                }
            }
        } catch (_: Exception) {}
    }

    private fun triggerSettleVibration() {
        try {
            vibrator?.let { v ->
                if (!v.hasVibrator()) return@let
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(55, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(55)
                }
            }
        } catch (_: Exception) {}
    }

    private fun playRollSounds() {
        scope.launch {
            try {
                // Rattle bursts
                for (i in 0 until 3) {
                    toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
                    delay(80)
                }
            } catch (_: Exception) {}
        }
    }

    private fun playSettleSound() {
        scope.launch {
            try {
                delay(30)
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 70)
            } catch (_: Exception) {}
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Exception) {}
    }
}
