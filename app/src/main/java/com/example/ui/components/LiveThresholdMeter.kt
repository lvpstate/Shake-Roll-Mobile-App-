package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MotionTelemetry
import com.example.model.ShakePhase
import com.example.model.ShakeSensitivity
import java.util.Locale

@Composable
fun LiveThresholdMeter(
    telemetry: MotionTelemetry,
    sensitivity: ShakeSensitivity,
    isShakeEnabled: Boolean,
    hasSensor: Boolean,
    onSelectSensitivity: (ShakeSensitivity) -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedLevel by animateFloatAsState(
        targetValue = if (isShakeEnabled && hasSensor) telemetry.normalizedLevel else 0f,
        animationSpec = tween(durationMillis = 70),
        label = "meter_level"
    )
    val animatedThreshold by animateFloatAsState(
        targetValue = telemetry.thresholdNormalized,
        animationSpec = tween(durationMillis = 200),
        label = "meter_threshold"
    )

    val barColor by animateColorAsState(
        targetValue = when {
            !isShakeEnabled || !hasSensor -> MaterialTheme.colorScheme.outline
            telemetry.phase == ShakePhase.TRIGGERED -> MaterialTheme.colorScheme.primary
            telemetry.phase == ShakePhase.COOLDOWN -> Color(0xFFD97706)
            telemetry.gForceAboveGravity >= telemetry.thresholdG * 0.75f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            else -> MaterialTheme.colorScheme.secondary
        },
        animationSpec = tween(durationMillis = 150),
        label = "meter_color"
    )

    val phaseText = when {
        !hasSensor -> "No Sensor"
        !isShakeEnabled -> "Shake Off"
        telemetry.phase == ShakePhase.COOLDOWN -> "Cooldown (${telemetry.cooldownRemainingMs}ms)"
        else -> telemetry.phase.label
    }

    val trackBg = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
    val markerColor = MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_threshold_meter")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Sensors,
                        contentDescription = "Accelerometer Sensor",
                        tint = if (isShakeEnabled && hasSensor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Shake Threshold Meter",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = barColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = phaseText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = barColor
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "%.2fg", telemetry.gForceAboveGravity),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onOpenGuide,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("threshold_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "How threshold filtering works",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Meter bar with vertical threshold needle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                ) {
                    val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    // Background track
                    drawRoundRect(
                        color = trackBg,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height),
                        cornerRadius = corner
                    )

                    // Active linear acceleration level
                    val fillWidth = (size.width * animatedLevel).coerceIn(0f, size.width)
                    if (fillWidth > 0f) {
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset.Zero,
                            size = Size(fillWidth, size.height),
                            cornerRadius = corner
                        )
                    }

                    // Scale ticks (0.5g, 1.0g, 1.5g, 2.0g)
                    val tickValues = listOf(0.5f, 1.0f, 1.5f, 2.0f)
                    tickValues.forEach { g ->
                        val tickX = size.width * (g / ShakeSensitivity.MAX_METER_G)
                        drawLine(
                            color = markerColor.copy(alpha = 0.2f),
                            start = Offset(tickX, 2.dp.toPx()),
                            end = Offset(tickX, size.height - 2.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Threshold marker line
                    val thresholdX = (size.width * animatedThreshold).coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
                    drawLine(
                        color = markerColor,
                        start = Offset(thresholdX, -3.dp.toPx()),
                        end = Offset(thresholdX, size.height + 3.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "0g (Gravity Filtered)",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Trigger: ${String.format(Locale.US, "%.2fg", sensitivity.gForceThreshold)} (${sensitivity.title})",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "2.5g",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Quick inline sensitivity presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShakeSensitivity.entries.forEach { preset ->
                    val selected = sensitivity == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSensitivity(preset) },
                        enabled = isShakeEnabled,
                        label = {
                            Text(
                                text = "${preset.title} (${String.format(Locale.US, "%.2fg", preset.gForceThreshold)})",
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meter_sensitivity_${preset.name}")
                    )
                }
            }
        }
    }
}
