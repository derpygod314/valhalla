package com.example.valhalla.encounter

import com.badlogic.gdx.Gdx
import com.example.valhalla.data.definition.EncounterScriptDefinition
import com.example.valhalla.data.definition.EncounterStepDefinition

class EncounterDirector(
    private val script:
    EncounterScriptDefinition,
    private val host:
    EncounterRuntimeHost,
    private val stateStepGetter: () -> String,
    private val stateStepSetter: (String) -> Unit,
    private val completedActionIds:
    MutableList<String>
) {

    private val stepsById =
        script.steps.associateBy {
            it.id
        }

    private var busy = false
    private var finished = false

    val currentStepId: String
        get() = stateStepGetter()

    fun start() {
        if (
            busy ||
            finished ||
            script.steps.isEmpty()
        ) {
            return
        }

        if (currentStepId.isBlank()) {
            stateStepSetter(
                script.steps.first().id
            )
        }

        /*
         * MAP_ENTERED is the normal first trigger.
         */
        signal(
            EncounterEvent(
                type =
                    EncounterTriggerTypes
                        .MAP_ENTERED
            )
        )
    }

    fun signal(
        event: EncounterEvent
    ): Boolean {
        if (busy || finished) {
            return false
        }

        val step =
            stepsById[currentStepId]
                ?: return false

        if (!eventMatches(step, event)) {
            return false
        }

        if (
            !step.conditions.all {
                host.evaluateEncounterCondition(it)
            }
        ) {
            return false
        }

        busy = true

        executeActionAt(
            step = step,
            actionIndex = 0
        )

        return true
    }

    fun isBusy(): Boolean {
        return busy
    }

    fun isFinished(): Boolean {
        return finished
    }

    private fun executeActionAt(
        step: EncounterStepDefinition,
        actionIndex: Int
    ) {
        if (actionIndex >= step.actions.size) {
            finishStep(step)
            return
        }

        val action =
            step.actions[actionIndex]

        val actionId =
            buildString {
                append(step.id)
                append(":")
                append(actionIndex)
                append(":")
                append(action.type)
            }

        if (
            actionId in completedActionIds
        ) {
            executeActionAt(
                step,
                actionIndex + 1
            )

            return
        }

        host.executeEncounterAction(
            stepId = step.id,
            actionIndex = actionIndex,
            action = action,
            onComplete = {
                /*
                 * Record only after successful completion. This
                 * prevents interrupted dialogs or inventory pages
                 * from being treated as completed.
                 */
                if (
                    actionId !in
                    completedActionIds
                ) {
                    completedActionIds +=
                        actionId
                }

                executeActionAt(
                    step,
                    actionIndex + 1
                )
            }
        )
    }

    private fun finishStep(
        step: EncounterStepDefinition
    ) {
        busy = false

        if (step.nextStepId.isBlank()) {
            finished = true
            stateStepSetter("")
            return
        }

        stateStepSetter(
            step.nextStepId
        )

        Gdx.app.log(
            "Encounter",
            "Script '${script.id}' advanced: " +
                "${step.id} -> ${step.nextStepId}"
        )
    }

    private fun eventMatches(
        step: EncounterStepDefinition,
        event: EncounterEvent
    ): Boolean {
        if (
            !step.trigger.equals(
                event.type,
                ignoreCase = true
            )
        ) {
            return false
        }

        if (
            step.triggerId.isNotBlank() &&
            !step.triggerId.equals(
                event.id,
                ignoreCase = true
            )
        ) {
            return false
        }

        if (
            step.triggerAmount > 0 &&
            event.amount <
            step.triggerAmount
        ) {
            return false
        }

        return true
    }
}
