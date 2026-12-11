package com.example.valhalla.quest

import com.example.valhalla.data.DialogFlagState
import com.example.valhalla.data.GameState
import com.example.valhalla.data.QuestProgressState
import com.example.valhalla.data.QuestStates
import com.example.valhalla.data.definition.QuestDefinition

object QuestService {
    private data class RepairedQuest(
        var state: String,
        var progressStartValue: Int
    )

    val mainQuestIds = listOf(
        "main_quest_1",
        "main_quest_2",
        "main_quest_3"
    )

    fun stateOf(
        state: GameState,
        questId: String
    ): String {
        return state.quests
            .firstOrNull {
                it.questId.equals(
                    questId,
                    ignoreCase = true
                )
            }
            ?.state
            ?: QuestStates.LOCKED
    }

    fun grant(
        state: GameState,
        questId: String
    ): Boolean {
        val quest =
            ensureQuest(state, questId)

        if (
            quest.state !=
            QuestStates.LOCKED
        ) {
            return false
        }

        quest.progressStartValue = 0
        quest.state = QuestStates.ONGOING

        return true
    }

    fun fulfill(
        state: GameState,
        questId: String
    ): Boolean {
        val quest =
            ensureQuest(state, questId)

        if (
            quest.state !=
            QuestStates.ONGOING
        ) {
            return false
        }

        quest.state =
            QuestStates.FULFILLED

        return true
    }

    fun complete(
        state: GameState,
        questId: String
    ): Boolean {
        val quest =
            ensureQuest(state, questId)

        if (
            quest.state !=
            QuestStates.FULFILLED
        ) {
            return false
        }

        quest.state =
            QuestStates.COMPLETED

        return true
    }

    fun activeMagniQuestId(
        state: GameState
    ): String? {
        return listOf(
            "magni_quest_1",
            "magni_quest_2",
            "magni_quest_3"
        ).firstOrNull { questId ->
            stateOf(
                state,
                questId
            ) == QuestStates.ONGOING
        }
    }

    fun shouldSpawnModi(
        state: GameState
    ): Boolean {
        return state.location ==
            GameState.LOCATION_DUNGEON &&
            state.currentFloor >= 6 &&
            activeMagniQuestId(state) != null
    }

    fun updateAllFulfillment(
        state: GameState
    ) {
        mainQuestIds.forEach {
            updateFulfillment(state, it)
        }
    }

    fun flagValue(
        state: GameState,
        flagId: String
    ): String? {
        return state.dialogFlags
            .firstOrNull {
                it.flagId.equals(
                    flagId,
                    ignoreCase = true
                )
            }
            ?.value
    }

    fun setFlag(
        state: GameState,
        flagId: String,
        value: String
    ) {
        if (flagId.isBlank()) {
            return
        }

        val existing =
            state.dialogFlags.firstOrNull {
                it.flagId.equals(
                    flagId,
                    ignoreCase = true
                )
            }

        if (existing != null) {
            existing.value = value
        } else {
            state.dialogFlags +=
                DialogFlagState().apply {
                    this.flagId =
                        flagId.lowercase()

                    this.value = value
                }
        }
    }

    fun clearFlag(
        state: GameState,
        flagId: String
    ) {
        state.dialogFlags.removeAll {
            it.flagId.equals(
                flagId,
                ignoreCase = true
            )
        }
    }

    private fun updateFulfillment(
        state: GameState,
        questId: String
    ) {
        val requiredFloor =
            when (questId.lowercase()) {
                "main_quest_1" -> 1
                "main_quest_2" -> 2
                "main_quest_3" -> 3
                else -> return
            }

        val quest =
            ensureQuest(state, questId)

        if (
            quest.state ==
            QuestStates.ONGOING &&
            highestFloorCleared(state) >=
            requiredFloor
        ) {
            quest.state =
                QuestStates.FULFILLED
        }
    }

    private fun ensureQuest(
        state: GameState,
        questId: String
    ): QuestProgressState {
        val normalized =
            questId.lowercase()

        val existing =
            state.quests.firstOrNull {
                it.questId == normalized
            }

        if (existing != null) {
            return existing
        }

        return QuestProgressState().apply {
            this.questId = normalized
            this.state = QuestStates.LOCKED
        }.also {
            state.quests += it
        }
    }

    fun isReadyToGrant(
        state: GameState,
        quest: QuestDefinition
    ): Boolean {
        if (
            stateOf(state, quest.id) !=
            QuestStates.LOCKED
        ) {
            return false
        }

        val prerequisite =
            quest.prerequisiteQuestId

        if (prerequisite.isBlank()) {
            return true
        }

        return stateOf(
            state,
            prerequisite
        ) == QuestStates.COMPLETED
    }


    fun npcIdsWithQuestsReadyToGrant(
        state: GameState,
        questDefinitions:
        List<QuestDefinition>
    ): Set<String> {
        return questDefinitions
            .filter { quest ->
                isReadyToGrant(
                    state,
                    quest
                )
            }
            .map { quest ->
                quest.questGiver.lowercase()
            }
            .filter { npcId ->
                npcId.isNotBlank()
            }
            .toSet()
    }


    fun npcIdsWithQuestsReadyToComplete(
        state: GameState,
        questDefinitions:
        List<QuestDefinition>
    ): Set<String> {
        return questDefinitions
            .filter { quest ->
                stateOf(
                    state,
                    quest.id
                ) == QuestStates.FULFILLED
            }
            .map { quest ->
                quest.questGiver
                    .trim()
                    .lowercase()
            }
            .filter { npcId ->
                npcId.isNotBlank()
            }
            .toSet()
    }

    fun highestFloorCleared(
        state: GameState
    ): Int {
        return (
            state.highestFloorReached - 1
            ).coerceAtLeast(0)
    }

    fun progressStartValue(
        state: GameState,
        questId: String
    ): Int {
        return state.quests
            .firstOrNull {
                it.questId.equals(
                    questId,
                    ignoreCase = true
                )
            }
            ?.progressStartValue
            ?: 0
    }

    fun setProgressStartValue(
        state: GameState,
        questId: String,
        value: Int
    ) {
        val quest =
            ensureQuest(
                state,
                questId
            )

        quest.progressStartValue =
            value.coerceAtLeast(0)
    }
}
