package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.DiceFeedbackManager
import com.example.sensor.ShakeDetector
import com.example.ui.DiceScreen
import com.example.ui.DiceViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DiceViewModel by viewModels()
    private lateinit var feedbackManager: DiceFeedbackManager
    private lateinit var shakeDetector: ShakeDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        feedbackManager = DiceFeedbackManager(this)
        viewModel.setFeedbackManager(feedbackManager)

        shakeDetector = ShakeDetector(this) {
            val state = viewModel.uiState.value
            if (state.isShakeEnabled && !state.isRolling) {
                viewModel.rollDice(triggeredByShake = true)
            }
        }

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsState()
                val liveMotionIntensity by shakeDetector.motionIntensity.collectAsState()

                // Keep shake sensitivity in sync
                LaunchedEffect(uiState.shakeSensitivity) {
                    shakeDetector.setSensitivity(uiState.shakeSensitivity)
                }

                // Manage lifecycle for shake sensor
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, uiState.isShakeEnabled) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            if (uiState.isShakeEnabled) {
                                shakeDetector.startListening()
                            }
                        } else if (event == Lifecycle.Event.ON_PAUSE) {
                            shakeDetector.stopListening()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)

                    // Start immediately if resumed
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
                    liveMotionIntensity = liveMotionIntensity,
                    onSimulateShake = {
                        viewModel.rollDice(triggeredByShake = true)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::shakeDetector.isInitialized && viewModel.uiState.value.isShakeEnabled) {
            shakeDetector.startListening()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::shakeDetector.isInitialized) {
            shakeDetector.stopListening()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::feedbackManager.isInitialized) {
            feedbackManager.release()
        }
    }
}
