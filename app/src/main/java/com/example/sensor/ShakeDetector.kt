package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.model.ShakeSensitivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class ShakeDetector(
    context: Context,
    private val onShakeDetected: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean = accelerometer != null

    private var sensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM
    private var lastShakeTimestamp = 0L
    private val shakeCooldownMs = 800L

    // Live motion intensity flow for visual pulse meter (0.0 to 1.0)
    private val _motionIntensity = MutableStateFlow(0f)
    val motionIntensity: StateFlow<Float> = _motionIntensity.asStateFlow()

    // Smooth gravity tracking (low-pass filter)
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = SensorManager.GRAVITY_EARTH

    fun setSensitivity(newSensitivity: ShakeSensitivity) {
        sensitivity = newSensitivity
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
        _motionIntensity.value = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val alpha = 0.8f
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Low-pass filter to isolate gravity
        gravityX = alpha * gravityX + (1 - alpha) * x
        gravityY = alpha * gravityY + (1 - alpha) * y
        gravityZ = alpha * gravityZ + (1 - alpha) * z

        // High-pass filter to get linear dynamic acceleration
        val linearX = x - gravityX
        val linearY = y - gravityY
        val linearZ = z - gravityZ

        val dynamicAcceleration = sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ)

        // Normalize motion intensity for visual gauge (scaled between 0 and 20 m/s^2)
        val normalizedIntensity = min(1f, max(0f, dynamicAcceleration / 20f))
        _motionIntensity.value = normalizedIntensity

        val currentTime = System.currentTimeMillis()
        if (dynamicAcceleration > sensitivity.threshold) {
            if (currentTime - lastShakeTimestamp > shakeCooldownMs) {
                lastShakeTimestamp = currentTime
                onShakeDetected()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
