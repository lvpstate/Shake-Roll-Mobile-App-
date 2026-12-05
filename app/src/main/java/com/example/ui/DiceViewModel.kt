package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.DiceFeedbackManager
import com.example.data.DataStoreSnowPreferenceStore
import com.example.data.SnowPreferenceStore
import com.example.model.DiceType
import com.example.model.DieResult
import com.example.model.RollHistoryEntry
import com.example.model.ShakeSensitivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.SecureRandom

data class DiceUiState(
    val diceCount: Int = 1,
    val diceType: DiceType = DiceType.D6,
    val diceList: List<DieResult> = listOf(
        DieResult(id = 0, value = 6, diceType = DiceType.D6, rotationOffset = -2f)
    ),
    val isRolling: Boolean = false,
    val rollHistory: List<RollHistoryEntry> = emptyList(),
    val shakeSensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM,
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val isShakeEnabled: Boolean = true,
    val isSnowEnabled: Boolean = true,
    val totalRollsCount: Int = 0,
    val shakeRollsCount: Int = 0,
    val lastRollSource: String = "Ready",
    val showHistorySheet: Boolean = false,
    val showSettingsDialog: Boolean = false
) {
    val totalSum: Int get() = diceList.sumOf { it.value }
    val highest: Int get() = diceList.maxOfOrNull { it.value } ?: 0
    val lowest: Int get() = diceList.minOfOrNull { it.value } ?: 0
}

class DiceViewModel(
    private val snowPreferenceStore: SnowPreferenceStore? = null,
    private val feedbackManager: DiceFeedbackManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiceUiState())
    val uiState: StateFlow<DiceUiState> = _uiState.asStateFlow()

    private val secureRandom = SecureRandom()
    private var rollingJob: Job? = null

    init {
        snowPreferenceStore?.let { store ->
            viewModelScope.launch {
                store.isSnowEnabled.collect { enabled ->
                    _uiState.update { it.copy(isSnowEnabled = enabled) }
                }
            }
        }
    }

    private fun rollSecureValue(sides: Int): Int {
        return secureRandom.nextInt(sides) + 1
    }

    fun setDiceCount(count: Int) {
        if (count !in 1..6 || _uiState.value.isRolling) return
        _uiState.update { state ->
            val updated = (0 until count).map { index ->
                val existing = state.diceList.getOrNull(index)
                existing ?: DieResult(
                    id = index,
                    value = rollSecureValue(state.diceType.sides),
                    diceType = state.diceType,
                    rotationOffset = secureRandom.nextFloat() * 10f - 5f
                )
            }
            state.copy(diceCount = count, diceList = updated)
        }
    }

    fun setDiceType(type: DiceType) {
        if (_uiState.value.isRolling) return
        _uiState.update { state ->
            val updated = (0 until state.diceCount).map { index ->
                DieResult(
                    id = index,
                    value = rollSecureValue(type.sides),
                    diceType = type,
                    rotationOffset = secureRandom.nextFloat() * 10f - 5f
                )
            }
            state.copy(diceType = type, diceList = updated)
        }
    }

    fun rollDice(triggeredByShake: Boolean = false, reduceMotion: Boolean = false) {
        val currentState = _uiState.value
        if (currentState.isRolling) return

        rollingJob?.cancel()
        rollingJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRolling = true,
                    lastRollSource = if (triggeredByShake) "Shake" else "Button"
                )
            }

            feedbackManager?.playRollFeedback(
                isVibrationEnabled = currentState.isVibrationEnabled,
                isSoundEnabled = currentState.isSoundEnabled,
                diceCount = currentState.diceCount
            )

            if (!reduceMotion) {
                val tumbleSteps = 7
                for (step in 0 until tumbleSteps) {
                    _uiState.update { state ->
                        val tumblingList = (0 until state.diceCount).map { index ->
                            DieResult(
                                id = index,
                                value = rollSecureValue(state.diceType.sides),
                                diceType = state.diceType,
                                rotationOffset = secureRandom.nextFloat() * 24f - 12f
                            )
                        }
                        state.copy(diceList = tumblingList)
                    }
                    delay(70L)
                }
            } else {
                delay(120L)
            }

            val finalDice = (0 until currentState.diceCount).map { index ->
                DieResult(
                    id = index,
                    value = rollSecureValue(currentState.diceType.sides),
                    diceType = currentState.diceType,
                    rotationOffset = if (reduceMotion) 0f else secureRandom.nextFloat() * 12f - 6f
                )
            }
            val finalSum = finalDice.sumOf { it.value }

            val historyEntry = RollHistoryEntry(
                diceType = currentState.diceType,
                values = finalDice.map { it.value },
                totalSum = finalSum,
                triggeredByShake = triggeredByShake
            )

            feedbackManager?.playSettleFeedback(
                isVibrationEnabled = currentState.isVibrationEnabled,
                isSoundEnabled = currentState.isSoundEnabled
            )

            _uiState.update { state ->
                state.copy(
                    isRolling = false,
                    diceList = finalDice,
                    rollHistory = listOf(historyEntry) + state.rollHistory.take(24),
                    totalRollsCount = state.totalRollsCount + 1,
                    shakeRollsCount = if (triggeredByShake) state.shakeRollsCount + 1 else state.shakeRollsCount
                )
            }
        }
    }

    fun setShakeSensitivity(sensitivity: ShakeSensitivity) {
        _uiState.update { it.copy(shakeSensitivity = sensitivity) }
    }

    fun toggleShakeEnabled() {
        _uiState.update { it.copy(isShakeEnabled = !it.isShakeEnabled) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(isSoundEnabled = !it.isSoundEnabled) }
    }

    fun toggleVibration() {
        _uiState.update { it.copy(isVibrationEnabled = !it.isVibrationEnabled) }
    }

    fun toggleSnowShower() {
        val next = !_uiState.value.isSnowEnabled
        _uiState.update { it.copy(isSnowEnabled = next) }
        snowPreferenceStore?.let { store ->
            viewModelScope.launch {
                store.setSnowEnabled(next)
            }
        }
    }

    fun setHistorySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showHistorySheet = visible) }
    }

    fun setSettingsDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = visible) }
    }

    fun clearHistory() {
        _uiState.update { it.copy(rollHistory = emptyList()) }
    }

    override fun onCleared() {
        super.onCleared()
        rollingJob?.cancel()
        feedbackManager?.release()
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DiceViewModel(
                        snowPreferenceStore = DataStoreSnowPreferenceStore(appContext),
                        feedbackManager = DiceFeedbackManager(appContext)
                    ) as T
                }
            }
        }
    }
}
