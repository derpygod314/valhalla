package com.example.valhalla.screen

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Touchable
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.utils.Align
import com.example.valhalla.ValhallaGame
import com.example.valhalla.data.GameState
import com.example.valhalla.data.QuestStates
import com.example.valhalla.data.definition.QuestDefinition
import com.example.valhalla.quest.QuestFormatting
import com.example.valhalla.quest.QuestLogTab
import com.example.valhalla.quest.QuestService
import com.example.valhalla.ui.UiSkinNames
import com.example.valhalla.data.SaveStateParticipant

class QuestScreen(
    game: ValhallaGame,
    private val gameplayScreen: GameplayScreen
) : BaseScreen(game), SaveStateParticipant {
    override fun prepareStateForSave() {
        gameplayScreen.prepareStateForSave()
    }

    private val state: GameState
        get() = gameplayScreen.questGameState()

    private var selectedTab =
        QuestLogTab.ONGOING

    private var selectedQuestId:
        String? = null

    private lateinit var tabTable:
        Table

    private lateinit var contentTable:
        Table

    private lateinit var footerLabel:
        Label

    init {
        gameplayScreen.refreshQuestProgress()
        buildUi()
        showTab(QuestLogTab.ONGOING)
    }

    private fun buildUi() {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)

            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )

            pad(20f)
        }

        val header = Table().apply {
            touchable = Touchable.childrenOnly
        }

        val title = Label(
            "QUEST LOG",
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(1.8f)
        }

        val battleStatus = Label(
            if (gameplayScreen.isBattleActive()) {
                "Read-only during battle"
            } else {
                ""
            },
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.05f)
        }

        val closeButton = TextButton(
            "Close",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        header.add(title)
            .left()

        header.add().growX()

        header.add(battleStatus)
            .padRight(20f)

        header.add(closeButton)
            .width(150f)
            .height(56f)

        tabTable = Table().apply {
            touchable = Touchable.childrenOnly
        }

        contentTable = Table().apply {
            top()
            left()
        }

        /*
         * Assign the class property. Do not declare a local val.
         */
        footerLabel = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.1f)
            setAlignment(Align.left)
        }

        root.add(header)
            .growX()
            .height(68f)

        root.row()

        root.add(tabTable)
            .growX()
            .height(74f)
            .padTop(8f)
            .padBottom(8f)

        root.row()

        root.add(contentTable)
            .grow()
            .top()
            .left()

        root.row()

        root.add(footerLabel)
            .growX()
            .height(42f)
            .left()
            .padTop(5f)

        stage.addActor(root)

        closeButton.addListener(
            clickListener {
                closeQuestScreen()
            }
        )
    }

    private fun buildTabs() {
        tabTable.clearChildren()

        QuestLogTab.values().forEach { tab ->

            val button = TextButton(
                tab.displayName,
                game.uiFactory.skin,
                UiSkinNames.ButtonStyle.DEFAULT
            )

            button.isDisabled =
                tab == selectedTab

            button.addListener(
                clickListener {
                    showTab(tab)
                }
            )
            tabTable.add(button)
                .height(62f)
                .growX()
            tabTable.add(button)
                .height(54f)
                .growX()
                .padRight(8f)
        }
    }

    private fun showTab(
        tab: QuestLogTab
    ) {
        selectedTab = tab

        buildTabs()
        refreshCurrentTab()
    }

    private fun refreshCurrentTab() {
        contentTable.clearChildren()
        if (::footerLabel.isInitialized) {
            footerLabel.setText("")
        }
        repairSelection()

        val layout = Table()

        layout.add(buildQuestList())
            .grow()
            .top()
            .left()
            .padRight(16f)

        layout.add(buildDetailsPanel())
            .width(430f)
            .growY()
            .top()

        contentTable.add(layout)
            .grow()

        contentTable.invalidateHierarchy()
    }

    private fun questsForCurrentTab():
        List<QuestDefinition> {

        return when (selectedTab) {
            QuestLogTab.ONGOING -> {
                game.data.quests.quests
                    .filter { quest ->
                        QuestService.stateOf(
                            state,
                            quest.id
                        ) in setOf(
                            QuestStates.ONGOING,
                            QuestStates.FULFILLED
                        )
                    }
            }

            QuestLogTab.COMPLETED -> {
                game.data.quests.quests
                    .filter { quest ->
                        QuestService.stateOf(
                            state,
                            quest.id
                        ) ==
                            QuestStates.COMPLETED
                    }
            }
        }
    }

    private fun buildQuestList():
        ScrollPane {

        val skin = game.uiFactory.skin

        val list = Table().apply {
            top()
            left()
            pad(10f)
        }

        val quests =
            questsForCurrentTab()

        if (quests.isEmpty()) {
            val message = when (selectedTab) {
                QuestLogTab.ONGOING ->
                    "No ongoing quests."

                QuestLogTab.COMPLETED ->
                    "No completed quests."
            }

            list.add(
                Label(
                    message,
                    skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setFontScale(1.15f)
                }
            ).pad(30f)
                .left()

            return ScrollPane(
                list,
                skin
            ).apply {
                setFadeScrollBars(false)
            }
        }

        quests.forEach { quest ->
            val questState =
                QuestService.stateOf(
                    state,
                    quest.id
                )

            val selected =
                quest.id == selectedQuestId

            val buttonStyle =
                com.badlogic.gdx.scenes.scene2d.ui.Button
                    .ButtonStyle().apply {

                        up = skin.getDrawable(
                            UiSkinNames.Drawable.BUTTON_UP
                        )

                        down = skin.getDrawable(
                            UiSkinNames.Drawable.BUTTON_DOWN
                        )

                        checked = skin.newDrawable(
                            UiSkinNames.Drawable.BUTTON_UP,
                            com.badlogic.gdx.graphics.Color(
                                0.95f,
                                0.76f,
                                0.25f,
                                1f
                            )
                        )
                    }

            val button =
                com.badlogic.gdx.scenes.scene2d.ui.Button(
                    buttonStyle
                ).apply {
                    isChecked = selected
                }

            val questName = Label(
                quest.name,
                skin,
                UiSkinNames.LabelStyle.DEFAULT
            ).apply {
                setFontScale(1.18f)
                setAlignment(Align.left)
                touchable = Touchable.disabled
            }

            val stateLabel = Label(
                QuestFormatting.stateDisplayName(
                    questState
                ),
                skin,
                if (
                    questState ==
                    QuestStates.FULFILLED
                ) {
                    UiSkinNames.LabelStyle.TITLE
                } else {
                    UiSkinNames.LabelStyle.DEFAULT
                }
            ).apply {
                setFontScale(1.05f)
                setAlignment(Align.center)
                touchable = Touchable.disabled
            }

            val questGiverLabel = Label(
                when (questState) {
                    QuestStates.FULFILLED ->
                        "Report to ${
                            QuestFormatting.questGiverName(
                                quest
                            )
                        }"

                    QuestStates.COMPLETED ->
                        "Completed"

                    else ->
                        QuestFormatting.requirementProgressText(
                            state,
                            quest
                        )
                },
                skin,
                UiSkinNames.LabelStyle.DEFAULT
            ).apply {
                setFontScale(0.98f)
                setAlignment(Align.right)
                touchable = Touchable.disabled
            }

            val selectedLabel = Label(
                if (selected) {
                    "Selected"
                } else {
                    ""
                },
                skin,
                UiSkinNames.LabelStyle.TITLE
            ).apply {
                setFontScale(0.95f)
                setAlignment(Align.center)
                touchable = Touchable.disabled
            }

            val row = Table().apply {
                touchable = Touchable.disabled

                add(questName)
                    .width(250f)
                    .left()
                    .padLeft(16f)

                add(stateLabel)
                    .width(150f)
                    .center()
                    .padLeft(8f)
                    .padRight(8f)

                add(questGiverLabel)
                    .width(190f)
                    .right()
                    .padRight(12f)

                add(selectedLabel)
                    .width(90f)
                    .center()
                    .padRight(12f)
            }

            button.add(row)
                .grow()
                .height(78f)

            button.addListener(
                clickListener {
                    selectedQuestId = quest.id
                    refreshCurrentTab()
                }
            )

            list.add(button)
                .width(720f)
                .height(82f)
                .left()
                .padBottom(10f)

            list.row()
        }

        return ScrollPane(
            list,
            skin
        ).apply {
            setFadeScrollBars(false)
            setScrollingDisabled(
                true,
                false
            )
        }
    }

    private fun buildDetailsPanel():
        Table {

        val skin = game.uiFactory.skin

        val panel = Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL_LIGHT
            )

            pad(22f)
            top()
            left()
        }

        val quest =
            selectedQuestId?.let { questId ->

                game.data.quests.quests
                    .firstOrNull {
                        it.id == questId
                    }
            }

        if (quest == null) {
            panel.add(
                Label(
                    "Select a quest to view details.",
                    skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setWrap(true)
                    setAlignment(Align.topLeft)
                }
            ).width(380f)
                .top()
                .left()

            return panel
        }

        val questState =
            QuestService.stateOf(
                state,
                quest.id
            )

        val details = buildString {
            append(quest.name)

            append("\n\nState: ")
            append(
                QuestFormatting
                    .stateDisplayName(
                        questState
                    )
            )

            append("\n\nDescription:\n")
            append(quest.description)

            append("\n\nRequirement:\n")
            append(
                QuestFormatting
                    .requirementText(
                        quest
                    )
            )

            val progress =
                QuestFormatting
                    .requirementProgressText(
                        state,
                        quest
                    )

            if (progress.isNotBlank()) {
                append("\nProgress: ")
                append(progress)
            }

            append("\n\nReward:\n")
            append(
                QuestFormatting.rewardText(
                    quest
                )
            )

            append("\n\nQuest Giver:\n")
            append(
                QuestFormatting
                    .questGiverName(
                        quest
                    )
            )

            if (
                quest.prerequisiteQuestId
                    .isNotBlank()
            ) {
                val prerequisite =
                    game.data.quests.quests
                        .firstOrNull {
                            it.id ==
                                quest.prerequisiteQuestId
                        }

                append("\n\nPrerequisite:\n")
                append(
                    prerequisite?.name
                        ?: quest
                            .prerequisiteQuestId
                )
            }

            when (questState) {
                QuestStates.FULFILLED -> {
                    append(
                        "\n\nReturn to " +
                            QuestFormatting
                                .questGiverName(
                                    quest
                                ) +
                            " to complete this quest."
                    )
                }

                QuestStates.COMPLETED -> {
                    append(
                        "\n\nThis quest has been completed."
                    )
                }
            }
        }

        val detailsLabel = Label(
            details,
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setWrap(true)
            setAlignment(Align.topLeft)
        }

        panel.add(detailsLabel)
            .width(380f)
            .growY()
            .top()
            .left()

        return panel
    }

    private fun repairSelection() {
        val quests =
            questsForCurrentTab()

        val selectedStillVisible =
            quests.any {
                it.id == selectedQuestId
            }

        if (!selectedStillVisible) {
            selectedQuestId =
                quests.firstOrNull()?.id
        }
    }

    private fun closeQuestScreen() {
        gameplayScreen.refreshQuestProgress()
        gameplayScreen.returnFromQuestScreen()

        dispose()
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
