package com.example.valhalla.dialog

import com.example.valhalla.battle.PotionService
import com.example.valhalla.inventory.InventoryService
import com.example.valhalla.inventory.WeaponService

class DialogConditionEvaluator(
    private val host: DialogRuntimeHost
) {

    private val state
        get() = host.dialogGameState

    fun allPass(
        conditions: List<DialogConditionDefinition>
    ): Boolean {
        return conditions.all {
            evaluate(it)
        }
    }

    fun evaluate(
        condition: DialogConditionDefinition
    ): Boolean {
        val type =
            condition.type.uppercase()

        if (type == DialogConditionTypes.ALWAYS) {
            return true
        }

        val actual = actualValue(
            condition
        ) ?: return false

        return compare(
            actual = actual,
            expected = condition.value,
            operator =
                condition.operator.uppercase()
        )
    }

    private fun actualValue(
        condition: DialogConditionDefinition
    ): String? {
        return when (
            condition.type.uppercase()
        ) {
            DialogConditionTypes.FLAG -> {
                host.flagValue(
                    condition.id
                ) ?: "false"
            }

            DialogConditionTypes.SAEHRIMNIR_CAN_HELP -> {
                (
                    state.playerHealth <
                        state.playerMaxHealth ||
                        PotionService.totalPotionCount(
                            state
                        ) <
                        state.potionCapacity
                    ).toString()
            }

            DialogConditionTypes.QUEST_STATE ->
                host.questState(
                    condition.id
                )

            DialogConditionTypes.SOUL_POINTS ->
                state.soulPoints.toString()

            DialogConditionTypes.CURRENT_FLOOR ->
                state.currentFloor.toString()

            DialogConditionTypes.HIGHEST_FLOOR ->
                state.highestFloorReached
                    .toString()

            DialogConditionTypes.RUN_ACTIVE ->
                state.runActive.toString()

            DialogConditionTypes.LOCATION ->
                state.location

            DialogConditionTypes.HAS_ITEM -> {
                val requiredAmount =
                    condition.value
                        .toIntOrNull()
                        ?.coerceAtLeast(1)
                        ?: 1

                (
                    InventoryService.runItemCount(
                        state,
                        condition.id
                    ) >= requiredAmount
                    ).toString()
            }

            DialogConditionTypes.HAS_QUEST_ITEM -> {
                val requiredAmount =
                    condition.value
                        .toIntOrNull()
                        ?.coerceAtLeast(1)
                        ?: 1

                (
                    InventoryService.questItemCount(
                        state,
                        condition.id
                    ) >= requiredAmount
                    ).toString()
            }

            DialogConditionTypes.HAS_RUNE ->
                state.runRunes.any {
                    it.equals(
                        condition.id,
                        ignoreCase = true
                    )
                }.toString()

            DialogConditionTypes
                .EQUIPPED_WEAPON_TYPE -> {
                WeaponService
                    .equippedWeapon(state)
                    ?.type
                    ?: state.equippedWeaponType
            }

            DialogConditionTypes
                .EQUIPPED_WEAPON_BELOW_LEVEL -> {
                WeaponService
                    .equippedWeapon(state)
                    ?.level
                    ?.toString()
                    ?: state.equippedWeaponLevel
                        .toString()
            }

            DialogConditionTypes
                .PROLOGUE_COMPLETED ->
                state.prologueCompleted.toString()

            else -> null
        }
    }

    private fun compare(
        actual: String,
        expected: String,
        operator: String
    ): Boolean {
        val actualNumber =
            actual.toDoubleOrNull()

        val expectedNumber =
            expected.toDoubleOrNull()

        return when (operator) {
            DialogOperators.EQUALS ->
                equalsValue(
                    actual,
                    expected
                )

            DialogOperators.NOT_EQUALS ->
                !equalsValue(
                    actual,
                    expected
                )

            DialogOperators.GREATER_THAN ->
                compareNumbers(
                    actualNumber,
                    expectedNumber
                ) { first, second ->
                    first > second
                }

            DialogOperators.GREATER_OR_EQUAL ->
                compareNumbers(
                    actualNumber,
                    expectedNumber
                ) { first, second ->
                    first >= second
                }

            DialogOperators.LESS_THAN ->
                compareNumbers(
                    actualNumber,
                    expectedNumber
                ) { first, second ->
                    first < second
                }

            DialogOperators.LESS_OR_EQUAL ->
                compareNumbers(
                    actualNumber,
                    expectedNumber
                ) { first, second ->
                    first <= second
                }

            DialogOperators.CONTAINS ->
                actual.contains(
                    expected,
                    ignoreCase = true
                )

            DialogOperators.NOT_CONTAINS ->
                !actual.contains(
                    expected,
                    ignoreCase = true
                )

            else -> false
        }
    }

    private fun equalsValue(
        actual: String,
        expected: String
    ): Boolean {
        val actualBoolean =
            actual.toBooleanStrictOrNull()

        val expectedBoolean =
            expected.toBooleanStrictOrNull()

        if (
            actualBoolean != null &&
            expectedBoolean != null
        ) {
            return actualBoolean ==
                expectedBoolean
        }

        val actualNumber =
            actual.toDoubleOrNull()

        val expectedNumber =
            expected.toDoubleOrNull()

        if (
            actualNumber != null &&
            expectedNumber != null
        ) {
            return actualNumber ==
                expectedNumber
        }

        return actual.equals(
            expected,
            ignoreCase = true
        )
    }

    private fun compareNumbers(
        first: Double?,
        second: Double?,
        comparison:
            (Double, Double) -> Boolean
    ): Boolean {
        if (
            first == null ||
            second == null
        ) {
            return false
        }

        return comparison(
            first,
            second
        )
    }
}
