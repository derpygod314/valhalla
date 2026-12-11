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
import com.example.valhalla.data.definition.SkillDefinition
import com.example.valhalla.data.definition.SkillTabDefinition
import com.example.valhalla.quest.QuestService
import com.example.valhalla.skill.SkillPurchasePreview
import com.example.valhalla.skill.SkillPurchaseResult
import com.example.valhalla.skill.SkillService
import com.example.valhalla.ui.Dialogs
import com.example.valhalla.ui.UiSkinNames
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.ui.Button
import com.example.valhalla.data.SaveStateParticipant

class SkillTreeScreen(
    game: ValhallaGame,
    private val gameplayScreen:
    GameplayScreen
) : BaseScreen(game), SaveStateParticipant {
    override fun prepareStateForSave() {
        gameplayScreen.prepareStateForSave()
    }

    private val state: GameState
        get() =
            gameplayScreen.skillGameState()

    private val inBattle: Boolean
        get() =
            gameplayScreen.isBattleActive()

    private var selectedTabId: String =
        game.data.skills.tabs
            .firstOrNull()
            ?.id
            ?: ""

    private var selectedSkillId:
        String? = null

    private lateinit var soulPointsLabel:
        Label

    private lateinit var tabTable:
        Table

    private lateinit var contentTable:
        Table

    private lateinit var statusLabel:
        Label

    init {
        SkillService.repair(
            state,
            game.data.skills
        )

        buildUi()
        refreshScreen()
    }

    private fun buildUi() {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)

            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )

            pad(18f)
        }

        val header = Table().apply {
            touchable =
                Touchable.childrenOnly
        }

        val title = Label(
            "SKILL TREE",
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(1.55f)
        }

        soulPointsLabel = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.15f)
        }

        val battleLabel = Label(
            if (inBattle) {
                "Read-only during battle"
            } else {
                ""
            },
            skin,
            UiSkinNames.LabelStyle.TITLE
        )

        val closeButton = TextButton(
            "Close",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        header.add(title)
            .left()
            .padRight(30f)

        header.add(soulPointsLabel)
            .left()

        header.add().growX()

        header.add(battleLabel)
            .padRight(18f)

        header.add(closeButton)
            .width(150f)
            .height(56f)

        tabTable = Table().apply {
            touchable =
                Touchable.childrenOnly
        }

        contentTable = Table().apply {
            top()
            left()
        }

        statusLabel = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setAlignment(Align.left)
        }

        root.add(header)
            .growX()
            .height(68f)

        root.row()

        root.add(tabTable)
            .growX()
            .height(64f)
            .padTop(1f)
            .padBottom(1f)

        root.row()

        root.add(contentTable)
            .grow()
            .top()
            .left()

        root.row()

        root.add(statusLabel)
            .growX()
            .height(60f)
            .left()
            .padTop(1f)

        stage.addActor(root)

        closeButton.addListener(
            clickListener {
                gameplayScreen
                    .returnFromSkillTree()

                dispose()
            }
        )
    }

    private fun refreshScreen() {
        soulPointsLabel.setText(
            "SP: ${state.soulPoints}"
        )

        buildTabs()
        refreshCurrentTab()
    }

    private fun buildTabs() {
        tabTable.clearChildren()

        game.data.skills.tabs.forEach { tab ->

            val unlocked =
                SkillService.isTabUnlocked(
                    state,
                    tab
                )

            val selected =
                tab.id == selectedTabId

            val buttonText =
                if (unlocked) {
                    tab.name
                } else {
                    "${tab.name} [Locked]"
                }

            val button = TextButton(
                buttonText,
                game.uiFactory.skin,
                UiSkinNames.ButtonStyle.DEFAULT
            ).apply {
                label.setFontScale(1.2f)

                isDisabled = selected
            }

            button.addListener(
                clickListener {
                    selectedTabId = tab.id
                    selectedSkillId = null

                    refreshScreen()
                }
            )

            tabTable.add(button)
                .height(54f)
                .growX()
                .padRight(5f)
        }
    }

    private fun refreshCurrentTab() {
        contentTable.clearChildren()
        statusLabel.setText("")

        val tab = selectedTab()
            ?: return

        repairSkillSelection(tab)

        val layout = Table()

        layout.add(
            buildSkillList(tab)
        ).grow()
            .top()
            .left()
            .padRight(10f)

        layout.add(
            buildDetailsPanel(tab)
        ).width(430f)
            .growY()
            .top()

        contentTable.add(layout)
            .grow()

        contentTable.invalidateHierarchy()
    }

    private fun selectedTab():
        SkillTabDefinition? {

        return game.data.skills.tabs
            .firstOrNull {
                it.id == selectedTabId
            }
    }

    private fun buildSkillList(
        tab: SkillTabDefinition
    ): ScrollPane {
        val skin = game.uiFactory.skin

        val list = Table().apply {
            top()
            left()
            pad(10f)
        }

        val tabUnlocked =
            SkillService.isTabUnlocked(
                state,
                tab
            )

        if (!tabUnlocked) {
            val questName =
                game.data.quests.quests
                    .firstOrNull {
                        it.id == tab.unlockQuestId
                    }
                    ?.name
                    ?: tab.unlockQuestId

            list.add(
                Label(
                    "This tab unlocks after completing:\n$questName",
                    skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setFontScale(1.2f)
                    setAlignment(Align.center)
                }
            ).width(700f)
                .pad(40f)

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

        tab.skills.forEach { skill ->
            val level =
                SkillService.level(
                    state,
                    skill.id
                )

            val maximum =
                SkillService.maxLevel(skill)

            val selected =
                selectedSkillId == skill.id

            val preview =
                SkillService.previewPurchase(
                    state = state,
                    catalog = game.data.skills,
                    skillId = skill.id
                )

            val prerequisiteMet =
                SkillService.isPrerequisiteMet(
                    state,
                    skill
                )

            val buttonStyle =
                Button.ButtonStyle().apply {
                    up = skin.getDrawable(
                        UiSkinNames.Drawable.BUTTON_UP
                    )

                    down = skin.getDrawable(
                        UiSkinNames.Drawable.BUTTON_DOWN
                    )

                    checked = skin.newDrawable(
                        UiSkinNames.Drawable.BUTTON_UP,
                        Color(
                            0.95f,
                            0.76f,
                            0.25f,
                            1f
                        )
                    )

                    disabled = skin.getDrawable(
                        UiSkinNames.Drawable.BUTTON_DISABLED
                    )
                }

            val button = Button(
                buttonStyle
            ).apply {
                isChecked = selected
            }
            val nameLabel = Label(
                skill.name,
                skin,
                UiSkinNames.LabelStyle.DEFAULT
            ).apply {
                setFontScale(1.25f)
                setAlignment(Align.left)
                setWrap(true)
                touchable = Touchable.disabled
            }

            val levelLabel = Label(
                "Lv. $level / $maximum",
                skin,
                if (
                    level >= maximum &&
                    maximum > 0
                ) {
                    UiSkinNames.LabelStyle.TITLE
                } else {
                    UiSkinNames.LabelStyle.DEFAULT
                }
            ).apply {
                setFontScale(1.08f)
                setAlignment(Align.center)
                touchable = Touchable.disabled
            }

            val statusText = when {
                maximum <= 0 ->
                    "Invalid Definition"

                level >= maximum ->
                    "Maximum"

                !prerequisiteMet ->
                    prerequisiteText(skill)

                preview == null ->
                    "Unavailable"

                state.soulPoints < preview.cost ->
                    "Requires ${preview.cost} SP"

                inBattle ->
                    "Read Only"

                else ->
                    "Next: ${preview.cost} SP"
            }

            val skillStatusLabel = Label(
                statusText,
                skin,
                when {
                    level >= maximum &&
                        maximum > 0 ->
                        UiSkinNames.LabelStyle.TITLE

                    prerequisiteMet &&
                        preview != null &&
                        state.soulPoints >= preview.cost &&
                        !inBattle ->
                        UiSkinNames.LabelStyle.TITLE

                    else ->
                        UiSkinNames.LabelStyle.DEFAULT
                }
            ).apply {
                setFontScale(1.02f)
                setAlignment(Align.center)
                setWrap(true)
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
                setFontScale(0.98f)
                setAlignment(Align.center)
                touchable = Touchable.disabled
            }

            /*
             * Content is kept away from the button's nine-patch border.
             */
            val row = Table().apply {
                touchable = Touchable.disabled

                add(nameLabel)
                    .width(300f)
                    .growY()
                    .left()
                    .padLeft(8f)
                    .padRight(14f)

                add(levelLabel)
                    .width(105f)
                    .center()
                    .padLeft(8f)
                    .padRight(8f)

                add(skillStatusLabel)
                    .width(185f)
                    .center()
                    .padLeft(8f)
                    .padRight(8f)

                add(selectedLabel)
                    .width(82f)
                    .center()
                    .padLeft(6f)
                    .padRight(8f)
            }

            button.clearChildren()

            button.add(row)
                .grow()
                .pad(
                    12f,
                    22f,
                    12f,
                    18f
                )

            button.addListener(
                clickListener {
                    selectedSkillId = skill.id
                    refreshCurrentTab()
                }
            )

            list.add(button)
                .width(760f)
                .height(112f)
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

    private fun prerequisiteText(
        skill: SkillDefinition
    ): String {
        if (
            skill.prerequisiteSkillId.isBlank()
        ) {
            return "Available"
        }

        val prerequisite =
            SkillService.findSkill(
                game.data.skills,
                skill.prerequisiteSkillId
            )

        val requiredLevel =
            SkillService.prerequisiteLevelRequired(
                state,
                skill
            )

        val prerequisiteName =
            prerequisite?.name
                ?: skill.prerequisiteSkillId

        return "$prerequisiteName Lv.$requiredLevel"
    }

    private fun buildDetailsPanel(
        tab: SkillTabDefinition
    ): Table {
        val skin = game.uiFactory.skin

        val panel = Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL_LIGHT
            )

            pad(22f)
            top()
            left()
        }

        if (
            !SkillService.isTabUnlocked(
                state,
                tab
            )
        ) {
            val questName =
                game.data.quests.quests
                    .firstOrNull {
                        it.id ==
                            tab.unlockQuestId
                    }
                    ?.name
                    ?: tab.unlockQuestId

            panel.add(
                Label(
                    "${tab.name} is locked.\n\n" +
                        "Complete $questName to unlock it.",
                    skin
                ).apply {
                    setWrap(true)
                    setAlignment(Align.topLeft)
                }
            ).width(380f)
                .left()
                .top()

            return panel
        }

        val skill =
            selectedSkillId?.let { id ->

                tab.skills.firstOrNull {
                    it.id == id
                }
            }

        if (skill == null) {
            panel.add(
                Label(
                    "Select a skill to view details.",
                    skin
                ).apply {
                    setWrap(true)
                    setAlignment(Align.topLeft)
                }
            ).width(380f)
                .left()
                .top()

            return panel
        }

        val currentLevel =
            SkillService.level(
                state,
                skill.id
            )

        val maximum =
            SkillService.maxLevel(skill)

        val preview =
            SkillService.previewPurchase(
                state = state,
                catalog = game.data.skills,
                skillId = skill.id
            )

        val details = buildSkillDetails(
            skill = skill,
            currentLevel = currentLevel,
            maximum = maximum,
            preview = preview
        )

        val detailsLabel = Label(
            details,
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setWrap(true)
            setAlignment(Align.topLeft)
            setFontScale(1.15f)
        }

        val purchaseButton = TextButton(
            purchaseButtonText(
                skill,
                preview
            ),
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )
        purchaseButton.label.setFontScale(
            1.05f
        )
        purchaseButton.isDisabled =
            inBattle ||
                preview == null ||
                !preview.tabUnlocked ||
                !preview.prerequisiteMet ||
                state.soulPoints <
                preview.cost

        purchaseButton.addListener(
            clickListener {
                confirmPurchase(
                    skill,
                    preview
                )
            }
        )

        panel.add(detailsLabel)
            .width(380f)
            .growY()
            .top()
            .left()

        panel.row()

        panel.add(purchaseButton)
            .width(360f)
            .height(68f)
            .padTop(18f)

        return panel
    }

    private fun buildSkillDetails(
        skill: SkillDefinition,
        currentLevel: Int,
        maximum: Int,
        preview: SkillPurchasePreview?
    ): String {
        return buildString {
            append(skill.name)

            append("\n\n")
            append(skill.description)

            append("\n\nLevel: ")
            append(currentLevel)
            append(" / ")
            append(maximum)

            if (currentLevel > 0) {
                append("\nCurrent Effect: ")
                append(
                    formattedSkillValue(
                        skill,
                        skill.values[
                            currentLevel - 1
                        ]
                    )
                )
            } else {
                append(
                    "\nCurrent Effect: Not unlocked"
                )
            }

            if (preview != null) {
                append("\n\nNext Level: ")
                append(preview.nextLevel)

                append("\nNext Effect: ")
                append(
                    formattedSkillValue(
                        skill,
                        preview.nextValue
                    )
                )

                append("\nCost: ")
                append(preview.cost)
                append(" SP")
            } else if (
                currentLevel >= maximum
            ) {
                append("\n\nMaximum level reached.")
            }

            if (
                skill.prerequisiteSkillId
                    .isNotBlank()
            ) {
                val prerequisite =
                    SkillService.findSkill(
                        game.data.skills,
                        skill.prerequisiteSkillId
                    )

                val required =
                    SkillService
                        .prerequisiteLevelRequired(
                            state,
                            skill
                        )

                append("\n\nPrerequisite: ")
                append(
                    prerequisite?.name
                        ?: skill
                            .prerequisiteSkillId
                )
                append(" Lv.")
                append(required)

                append("\nCurrent: Lv.")
                append(
                    SkillService.level(
                        state,
                        skill.prerequisiteSkillId
                    )
                )
            }
        }
    }

    private fun formattedSkillValue(
        skill: SkillDefinition,
        value: Int
    ): String {
        return when (skill.id) {
            "fearless_blade" ->
                "Sword Abilities 1–$value gain Knockback 1"

            "piercing_strike" -> {
                val threshold = when (value) {
                    1 -> 30
                    2 -> 25
                    3 -> 20
                    else -> 0
                }

                "Each Lance hit applies Fragile $value; " +
                    "execute at $threshold Fragile"
            }

            "always_ready" ->
                "Enter battle Charged"

            "agile_arrows" ->
                "Restore $value Stamina after a Charged ability"

            "mana_drain" ->
                "Restore $value% of actual Staff damage as Health"

            "endurance_training" ->
                "Direct damage received -$value%"

            "reward_for_the_valiant" ->
                "$value% chance for one higher reward rank"

            "crushing_blow" ->
                "$value% chance to remove 1 enemy Stamina"

            "plan_ahead" ->
                "Enter battle with Armored $value"

            "momentum" ->
                "Gain Strengthen $value after defeating an enemy"

            "looming_presence" ->
                "Apply Weakness $value to adjacent enemies at turn end"

            "sticky_situation" ->
                "Direct damage applies Stun 1"

            "last_stand" ->
                "Enter battle with Fragile ${SkillService.level(state, skill.id)}; " +
                    "damage +$value% while Fragile"

            "envenom_weapon" ->
                "Applied debuffs gain +$value algebra"

            "runic_armor" ->
                "Received buffs gain +$value algebra"

            "bow_charge_enhance" ->
                "Charged multiplier: " +
                    "${200 + value}%"

            "strong_body" ->
                "Starting Health +$value"

            "durability_training" ->
                "Starting Stamina +$value"

            "muscle_training" ->
                "All damage dealt +$value%"

            "surtrs_blessing" ->
                "Enemy Flame damage: " +
                    "$value% max Health"

            "flame_immunity" ->
                "Player Flame damage: " +
                    "$value% max Health"

            else -> {
                when {
                    skill.id.endsWith(
                        "_mastery"
                    ) ->
                        "Base Damage +$value"

                    skill.id.endsWith(
                        "_enhance"
                    ) ->
                        "Ability damage +$value%"

                    else ->
                        value.toString()
                }
            }
        }
    }

    private fun purchaseButtonText(
        skill: SkillDefinition,
        preview: SkillPurchasePreview?
    ): String {
        if (inBattle) {
            return "Read-only in Battle"
        }

        if (preview == null) {
            return "Maximum Level"
        }

        if (!preview.tabUnlocked) {
            return "Tab Locked"
        }

        if (!preview.prerequisiteMet) {
            return "Prerequisite Required"
        }

        if (state.soulPoints < preview.cost) {
            return "Requires ${preview.cost} SP"
        }

        return "Purchase Lv.${preview.nextLevel} " +
            "(${preview.cost} SP)"
    }

    private fun confirmPurchase(
        skill: SkillDefinition,
        preview: SkillPurchasePreview?
    ) {
        if (preview == null) {
            return
        }

        Dialogs.confirm(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Purchase Skill",
            message = buildString {
                append("Purchase ")
                append(skill.name)
                append(" Lv.")
                append(preview.nextLevel)
                append("?")

                append("\n\nEffect: ")
                append(
                    formattedSkillValue(
                        skill,
                        preview.nextValue
                    )
                )

                append("\nCost: ")
                append(preview.cost)
                append(" SP")
            },
            confirmText = "Purchase",
            cancelText = "Cancel",
            onConfirmed = {
                val result =
                    gameplayScreen.purchaseSkill(
                        skill.id
                    )

                showPurchaseResult(result)

                if (
                    result ==
                    SkillPurchaseResult.SUCCESS
                ) {
                    refreshScreen()
                }
            }, onCancelled = {}
        )
    }

    private fun showPurchaseResult(
        result: SkillPurchaseResult
    ) {
        if (
            result ==
            SkillPurchaseResult.SUCCESS
        ) {
            statusLabel.setText(
                "Skill purchased."
            )
            return
        }

        val message = when (result) {
            SkillPurchaseResult.SUCCESS ->
                "Skill purchased."

            SkillPurchaseResult.SKILL_NOT_FOUND ->
                "The skill definition was not found."

            SkillPurchaseResult.TAB_LOCKED ->
                "This Skill Tree tab is locked."

            SkillPurchaseResult.MAX_LEVEL ->
                "This skill is already at maximum level."

            SkillPurchaseResult
                .PREREQUISITE_NOT_MET ->
                "The prerequisite has not been met."

            SkillPurchaseResult
                .INSUFFICIENT_SOUL_POINTS ->
                "Not enough Soul Points."

            SkillPurchaseResult
                .CANNOT_PURCHASE_DURING_BATTLE ->
                "Skills cannot be purchased during battle."

            SkillPurchaseResult
                .INVALID_DEFINITION ->
                "The skill definition is invalid."
        }

        statusLabel.setText(message)

        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Skill Tree",
            message = message
        )
    }

    private fun repairSkillSelection(
        tab: SkillTabDefinition
    ) {
        val selectedExists =
            tab.skills.any {
                it.id == selectedSkillId
            }

        if (!selectedExists) {
            selectedSkillId =
                tab.skills.firstOrNull()?.id
        }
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
