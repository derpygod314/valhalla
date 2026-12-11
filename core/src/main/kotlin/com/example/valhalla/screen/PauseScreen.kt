package com.example.valhalla.screen

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.ValhallaGame
import com.example.valhalla.ui.Dialogs
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.data.SaveStateParticipant

class PauseScreen(
    game: ValhallaGame,
    private val gameplayScreen: GameplayScreen
) : BaseScreen(game), SaveStateParticipant {
    override fun prepareStateForSave() {
        gameplayScreen.prepareStateForSave()
    }

    private val statusLabel = Label(
        "",
        game.uiFactory.skin
    )

    init {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)
            background = skin.getDrawable("panel")
            pad(40f)
        }

        val title = Label(
            "PAUSED",
            skin,
            "title"
        ).apply {
            setFontScale(2f)
        }

        val resumeButton = TextButton(
            "Resume",
            skin
        )

        val saveButton = TextButton(
            "Save",
            skin
        )

        val optionsButton = TextButton(
            "Options",
            skin
        )

        val exitButton = TextButton(
            "Exit to Title",
            skin,
            "danger"
        )

        root.add(title)
            .padBottom(45f)

        root.row()

        addButton(root, resumeButton)
        addButton(root, saveButton)
        addButton(root, optionsButton)
        addButton(root, exitButton)

        root.add(statusLabel)
            .padTop(25f)

        stage.addActor(root)

        resumeButton.addListener(
            clickListener {
                game.switchScreen(gameplayScreen)
            }
        )

        saveButton.addListener(
            clickListener {
                saveGame(saveButton)
            }
        )

        optionsButton.addListener(
            clickListener {
                game.switchScreen(
                    OptionsScreen(
                        game = game,
                        onBack = {
                            game.switchScreen(
                                PauseScreen(
                                    game,
                                    gameplayScreen
                                )
                            )
                        }
                    )
                )
            }
        )

        exitButton.addListener(
            clickListener {
                confirmExit()
            }
        )
    }

    private fun addButton(
        table: Table,
        button: TextButton
    ) {
        table.add(button)
            .width(430f)
            .height(72f)
            .padBottom(16f)

        table.row()
    }

    private fun saveGame(
        saveButton: TextButton
    ) {
        saveButton.isDisabled = true
        statusLabel.setText("Saving...")

        gameplayScreen.prepareStateForSave()

        game.saveCurrentGame(
            onSuccess = {
                saveButton.isDisabled = false
                statusLabel.setText("Game saved.")

                game.audio.playSfx(
                    AssetPaths.Audio.Sfx.SAVE
                )
            },
            onFailure = { error ->
                saveButton.isDisabled = false
                statusLabel.setText("Save failed.")

                Dialogs.message(
                    stage = stage,
                    skin = game.uiFactory.skin,
                    title = "Save Failed",
                    message = error.message
                        ?: "An unknown error occurred."
                )
            }
        )
    }

    private fun confirmExit() {
        Dialogs.confirm(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Exit to Title",
            message = "Unsaved progress will be lost.\n\n" +
                "Return to the title screen?",
            confirmText = "Exit",
            onConfirmed = {
                gameplayScreen.dispose()
                game.clearLoadedGame()
                game.showTitle()
            }, onCancelled = {}
        )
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
