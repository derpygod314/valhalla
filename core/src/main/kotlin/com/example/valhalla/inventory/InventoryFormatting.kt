package com.example.valhalla.inventory

import com.example.valhalla.data.WeaponState

object InventoryFormatting {

    fun weaponName(
        weapon: WeaponState
    ): String {
        val displayType =
            weapon.type
                .replaceFirstChar {
                    it.uppercase()
                }

        return if (
            weapon.level >=
            WeaponService.MAX_WEAPON_LEVEL
        ) {
            "$displayType Lv.15 (max lv)"
        } else {
            "$displayType Lv.${weapon.level}"
        }
    }

    fun itemName(
        itemId: String
    ): String {
        return itemId
            .split('_')
            .joinToString(" ") { part ->
                part.replaceFirstChar {
                    it.uppercase()
                }
            }
    }

}
