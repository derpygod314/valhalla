package com.example.valhalla.inventory

enum class WeaponDevourResult {
    SUCCESS,
    WEAPON_NOT_FOUND,
    CANNOT_DEVOUR_LAST_WEAPON,
    CANNOT_USE_DURING_BATTLE
}

data class WeaponDevourOutcome(
    val result: WeaponDevourResult,
    val soulPointsGained: Int = 0,
    val devouredWeaponName: String = ""
)
