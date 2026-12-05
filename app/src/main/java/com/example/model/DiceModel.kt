package com.example.model

enum class DiceType(
    val displayName: String,
    val sides: Int,
    val description: String
) {
    D6("D6", 6, "Standard 6-sided dice"),
    D4("D4", 4, "Tetrahedron 4-sided dice"),
    D8("D8", 8, "Octahedron 8-sided dice"),
    D10("D10", 10, "Decahedron 10-sided dice"),
    D12("D12", 12, "Dodecahedron 12-sided dice"),
    D20("D20", 20, "Icosahedron 20-sided dice"),
    COIN("Coin", 2, "Heads or Tails coin toss")
}

data class DieResult(
    val id: Int,
    val value: Int,
    val diceType: DiceType,
    val rotationOffset: Float = 0f
)

data class RollHistoryEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val diceType: DiceType,
    val values: List<Int>,
    val totalSum: Int,
    val triggeredByShake: Boolean
)

enum class ShakeSensitivity(
    val title: String,
    val threshold: Float,
    val gForceThreshold: Float,
    val description: String
) {
    LOW(
        title = "Gentle",
        threshold = 10.3f,
        gForceThreshold = 1.05f,
        description = "1.05g above gravity (~10.3 m/s²): light wrist flicks"
    ),
    MEDIUM(
        title = "Normal",
        threshold = 14.2f,
        gForceThreshold = 1.45f,
        description = "1.45g above gravity (~14.2 m/s²): balanced, ignores walking"
    ),
    HIGH(
        title = "Firm",
        threshold = 18.1f,
        gForceThreshold = 1.85f,
        description = "1.85g above gravity (~18.1 m/s²): vigorous deliberate shakes"
    );

    companion object {
        const val MAX_METER_G = 2.5f
    }
}

enum class ShakePhase(val label: String) {
    IDLE("Ready"),
    BELOW_THRESHOLD("Below Threshold"),
    TRIGGERED("Triggered!"),
    COOLDOWN("Cooldown")
}

data class MotionTelemetry(
    val linearAccelerationMs2: Float = 0f,
    val gForceAboveGravity: Float = 0f,
    val normalizedLevel: Float = 0f,
    val thresholdG: Float = ShakeSensitivity.MEDIUM.gForceThreshold,
    val thresholdNormalized: Float = (ShakeSensitivity.MEDIUM.gForceThreshold / ShakeSensitivity.MAX_METER_G).coerceIn(0f, 1f),
    val phase: ShakePhase = ShakePhase.IDLE,
    val cooldownRemainingMs: Long = 0L
)

