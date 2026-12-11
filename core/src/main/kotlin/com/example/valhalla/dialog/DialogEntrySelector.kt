package com.example.valhalla.dialog

object DialogEntrySelector {

    fun select(
        file: DialogFileDefinition,
        evaluator:
        DialogConditionEvaluator
    ): DialogEntryPointDefinition {
        return file.entryPoints
            .sortedByDescending {
                it.priority
            }
            .firstOrNull { entry ->
                evaluator.allPass(
                    entry.conditions
                )
            }
            ?: error(
                "Dialog owner '${file.ownerId}' has no " +
                    "valid entry point."
            )
    }
}
