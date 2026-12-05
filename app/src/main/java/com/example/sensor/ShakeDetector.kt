package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.model.MotionTelemetry
import com.example.model.ShakePhase
import com.example.model.ShakeSensitivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure Kotlin accelerometer filter implementing:
 * 1. Low-pass filter (alpha = 0.8) to isolate steady gravity across X/Y/Z axes.
 * 2. High-pass subtraction to obtain linear dynamic acceleration in m/s^2 and G units.
 * 3. Calibrated G-force threshold + 800 ms cooldown lockout to prevent accidental triggers.
 */
class ShakeFilterEngine(
    private val shakeCooldownMs: Long = 800L,
    private val gravityEarth: Float = 9.80665f
) {
    private var sensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM
    private var lastShakeTimestamp = 0L

    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = gravityEarth
    private var hasInitializedGravity = false

    fun setSensitivity(newSensitivity: ShakeSensitivity) {
        sensitivity = newSensitivity
    }

    fun reset(): MotionTelemetry {
        hasInitializedGravity = false
        return MotionTelemetry(
            thresholdG = sensitivity.gForceThreshold,
            thresholdNormalized = (sensitivity.gForceThreshold / ShakeSensitivity.MAX_METER_G).coerceIn(0f, 1f),
            phase = ShakePhase.IDLE
        )
    }

    fun processSample(
        x: Float,
        y: Float,
        z: Float,
        currentTimeMs: Long,
        canTriggerShake: Boolean = true
    ): Pair<Boolean, MotionTelemetry> {
        if (!hasInitializedGravity) {
            gravityX = x
            gravityY = y
            gravityZ = z
            hasInitializedGravity = true
        }

        val alpha = 0.8f
        gravityX = alpha * gravityX + (1f - alpha) * x
        gravityY = alpha * gravityY + (1f - alpha) * y
        gravityZ = alpha * gravityZ + (1f - alpha) * z

        val linearX = x - gravityX
        val linearY = y - gravityY
        val linearZ = z - gravityZ

        val dynamicAcceleration = sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ)
        val gForceAboveGravity = dynamicAcceleration / gravityEarth
        val normalizedLevel = min(1f, max(0f, gForceAboveGravity / ShakeSensitivity.MAX_METER_G))
        val thresholdNormalized = (sensitivity.gForceThreshold / ShakeSensitivity.MAX_METER_G).coerceIn(0f, 1f)

        val elapsedSinceLastShake = if (lastShakeTimestamp == 0L) Long.MAX_VALUE else currentTimeMs - lastShakeTimestamp
        val inCooldown = elapsedSinceLastShake in 0 until shakeCooldownMs
        val cooldownRemaining = if (inCooldown) shakeCooldownMs - elapsedSinceLastShake else 0L

        val crossedThreshold = gForceAboveGravity >= sensitivity.gForceThreshold
        var triggered = false

        val phase = when {
            crossedThreshold && !inCooldown && canTriggerShake -> {
                lastShakeTimestamp = currentTimeMs
                triggered = true
                ShakePhase.TRIGGERED
            }
            inCooldown -> ShakePhase.COOLDOWN
            gForceAboveGravity > 0.15f -> ShakePhase.BELOW_THRESHOLD
            else -> ShakePhase.IDLE
        }

        val telemetry = MotionTelemetry(
            linearAccelerationMs2 = dynamicAcceleration,
            gForceAboveGravity = gForceAboveGravity,
            normalizedLevel = normalizedLevel,
            thresholdG = sensitivity.gForceThreshold,
            thresholdNormalized = thresholdNormalized,
            phase = phase,
            cooldownRemainingMs = if (triggered) shakeCooldownMs else cooldownRemaining
        )

        return triggered to telemetry
    }
}

class ShakeDetector(
    context: Context,
    private val canTriggerShake: () -> Boolean = { true },
    private val onShakeDetected: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean = accelerometer != null

    private val filterEngine = ShakeFilterEngine(
        gravityEarth = SensorManager.GRAVITY_EARTH
    )

    private val _motionTelemetry = MutableStateFlow(MotionTelemetry())
    val motionTelemetry: StateFlow<MotionTelemetry> = _motionTelemetry.asStateFlow()

    fun setSensitivity(newSensitivity: ShakeSensitivity) {
        filterEngine.setSensitivity(newSensitivity)
        val current = _motionTelemetry.value
        _motionTelemetry.value = current.copy(
            thresholdG = newSensitivity.gForceThreshold,
            thresholdNormalized = (newSensitivity.gForceThreshold / ShakeSensitivity.MAX_METER_G).coerceIn(0f, 1f)
        )
    }

    fun startListening() {
        if (!isAvailable || sensorManager == null || accelerometer == null) return
        sensorManager.registerListener(
            this,
            accelerometer,
            SensorManager.SENSOR_DELAY_UI
        )
    }

    fun stopListening() {
        if (!isAvailable || sensorManager == null) return
        sensorManager.unregisterListener(this)
        _motionTelemetry.value = filterEngine.reset()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        processSample(
            x = event.values[0],
            y = event.values[1],
            z = event.values[2],
            currentTimeMs = System.currentTimeMillis()
        )
    }

    internal fun processSample(
        x: Float,
        y: Float,
        z: Float,
        currentTimeMs: Long
    ): Boolean {
        val (triggered, telemetry) = filterEngine.processSample(
            x = x,
            y = y,
            z = z,
            currentTimeMs = currentTimeMs,
            canTriggerShake = canTriggerShake()
        )
        _motionTelemetry.value = telemetry
        if (triggered) {
            onShakeDetected()
        }
        return triggered
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
