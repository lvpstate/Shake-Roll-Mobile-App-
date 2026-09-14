package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DiceType
import com.example.model.DieResult

@Composable
fun DiceFaceView(
    die: DieResult,
    isRolling: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rolling_dice")

    val rollingRotationZ by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation_z"
    )

    val rollingBounce by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    val settledRotation by animateFloatAsState(
        targetValue = if (isRolling) rollingRotationZ else die.rotationOffset,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "settled_rotation"
    )

    val currentScale = if (isRolling) rollingBounce else 1.0f

    Box(
        modifier = modifier
            .testTag("dice_item_${die.id}")
            .graphicsLayer {
                rotationZ = settledRotation
                scaleX = currentScale
                scaleY = currentScale
            },
        contentAlignment = Alignment.Center
    ) {
        when (die.diceType) {
            DiceType.D6 -> TraditionalD6View(value = die.value)
            DiceType.COIN -> CoinTossView(value = die.value)
            else -> PolyhedralDiceView(value = die.value, diceType = die.diceType)
        }
    }
}

@Composable
private fun TraditionalD6View(value: Int) {
    Surface(
        modifier = Modifier
            .size(92.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(18.dp), ambientColor = Color(0x33000000))
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0))
                ),
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFAF9F6)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            val width = size.width
            val height = size.height
            val pipRadius = width * 0.088f

            val centerColor = Color(0xFFDC2626) // Classic red pip for 1
            val regularColor = Color(0xFF1E293B) // Dark slate for 2-6

            val pipColor = if (value == 1) centerColor else regularColor

            fun drawPip(fx: Float, fy: Float, c: Color = pipColor) {
                drawCircle(
                    color = c,
                    radius = pipRadius,
                    center = Offset(width * fx, height * fy)
                )
            }

            when (value) {
                1 -> {
                    // Larger prominent center red pip
                    drawCircle(
                        color = centerColor,
                        radius = pipRadius * 1.35f,
                        center = Offset(width * 0.5f, height * 0.5f)
                    )
                }
                2 -> {
                    drawPip(0.28f, 0.28f)
                    drawPip(0.72f, 0.72f)
                }
                3 -> {
                    drawPip(0.26f, 0.26f)
                    drawPip(0.50f, 0.50f)
                    drawPip(0.74f, 0.74f)
                }
                4 -> {
                    drawPip(0.28f, 0.28f)
                    drawPip(0.72f, 0.28f)
                    drawPip(0.28f, 0.72f)
                    drawPip(0.72f, 0.72f)
                }
                5 -> {
                    drawPip(0.26f, 0.26f)
                    drawPip(0.74f, 0.26f)
                    drawPip(0.50f, 0.50f, centerColor)
                    drawPip(0.26f, 0.74f)
                    drawPip(0.74f, 0.74f)
                }
                6 -> {
                    drawPip(0.28f, 0.24f)
                    drawPip(0.28f, 0.50f)
                    drawPip(0.28f, 0.76f)
                    drawPip(0.72f, 0.24f)
                    drawPip(0.72f, 0.50f)
                    drawPip(0.72f, 0.76f)
                }
                else -> {
                    drawPip(0.50f, 0.50f)
                }
            }
        }
    }
}

@Composable
private fun CoinTossView(value: Int) {
    val isHeads = value == 1
    val goldGradient = Brush.radialGradient(
        colors = listOf(Color(0xFFFFDF00), Color(0xFFF59E0B), Color(0xFFD97706)),
        radius = 160f
    )

    Box(
        modifier = Modifier
            .size(92.dp)
            .shadow(elevation = 10.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(goldGradient)
            .border(3.dp, Color(0xFFFDE68A), CircleShape)
            .border(5.dp, Color(0xFFB45309), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isHeads) Icons.Filled.Star else Icons.Filled.Shield,
                contentDescription = if (isHeads) "Heads" else "Tails",
                tint = Color(0xFF78350F),
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = if (isHeads) "HEADS" else "TAILS",
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
                color = Color(0xFF78350F)
            )
        }
    }
}

@Composable
private fun PolyhedralDiceView(value: Int, diceType: DiceType) {
    val (baseColor, accentColor) = when (diceType) {
        DiceType.D4 -> Color(0xFF0284C7) to Color(0xFFBAE6FD)
        DiceType.D8 -> Color(0xFF7C3AED) to Color(0xFFDDD6FE)
        DiceType.D10 -> Color(0xFF059669) to Color(0xFFA7F3D0)
        DiceType.D12 -> Color(0xFFD97706) to Color(0xFFFDE68A)
        DiceType.D20 -> Color(0xFFDC2626) to Color(0xFFFECACA)
        else -> Color(0xFF475569) to Color(0xFFCBD5E1)
    }

    Surface(
        modifier = Modifier
            .size(92.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(22.dp))
            .border(2.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = baseColor
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = diceType.displayName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "$value",
                    fontSize = if (diceType == DiceType.D20 && value >= 10) 32.sp else 36.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }
    }
}
