package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.DiceFeedbackManager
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
import kotlin.random.Random

data class DiceUiState(
    val diceCount: Int = 2,
    val diceType: DiceType = DiceType.D6,
    val diceList: List<DieResult> = listOf(
        DieResult(id = 0, value = 4, diceType = DiceType.D6, rotationOffset = -3f),
        DieResult(id = 1, value = 5, diceType = DiceType.D6, rotationOffset = 2f)
    ),
    val isRolling: Boolean = false,
    val rollHistory: List<RollHistoryEntry> = emptyList(),
    val shakeSensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM,
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val isShakeEnabled: Boolean = true,
    val totalRollsCount: Int = 0,
    val shakeRollsCount: Int = 0,
    val lastRollSource: String = "Tap",
    val showHistorySheet: Boolean = false,
    val showSettingsDialog: Boolean = false
) {
    val totalSum: Int get() = diceList.sumOf { it.value }
    val highest: Int get() = diceList.maxOfOrNull { it.value } ?: 0
    val lowest: Int get() = diceList.minOfOrNull { it.value } ?: 0
}

class DiceViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DiceUiState())
    val uiState: StateFlow<DiceUiState> = _uiState.asStateFlow()

    private var feedbackManager: DiceFeedbackManager? = null
    private var rollingJob: Job? = null

    fun setFeedbackManager(manager: DiceFeedbackManager) {
        feedbackManager = manager
    }

    fun setDiceCount(count: Int) {
        if (count !in 1..6 || _uiState.value.isRolling) return
        _uiState.update { state ->
            val updated = (0 until count).map { index ->
                val existing = state.diceList.getOrNull(index)
                existing ?: DieResult(
                    id = index,
                    value = Random.nextInt(1, state.diceType.sides + 1),
                    diceType = state.diceType,
                    rotationOffset = Random.nextFloat() * 10f - 5f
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
                    value = Random.nextInt(1, type.sides + 1),
                    diceType = type,
                    rotationOffset = Random.nextFloat() * 10f - 5f
                )
            }
            state.copy(diceType = type, diceList = updated)
        }
    }

    fun rollDice(triggeredByShake: Boolean = false) {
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
                isSoundEnabled = currentState.isSoundEnabled
            )

            // Dynamic tumble animation frames
            val tumbleSteps = 7
            for (step in 0 until tumbleSteps) {
                _uiState.update { state ->
                    val tumblingList = (0 until state.diceCount).map { index ->
                        DieResult(
                            id = index,
                            value = Random.nextInt(1, state.diceType.sides + 1),
                            diceType = state.diceType,
                            rotationOffset = Random.nextFloat() * 24f - 12f
                        )
                    }
                    state.copy(diceList = tumblingList)
                }
                delay(70L)
            }

            // Final settled roll
            val finalDice = (0 until currentState.diceCount).map { index ->
                DieResult(
                    id = index,
                    value = Random.nextInt(1, currentState.diceType.sides + 1),
                    diceType = currentState.diceType,
                    rotationOffset = Random.nextFloat() * 12f - 6f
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
        feedbackManager?.release()
    }
}
