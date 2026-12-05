package com.example

import android.animation.ValueAnimator
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sensor.ShakeDetector
import com.example.ui.DiceScreen
import com.example.ui.DiceViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DiceViewModel by viewModels {
        DiceViewModel.provideFactory(applicationContext)
    }
    private lateinit var shakeDetector: ShakeDetector

    private fun isReducedMotionEnabled(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()) {
            return true
        }
        val scale = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        return scale == 0f
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        shakeDetector = ShakeDetector(
            context = applicationContext,
            canTriggerShake = {
                val state = viewModel.uiState.value
                state.isShakeEnabled && !state.isRolling
            },
            onShakeDetected = {
                viewModel.rollDice(
                    triggeredByShake = true,
                    reduceMotion = isReducedMotionEnabled()
                )
            }
        )

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val motionTelemetry by shakeDetector.motionTelemetry.collectAsStateWithLifecycle()
                val reduceMotion = isReducedMotionEnabled()

                LaunchedEffect(uiState.shakeSensitivity) {
                    shakeDetector.setSensitivity(uiState.shakeSensitivity)
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, uiState.isShakeEnabled) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> {
                                if (uiState.isShakeEnabled) {
                                    shakeDetector.startListening()
                                }
                            }
                            Lifecycle.Event.ON_PAUSE -> {
                                shakeDetector.stopListening()
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)

                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        if (uiState.isShakeEnabled) {
                            shakeDetector.startListening()
                        } else {
                            shakeDetector.stopListening()
                        }
                    }

                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        shakeDetector.stopListening()
                    }
                }

                DiceScreen(
                    viewModel = viewModel,
                    hasSensor = shakeDetector.isAvailable,
                    motionTelemetry = motionTelemetry,
                    reduceMotion = reduceMotion,
                    onSimulateShake = {
                        viewModel.rollDice(
                            triggeredByShake = true,
                            reduceMotion = reduceMotion
                        )
                    }
                )
            }
        }
    }
}
