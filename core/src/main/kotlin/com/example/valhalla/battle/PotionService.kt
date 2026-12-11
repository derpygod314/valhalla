package com.example.valhalla.battle

import com.example.valhalla.data.GameState
import com.example.valhalla.inventory.InventoryService
import com.example.valhalla.inventory.InventoryOperationResult

object PotionService {

    val potionIds = setOf(
        "health_potion",
        "stamina_potion",
        "accelerate_potion",
        "strength_potion",
        "armor_potion",
        "fragile_potion",
        "weakness_potion",
        "flame_potion",
        "stun_potion"
    )

    val targetedPotionIds = setOf(
        "fragile_potion",
        "weakness_potion",
        "flame_potion",
        "stun_potion"
    )

    fun isPotion(itemId: String): Boolean {
        return itemId.lowercase() in potionIds
    }

    fun isTargetedPotion(
        itemId: String
    ): Boolean {
        return itemId.lowercase() in
            targetedPotionIds
    }

    fun totalPotionCount(
        state: GameState
    ): Int {
        return state.runItems
            .filter {
                isPotion(it.itemId)
            }
            .sumOf {
                it.amount.coerceAtLeast(0)
            }
    }

    fun canAddPotion(
        state: GameState,
        amount: Int = 1
    ): Boolean {
        return totalPotionCount(state) +
            amount <= state.potionCapacity
    }

    fun consumePotion(
        state: GameState,
        potionId: String
    ): Boolean {
        return InventoryService.removeRunItem(
            state = state,
            itemId = potionId,
            amount = 1
        ) == InventoryOperationResult.SUCCESS
    }
}
