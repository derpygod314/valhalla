package com.example.valhalla.ui

import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Skin

object Dialogs {

    /**
     * Confirmation dialog where cancelling performs no action.
     */
    fun confirm(
        stage: Stage,
        skin: Skin,
        title: String,
        message: String,
        confirmText: String = "Confirm",
        cancelText: String = "Cancel",
        onConfirmed: () -> Unit
    ) {
        showConfirmation(
            stage = stage,
            skin = skin,
            title = title,
            message = message,
            confirmText = confirmText,
            cancelText = cancelText,
            onConfirmed = onConfirmed,
            onCancelled = {}
        )
    }

    /**
     * Confirmation dialog with explicit confirm and cancel
     * callbacks.
     */
    fun confirm(
        stage: Stage,
        skin: Skin,
        title: String,
        message: String,
        confirmText: String = "Confirm",
        cancelText: String = "Cancel",
        onConfirmed: () -> Unit,
        onCancelled: () -> Unit
    ) {
        showConfirmation(
            stage = stage,
            skin = skin,
            title = title,
            message = message,
            confirmText = confirmText,
            cancelText = cancelText,
            onConfirmed = onConfirmed,
            onCancelled = onCancelled
        )
    }

    private fun showConfirmation(
        stage: Stage,
        skin: Skin,
        title: String,
        message: String,
        confirmText: String,
        cancelText: String,
        onConfirmed: () -> Unit,
        onCancelled: () -> Unit
    ) {
        var resultHandled = false

        val dialog = object : Dialog(
            title,
            skin
        ) {
            override fun result(
                result: Any?
            ) {
                if (resultHandled) {
                    return
                }

                resultHandled = true

                if (result == true) {
                    onConfirmed()
                } else {
                    onCancelled()
                }
            }
        }.apply {
            text(message)

            button(cancelText, false)
            button(confirmText, true)

            isModal = true
            isMovable = false
            isResizable = false

            contentTable.pad(28f)
            buttonTable.pad(18f)
        }

        /*
         * Call show outside apply. Inside a Dialog scope, "stage"
         * can resolve to Dialog.stage, which is null before show.
         */
        dialog.show(stage)
    }

    fun message(
        stage: Stage,
        skin: Skin,
        title: String,
        message: String
    ) {
        val dialog = Dialog(
            title,
            skin
        ).apply {
            text(message)
            button("OK")

            isModal = true
            isMovable = false
            isResizable = false

            contentTable.pad(28f)
            buttonTable.pad(18f)
        }

        dialog.show(stage)
    }
}
