package com.example.valhalla.quest

import com.example.valhalla.data.GameState
import com.example.valhalla.data.QuestStates
import com.example.valhalla.data.definition.QuestDefinition
import com.example.valhalla.perk.PerkService

object QuestFormatting {

    fun stateDisplayName(
        questState: String
    ): String {
        return when (
            questState.uppercase()
        ) {
            QuestStates.LOCKED ->
                "Locked"

            QuestStates.ONGOING ->
                "Ongoing"

            QuestStates.FULFILLED ->
                "Ready to Report"

            QuestStates.COMPLETED ->
                "Completed"

            else ->
                questState
        }
    }

    fun requirementText(
        quest: QuestDefinition
    ): String {
        return when (
            quest.requirementType.uppercase()
        ) {
            "DEFEAT_ENEMIES_LIFETIME" ->
                "Defeat ${quest.requirementAmount} enemies after accepting this quest"

            "CLEAR_FLOORS_LIFETIME" ->
                "Clear ${quest.requirementAmount} floors after accepting this quest"

            "OPEN_CHESTS_LIFETIME" ->
                "Open ${quest.requirementAmount} chests after accepting this quest"

            "FIND_MODI" ->
                "Find Modi on Dungeon Floor 6 or later"

            "CLEAR_FLOOR" ->
                "Clear Dungeon Floor " +
                    quest.requirementAmount

            else -> {
                val readableType =
                    quest.requirementType
                        .lowercase()
                        .split('_')
                        .joinToString(" ") { word ->

                            word.replaceFirstChar {
                                it.uppercase()
                            }
                        }

                if (quest.requirementAmount > 0) {
                    "$readableType: " +
                        quest.requirementAmount
                } else {
                    readableType
                }
            }
        }
    }

    fun requirementProgressText(
        state: GameState,
        quest: QuestDefinition
    ): String {
        return when (
            quest.requirementType.uppercase()
        ) {
            "DEFEAT_ENEMIES_LIFETIME",
            "CLEAR_FLOORS_LIFETIME",
            "OPEN_CHESTS_LIFETIME" -> {
                val progress =
                    PerkService.progressForQuest(
                        state,
                        quest.id
                    )

                if (progress == null) {
                    ""
                } else {
                    "${progress.first} / ${progress.second}"
                }
            }

            "FIND_MODI" -> {
                val fulfilled =
                    QuestService.stateOf(
                        state,
                        quest.id
                    ) in setOf(
                        QuestStates.FULFILLED,
                        QuestStates.COMPLETED
                    )

                if (fulfilled) {
                    "1 / 1"
                } else {
                    "0 / 1"
                }
            }

            "CLEAR_FLOOR" -> {
                val cleared =
                    QuestService
                        .highestFloorCleared(state)

                val displayed =
                    cleared.coerceAtMost(
                        quest.requirementAmount
                    )

                "$displayed / ${quest.requirementAmount}"
            }

            else -> ""
        }
    }

    fun rewardText(
        quest: QuestDefinition
    ): String {
        val rewards =
            mutableListOf<String>()

        if (quest.rewardSoulPoints > 0) {
            rewards +=
                "${quest.rewardSoulPoints} Soul Points"
        }

        return if (rewards.isEmpty()) {
            "No reward"
        } else {
            rewards.joinToString()
        }
    }

    fun questGiverName(
        quest: QuestDefinition
    ): String {
        return quest.questGiver
            .split('_')
            .joinToString(" ") { word ->
                word.replaceFirstChar {
                    it.uppercase()
                }
            }
    }
}
