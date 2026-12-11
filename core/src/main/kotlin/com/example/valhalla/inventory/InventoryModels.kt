package com.example.valhalla.inventory

import com.example.valhalla.data.WeaponState

enum class InventoryOperationResult {
    SUCCESS,
    NOT_FOUND,
    INVALID_AMOUNT,
    INVALID_ITEM,
    INVALID_WEAPON,
    DIFFERENT_WEAPON_TYPES,
    SAME_WEAPON_SELECTED,
    CANNOT_CHANGE_DURING_BATTLE,
    CANNOT_REMOVE_EQUIPPED_WEAPON,
    NO_EQUIPPED_WEAPON,
    POTION_CAPACITY_FULL,
    NOT_USABLE_HERE,
    ALREADY_MAX_LEVEL
}

data class WeaponMergePreview(
    val firstWeapon: WeaponState,
    val secondWeapon: WeaponState,
    val resultType: String,
    val uncappedLevel: Int,
    val resultLevel: Int,
    val wastedLevels: Int
)
