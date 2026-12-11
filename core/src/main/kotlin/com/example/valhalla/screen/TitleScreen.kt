package com.example.valhalla.screen

import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.ValhallaGame
import com.example.valhalla.ui.UiSkinNames
import com.example.valhalla.ui.UiSounds

class TitleScreen(
    game: ValhallaGame
) : BaseScreen(game) {

    init {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)

            background = skin.getDrawable(
                UiSkinNames.Drawable.TITLE_BACKGROUND
            )
        }

        /*
         * The empty upper row leaves the title portion of the
         * background image unobstructed.
         */
        root.add().grow()

        root.row()

        val buttons = Table()

        val startButton = TextButton(
            "Start / Load Game",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        val optionsButton = TextButton(
            "Options",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        buttons.add(startButton)
            .width(430f)
            .height(78f)
            .padBottom(20f)

        buttons.row()

        buttons.add(optionsButton)
            .width(430f)
            .height(78f)

        root.add(buttons)
            .padBottom(70f)

        stage.addActor(root)

        startButton.addListener(
            UiSounds.click(game) {
                game.switchScreen(
                    SaveSlotScreen(game)
                )
            }
        )

        optionsButton.addListener(
            UiSounds.click(game) {
                game.switchScreen(
                    OptionsScreen(
                        game = game,
                        onBack = game::showTitle
                    )
                )
            }
        )
    }
}
