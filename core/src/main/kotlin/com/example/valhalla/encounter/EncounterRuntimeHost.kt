package com.example.valhalla.encounter

import com.example.valhalla.data.GameState
import com.example.valhalla.data.definition.ScriptActionDefinition
import com.example.valhalla.data.definition.ScriptConditionDefinition

interface EncounterRuntimeHost {

    val encounterGameState: GameState

    fun evaluateEncounterCondition(
        condition: ScriptConditionDefinition
    ): Boolean {
        return true
    }

    /**
     * Executes one scripted action.
     *
     * onComplete must be called after dialogs, inventory screens,
     * or other asynchronous actions finish.
     */
    fun executeEncounterAction(
        stepId: String,
        actionIndex: Int,
        action: ScriptActionDefinition,
        onComplete: () -> Unit
    )
}
