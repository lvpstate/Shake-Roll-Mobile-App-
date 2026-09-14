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
    val description: String
) {
    LOW("Gentle", 11.5f, "Easy to trigger, sensitive to small shakes"),
    MEDIUM("Normal", 14.5f, "Balanced shake detection (recommended)"),
    HIGH("Firm", 18.0f, "Requires a firm, deliberate shake")
}
