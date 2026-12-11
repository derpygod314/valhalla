package com.example.valhalla.run

import com.example.valhalla.data.DefeatSummary
import com.example.valhalla.data.GameState
import com.example.valhalla.data.ItemStackState
import com.example.valhalla.data.WeaponState
import com.example.valhalla.world.EntityTier
import com.example.valhalla.battle.RuneIds
import com.example.valhalla.inventory.InventoryService
import com.example.valhalla.inventory.WeaponService
import com.example.valhalla.perk.PerkService

object RunStateService {

    fun startRun(
        state: GameState,
        startingWeaponType: String
    ) {
        clearRunProgress(
            state = state,
            clearSelectedPerk = false
        )

        state.terrainNegationRingActive = false
        state.floorRestartUsedThisRun = false

        state.runActive = true
        state.runHighestFloorReached = 1

        WeaponService
            .replaceInventoryWithStartingWeapon(
                state = state,
                type = startingWeaponType
            )
    }

    fun recordEnemyDefeat(
        state: GameState,
        tier: EntityTier
    ) {
        when (tier) {
            EntityTier.NORMAL ->
                state.runNormalEnemiesDefeated++

            EntityTier.ELITE ->
                state.runEliteEnemiesDefeated++

            EntityTier.BOSS ->
                state.runBossesDefeated++

            EntityTier.SPECIAL ->
                Unit
        }
    }

    fun recordDamageDealt(
        state: GameState,
        amount: Int
    ) {
        state.runTotalDamageDealt +=
            amount.coerceAtLeast(0).toLong()
    }

    fun recordDamageReceived(
        state: GameState,
        amount: Int
    ) {
        state.runTotalDamageReceived +=
            amount.coerceAtLeast(0).toLong()
    }

    fun recordChestOpened(
        state: GameState
    ) {
        state.runChestsOpened++
    }

    fun recordFloorCleared(
        state: GameState,
        floor: Int
    ) {
        state.runFloorsCleared++
    }

    fun addItem(
        state: GameState,
        itemId: String,
        amount: Int
    ) {
        InventoryService.addRunItem(
            state = state,
            itemId = itemId,
            amount = amount
        )
    }

    fun addWeapon(
        state: GameState,
        type: String,
        level: Int
    ) {
        WeaponService.addWeapon(
            state = state,
            type = type,
            level = level
        )
    }

    fun soulPointReward(
        state: GameState
    ): Int {
        val floorReward =
            state.runFloorsCleared * 5

        val normalReward =
            state.runNormalEnemiesDefeated

        val eliteReward =
            state.runEliteEnemiesDefeated * 3

        val bossReward =
            state.runBossesDefeated * 5

        val baseReward =
            floorReward +
                normalReward +
                eliteReward +
                bossReward

        return PerkService.applySoulPointBonus(
            state = state,
            baseReward = baseReward
        )
    }

    fun createDefeatSummary(
        state: GameState
    ): DefeatSummary {
        return DefeatSummary(
            floorsCleared =
                state.runFloorsCleared,

            highestFloorReached =
                state.runHighestFloorReached,

            normalEnemiesDefeated =
                state.runNormalEnemiesDefeated,

            eliteEnemiesDefeated =
                state.runEliteEnemiesDefeated,

            bossesDefeated =
                state.runBossesDefeated,

            chestsOpened =
                state.runChestsOpened,

            totalDamageDealt =
                state.runTotalDamageDealt,

            totalDamageReceived =
                state.runTotalDamageReceived,

            timeSpentSeconds =
                state.runTimeSeconds,

            soulPointsEarned =
                soulPointReward(state)
        )
    }

    /**
     * Ends a run, grants permanent SP, and removes all temporary
     * run inventory.
     */
    fun finishRun(
        state: GameState
    ): DefeatSummary {
        val summary =
            createDefeatSummary(state)

        state.soulPoints +=
            summary.soulPointsEarned

        clearRunProgress(state)

        state.runActive = false
        state.floorRestartUsedThisRun = false
        return summary
    }

    fun clearRunProgress(
        state: GameState,
        clearSelectedPerk: Boolean = true
    ) {
        state.terrainNegationRingActive =
            false
        state.runFloorsCleared = 0
        state.runHighestFloorReached = 0

        state.runNormalEnemiesDefeated = 0
        state.runEliteEnemiesDefeated = 0
        state.runBossesDefeated = 0

        state.runChestsOpened = 0

        state.runTotalDamageDealt = 0L
        state.runTotalDamageReceived = 0L

        state.runTimeSeconds = 0L

        state.runItems.clear()
        state.runWeapons.clear()
        state.runRunes.clear()

        state.equippedWeaponInstanceId = ""
        if (clearSelectedPerk) {
            state.selectedRunPerkId = ""
            state.selectedRunPerkTier = 0
        }
    }

    fun addRune(
        state: GameState,
        runeId: String
    ): Boolean {
        val normalized = runeId.lowercase()

        if (normalized !in RuneIds.ALL) {
            return false
        }

        /*
         * Duplicate runes have no effect and are not stored twice.
         */
        if (normalized in state.runRunes) {
            return false
        }

        state.runRunes += normalized
        return true
    }
}
