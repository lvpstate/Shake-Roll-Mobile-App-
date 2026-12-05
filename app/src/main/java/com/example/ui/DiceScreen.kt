package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.DiceType
import com.example.model.MotionTelemetry
import com.example.ui.components.DiceFaceView
import com.example.ui.components.LiveThresholdMeter
import com.example.ui.components.RollHistorySheet
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SnowShowerOverlay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiceScreen(
    viewModel: DiceViewModel,
    hasSensor: Boolean,
    motionTelemetry: MotionTelemetry,
    reduceMotion: Boolean = false,
    onSimulateShake: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Shake & Roll",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (uiState.isShakeEnabled && hasSensor)
                                                Color(0xFF22C55E)
                                            else
                                                Color(0xFF94A3B8)
                                        )
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (uiState.isShakeEnabled && hasSensor) "Shake Ready" else "Shake Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleSnowShower() },
                        modifier = Modifier.testTag("snow_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AcUnit,
                            contentDescription = if (uiState.isSnowEnabled) "Remove snow shower" else "Show snow shower",
                            tint = if (uiState.isSnowEnabled)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.outline
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleSound() },
                        modifier = Modifier.testTag("sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isSoundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (uiState.isSoundEnabled) "Mute Sound" else "Enable Sound",
                            tint = if (uiState.isSoundEnabled)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.outline
                        )
                    }

                    IconButton(
                        onClick = { viewModel.setHistorySheetVisible(true) },
                        modifier = Modifier.testTag("history_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (uiState.rollHistory.isNotEmpty()) {
                                    Badge { Text("${uiState.rollHistory.size}") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Roll History"
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.setSettingsDialogVisible(true) },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Preferences & Threshold Guide"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    Text(
                        text = stringResource(R.string.footer_attribution),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("footer_attribution_text")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiveThresholdMeter(
                    telemetry = motionTelemetry,
                    sensitivity = uiState.shakeSensitivity,
                    isShakeEnabled = uiState.isShakeEnabled,
                    hasSensor = hasSensor,
                    onSelectSensitivity = { viewModel.setShakeSensitivity(it) },
                    onOpenGuide = { viewModel.setSettingsDialogVisible(true) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Tabletop Felt Mat Area
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(256.dp)
                        .shadow(elevation = 6.dp, shape = RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF1E3A5F), Color(0xFF0F172A))
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = !uiState.isRolling
                        ) {
                            viewModel.rollDice(triggeredByShake = false, reduceMotion = reduceMotion)
                        }
                        .testTag("felt_mat_arena"),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0F172A)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFF1E293B), Color(0xFF0B1120)),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.width * 0.7f
                                    )
                                )
                                drawCircle(
                                    color = Color(0x18FFFFFF),
                                    radius = size.minDimension * 0.36f,
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val dice = uiState.diceList
                        when (dice.size) {
                            1 -> {
                                DiceFaceView(
                                    die = dice[0],
                                    isRolling = uiState.isRolling,
                                    reduceMotion = reduceMotion,
                                    modifier = Modifier.size(124.dp)
                                )
                            }
                            2 -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    dice.forEach { die ->
                                        DiceFaceView(
                                            die = die,
                                            isRolling = uiState.isRolling,
                                            reduceMotion = reduceMotion,
                                            modifier = Modifier.size(92.dp)
                                        )
                                    }
                                }
                            }
                            3, 4 -> {
                                FlowRow(
                                    maxItemsInEachRow = 2,
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    dice.forEach { die ->
                                        DiceFaceView(
                                            die = die,
                                            isRolling = uiState.isRolling,
                                            reduceMotion = reduceMotion,
                                            modifier = Modifier.size(80.dp)
                                        )
                                    }
                                }
                            }
                            else -> {
                                FlowRow(
                                    maxItemsInEachRow = 3,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    dice.forEach { die ->
                                        DiceFaceView(
                                            die = die,
                                            isRolling = uiState.isRolling,
                                            reduceMotion = reduceMotion,
                                            modifier = Modifier.size(72.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.isRolling) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xCC000000),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                Text(
                                    text = "Rolling...",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Result Card (focused 1-6 readout when single D6, total score when multi-die)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("result_summary_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when {
                                    uiState.diceType == DiceType.COIN -> "COIN RESULT"
                                    uiState.diceCount == 1 && uiState.diceType == DiceType.D6 -> "ROLLED RESULT (1–6)"
                                    uiState.diceCount == 1 -> "${uiState.diceType.displayName} RESULT"
                                    else -> "TOTAL SCORE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (uiState.diceType == DiceType.COIN) {
                                    if (uiState.diceList.firstOrNull()?.value == 1) "HEADS" else "TAILS"
                                } else {
                                    "${uiState.totalSum}"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (uiState.diceType != DiceType.COIN && uiState.diceCount > 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "HIGHEST",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        text = "${uiState.highest}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "LOWEST",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        text = "${uiState.lowest}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = if (uiState.lastRollSource == "Ready") "Tap or Shake" else "Via ${uiState.lastRollSource}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Big Action Button
                Button(
                    onClick = { viewModel.rollDice(triggeredByShake = false, reduceMotion = reduceMotion) },
                    enabled = !uiState.isRolling,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(8.dp, RoundedCornerShape(18.dp))
                        .testTag("roll_action_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (uiState.isRolling) {
                                "ROLLING..."
                            } else if (uiState.diceType == DiceType.COIN) {
                                "FLIP COIN"
                            } else {
                                "ROLL ${uiState.diceCount} ${if (uiState.diceCount == 1) "DIE" else "DICE"}"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onSimulateShake,
                    enabled = !uiState.isRolling,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("simulate_shake_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Smartphone,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Simulate Phone Shake",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Secondary Tabletop Customization (Dice Type & Count)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "DICE TYPE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiceType.entries.forEach { type ->
                            FilterChip(
                                selected = uiState.diceType == type,
                                onClick = { viewModel.setDiceType(type) },
                                label = {
                                    Text(
                                        text = type.displayName,
                                        fontWeight = if (uiState.diceType == type) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("chip_dice_type_${type.name}")
                            )
                        }
                    }
                }

                if (uiState.diceType != DiceType.COIN) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NUMBER OF DICE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.outline,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${uiState.diceCount} ${if (uiState.diceCount == 1) "Die" else "Dice"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (1..6).forEach { count ->
                                val isSelected = uiState.diceCount == count
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !uiState.isRolling) {
                                            viewModel.setDiceCount(count)
                                        }
                                        .testTag("count_btn_$count"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant,
                                    tonalElevation = if (isSelected) 4.dp else 0.dp
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$count",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isSelected)
                                                MaterialTheme.colorScheme.onPrimary
                                            else
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
        }

        SnowShowerOverlay(
            isEnabled = uiState.isSnowEnabled,
            reduceMotion = reduceMotion,
            modifier = Modifier.fillMaxSize()
        )
    }

    if (uiState.showHistorySheet) {
        RollHistorySheet(
            history = uiState.rollHistory,
            onClear = { viewModel.clearHistory() },
            onDismiss = { viewModel.setHistorySheetVisible(false) },
            sheetState = historySheetState
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            isShakeEnabled = uiState.isShakeEnabled,
            onToggleShake = { viewModel.toggleShakeEnabled() },
            shakeSensitivity = uiState.shakeSensitivity,
            onSelectSensitivity = { viewModel.setShakeSensitivity(it) },
            isSoundEnabled = uiState.isSoundEnabled,
            onToggleSound = { viewModel.toggleSound() },
            isVibrationEnabled = uiState.isVibrationEnabled,
            onToggleVibration = { viewModel.toggleVibration() },
            isSnowEnabled = uiState.isSnowEnabled,
            onToggleSnow = { viewModel.toggleSnowShower() },
            hasSensor = hasSensor,
            onDismiss = { viewModel.setSettingsDialogVisible(false) }
        )
    }
}
