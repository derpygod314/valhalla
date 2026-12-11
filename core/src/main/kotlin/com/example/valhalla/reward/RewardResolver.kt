package com.example.valhalla.reward

import com.example.valhalla.data.GameState
import com.example.valhalla.data.definition.RewardCatalog
import com.example.valhalla.data.definition.RewardChoiceDefinition
import com.example.valhalla.run.RunStateService
import kotlin.random.Random
import com.example.valhalla.battle.RuneIds
import com.example.valhalla.battle.PotionService
import com.example.valhalla.inventory.InventoryService
import com.example.valhalla.inventory.WeaponService
import com.example.valhalla.inventory.InventoryOperationResult

class RewardResolver(
    private val catalog: RewardCatalog,
    private val random: Random = Random.Default
) {
    private val runeIds = RuneIds.ALL.toList()
    private val potionIds = listOf(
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

    private val weaponTypes = listOf(
        "sword",
        "lance",
        "bow",
        "staff"
    )

    fun grant(
        rank: Int,
        state: GameState
    ): RewardResult {
        val definition =
            catalog.ranks.firstOrNull {
                it.rank == rank
            } ?: error(
                "Reward rank $rank is not defined."
            )

        val choice =
            chooseWeighted(definition.choices)

        val granted = mutableListOf<GrantedReward>()

        choice.rewards.forEach { entry ->
            when (entry.type.uppercase()) {
                "ITEM" -> {
                    val result =
                        InventoryService.addRunItem(
                            state = state,
                            itemId = entry.id,
                            amount = entry.amount
                        )

                    if (
                        result ==
                        InventoryOperationResult.SUCCESS
                    ) {
                        granted += GrantedReward.Item(
                            itemId = entry.id,
                            amount = entry.amount
                        )
                    }
                }

                "RANDOM_POTION" -> {
                    repeat(
                        entry.amount.coerceAtLeast(1)
                    ) {
                        val potionId = potionIds.random(random)

                        val result =
                            InventoryService.addRunItem(state, potionId, 1)

                        if (result == InventoryOperationResult.SUCCESS
                        ) {
                            granted += GrantedReward.Item(potionId, 1)
                        }
                    }
                }


                "RANDOM_WEAPON" -> {
                    repeat(
                        entry.amount.coerceAtLeast(1)
                    ) {
                        val weaponType =
                            weaponTypes.random(random)

                        val level =
                            entry.randomWeaponLevel
                                .coerceIn(
                                    1,
                                    WeaponService.MAX_WEAPON_LEVEL
                                )

                        val weapon =
                            WeaponService.addWeapon(
                                state = state,
                                type = weaponType,
                                level = level
                            )

                        if (weapon != null) {
                            granted += GrantedReward.Weapon(
                                type = weapon.type,
                                level = weapon.level
                            )
                        }
                    }
                }

                "RANDOM_RUNE" -> {
                    repeat(entry.amount.coerceAtLeast(1)) {
                        val runeId =
                            runeIds.random(random)

                        val added =
                            RunStateService.addRune(
                                state = state,
                                runeId = runeId
                            )

                        if (added) {
                            granted += GrantedReward.Item(
                                itemId = runeId,
                                amount = 1
                            )
                        }
                    }
                }

                else -> error(
                    "Unsupported reward entry type: " +
                        entry.type
                )
            }
        }

        return RewardResult(
            rank = rank,
            rewards = granted
        )
    }

    private fun chooseWeighted(
        choices: List<RewardChoiceDefinition>
    ): RewardChoiceDefinition {
        require(choices.isNotEmpty()) {
            "Reward rank contains no choices."
        }

        val totalWeight = choices.sumOf {
            it.weight.coerceAtLeast(0)
        }

        if (totalWeight <= 0) {
            return choices.random(random)
        }

        var roll = random.nextInt(totalWeight)

        for (choice in choices) {
            roll -= choice.weight.coerceAtLeast(0)

            if (roll < 0) {
                return choice
            }
        }

        return choices.last()
    }
}
