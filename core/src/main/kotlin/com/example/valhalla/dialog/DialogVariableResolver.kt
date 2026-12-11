package com.example.valhalla.dialog

import com.badlogic.gdx.Gdx
import com.example.valhalla.battle.PotionService
import com.example.valhalla.inventory.InventoryFormatting
import com.example.valhalla.inventory.WeaponService

class DialogVariableResolver(
    private val host: DialogRuntimeHost
) {
    private val pattern =
        Regex("\\{([a-zA-Z0-9_]+)\\}")

    fun resolve(text: String): String {
        return pattern.replace(text) { match ->
            val variable =
                match.groupValues[1]

            resolveVariable(variable)
                ?: run {
                    Gdx.app.log(
                        "DialogVariables",
                        "Unknown dialog variable: {$variable}"
                    )

                    /*
                     * Leave unknown variables visible so mistakes
                     * in dialog JSON are easy to identify.
                     */
                    match.value
                }
        }
    }

    private fun resolveVariable(
        variable: String
    ): String? {
        val state =
            host.dialogGameState

        return when (variable.lowercase()) {
            "player_name" ->
                "Player"

            "soul_points" ->
                state.soulPoints.toString()

            "current_floor" ->
                state.currentFloor.toString()

            "highest_floor" ->
                state.highestFloorReached.toString()

            "location" ->
                state.location

            "equipped_weapon" -> {
                WeaponService
                    .equippedWeapon(state)
                    ?.type
                    ?.let {
                        InventoryFormatting.itemName(it)
                    }
                    ?: "None"
            }

            "equipped_weapon_level" -> {
                WeaponService
                    .equippedWeapon(state)
                    ?.level
                    ?.toString()
                    ?: "0"
            }

            "potion_count" -> {
                PotionService
                    .totalPotionCount(state)
                    .toString()
            }

            "potion_capacity" ->
                state.potionCapacity.toString()

            else ->
                host.resolveDialogVariable(
                    variable
                )
        }
    }
}
