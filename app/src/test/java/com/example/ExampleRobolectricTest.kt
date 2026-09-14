package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.DiceType
import com.example.ui.DiceViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
  fun `test dice view model default state and count change`() {
    val vm = DiceViewModel()
    val state = vm.uiState.value
    assertEquals(2, state.diceCount)
    assertEquals(DiceType.D6, state.diceType)
    assertEquals(2, state.diceList.size)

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
}
