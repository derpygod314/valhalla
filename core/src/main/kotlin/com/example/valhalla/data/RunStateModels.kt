package com.example.valhalla.data

class ItemStackState {
    var itemId: String = ""
    var amount: Int = 0
}

class WeaponState {
    var instanceId: String = ""

    var type: String = "sword"
    var level: Int = 1
}

data class DefeatSummary(
    val floorsCleared: Int,
    val highestFloorReached: Int,
    val normalEnemiesDefeated: Int,
    val eliteEnemiesDefeated: Int,
    val bossesDefeated: Int,
    val chestsOpened: Int,
    val totalDamageDealt: Long,
    val totalDamageReceived: Long,
    val timeSpentSeconds: Long,
    val soulPointsEarned: Int
)
