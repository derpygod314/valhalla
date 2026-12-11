package com.example.valhalla.screen

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.utils.Align
import com.example.valhalla.ValhallaGame
import com.example.valhalla.data.GameState
import com.example.valhalla.perk.PerkService
import com.example.valhalla.ui.UiSkinNames

class PerkSelectionScreen(
    game: ValhallaGame,
    private val state: GameState,
    private val onSelected:
        (String?) -> Unit,
    private val onCancel: () -> Unit
) : BaseScreen(game) {

    init {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )
            pad(30f)
        }

        val title = Label(
            "CHOOSE A BLESSING",
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(1.7f)
        }

        val explanation = Label(
            "Choose one blessing for this run. " +
                "The choice lasts until the run ends.",
            skin
        ).apply {
            setWrap(true)
            setAlignment(Align.center)
            setFontScale(1.1f)
        }

        val choices = Table()

        val perkIds =
            PerkService.unlockedPerks(
                state
            )

        perkIds.forEachIndexed { index, perkId ->
            addPerkChoice(
                choices,
                perkId
            )

            if ((index + 1) % 2 == 0) {
                choices.row()
            }
        }
        val noBlessing = TextButton(
            "No Blessing",
            skin
        )

        noBlessing.addListener(
            clickListener {
                onSelected(null)
            }
        )

        val cancel = TextButton(
            "Cancel",
            skin
        )

        cancel.addListener(
            clickListener {
                onCancel()
            }
        )

        root.add(title)
            .padBottom(15f)

        root.row()

        root.add(explanation)
            .width(900f)
            .padBottom(25f)

        root.row()

        root.add(choices)
            .growX()
            .padBottom(15f)

        root.row()

        val controls = Table()

        controls.add(noBlessing)
            .width(260f)
            .height(64f)
            .padRight(16f)

        controls.add(cancel)
            .width(200f)
            .height(64f)

        root.add(controls)

        stage.addActor(root)
    }

    private fun addPerkChoice(
        table: Table,
        perkId: String
    ) {
        val tier =
            PerkService.unlockedTier(
                state,
                perkId
            )

        val button = TextButton(
            if (tier > 0) {
                buildString {
                    append(
                        PerkService.displayName(
                            perkId
                        )
                    )
                    append("\nTier ")
                    append(tier)
                    append("\n")
                    append(
                        PerkService.description(
                            perkId,
                            tier
                        )
                    )
                }
            } else {
                buildString {
                    append(
                        PerkService.displayName(
                            perkId
                        )
                    )
                    append("\n[Locked]")
                }
            },
            game.uiFactory.skin
        ).apply {
            label.setWrap(true)
            label.setFontScale(1.5f)
            isDisabled = tier <= 0
        }

        button.addListener(
            clickListener {
                onSelected(perkId)
            }
        )

        table.add(button)
            .width(350f)
            .height(190f)
            .pad(1f)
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
