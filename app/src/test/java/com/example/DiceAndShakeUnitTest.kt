package com.example

import com.example.audio.DiceSoundSynthesizer
import com.example.data.SnowPreferenceStore
import com.example.model.DiceType
import com.example.model.ShakePhase
import com.example.model.ShakeSensitivity
import com.example.sensor.ShakeFilterEngine
import com.example.ui.DiceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeSnowPreferenceStore(initialValue: Boolean = true) : SnowPreferenceStore {
  private val state = MutableStateFlow(initialValue)
  override val isSnowEnabled: Flow<Boolean> = state
  override suspend fun setSnowEnabled(enabled: Boolean) {
    state.value = enabled
  }
  fun current(): Boolean = state.value
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiceAndShakeUnitTest {

  private val mainDispatcher = UnconfinedTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(mainDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `view model defaults to single D6 die in range 1 to 6`() {
    val vm = DiceViewModel()
    val state = vm.uiState.value
    assertEquals(1, state.diceCount)
    assertEquals(DiceType.D6, state.diceType)
    assertEquals(1, state.diceList.size)
    assertTrue(state.diceList.first().value in 1..6)
  }

  @Test
  fun `rollDice uses secure random 1 to 6 and respects reduceMotion`() = runTest {
    val vm = DiceViewModel()
    vm.rollDice(triggeredByShake = true, reduceMotion = true)
    advanceUntilIdle()

    val state = vm.uiState.value
    assertFalse(state.isRolling)
    assertEquals("Shake", state.lastRollSource)
    assertEquals(1, state.shakeRollsCount)
    assertEquals(0f, state.diceList.first().rotationOffset)
    assertTrue(state.diceList.first().value in 1..6)
  }

  @Test
  fun `snow shower defaults to enabled and persists toggles`() {
    val fakeStore = FakeSnowPreferenceStore(initialValue = true)
    val vm = DiceViewModel(snowPreferenceStore = fakeStore)

    assertTrue(vm.uiState.value.isSnowEnabled)

    vm.toggleSnowShower()
    assertFalse(vm.uiState.value.isSnowEnabled)
    assertFalse(fakeStore.current())

    vm.toggleSnowShower()
    assertTrue(vm.uiState.value.isSnowEnabled)
    assertTrue(fakeStore.current())
  }

  @Test
  fun `snow shower restores saved disabled state on launch`() {
    val fakeStore = FakeSnowPreferenceStore(initialValue = false)
    val vm = DiceViewModel(snowPreferenceStore = fakeStore)

    assertFalse(vm.uiState.value.isSnowEnabled)
  }

  @Test
  fun `shake filter ignores resting gravity and gentle bumps`() {
    val engine = ShakeFilterEngine()
    engine.setSensitivity(ShakeSensitivity.MEDIUM)

    val (restingTriggered, restingTelemetry) = engine.processSample(0f, 0f, 9.80665f, 1000L)
    assertFalse(restingTriggered)
    assertEquals(ShakePhase.IDLE, restingTelemetry.phase)

    val (bumpTriggered, bumpTelemetry) = engine.processSample(4.0f, 0f, 9.80665f, 1050L)
    assertFalse(bumpTriggered)
    assertEquals(ShakePhase.BELOW_THRESHOLD, bumpTelemetry.phase)
  }

  @Test
  fun `shake filter triggers above threshold and enforces 800ms cooldown`() {
    val engine = ShakeFilterEngine()
    engine.setSensitivity(ShakeSensitivity.MEDIUM)

    engine.processSample(0f, 0f, 9.80665f, 1000L)

    val (firstTriggered, firstTelemetry) = engine.processSample(25.0f, 0f, 9.80665f, 1100L)
    assertTrue(firstTriggered)
    assertEquals(ShakePhase.TRIGGERED, firstTelemetry.phase)

    val (cooldownTriggered, cooldownTelemetry) = engine.processSample(-25.0f, 0f, 9.80665f, 1300L)
    assertFalse(cooldownTriggered)
    assertEquals(ShakePhase.COOLDOWN, cooldownTelemetry.phase)
    assertEquals(600L, cooldownTelemetry.cooldownRemainingMs)

    val (secondTriggered, secondTelemetry) = engine.processSample(25.0f, 0f, 9.80665f, 2000L)
    assertTrue(secondTriggered)
    assertEquals(ShakePhase.TRIGGERED, secondTelemetry.phase)
  }

  @Test
  fun `firm sensitivity rejects moderate shake that gentle accepts`() {
    val moderateSpike = 16.0f

    val firmEngine = ShakeFilterEngine()
    firmEngine.setSensitivity(ShakeSensitivity.HIGH)
    firmEngine.processSample(0f, 0f, 9.80665f, 1000L)
    val (firmTriggered, _) = firmEngine.processSample(moderateSpike, 0f, 9.80665f, 1100L)
    assertFalse(firmTriggered)

    val gentleEngine = ShakeFilterEngine()
    gentleEngine.setSensitivity(ShakeSensitivity.LOW)
    gentleEngine.processSample(0f, 0f, 9.80665f, 1000L)
    val (gentleTriggered, _) = gentleEngine.processSample(moderateSpike, 0f, 9.80665f, 1100L)
    assertTrue(gentleTriggered)
  }

  @Test
  fun `sound synthesizer generates non-empty dice roll wav audio`() {
    val singleSamples = DiceSoundSynthesizer.generateRollWaveform(1)
    val settleSamples = DiceSoundSynthesizer.generateSettleWaveform()

    assertTrue(singleSamples.any { kotlin.math.abs(it.toInt()) > 1000 })
    assertTrue(settleSamples.any { kotlin.math.abs(it.toInt()) > 1000 })

    val wav = DiceSoundSynthesizer.encodeWavBytes(singleSamples)
    assertEquals(44 + singleSamples.size * 2, wav.size)
    assertEquals("RIFF", String(wav.sliceArray(0..3), Charsets.US_ASCII))
    assertEquals("WAVE", String(wav.sliceArray(8..11), Charsets.US_ASCII))
  }
}
