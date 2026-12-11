package com.example.valhalla.screen

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.ValhallaGame
import com.example.valhalla.data.DefeatSummary
import com.example.valhalla.ui.UiSkinNames

class DefeatScreen(
    game: ValhallaGame,
    private val summary: DefeatSummary,
    private val onContinue: () -> Unit
) : BaseScreen(game) {

    init {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)

            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )

            pad(40f)
        }

        val title = Label(
            "RUN ENDED",
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(2f)
        }

        val statistics = Label(
            buildStatisticsText(),
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.15f)
        }

        val soulPoints = Label(
            "Soul Points Earned: " +
                summary.soulPointsEarned,
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(1.35f)
        }

        val continueButton = TextButton(
            "Return to Hall",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        root.add(title)
            .padBottom(35f)

        root.row()

        root.add(statistics)
            .width(650f)
            .left()
            .padBottom(30f)

        root.row()

        root.add(soulPoints)
            .padBottom(35f)

        root.row()

        root.add(continueButton)
            .width(360f)
            .height(74f)

        stage.addActor(root)

        continueButton.addListener(
            object : ChangeListener() {
                override fun changed(
                    event: ChangeEvent?,
                    actor: Actor?
                ) {
                    onContinue()
                }
            }
        )
    }

    private fun buildStatisticsText(): String {
        val totalEnemies =
            summary.normalEnemiesDefeated +
                summary.eliteEnemiesDefeated +
                summary.bossesDefeated

        return buildString {
            append("Time: ")
            append(formatTime(summary.timeSpentSeconds))

            append("\nFloors Cleared: ")
            append(summary.floorsCleared)

            append("\nHighest Floor Reached: ")
            append(summary.highestFloorReached)

            append("\nEnemies Defeated: ")
            append(totalEnemies)

            append("\n  Normal: ")
            append(summary.normalEnemiesDefeated)

            append("\n  Elite: ")
            append(summary.eliteEnemiesDefeated)

            append("\n  Boss: ")
            append(summary.bossesDefeated)

            append("\nChests Opened: ")
            append(summary.chestsOpened)

            append("\nTotal Damage Dealt: ")
            append(summary.totalDamageDealt)

            append("\nTotal Damage Received: ")
            append(summary.totalDamageReceived)
        }
    }

    private fun formatTime(
        seconds: Long
    ): String {
        val hours = seconds / 3600L
        val minutes =
            seconds % 3600L / 60L
        val remainingSeconds =
            seconds % 60L

        return "%02d:%02d:%02d".format(
            hours,
            minutes,
            remainingSeconds
        )
    }
}
