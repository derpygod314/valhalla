package com.example.valhalla.dialog

import com.example.valhalla.data.GameState


interface DialogRuntimeHost {

    val dialogGameState: GameState

    fun questState(
        questId: String
    ): String {
        return "LOCKED"
    }

    fun flagValue(
        flagId: String
    ): String? {
        return null
    }

    fun executeDialogActions(
        actions: List<DialogActionDefinition>,
        onComplete: () -> Unit
    ) {
        onComplete()
    }

    fun resolveDialogVariable(
        variableName: String
    ): String? {
        return null
    }
}
