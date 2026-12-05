package com.example.audio

import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes realistic tactile dice clatter and tabletop settling sound effects
 * as 16-bit mono 44.1 kHz PCM waveforms.
 */
object DiceSoundSynthesizer {

    const val SAMPLE_RATE = 44100

    fun generateRollWaveform(diceCount: Int = 1): ShortArray {
        val durationMs = 460
        val totalSamples = (SAMPLE_RATE * durationMs) / 1000
        val buffer = DoubleArray(totalSamples)

        // Rapid accelerating/decaying clack impulses like dice tumbling on a wooden/felt tray
        val hitTimesMs = if (diceCount <= 1) {
            listOf(0, 58, 122, 194, 276, 365)
        } else {
            listOf(0, 32, 68, 98, 140, 185, 225, 275, 328, 388)
        }

        val rng = Random(42 + diceCount)
        hitTimesMs.forEachIndexed { idx, startMs ->
            val startSample = (startMs * SAMPLE_RATE) / 1000
            val baseFreq = 680.0 + (idx % 3) * 170.0 + rng.nextDouble(-45.0, 45.0)
            val amplitude = (0.72 - idx * 0.045).coerceAtLeast(0.28)
            addClackTransient(
                buffer = buffer,
                startSample = startSample,
                amplitude = amplitude,
                bodyFreqHz = baseFreq,
                decayRate = 180.0,
                rng = rng
            )
        }

        return normalizeAndConvertToPcm16(buffer)
    }

    fun generateSettleWaveform(): ShortArray {
        val durationMs = 150
        val totalSamples = (SAMPLE_RATE * durationMs) / 1000
        val buffer = DoubleArray(totalSamples)
        val rng = Random(99)

        // Primary firm tabletop tap + tiny secondary micro-bounce
        addClackTransient(
            buffer = buffer,
            startSample = 0,
            amplitude = 0.85,
            bodyFreqHz = 560.0,
            decayRate = 150.0,
            rng = rng
        )
        addClackTransient(
            buffer = buffer,
            startSample = (48 * SAMPLE_RATE) / 1000,
            amplitude = 0.36,
            bodyFreqHz = 690.0,
            decayRate = 210.0,
            rng = rng
        )

        return normalizeAndConvertToPcm16(buffer)
    }

    private fun addClackTransient(
        buffer: DoubleArray,
        startSample: Int,
        amplitude: Double,
        bodyFreqHz: Double,
        decayRate: Double,
        rng: Random
    ) {
        val clackLengthSamples = (SAMPLE_RATE * 32) / 1000
        var prevNoise = 0.0
        for (i in 0 until clackLengthSamples) {
            val targetIdx = startSample + i
            if (targetIdx >= buffer.size) break

            val t = i.toDouble() / SAMPLE_RATE
            val bodyEnv = exp(-t * decayRate)
            val clickEnv = exp(-t * 360.0)

            // Crisp ivory/acrylic transient click (differentiated white noise)
            val white = rng.nextDouble(-1.0, 1.0)
            val highPassNoise = white - 0.65 * prevNoise
            prevNoise = white

            // Resonant dice-body partials
            val bodyTone = 0.55 * sin(2.0 * PI * bodyFreqHz * t) +
                0.30 * sin(2.0 * PI * (bodyFreqHz * 1.92) * t) +
                0.15 * sin(2.0 * PI * (bodyFreqHz * 3.15) * t)

            val sample = amplitude * (0.55 * bodyTone * bodyEnv + 0.45 * highPassNoise * clickEnv)
            buffer[targetIdx] += sample
        }
    }

    private fun normalizeAndConvertToPcm16(buffer: DoubleArray): ShortArray {
        val peak = buffer.maxOfOrNull { kotlin.math.abs(it) }?.coerceAtLeast(1e-6) ?: 1.0
        val scale = (Short.MAX_VALUE * 0.88) / peak
        return ShortArray(buffer.size) { i ->
            (buffer[i] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    fun encodeWavBytes(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataSize = samples.size * 2
        val byteRate = sampleRate * 2
        val out = ByteArrayOutputStream(44 + dataSize)

        fun writeAscii(text: String) {
            out.write(text.toByteArray(Charsets.US_ASCII))
        }

        fun writeIntLe(value: Int) {
            out.write(value and 0xFF)
            out.write((value ushr 8) and 0xFF)
            out.write((value ushr 16) and 0xFF)
            out.write((value ushr 24) and 0xFF)
        }

        fun writeShortLe(value: Int) {
            out.write(value and 0xFF)
            out.write((value ushr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLe(36 + dataSize)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLe(16) // PCM chunk size
        writeShortLe(1) // PCM format
        writeShortLe(1) // Mono
        writeIntLe(sampleRate)
        writeIntLe(byteRate)
        writeShortLe(2) // Block align
        writeShortLe(16) // Bits per sample
        writeAscii("data")
        writeIntLe(dataSize)

        for (sample in samples) {
            val s = sample.toInt()
            out.write(s and 0xFF)
            out.write((s ushr 8) and 0xFF)
        }
        return out.toByteArray()
    }

    fun writeWavFile(file: File, samples: ShortArray, sampleRate: Int = SAMPLE_RATE) {
        file.writeBytes(encodeWavBytes(samples, sampleRate))
    }
}
