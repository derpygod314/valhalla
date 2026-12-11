package com.example.valhalla.inventory

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.data.GameState

class WeaponDestroyerDialog(
    private val hostStage: Stage,
    private val skin: Skin,
    private val state: GameState,
    private val inBattle: Boolean,
    private val onWeaponDevoured:
        (WeaponDevourOutcome) -> Unit,
    private val onClosed: () -> Unit
) {

    private var transactionCompleted =
        false

    private var closeNotified =
        false

    private val dialog =
        object : Dialog(
            "WeaponDestroyer9000",
            skin
        ) {
            override fun hide() {
                super.hide()
                notifyClosed()
            }
        }

    init {
        build()
        dialog.show(hostStage)
    }

    private fun build() {
        dialog.isModal = true
        dialog.isMovable = false
        dialog.isResizable = false

        val content = Table().apply {
            top()
            left()
            pad(16f)
        }

        content.add(
            Label(
                "Choose a weapon to be devoured.\n" +
                    "You will receive Soul Points equal " +
                    "to its level.",
                skin
            ).apply {
                setWrap(true)
                setFontScale(1.1f)
            }
        ).width(680f)
            .left()
            .padBottom(18f)

        content.row()

        if (state.runWeapons.size <= 1) {
            content.add(
                Label(
                    "You cannot sacrifice your only weapon.",
                    skin
                ).apply {
                    setFontScale(1.1f)
                }
            ).pad(30f)
                .left()
        } else {
            state.runWeapons.forEach { weapon ->
                val equipped =
                    weapon.instanceId ==
                        state.equippedWeaponInstanceId

                val buttonText = buildString {
                    append(
                        InventoryFormatting
                            .weaponName(weapon)
                    )

                    if (equipped) {
                        append(" [Equipped]")
                    }

                    append("\nGain ")
                    append(weapon.level)
                    append(" SP")
                }

                val button = TextButton(
                    buttonText,
                    skin
                ).apply {
                    label.setFontScale(1f)
                    label.setWrap(true)
                }

                button.addListener(
                    object : ChangeListener() {
                        override fun changed(
                            event: ChangeEvent?,
                            actor: Actor?
                        ) {
                            confirmWeapon(
                                weapon.instanceId
                            )
                        }
                    }
                )

                content.add(button)
                    .width(650f)
                    .height(80f)
                    .padBottom(10f)

                content.row()
            }
        }

        val scroll = ScrollPane(
            content,
            skin
        ).apply {
            setFadeScrollBars(false)
            setScrollingDisabled(
                true,
                false
            )
        }

        dialog.contentTable.add(scroll)
            .width(730f)
            .height(420f)

        dialog.button(
            "Leave",
            false
        )
    }

    private fun confirmWeapon(
        instanceId: String
    ) {
        val weapon =
            WeaponService.findWeapon(
                state,
                instanceId
            ) ?: return

        val name =
            InventoryFormatting.weaponName(
                weapon
            )


        val confirmDialog =
            object : Dialog(
                "Confirm Sacrifice",
                skin
            ) {
                override fun result(
                    result: Any?
                ) {
                    if (result == true) {
                        performDevour(
                            instanceId
                        )
                    }
                }
            }.apply {
                text(
                    "Allow WeaponDestroyer9000 to devour " +
                        "$name?\n\n" +
                        "You will gain ${weapon.level} SP."
                )

                button("Cancel", false)
                button("Devour", true)

                isModal = true
                isMovable = false
            }

        confirmDialog.show(hostStage)

        confirmDialog.show(hostStage)
    }

    private fun performDevour(
        instanceId: String
    ) {
        val outcome =
            WeaponService.devourWeapon(
                state = state,
                instanceId = instanceId,
                inBattle = inBattle
            )

        if (
            outcome.result ==
            WeaponDevourResult.SUCCESS
        ) {
            transactionCompleted = true

            onWeaponDevoured(outcome)

            val successDialog =
                object : Dialog(
                    "Weapon Devoured",
                    skin
                ) {
                    override fun result(
                        result: Any?
                    ) {
                        dialog.hide()
                    }
                }.apply {
                    text(
                        "${outcome.devouredWeaponName} was devoured.\n\n" +
                            "Gained ${outcome.soulPointsGained} SP."
                    )

                    button("Continue")
                    isModal = true
                    isMovable = false
                }

            successDialog.show(hostStage)

            successDialog.show(hostStage)
            return
        }

        val message = when (outcome.result) {
            WeaponDevourResult.SUCCESS ->
                "Weapon devoured."

            WeaponDevourResult.WEAPON_NOT_FOUND ->
                "The selected weapon no longer exists."

            WeaponDevourResult
                .CANNOT_DEVOUR_LAST_WEAPON ->
                "You cannot sacrifice your only weapon."

            WeaponDevourResult
                .CANNOT_USE_DURING_BATTLE ->
                "This service cannot be used during battle."
        }

        val failureDialog = Dialog(
            "Cannot Devour Weapon",
            skin
        ).apply {
            text(message)
            button("Close")
            isModal = true
        }

        failureDialog.show(hostStage)
    }

    private fun notifyClosed() {
        if (closeNotified) {
            return
        }

        closeNotified = true
        onClosed()
    }
}
