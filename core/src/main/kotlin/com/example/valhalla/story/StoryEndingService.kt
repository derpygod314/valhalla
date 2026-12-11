package com.example.valhalla.story

import com.example.valhalla.data.GameState
import com.example.valhalla.data.QuestStates
import com.example.valhalla.quest.QuestService

object StoryEndingService {

    private val odinQuestIds = listOf(
        "main_quest_1",
        "main_quest_2",
        "main_quest_3"
    )

    fun updateEndingUnlock(
        state: GameState
    ): Boolean {
        if (state.storyEndingUnlocked) {
            return false
        }

        val allCompleted =
            odinQuestIds.all { questId ->
                QuestService.stateOf(
                    state,
                    questId
                ) == QuestStates.COMPLETED
            }

        if (!allCompleted) {
            return false
        }

        state.storyEndingUnlocked = true
        return true
    }

    fun onRunFinished(
        state: GameState
    ): Boolean {
        updateEndingUnlock(state)

        if (
            !state.storyEndingUnlocked ||
            state.odinChallengeUnlocked
        ) {
            return false
        }

        state.odinChallengeUnlocked = true
        return true
    }

    fun recordOdinVictory(
        state: GameState
    ) {
        state.storyEndingUnlocked = true
        state.odinChallengeUnlocked = true
        state.endingOdinDefeated = true
        state.floorRestartUnlocked = true
    }

    fun shouldReplaceHallOdin(
        state: GameState
    ): Boolean {
        return state.odinChallengeUnlocked
    }
}
