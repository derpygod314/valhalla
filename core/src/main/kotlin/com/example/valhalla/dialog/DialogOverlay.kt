package com.example.valhalla.dialog

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.Touchable
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.utils.Align
import com.example.valhalla.ValhallaGame
import com.example.valhalla.ui.UiSkinNames
import com.badlogic.gdx.math.Vector2

class DialogOverlay(
    private val game: ValhallaGame,
    private val hostStage: Stage,
    private val ownerId: String,
    private val host: DialogRuntimeHost,
    private val allowInputAt:
    ((stageX: Float, stageY: Float) -> Boolean)? = null,
    private val onClosed: () -> Unit,
    private val conversationId:
    String? = null,
) : DialogSessionListener {
    private val skin =
        game.uiFactory.skin

    private val blocker =
        object : Table() {

            private val stageCoordinates =
                Vector2()

            override fun hit(
                x: Float,
                y: Float,
                touchable: Boolean
            ): Actor? {
                stageCoordinates.set(x, y)

                localToStageCoordinates(
                    stageCoordinates
                )

                val mayPassThrough =
                    allowInputAt?.invoke(
                        stageCoordinates.x,
                        stageCoordinates.y
                    ) == true

                if (mayPassThrough) {
                    /*
                     * Returning null allows Stage to continue testing
                     * actors below the dialog overlay.
                     */
                    return null
                }

                return super.hit(
                    x,
                    y,
                    touchable
                )
            }
        }

    private val dialogPanel =
        Table()

    private val speakerLabel =
        Label(
            "",
            skin,
            UiSkinNames.LabelStyle.TITLE
        )

    private val textLabel =
        Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        )

    private val choicesTable =
        Table()

    private val nextButton =
        TextButton(
            "Next",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

    private val skipButton =
        TextButton(
            "Skip",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

    private val logButton =
        TextButton(
            "Log",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

    private var latestLog:
        List<DialogLogEntry> =
        emptyList()

    private val session =
        DialogSessionFactory(
            game.requireDialogs()
        ).create(
            ownerId = ownerId,
            host = host,
            listener = this,
            conversationId =
                conversationId
        )

    private var closed = false

    init {
        buildUi()
    }

    fun show() {
        hostStage.addActor(blocker)
        blocker.toFront()

        session.start()
    }

    fun isShowing(): Boolean {
        return !closed &&
            blocker.stage != null
    }

    private fun buildUi() {
        blocker.setFillParent(true)
        blocker.touchable =
            Touchable.enabled

        /*
         * The blocker has no visible background but consumes input
         * outside the bottom dialog window.
         */
        blocker.add().grow()
        blocker.row()
        val alpha =
            game.settings.dialogOpacity
                .coerceIn(0f, 1f)

        dialogPanel.background =
            skin.newDrawable(
                UiSkinNames.Drawable.DIALOG,
                Color(
                    1f,
                    1f,
                    1f,
                    alpha
                )
            )

        dialogPanel.pad(
            18f,
            24f,
            18f,
            24f
        )

        speakerLabel.setFontScale(1.15f)

        textLabel.setWrap(true)
        textLabel.setAlignment(
            Align.topLeft
        )

        val controls = Table()

        controls.add(skipButton)
            .width(125f)
            .height(50f)
            .padRight(8f)

        controls.add(logButton)
            .width(125f)
            .height(50f)
            .padRight(8f)

        controls.add(nextButton)
            .width(150f)
            .height(50f)

        dialogPanel.add(speakerLabel)
            .left()
            .padBottom(8f)

        dialogPanel.row()

        dialogPanel.add(textLabel)
            .growX()
            .minHeight(90f)
            .top()
            .left()

        dialogPanel.row()

        dialogPanel.add(choicesTable)
            .growX()
            .top()
            .padTop(8f)

        dialogPanel.row()

        dialogPanel.add(controls)
            .right()
            .padTop(10f)

        blocker.add(dialogPanel)
            .growX()
            .height(260f)
            .pad(
                0f,
                18f,
                14f,
                18f
            )

        nextButton.addListener(
            clickListener {
                session.advance()
            }
        )

        skipButton.addListener(
            clickListener {
                session.skip()
            }
        )

        logButton.addListener(
            clickListener {
                showLog()
            }
        )
    }

    override fun onDialogLine(
        line: RuntimeDialogLine
    ) {
        speakerLabel.setText(
            line.speakerName
        )

        textLabel.setText(
            line.text
        )

        choicesTable.clearChildren()

        nextButton.isVisible = true
        nextButton.isDisabled = false

        skipButton.isVisible = true
        skipButton.isDisabled =
            !line.skippable
    }

    override fun onDialogChoices(
        prompt: String,
        choices: List<RuntimeDialogChoice>
    ) {
        speakerLabel.setText("")

        textLabel.setText(prompt)

        nextButton.isVisible = false
        skipButton.isVisible = false

        choicesTable.clearChildren()

        choices
            .filterNot { it.hidden }
            .forEach { choice ->
                val button = TextButton(
                    choice.displayText,
                    skin,
                    UiSkinNames.ButtonStyle.DEFAULT
                )

                button.isDisabled =
                    !choice.available

                button.addListener(
                    clickListener {
                        session.choose(
                            choice.definition.id
                        )
                    }
                )

                choicesTable.add(button)
                    .growX()
                    .height(52f)
                    .padBottom(6f)

                choicesTable.row()
            }
    }

    override fun onDialogLogChanged(
        entries: List<DialogLogEntry>
    ) {
        latestLog = entries
    }

    override fun onDialogFinished() {
        close()
    }

    private fun showLog() {
        val content = Table().apply {
            top()
            left()
            pad(14f)
        }

        if (latestLog.isEmpty()) {
            content.add(
                Label(
                    "No dialog history.",
                    skin
                )
            ).pad(20f)
        } else {
            latestLog.forEach { entry ->
                val prefix = if (entry.isChoice) {
                    "Choice"
                } else {
                    entry.speakerName
                }

                val line = Label(
                    "$prefix: ${entry.text}",
                    skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setWrap(true)
                    setAlignment(Align.topLeft)
                }

                content.add(line)
                    .width(750f)
                    .left()
                    .padBottom(12f)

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

        val logDialog = Dialog(
            "Dialog Log",
            skin
        ).apply {
            contentTable.add(scroll)
                .width(800f)
                .height(430f)

            button("Close")

            isModal = true
            isMovable = false
            isResizable = false
        }
        logDialog.show(
            this@DialogOverlay.hostStage
        )
    }

    private fun close() {
        if (closed) {
            return
        }

        closed = true

        blocker.remove()
        onClosed()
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
