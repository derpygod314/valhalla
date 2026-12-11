package com.example.valhalla.dialog

import com.badlogic.gdx.Gdx

interface DialogSessionListener {

    fun onDialogLine(
        line: RuntimeDialogLine
    )

    fun onDialogChoices(
        prompt: String,
        choices: List<RuntimeDialogChoice>
    )

    fun onDialogLogChanged(
        entries: List<DialogLogEntry>
    )

    fun onDialogFinished()
}

class DialogSession(
    private val file:
    DialogFileDefinition,
    private val conversation:
    ConversationDefinition,
    private val host:
    DialogRuntimeHost,
    private val listener:
    DialogSessionListener
) {

    private val evaluator =
        DialogConditionEvaluator(host)

    private val variables =
        DialogVariableResolver(host)

    private val logEntries =
        mutableListOf<DialogLogEntry>()

    private var activeLines:
        List<DialogLineDefinition> =
        emptyList()

    private var lineIndex = -1

    private var currentLine:
        DialogLineDefinition? = null

    private var busy = false
    private var skipRequested = false
    private var finished = false

    var phase: DialogPhase =
        DialogPhase.START
        private set

    fun start() {
        if (
            phase != DialogPhase.START ||
            busy ||
            finished
        ) {
            return
        }

        executeActions(
            conversation.startActions
        ) {
            beginLines(
                phase = DialogPhase.OPENING,
                lines =
                    conversation.openingLines
            )
        }
    }

    fun advance() {
        if (
            busy ||
            finished ||
            phase == DialogPhase.CHOICE
        ) {
            return
        }

        advanceLinePhase()
    }

    fun skip() {
        if (
            busy ||
            finished ||
            phase == DialogPhase.CHOICE
        ) {
            return
        }

        val line = currentLine

        if (
            line != null &&
            !line.skippable
        ) {
            return
        }

        skipRequested = true
        advanceLinePhase()
    }

    fun choose(
        choiceId: String
    ) {
        if (
            busy ||
            finished ||
            phase != DialogPhase.CHOICE
        ) {
            return
        }

        val prompt =
            conversation.choice ?: return

        val choice =
            prompt.options.firstOrNull {
                it.id == choiceId
            } ?: return

        if (
            !evaluator.allPass(
                choice.conditions
            )
        ) {
            return
        }

        val displayText =
            variables.resolve(
                choice.text
            )

        logEntries += DialogLogEntry(
            speakerName = "Player",
            text = displayText,
            isChoice = true
        )

        notifyLogChanged()

        executeActions(
            choice.actions
        ) {
            beginLines(
                phase = DialogPhase.BRANCH,
                lines = choice.lines
            )
        }
    }

    fun log():
        List<DialogLogEntry> {

        return logEntries.toList()
    }


    private fun beginLines(
        phase: DialogPhase,
        lines: List<DialogLineDefinition>
    ) {
        this.phase = phase
        activeLines = lines
        lineIndex = -1
        currentLine = null

        advanceLinePhase()
    }

    private fun advanceLinePhase() {
        if (busy || finished) {
            return
        }
        lineIndex++
        if (lineIndex < activeLines.size) {
            showLine(
                activeLines[lineIndex]
            )
            continueSkipIfNeeded()
            return
        }
        currentLine = null
        when (phase) {
            DialogPhase.OPENING -> {
                executeActions(
                    conversation.checkpointActions
                ) {
                    showChoiceOrClosing()
                }
            }

            DialogPhase.BRANCH -> {
                beginLines(DialogPhase.CLOSING, conversation.closingLines)
            }

            DialogPhase.CLOSING -> {
                executeActions(conversation.endActions) {
                    finish()
                }
            }

            DialogPhase.START -> {
                beginLines(
                    DialogPhase.OPENING, conversation.openingLines
                )
            }

            DialogPhase.CHOICE -> Unit
            DialogPhase.FINISHED -> Unit
        }
    }

    private fun showChoiceOrClosing() {
        val choice = conversation.choice

        if (choice == null) {
            beginLines(DialogPhase.CLOSING, conversation.closingLines)
            return
        }

        skipRequested = false
        phase = DialogPhase.CHOICE

        val promptText =
            variables.resolve(choice.prompt)

        if (promptText.isNotBlank()) {
            logEntries += DialogLogEntry(file.displayName, promptText)

            notifyLogChanged()
        }

        val runtimeChoices =
            choice.options.map { option ->

                val available = evaluator.allPass(option.conditions)

                val baseText = variables.resolve(option.text)
                val displayText = if (!available && option.disabledText.isNotBlank()) {
                    "$baseText — " + variables.resolve(option.disabledText)
                } else {
                    baseText
                }

                RuntimeDialogChoice(
                    option,
                    displayText,
                    available,
                    !available && option.hideWhenUnavailable
                )
            }

        listener.onDialogChoices(promptText, runtimeChoices)
    }

    private fun showLine(
        line: DialogLineDefinition
    ) {
        currentLine = line

        val runtimeLine =
            toRuntimeLine(line)

        logEntries += DialogLogEntry(
            speakerName =
                runtimeLine.speakerName,
            text = runtimeLine.text
        )

        notifyLogChanged()

        listener.onDialogLine(
            runtimeLine
        )
    }

    private fun toRuntimeLine(
        line: DialogLineDefinition
    ): RuntimeDialogLine {
        val speakerId =
            line.speakerId
                .takeIf {
                    it.isNotBlank()
                }
                ?: file.ownerId

        val speakerName =
            line.speakerName
                .takeIf {
                    it.isNotBlank()
                }
                ?: if (
                    speakerId ==
                    file.ownerId
                ) {
                    file.displayName
                } else {
                    speakerId
                        .replace('_', ' ')
                        .replaceFirstChar {
                            it.uppercase()
                        }
                }

        return RuntimeDialogLine(
            speakerId = speakerId,
            speakerName = speakerName,
            text =
                variables.resolve(
                    line.text
                ),
            skippable =
                line.skippable
        )
    }

    private fun continueSkipIfNeeded() {
        if (!skipRequested) {
            return
        }

        val line = currentLine

        if (
            line != null &&
            !line.skippable
        ) {
            skipRequested = false
            return
        }

        /*
         * Posting avoids a deep recursive call stack for long
         * conversations.
         */
        Gdx.app.postRunnable {
            if (
                skipRequested &&
                !busy &&
                !finished &&
                phase != DialogPhase.CHOICE
            ) {
                advanceLinePhase()
            }
        }
    }

    private fun executeActions(
        actions: List<DialogActionDefinition>,
        onComplete: () -> Unit
    ) {
        if (actions.isEmpty()) {
            onComplete()
            return
        }

        busy = true

        host.executeDialogActions(
            actions = actions,
            onComplete = {
                busy = false

                if (!finished) {
                    onComplete()
                }
            }
        )
    }

    private fun notifyLogChanged() {
        listener.onDialogLogChanged(
            logEntries.toList()
        )
    }

    private fun finish() {
        if (finished) {
            return
        }

        finished = true
        skipRequested = false
        phase = DialogPhase.FINISHED

        listener.onDialogFinished()
    }
}
