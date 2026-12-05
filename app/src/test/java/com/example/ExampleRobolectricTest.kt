package com.example

import android.content.Context
import android.hardware.SensorManager
import androidx.test.core.app.ApplicationProvider
import com.example.model.DiceType
import com.example.model.ShakePhase
import com.example.model.ShakeSensitivity
import com.example.sensor.ShakeDetector
import com.example.ui.DiceViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Shake & Roll", appName)
  }

  @Test
  fun `test dice view model defaults to single d6 1 to 6`() {
    val vm = DiceViewModel()
    val state = vm.uiState.value
    assertEquals(1, state.diceCount)
    assertEquals(DiceType.D6, state.diceType)
    assertEquals(1, state.diceList.size)
    assertTrue(state.diceList.first().value in 1..6)

    vm.setDiceCount(4)
    assertEquals(4, vm.uiState.value.diceCount)
    assertEquals(4, vm.uiState.value.diceList.size)
  }

  @Test
  fun `test dice type change to coin`() {
    val vm = DiceViewModel()
    vm.setDiceType(DiceType.COIN)
    assertEquals(DiceType.COIN, vm.uiState.value.diceType)
    assertTrue(vm.uiState.value.diceList.all { it.value in 1..2 })
  }

  @Test
  fun `test shake detector gravity filter threshold and cooldown`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    var triggerCount = 0
    val detector = ShakeDetector(context = context) { triggerCount++ }
    detector.setSensitivity(ShakeSensitivity.MEDIUM)

    // Baseline resting sample (1g gravity on Z) should remain IDLE and not trigger
    assertFalse(detector.processSample(0f, 0f, SensorManager.GRAVITY_EARTH, 1000L))
    assertEquals(ShakePhase.IDLE, detector.motionTelemetry.value.phase)
    assertEquals(0, triggerCount)

    // Small bump (0.4g linear) stays below Normal 1.45g threshold
    assertFalse(detector.processSample(4.0f, 0f, SensorManager.GRAVITY_EARTH, 1050L))
    assertEquals(ShakePhase.BELOW_THRESHOLD, detector.motionTelemetry.value.phase)
    assertEquals(0, triggerCount)

    // Strong shake (~2.0g linear spike after 0.8 alpha -> 0.8 * 25 = 20 m/s^2 > 14.2 m/s^2) triggers once
    assertTrue(detector.processSample(25.0f, 0f, SensorManager.GRAVITY_EARTH, 1100L))
    assertEquals(ShakePhase.TRIGGERED, detector.motionTelemetry.value.phase)
    assertEquals(1, triggerCount)

    // Another strong oscillation 200ms later is blocked by 800ms cooldown
    assertFalse(detector.processSample(-25.0f, 0f, SensorManager.GRAVITY_EARTH, 1300L))
    assertEquals(ShakePhase.COOLDOWN, detector.motionTelemetry.value.phase)
    assertEquals(1, triggerCount)

    // After 800ms cooldown expires, a deliberate shake triggers again
    assertTrue(detector.processSample(25.0f, 0f, SensorManager.GRAVITY_EARTH, 2000L))
    assertEquals(2, triggerCount)
  }
}

