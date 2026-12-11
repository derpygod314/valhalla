package com.example.valhalla.inventory

import com.example.valhalla.battle.PotionService
import com.example.valhalla.data.GameState
import com.example.valhalla.data.ItemStackState

object InventoryService {
    fun clearTemporaryInventory(
        state: GameState
    ) {
        state.runItems.clear()
        state.runWeapons.clear()
        state.runRunes.clear()

        state.equippedWeaponInstanceId = ""
        state.equippedWeaponType = ""
        state.equippedWeaponLevel = 0

        state.selectedRunPerkId = ""
        state.selectedRunPerkTier = 0

        state.terrainNegationRingActive = false
    }

    fun addRunItem(
        state: GameState,
        itemId: String,
        amount: Int
    ): InventoryOperationResult {
        val normalizedId =
            itemId.trim().lowercase()

        if (
            normalizedId.isBlank() ||
            amount <= 0
        ) {
            return InventoryOperationResult
                .INVALID_AMOUNT
        }

        if (
            PotionService.isPotion(normalizedId) &&
            !PotionService.canAddPotion(
                state,
                amount
            )
        ) {
            return InventoryOperationResult
                .POTION_CAPACITY_FULL
        }

        addToCollection(
            collection = state.runItems,
            itemId = normalizedId,
            amount = amount
        )

        return InventoryOperationResult.SUCCESS
    }

    fun removeRunItem(
        state: GameState,
        itemId: String,
        amount: Int
    ): InventoryOperationResult {
        return removeFromCollection(
            collection = state.runItems,
            itemId = itemId,
            amount = amount
        )
    }

    fun runItemCount(
        state: GameState,
        itemId: String
    ): Int {
        return countInCollection(
            state.runItems,
            itemId
        )
    }

    fun addQuestItem(
        state: GameState,
        itemId: String,
        amount: Int
    ): InventoryOperationResult {
        val normalizedId =
            itemId.trim().lowercase()

        if (
            normalizedId.isBlank() ||
            amount <= 0
        ) {
            return InventoryOperationResult
                .INVALID_AMOUNT
        }

        addToCollection(
            collection = state.questItems,
            itemId = normalizedId,
            amount = amount
        )

        return InventoryOperationResult.SUCCESS
    }

    fun consumeQuestItem(
        state: GameState,
        itemId: String,
        amount: Int
    ): InventoryOperationResult {
        return removeFromCollection(
            collection = state.questItems,
            itemId = itemId,
            amount = amount
        )
    }

    fun questItemCount(
        state: GameState,
        itemId: String
    ): Int {
        return countInCollection(
            state.questItems,
            itemId
        )
    }

    private fun addToCollection(
        collection:
        MutableList<ItemStackState>,
        itemId: String,
        amount: Int
    ) {
        val existing =
            collection.firstOrNull {
                it.itemId.equals(
                    itemId,
                    ignoreCase = true
                )
            }

        if (existing != null) {
            existing.amount += amount
            return
        }

        collection +=
            ItemStackState().apply {
                this.itemId = itemId
                this.amount = amount
            }
    }

    private fun removeFromCollection(
        collection:
        MutableList<ItemStackState>,
        itemId: String,
        amount: Int
    ): InventoryOperationResult {
        if (amount <= 0) {
            return InventoryOperationResult
                .INVALID_AMOUNT
        }

        val stack =
            collection.firstOrNull {
                it.itemId.equals(
                    itemId,
                    ignoreCase = true
                )
            } ?: return InventoryOperationResult
                .NOT_FOUND

        if (stack.amount < amount) {
            return InventoryOperationResult
                .INVALID_AMOUNT
        }

        stack.amount -= amount

        if (stack.amount <= 0) {
            collection.remove(stack)
        }

        return InventoryOperationResult.SUCCESS
    }

    private fun countInCollection(
        collection:
        List<ItemStackState>,
        itemId: String
    ): Int {
        return collection
            .filter {
                it.itemId.equals(
                    itemId,
                    ignoreCase = true
                )
            }
            .sumOf {
                it.amount.coerceAtLeast(0)
            }
    }
}
