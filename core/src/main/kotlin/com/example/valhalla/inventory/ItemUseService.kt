package com.example.valhalla.inventory

import com.example.valhalla.data.GameState

object ItemUseService {

    fun useMimirsTear(
        state: GameState
    ): InventoryOperationResult {
        val removeResult =
            InventoryService.removeRunItem(
                state = state,
                itemId = "mimirs_tear",
                amount = 1
            )

        if (
            removeResult !=
            InventoryOperationResult.SUCCESS
        ) {
            return removeResult
        }

        state.soulPoints += 1

        return InventoryOperationResult.SUCCESS
    }

    fun useDwarvesSteel(
        state: GameState
    ): InventoryOperationResult {
        val weapon =
            WeaponService.equippedWeapon(state)
                ?: return InventoryOperationResult
                    .NO_EQUIPPED_WEAPON

        if (
            weapon.level >=
            WeaponService.MAX_WEAPON_LEVEL
        ) {
            return InventoryOperationResult
                .ALREADY_MAX_LEVEL
        }

        val removeResult =
            InventoryService.removeRunItem(
                state = state,
                itemId = "dwarves_steel",
                amount = 1
            )

        if (
            removeResult !=
            InventoryOperationResult.SUCCESS
        ) {
            return removeResult
        }

        return WeaponService
            .upgradeEquippedWeapon(
                state = state,
                levels = 1
            )
    }

}
