package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.security.SecureRandom

class DiceFeedbackManager(context: Context) {

    private val appContext = context.applicationContext
    private val pitchRandom = SecureRandom()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var isReleased = false
    @Volatile private var soundPool: SoundPool? = null
    @Volatile private var singleRollSoundId: Int = 0
    @Volatile private var multiRollSoundId: Int = 0
    @Volatile private var settleSoundId: Int = 0
    @Volatile private var singleRollLoaded: Boolean = false
    @Volatile private var multiRollLoaded: Boolean = false
    @Volatile private var settleLoaded: Boolean = false

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attributes)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0 && !isReleased) {
                    when (sampleId) {
                        singleRollSoundId -> singleRollLoaded = true
                        multiRollSoundId -> multiRollLoaded = true
                        settleSoundId -> settleLoaded = true
                    }
                }
            }
            soundPool = pool

            scope.launch {
                try {
                    val cacheDir = appContext.cacheDir
                    val singleFile = File(cacheDir, "dice_roll_single.wav")
                    val multiFile = File(cacheDir, "dice_roll_multi.wav")
                    val settleFile = File(cacheDir, "dice_settle.wav")

                    synchronized(cacheLock) {
                        ensureWavCached(singleFile) { DiceSoundSynthesizer.generateRollWaveform(1) }
                        ensureWavCached(multiFile) { DiceSoundSynthesizer.generateRollWaveform(3) }
                        ensureWavCached(settleFile) { DiceSoundSynthesizer.generateSettleWaveform() }
                    }

                    if (!isReleased) {
                        singleRollSoundId = pool.load(singleFile.absolutePath, 1)
                        multiRollSoundId = pool.load(multiFile.absolutePath, 1)
                        settleSoundId = pool.load(settleFile.absolutePath, 1)
                    }
                } catch (_: Exception) {
                    // Ignore audio cache init failures on restricted environments
                }
            }
        } catch (_: Exception) {
            soundPool = null
        }
    }

    private fun ensureWavCached(targetFile: File, generate: () -> ShortArray) {
        if (targetFile.exists() && targetFile.length() > 44L) return
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        DiceSoundSynthesizer.writeWavFile(tempFile, generate())
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
    }

    fun playRollFeedback(
        isVibrationEnabled: Boolean,
        isSoundEnabled: Boolean,
        diceCount: Int = 1
    ) {
        if (isReleased) return
        if (isVibrationEnabled) {
            triggerRollVibration()
        }
        if (isSoundEnabled) {
            playRollSound(diceCount)
        }
    }

    fun playSettleFeedback(isVibrationEnabled: Boolean, isSoundEnabled: Boolean) {
        if (isReleased) return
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

    private fun playRollSound(diceCount: Int) {
        try {
            val pool = soundPool ?: return
            if (isReleased) return
            val useMulti = diceCount > 1
            val soundId = if (useMulti && multiRollLoaded) {
                multiRollSoundId
            } else if (singleRollLoaded) {
                singleRollSoundId
            } else {
                0
            }
            if (soundId != 0) {
                val pitchRate = 0.95f + pitchRandom.nextFloat() * 0.12f
                pool.play(soundId, 0.95f, 0.95f, 1, 0, pitchRate)
            }
        } catch (_: Exception) {}
    }

    private fun playSettleSound() {
        try {
            val pool = soundPool ?: return
            if (isReleased) return
            if (settleLoaded && settleSoundId != 0) {
                val pitchRate = 0.96f + pitchRandom.nextFloat() * 0.08f
                pool.play(settleSoundId, 0.9f, 0.9f, 1, 0, pitchRate)
            }
        } catch (_: Exception) {}
    }

    fun release() {
        isReleased = true
        try {
            scope.cancel()
            soundPool?.release()
            soundPool = null
        } catch (_: Exception) {}
    }

    private companion object {
        val cacheLock = Any()
    }
}
