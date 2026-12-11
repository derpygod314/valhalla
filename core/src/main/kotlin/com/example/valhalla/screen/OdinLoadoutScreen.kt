package com.example.valhalla.screen

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.utils.Align
import com.example.valhalla.ValhallaGame
import com.example.valhalla.inventory.WeaponService
import com.example.valhalla.ui.UiSkinNames

class OdinLoadoutScreen(
    game: ValhallaGame,
    private val onSelected:
        (String) -> Unit,
    private val onCancel: () -> Unit
) : BaseScreen(game) {

    private var selectedWeaponType:
        String? = null

    private lateinit var selectionLabel:
        Label

    private lateinit var confirmButton:
        TextButton

    init {
        buildUi()
    }

    private fun buildUi() {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)

            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )

            pad(35f)
        }

        val title = Label(
            "ODIN CHALLENGE LOADOUT",
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(1.7f)
        }

        val explanation = Label(
            "Choose one maximum-level weapon.\n" +
                "You will also receive three random Potions " +
                "for this challenge.",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setWrap(true)
            setAlignment(Align.center)
            setFontScale(1.15f)
        }

        val weaponChoices = Table()

        WeaponService.validWeaponTypes
            .sorted()
            .forEach { weaponType ->
                val button = TextButton(
                    buildString {
                        append(
                            weaponType.replaceFirstChar {
                                it.uppercase()
                            }
                        )

                        append("\nLv.")
                        append(
                            WeaponService.MAX_WEAPON_LEVEL
                        )
                        append(" (max lv)")
                    },
                    skin,
                    UiSkinNames.ButtonStyle.DEFAULT
                ).apply {
                    label.setWrap(true)
                    label.setFontScale(1.05f)
                }

                button.addListener(
                    clickListener {
                        selectedWeaponType =
                            weaponType

                        selectionLabel.setText(
                            "Selected: ${
                                weaponType.replaceFirstChar {
                                    it.uppercase()
                                }
                            } Lv.15"
                        )

                        confirmButton.isDisabled = false
                    }
                )

                weaponChoices.add(button)
                    .width(245f)
                    .height(125f)
                    .pad(10f)
            }

        selectionLabel = Label(
            "Select a weapon.",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.15f)
            setAlignment(Align.center)
        }

        confirmButton = TextButton(
            "Begin Challenge",
            skin,
            UiSkinNames.ButtonStyle.DANGER
        ).apply {
            isDisabled = true
        }

        confirmButton.addListener(
            clickListener {
                val type =
                    selectedWeaponType
                        ?: return@clickListener

                onSelected(type)
            }
        )

        val cancelButton = TextButton(
            "Cancel",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        cancelButton.addListener(
            clickListener {
                onCancel()
            }
        )

        val controls = Table()

        controls.add(confirmButton)
            .width(300f)
            .height(68f)
            .padRight(18f)

        controls.add(cancelButton)
            .width(200f)
            .height(68f)

        root.add(title)
            .padBottom(18f)

        root.row()

        root.add(explanation)
            .width(900f)
            .padBottom(24f)

        root.row()

        root.add(weaponChoices)
            .padBottom(20f)

        root.row()

        root.add(selectionLabel)
            .padBottom(20f)

        root.row()

        root.add(controls)

        stage.addActor(root)
    }

    private fun clickListener(
        action: () -> Unit
    ): ChangeListener {
        return object : ChangeListener() {
            override fun changed(
                event: ChangeEvent?,
                actor: Actor?
            ) {
                action()
            }
        }
    }
}
