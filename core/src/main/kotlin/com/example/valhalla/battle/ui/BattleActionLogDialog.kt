package com.example.valhalla.battle.ui

import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.utils.Align

object BattleActionLogDialog {

    fun show(
        stage: Stage,
        skin: Skin,
        entries: List<String>
    ) {
        val content = Table().apply {
            top()
            left()
            pad(16f)
        }

        if (entries.isEmpty()) {
            content.add(
                Label(
                    "No battle actions have been recorded.",
                    skin
                ).apply {
                    setFontScale(1.1f)
                }
            ).pad(30f)
        } else {
            entries.forEachIndexed { index, entry ->
                val label = Label(
                    "${index + 1}. $entry",
                    skin
                ).apply {
                    setWrap(true)
                    setAlignment(Align.topLeft)
                    setFontScale(1.05f)
                }

                content.add(label)
                    .width(760f)
                    .left()
                    .padBottom(12f)

                content.row()
            }
        }

        val scrollPane = ScrollPane(
            content,
            skin
        ).apply {
            setFadeScrollBars(false)
            setScrollingDisabled(
                true,
                false
            )
        }

        val dialog = Dialog(
            "Battle Log",
            skin
        ).apply {
            contentTable.add(scrollPane)
                .width(820f)
                .height(450f)

            button("Close")

            isModal = true
            isMovable = false
            isResizable = false
        }

        /*
         * Call show outside apply so Dialog.stage does not shadow
         * the stage parameter.
         */
        dialog.show(stage)
    }
}
