package com.example.valhalla.screen

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.ValhallaGame
import com.example.valhalla.data.SaveRecord
import com.example.valhalla.ui.Dialogs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SaveSlotScreen(
    game: ValhallaGame
) : BaseScreen(game) {

    private val slotTable = Table()
    private val statusLabel = Label(
        "Loading save slots...",
        game.uiFactory.skin
    )

    init {
        buildUi()
        refreshSlots()
    }

    private fun buildUi() {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)
            background = skin.getDrawable("panel")
            pad(35f)
        }

        val title = Label(
            "SAVE SLOTS",
            skin,
            "title"
        ).apply {
            setFontScale(1.8f)
        }

        val backButton = TextButton(
            "Back",
            skin
        )

        root.add(title)
            .colspan(2)
            .padBottom(30f)

        root.row()

        root.add(slotTable)
            .colspan(2)
            .grow()
            .padBottom(20f)

        root.row()

        root.add(statusLabel)
            .left()
            .growX()

        root.add(backButton)
            .width(180f)
            .height(60f)
            .right()

        stage.addActor(root)

        backButton.addListener(
            object : ChangeListener() {
                override fun changed(
                    event: ChangeEvent?,
                    actor: Actor?
                ) {
                    game.showTitle()
                }
            }
        )
    }

    private fun refreshSlots() {
        statusLabel.setText("Loading save slots...")
        slotTable.clear()

        game.saveService.getAll(
            onSuccess = { records ->
                val recordsBySlot = records.associateBy {
                    it.slotId
                }

                rebuildSlotTable(recordsBySlot)
                statusLabel.setText("")
            },
            onFailure = { error ->
                statusLabel.setText(
                    "Could not load saves: ${error.message}"
                )
            }
        )
    }

    private fun rebuildSlotTable(
        records: Map<Int, SaveRecord>
    ) {
        val skin = game.uiFactory.skin

        slotTable.clear()
        slotTable.defaults().pad(10f)

        for (slotId in 1..3) {
            val record = records[slotId]

            val slotButton = TextButton(
                record?.let(::formatRecord)
                    ?: "Slot $slotId\nEmpty",
                skin
            )

            slotTable.add(slotButton)
                .width(820f)
                .height(125f)

            if (record != null) {
                val deleteButton = TextButton(
                    "X",
                    skin,
                    "danger"
                )

                slotTable.add(deleteButton)
                    .width(90f)
                    .height(90f)

                deleteButton.addListener(
                    object : ChangeListener() {
                        override fun changed(
                            event: ChangeEvent?,
                            actor: Actor?
                        ) {
                            confirmDelete(record)
                        }
                    }
                )
            } else {
                slotTable.add()
                    .width(90f)
            }

            slotTable.row()

            slotButton.addListener(
                object : ChangeListener() {
                    override fun changed(
                        event: ChangeEvent?,
                        actor: Actor?
                    ) {
                        if (record == null) {
                            createNewSave(slotId)
                        } else {
                            loadSave(record)
                        }
                    }
                }
            )
        }
    }

    private fun createNewSave(slotId: Int) {
        statusLabel.setText("Creating save slot $slotId...")
        game.startNewGame(slotId)
    }

    private fun loadSave(
        record: SaveRecord
    ) {
        statusLabel.setText(
            "Loading slot ${record.slotId}..."
        )

        val result = game.loadGame(record)

        if (result.isFailure) {
            val error = result.exceptionOrNull()
                ?: IllegalStateException(
                    "Unknown save-loading error."
                )

            Gdx.app.error(
                "SaveLoad",
                "Could not deserialize slot ${record.slotId}.",
                error
            )

            showLoadError(error)
            return
        }

        runCatching {
            game.enterLoadedGame()
        }.onFailure { error ->
            Gdx.app.error(
                "SaveLoad",
                "Slot ${record.slotId} was deserialized, " +
                    "but GameplayScreen could not be opened.",
                error
            )

            showLoadError(error)
        }
    }

    private fun showLoadError(
        error: Throwable
    ) {
        statusLabel.setText(
            "The save could not be loaded."
        )

        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Load Failed",
            message = buildErrorMessage(error)
        )
    }

    private fun buildErrorMessage(
        error: Throwable
    ): String {
        val messages = mutableListOf<String>()

        var current: Throwable? = error
        var depth = 0

        while (
            current != null &&
            depth < 6
        ) {
            messages += (
                current.message
                    ?.takeIf { it.isNotBlank() }
                    ?: current.javaClass.simpleName
                )

            current = current.cause
            depth++
        }

        return messages.joinToString(
            separator = "\nCaused by: "
        )
    }

    private fun confirmDelete(record: SaveRecord) {
        Dialogs.confirm(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Delete Save",
            message = "Delete save slot ${record.slotId}?\n\n" +
                "This action cannot be undone.",
            confirmText = "Delete",
            onConfirmed = {
                deleteSave(record.slotId)
            }, onCancelled = {}
        )
    }

    private fun deleteSave(slotId: Int) {
        statusLabel.setText("Deleting slot $slotId...")

        game.saveService.delete(
            slotId = slotId,
            onSuccess = {
                refreshSlots()
            },
            onFailure = { error ->
                statusLabel.setText(
                    "Delete failed: ${error.message}"
                )
            }
        )
    }

    private fun formatRecord(record: SaveRecord): String {
        val dateFormat = SimpleDateFormat(
            "yyyy-MM-dd HH:mm",
            Locale.getDefault()
        )

        val updated = dateFormat.format(
            Date(record.updatedAtEpochMs)
        )

        val time = formatPlayTime(record.playTimeSeconds)

        return buildString {
            append("Slot ${record.slotId}")
            append("\n")
            append(record.locationName)

            if (record.floorReached > 0) {
                append(" - Highest Floor ")
                append(record.floorReached)
            }

            append("\nPlay Time: ")
            append(time)
            append("    Saved: ")
            append(updated)
        }
    }

    private fun formatPlayTime(totalSeconds: Long): String {
        val hours = totalSeconds / 3600L
        val minutes = totalSeconds % 3600L / 60L
        val seconds = totalSeconds % 60L

        return "%02d:%02d:%02d".format(
            hours,
            minutes,
            seconds
        )
    }

}
