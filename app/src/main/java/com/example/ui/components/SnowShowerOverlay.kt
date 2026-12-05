package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class SnowFlake(
    var xFraction: Float,
    var yFraction: Float,
    val radiusDp: Float,
    val speedPerSec: Float,
    val swayAmplitude: Float,
    val swaySpeed: Float,
    val swayPhase: Float,
    val alpha: Float
)

@Composable
fun SnowShowerOverlay(
    isEnabled: Boolean,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isEnabled,
        enter = fadeIn(animationSpec = tween(durationMillis = if (reduceMotion) 0 else 300)),
        exit = fadeOut(animationSpec = tween(durationMillis = if (reduceMotion) 0 else 250)),
        modifier = modifier
    ) {
        val isDark = isSystemInDarkTheme()
        val coreColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFFE0F2FE)
        val haloColor = if (isDark) Color(0xFFBAE6FD) else Color(0xFF93C5FD)

        val flakes = remember {
            val rng = Random(2026)
            List(56) { index ->
                val depthTier = index % 3 // 0 = far, 1 = mid, 2 = near
                when (depthTier) {
                    0 -> SnowFlake(
                        xFraction = rng.nextFloat(),
                        yFraction = rng.nextFloat(),
                        radiusDp = 1.6f + rng.nextFloat() * 0.9f,
                        speedPerSec = 0.055f + rng.nextFloat() * 0.03f,
                        swayAmplitude = 0.008f + rng.nextFloat() * 0.006f,
                        swaySpeed = 1.0f + rng.nextFloat() * 0.6f,
                        swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                        alpha = 0.35f + rng.nextFloat() * 0.2f
                    )
                    1 -> SnowFlake(
                        xFraction = rng.nextFloat(),
                        yFraction = rng.nextFloat(),
                        radiusDp = 2.5f + rng.nextFloat() * 1.1f,
                        speedPerSec = 0.095f + rng.nextFloat() * 0.045f,
                        swayAmplitude = 0.012f + rng.nextFloat() * 0.008f,
                        swaySpeed = 1.3f + rng.nextFloat() * 0.7f,
                        swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                        alpha = 0.52f + rng.nextFloat() * 0.22f
                    )
                    else -> SnowFlake(
                        xFraction = rng.nextFloat(),
                        yFraction = rng.nextFloat(),
                        radiusDp = 3.5f + rng.nextFloat() * 1.3f,
                        speedPerSec = 0.14f + rng.nextFloat() * 0.055f,
                        swayAmplitude = 0.016f + rng.nextFloat() * 0.01f,
                        swaySpeed = 1.6f + rng.nextFloat() * 0.8f,
                        swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                        alpha = 0.68f + rng.nextFloat() * 0.22f
                    )
                }
            }
        }

        var elapsedSeconds by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(reduceMotion) {
            if (reduceMotion) return@LaunchedEffect
            var lastFrameNanos = withFrameNanos { it }
            while (true) {
                val frameNanos = withFrameNanos { it }
                val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrameNanos = frameNanos
                elapsedSeconds += dt

                flakes.forEach { flake ->
                    flake.yFraction += flake.speedPerSec * dt
                    if (flake.yFraction > 1.04f) {
                        flake.yFraction = -0.04f
                        flake.xFraction = (flake.xFraction + 0.37f) % 1f
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("snow_shower_overlay")
        ) {
            val time = elapsedSeconds
            val width = size.width
            val height = size.height

            flakes.forEach { flake ->
                val swayOffset = sin(time * flake.swaySpeed + flake.swayPhase) * flake.swayAmplitude
                val px = ((flake.xFraction + swayOffset) % 1f + 1f) % 1f * width
                val py = flake.yFraction * height
                val radiusPx = flake.radiusDp.dp.toPx()

                // Soft outer frost halo
                drawCircle(
                    color = haloColor.copy(alpha = flake.alpha * 0.35f),
                    radius = radiusPx * 1.75f,
                    center = Offset(px, py)
                )
                // Crisp snowflake core
                drawCircle(
                    color = coreColor.copy(alpha = flake.alpha),
                    radius = radiusPx,
                    center = Offset(px, py)
                )
            }
        }
    }
}
