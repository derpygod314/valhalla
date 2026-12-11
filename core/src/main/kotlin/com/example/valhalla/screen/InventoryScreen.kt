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
import com.example.valhalla.battle.BattleEffectType
import com.example.valhalla.battle.PotionService
import com.example.valhalla.data.GameState
import com.example.valhalla.data.ItemStackState
import com.example.valhalla.data.WeaponState
import com.example.valhalla.data.definition.ItemDefinition
import com.example.valhalla.data.definition.WeaponDefinition
import com.example.valhalla.inventory.InventoryFormatting
import com.example.valhalla.inventory.InventoryOperationResult
import com.example.valhalla.inventory.InventoryTab
import com.example.valhalla.inventory.RuneDescriptions
import com.example.valhalla.inventory.WeaponMergePreview
import com.example.valhalla.inventory.WeaponService
import com.example.valhalla.ui.Dialogs
import com.example.valhalla.ui.UiSkinNames
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.scenes.scene2d.ui.Button
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.Stack
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.badlogic.gdx.utils.Scaling
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.data.SaveStateParticipant
import com.example.valhalla.perk.PerkService

class InventoryScreen(
    game: ValhallaGame,
    private val gameplayScreen:
    GameplayScreen,
    private val initialTab:
    InventoryTab =
        InventoryTab.STATUS,
    private val mergeOnlyMode:
    Boolean = false
) : BaseScreen(game),
    SaveStateParticipant {
    override fun prepareStateForSave() {
        gameplayScreen.prepareStateForSave()
    }

    private val state: GameState
        get() = gameplayScreen.inventoryState()

    private val inBattle: Boolean
        get() = gameplayScreen.isBattleActive()

    private var selectedTab =
        initialTab

    private var selectedWeaponId:
        String? = null

    private var selectedItemId:
        String? = null

    private var selectedQuestItemId:
        String? = null

    private var firstMergeWeaponId:
        String? = null

    private var secondMergeWeaponId:
        String? = null

    private var selectingMergeSlot:
        Int? = null

    private lateinit var titleLabel:
        Label

    private lateinit var soulPointsLabel:
        Label

    private lateinit var tabTable:
        Table

    private lateinit var contentTable:
        Table

    private lateinit var statusLabel:
        Label
    private lateinit var closeButton: TextButton

    init {
        buildUi()
        showTab(initialTab)
    }

    private fun buildUi() {
        val skin = game.uiFactory.skin

        val root = Table().apply {
            setFillParent(true)

            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )

            pad(1f)
        }

        val header = Table().apply {
            touchable = Touchable.childrenOnly
        }

        titleLabel = Label(
            "INVENTORY",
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
            setFontScale(1.1f)
        }

        val battleLabel = Label(
            if (inBattle) {
                "Battle Mode"
            } else {
                ""
            },
            skin,
            UiSkinNames.LabelStyle.TITLE
        )

        closeButton = TextButton(
            if (mergeOnlyMode) {
                "Merge Required"
            } else {
                "Close"
            },
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        ).apply {
            isDisabled = mergeOnlyMode
        }

        header.add(titleLabel)
            .left()
            .padRight(24f)

        header.add(soulPointsLabel)
            .left()

        header.add().growX()

        header.add(battleLabel)
            .padRight(20f)

        header.add(closeButton)
            .width(150f)
            .height(56f)
            .padRight(20f)

        tabTable = Table().apply {
            touchable = Touchable.childrenOnly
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
            .height(70f)

        root.row()

        root.add(tabTable)
            .growX()
            .height(64f)
            .padTop(8f)
            .padBottom(8f)

        root.row()

        root.add(contentTable)
            .grow()
            .top()
            .left()

        root.row()

        root.add(statusLabel)
            .growX()
            .height(42f)
            .left()
            .padTop(36f)
        titleLabel.setFontScale(1.8f)
        soulPointsLabel.setFontScale(1.3f)
        statusLabel.setFontScale(1.1f)

        stage.addActor(root)

        buildTabs()

        closeButton.addListener(
            clickListener {
                closeInventory()
            }
        )
    }

    private fun buildTabs() {
        /*
         * Table.clear() removes both actors and Cell entries.
         * clearChildren() can leave old table cells behind and cause
         * duplicate or broken layouts after repeated rebuilds.
         */
        tabTable.clear()

        val visibleTabs =
            if (mergeOnlyMode) {
                listOf(
                    InventoryTab.MERGE
                )
            } else {
                InventoryTab.values()
                    .toList()
            }

        visibleTabs.forEach { tab ->
            val button = TextButton(
                tab.displayName,
                game.uiFactory.skin,
                UiSkinNames.ButtonStyle.DEFAULT
            ).apply {
                label.setFontScale(1f)
                isDisabled =
                    tab == selectedTab
            }

            button.addListener(
                clickListener {
                    showTab(tab)
                }
            )

            tabTable.add(button)
                .height(64f)
                .growX()
                .padRight(5f)
        }

        tabTable.invalidateHierarchy()
    }

    private fun showTab(
        tab: InventoryTab
    ) {
        val allowedTab =
            if (mergeOnlyMode) {
                InventoryTab.MERGE
            } else {
                tab
            }

        if (
            allowedTab != selectedTab
        ) {
            clearTabSelections()
        }

        selectedTab = allowedTab

        buildTabs()
        refreshCurrentTab()
    }

    private fun clearTabSelections() {
        selectedWeaponId = null
        selectedItemId = null
        selectedQuestItemId = null

        firstMergeWeaponId = null
        secondMergeWeaponId = null
        selectingMergeSlot = null
    }

    private fun updateSoulPoints() {
        soulPointsLabel.setText(
            "SP: ${state.soulPoints}"
        )
    }

    // -------------------------------------------------------------------------
    // Status tab
    // -------------------------------------------------------------------------

    private fun buildStatusTab() {
        val skin = game.uiFactory.skin

        val panel = Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL_LIGHT
            )

            pad(20f)
            top()
            left()
        }

        val equipped =
            WeaponService.equippedWeapon(state)

        val effectsText = if (
            inBattle
        ) {
            val effects =
                gameplayBattleEffects()

            if (effects.isEmpty()) {
                "None"
            } else {
                effects.entries.joinToString(
                    separator = "\n"
                ) { (type, amount) ->

                    "• ${formatEffectName(type)} x$amount"
                }
            }
        } else {
            "None"
        }

        val runesText = if (
            state.runRunes.isEmpty()
        ) {
            "None"
        } else {
            state.runRunes.joinToString(
                separator = "\n"
            ) { runeId ->
                "• ${RuneDescriptions.get(runeId).name}"
            }
        }

        val statusText = buildString {
            append("Health: ")
            append(state.playerHealth)
            append(" / ")
            append(state.playerMaxHealth)

            append("\nStamina: ")
            append(state.playerStamina)
            append(" / ")
            append(state.playerMaxStamina)

            append("\nSoul Points: ")
            append(state.soulPoints)

            append("\nLocation: ")
            append(state.location)

            if (
                state.location ==
                GameState.LOCATION_DUNGEON
            ) {
                append(" F")
                append(state.currentFloor)
            }

            append("\n\nEquipped Weapon:\n")
            append(
                equipped?.let {
                    InventoryFormatting.weaponName(it)
                } ?: "None"
            )

            append("\n\nEffects:\n")
            append(effectsText)

            append("\n\nRunes:\n")
            append(runesText)

            append("\n\nPotion Capacity: ")
            append(
                PotionService.totalPotionCount(state)
            )
            append(" / ")
            append(state.potionCapacity)
        }

        panel.add(
            Label(
                statusText,
                skin,
                UiSkinNames.LabelStyle.DEFAULT
            ).apply {
                setFontScale(1.35f)
                setAlignment(Align.left)
            }
        ).left()

        contentTable.add(panel)
            .grow()
            .top()
            .left()
    }

    /**
     * BattleController remains private to GameplayScreen. The
     * status tab currently displays player effects through this
     * safe public snapshot.
     */
    private fun gameplayBattleEffects():
        Map<BattleEffectType, Int> {

        return gameplayScreen
            .battleEffectSnapshot()
    }

    // -------------------------------------------------------------------------
    // Weapon tab
    // -------------------------------------------------------------------------

    private fun buildWeaponTab() {
        repairWeaponSelection()

        val layout = Table()
        val grid = buildWeaponGrid(
            selectedIds = setOfNotNull(
                selectedWeaponId
            ),
            onSelected = { weapon ->
                selectedWeaponId =
                    weapon.instanceId

                refreshCurrentTab()
            }
        )

        val details =
            buildWeaponDetailsPanel()

        layout.add(grid)
            .grow()
            .top()
            .left()
            .padRight(16f)

        layout.add(details)
            .width(390f)
            .growY()
            .top()

        contentTable.add(layout)
            .grow()
    }

    private fun buildWeaponGrid(
        selectedIds: Set<String> = emptySet(),
        onSelected: (WeaponState) -> Unit,
        filter: (WeaponState) -> Boolean = {
            true
        }
    ): ScrollPane {
        val skin = game.uiFactory.skin

        val grid = Table().apply {
            top()
            left()
            pad(10f)
        }

        val weapons = state.runWeapons.filter(filter)

        if (weapons.isEmpty()) {
            grid.add(
                Label(
                    "No compatible weapons available.",
                    skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setFontScale(1.15f)
                }
            ).pad(25f)

            return ScrollPane(
                grid,
                skin
            ).apply {
                setFadeScrollBars(false)
            }
        }

        weapons.forEachIndexed { index, weapon ->

            val equipped = weapon.instanceId == state.equippedWeaponInstanceId

            val selected = weapon.instanceId in selectedIds

            val levelText =
                if (weapon.level >= WeaponService.MAX_WEAPON_LEVEL) {
                    "MAX"
                } else {
                    "Lv.${weapon.level}"
                }

            val button = createIconGridButton(
                iconPath = AssetPaths.InventoryIcon.weapon(weapon.type),
                badgeText = levelText,
                selected = selected,
                equipped = equipped,
                action = { onSelected(weapon) }
            )

            grid.add(button)
                .size(150f, 150f)
                .pad(10f)

            if ((index + 1) % 4 == 0) {
                grid.row()
            }
        }

        return ScrollPane(
            grid,
            skin
        ).apply {
            setFadeScrollBars(false)
        }
    }

    private fun buildWeaponDetailsPanel():
        Table {

        val skin = game.uiFactory.skin

        val panel = Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL_LIGHT
            )

            pad(20f)
            top()
            left()
        }

        val weapon =
            selectedWeaponId?.let {
                WeaponService.findWeapon(
                    state,
                    it
                )
            }

        if (weapon == null) {
            panel.add(
                Label(
                    "Select a weapon to view details.",
                    skin
                )
            ).width(340f)
                .left()

            return panel
        }

        val definition =
            findWeaponDefinition(
                weapon.type
            )

        val equipped =
            weapon.instanceId ==
                state.equippedWeaponInstanceId

        val details = buildString {
            append(
                InventoryFormatting.weaponName(
                    weapon
                )
            )

            append("\n\nBase Damage: ")
            append(
                weaponBaseDamage(
                    weapon,
                    definition
                )
            )

            append("\n\nAbilities:")

            definition?.abilities
                ?.forEach { ability ->
                    append("\n• ")
                    append(ability.name)
                    append(" — ")

                    if (
                        weapon.level >=
                        ability.unlockLevel
                    ) {
                        append("Unlocked")
                    } else {
                        append("Unlock Lv.")
                        append(
                            ability.unlockLevel
                        )
                    }

                    append(", STA ")
                    append(ability.staminaCost)
                    append(", CD ")
                    append(ability.cooldownRounds)
                }
        }

        val detailsLabel = Label(
            details,
            skin
        ).apply {
            setWrap(true)
            setAlignment(Align.left)
        }

        val equipButton = TextButton(
            when {
                equipped -> "Equipped"
                inBattle ->
                    "Cannot Equip in Battle"

                else -> "Equip"
            },
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        equipButton.isDisabled =
            equipped || inBattle

        equipButton.addListener(
            clickListener {
                val result =
                    gameplayScreen.equipWeapon(
                        weapon.instanceId
                    )

                showOperationResult(result)

                if (
                    result ==
                    InventoryOperationResult.SUCCESS
                ) {
                    selectedWeaponId =
                        weapon.instanceId

                    refreshCurrentTab()
                }
            }
        )

        panel.add(detailsLabel)
            .width(340f)
            .growY()
            .top()
            .left()

        panel.row()

        panel.add(equipButton)
            .width(320f)
            .height(62f)
            .padTop(20f)

        return panel
    }

    private fun repairWeaponSelection() {
        val selected =
            selectedWeaponId?.let {
                WeaponService.findWeapon(
                    state,
                    it
                )
            }

        if (selected == null) {
            selectedWeaponId =
                WeaponService
                    .equippedWeapon(state)
                    ?.instanceId
                    ?: state.runWeapons
                        .firstOrNull()
                        ?.instanceId
        }
    }

    // -------------------------------------------------------------------------
    // Merge tab
    // -------------------------------------------------------------------------

    private fun buildMergeTab() {
        if (inBattle) {
            buildDisabledMergeTab()
            return
        }

        if (selectingMergeSlot != null) {
            buildMergeWeaponSelection()
            return
        }

        val skin = game.uiFactory.skin
        val root = Table().apply {
            pad(20f)
            top()
        }

        val first =
            firstMergeWeaponId?.let {
                WeaponService.findWeapon(
                    state,
                    it
                )
            }

        val second =
            secondMergeWeaponId?.let {
                WeaponService.findWeapon(
                    state,
                    it
                )
            }

        val firstSlot = TextButton(
            first?.let {
                InventoryFormatting.weaponName(it)
            } ?: "Select First Weapon",
            skin
        )

        val secondSlot = TextButton(
            second?.let {
                InventoryFormatting.weaponName(it)
            } ?: "Select Second Weapon",
            skin
        )

        firstSlot.addListener(
            clickListener {
                selectingMergeSlot = 1
                refreshCurrentTab()
            }
        )

        secondSlot.addListener(
            clickListener {
                selectingMergeSlot = 2
                refreshCurrentTab()
            }
        )

        val outputPanel = Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL_LIGHT
            )
            pad(5f)
        }

        val preview =
            if (
                first != null &&
                second != null
            ) {
                gameplayScreen
                    .previewWeaponMerge(
                        first.instanceId,
                        second.instanceId
                    )
            } else {
                null
            }

        val previewData =
            preview?.getOrNull()

        val outputText = when {
            first == null ||
                second == null ->
                "Output Preview\n\nSelect two weapons."

            previewData == null ->
                "Invalid Merge\n\n" +
                    (
                        preview
                            ?.exceptionOrNull()
                            ?.message
                            ?: "The selected weapons cannot be merged."
                        )

            else ->
                buildMergePreviewText(
                    previewData
                )
        }

        val outputLabel = Label(
            outputText,
            skin
        ).apply {
            setAlignment(Align.center)
            setWrap(true)
        }

        outputPanel.add(outputLabel)
            .width(340f)
            .height(180f)

        val confirmButton = TextButton(
            "Confirm Merge",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        confirmButton.isDisabled =
            previewData == null

        confirmButton.addListener(
            clickListener {
                confirmMerge()
            }
        )

        root.add(firstSlot)
            .size(300f, 110f)
            .padRight(20f)

        root.add(Label("+", skin))
            .padRight(20f)

        root.add(secondSlot)
            .size(300f, 110f)
            .padRight(30f)

        root.add(Label("=", skin))
            .padRight(30f)

        root.add(outputPanel)
            .size(380f, 220f)

        root.row()

        root.add(confirmButton)
            .colspan(5)
            .width(340f)
            .height(68f)
            .padTop(30f)

        contentTable.add(root)
            .grow()
            .top()
    }

    private fun buildDisabledMergeTab() {
        val skin = game.uiFactory.skin

        val panel = Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL_LIGHT
            )
            pad(5f)
        }

        panel.add(
            Label(
                "Weapons cannot be merged during battle.",
                skin
            ).apply {
                setFontScale(1.2f)
            }
        )

        contentTable.add(panel)
            .grow()
    }

    private fun buildMergeWeaponSelection() {
        val skin = game.uiFactory.skin
        val root = Table().apply {
            top()
            left()
        }

        val slot =
            requireNotNull(selectingMergeSlot)

        val firstWeapon =
            firstMergeWeaponId?.let {
                WeaponService.findWeapon(
                    state,
                    it
                )
            }

        val filter: (WeaponState) -> Boolean =
            if (
                slot == 2 &&
                firstWeapon != null
            ) {
                { weapon ->
                    weapon.instanceId !=
                        firstWeapon.instanceId &&
                        weapon.type.equals(
                            firstWeapon.type,
                            ignoreCase = true
                        )
                }
            } else {
                { weapon ->
                    weapon.instanceId !=
                        if (slot == 1) {
                            secondMergeWeaponId
                        } else {
                            firstMergeWeaponId
                        }
                }
            }

        val instruction = Label(
            if (slot == 1) {
                "Choose the first merge weapon."
            } else {
                "Choose a ${firstWeapon?.type ?: ""} " +
                    "weapon for the second slot."
            },
            skin
        )

        val backButton = TextButton(
            "Back to Merge",
            skin
        )
        backButton.addListener(
            clickListener {
                selectingMergeSlot = null
                refreshCurrentTab()
            }
        )

        root.add(instruction)
            .left()
            .pad(5f)

        root.add().growX()

        root.add(backButton)
            .width(220f)
            .height(54f)

        root.row()

        root.add(
            buildWeaponGrid(
                selectedIds = setOfNotNull(
                    firstMergeWeaponId,
                    secondMergeWeaponId
                ),
                onSelected = { weapon ->
                    when (slot) {
                        1 -> {
                            firstMergeWeaponId =
                                weapon.instanceId

                            val secondWeapon =
                                secondMergeWeaponId?.let { id ->
                                    WeaponService.findWeapon(
                                        state,
                                        id
                                    )
                                }

                            if (
                                secondWeapon != null &&
                                !secondWeapon.type.equals(
                                    weapon.type,
                                    ignoreCase = true
                                )
                            ) {
                                secondMergeWeaponId = null
                            }
                        }

                        2 -> {
                            secondMergeWeaponId =
                                weapon.instanceId
                        }
                    }

                    selectingMergeSlot = null
                    refreshCurrentTab()
                },
                filter = filter
            )
        ).colspan(3)
            .grow()
            .padTop(1f)

        contentTable.add(root)
            .grow()
    }

    private fun buildMergePreviewText(
        preview: WeaponMergePreview
    ): String {
        return buildString {
            append("Output Preview\n\n")
            append(
                preview.resultType
                    .replaceFirstChar {
                        it.uppercase()
                    }
            )
            append(" Lv.")
            append(preview.resultLevel)

            if (
                preview.resultLevel >=
                WeaponService.MAX_WEAPON_LEVEL
            ) {
                append(" (max lv)")
            }

            append("\n\n")
            append(preview.firstLevel())
            append(" + ")
            append(preview.secondLevel())
            append(" = ")
            append(preview.uncappedLevel)

            if (preview.wastedLevels > 0) {
                append("\nWasted Levels: ")
                append(preview.wastedLevels)
            }
        }
    }

    private fun WeaponMergePreview.firstLevel():
        String {

        return "Lv.${firstWeapon.level}"
    }

    private fun WeaponMergePreview.secondLevel():
        String {

        return "Lv.${secondWeapon.level}"
    }

    private fun confirmMerge() {
        val first =
            firstMergeWeaponId ?: return

        val second =
            secondMergeWeaponId ?: return

        Dialogs.confirm(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Confirm Merge",
            message =
                "Consume both selected weapons and create " +
                    "the previewed weapon?",
            confirmText = "Merge",
            cancelText = "Cancel",
            onConfirmed = {
                val result =
                    gameplayScreen.mergeWeapons(
                        first,
                        second
                    )

                showOperationResult(
                    result.first
                )

                if (
                    result.first ==
                    InventoryOperationResult.SUCCESS
                ) {
                    firstMergeWeaponId = null
                    secondMergeWeaponId = null

                    selectedWeaponId =
                        result.second?.instanceId

                    if (mergeOnlyMode) {
                        closeInventory(
                            tutorialMergeCompleted = true
                        )
                    } else {
                        refreshCurrentTab()
                    }
                }
            }, onCancelled = {}
        )
    }

    // -------------------------------------------------------------------------
    // Items tab
    // -------------------------------------------------------------------------

    private fun buildItemsTab() {
        repairItemSelection()

        val layout = Table()

        layout.add(buildItemGrid())
            .grow()
            .top()
            .left()
            .padRight(16f)

        layout.add(buildItemDetailsPanel())
            .width(390f)
            .growY()
            .top()

        contentTable.add(layout)
            .grow()
    }

    private fun buildItemGrid(): ScrollPane {
        val skin = game.uiFactory.skin
        val grid = Table().apply {
            top()
            left()
            pad(10f)
        }

        if (state.runItems.isEmpty()) {
            grid.add(
                Label(
                    "No run items owned.",
                    skin
                )
            ).pad(25f)

            return ScrollPane(grid, skin)
        }

        state.runItems.forEachIndexed { index, item ->

            val selected =
                item.itemId ==
                    selectedItemId

            val iconPath =
                AssetPaths.InventoryIcon.item(
                    item.itemId
                )

            val button: Actor =
                if (iconPath != null) {
                    createIconGridButton(
                        iconPath = iconPath,
                        badgeText = "x${item.amount}",
                        selected = selected,
                        action = {
                            selectedItemId =
                                item.itemId

                            refreshCurrentTab()
                        }
                    )
                } else {
                    /*
                     * Temporary fallback for new items without an icon.
                     */
                    TextButton(
                        buildString {
                            append(
                                InventoryFormatting
                                    .itemName(item.itemId)
                            )

                            append("\nx")
                            append(item.amount)
                        },
                        skin,
                        UiSkinNames.ButtonStyle.DEFAULT
                    ).apply {
                        label.setWrap(true)
                        label.setFontScale(1.2f)

                        addListener(
                            clickListener {
                                selectedItemId =
                                    item.itemId

                                refreshCurrentTab()
                            }
                        )
                    }
                }

            grid.add(button)
                .size(150f, 150f)
                .pad(10f)

            if ((index + 1) % 4 == 0) {
                grid.row()
            }
        }

        return ScrollPane(
            grid,
            skin
        ).apply {
            setFadeScrollBars(false)
        }
    }

    private fun buildItemDetailsPanel(): Table {
        val skin = game.uiFactory.skin

        val panel = Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL_LIGHT
            )
            pad(20f)
            top()
            left()
        }

        val stack =
            selectedItemId?.let { id ->

                state.runItems.firstOrNull {
                    it.itemId == id
                }
            }

        if (stack == null) {
            panel.add(
                Label(
                    "Select an item to view details.",
                    skin
                )
            ).width(340f)

            return panel
        }

        val definition =
            findItemDefinition(
                stack.itemId
            )

        val details = buildString {
            append(
                definition?.name
                    ?: InventoryFormatting
                        .itemName(stack.itemId)
            )

            append("\nOwned: ")
            append(stack.amount)

            append("\n\n")
            append(
                definition?.description
                    ?: "No description available."
            )

            if (
                PotionService.isPotion(
                    stack.itemId
                )
            ) {
                append("\n\nPotion Capacity: ")
                append(
                    PotionService
                        .totalPotionCount(state)
                )
                append(" / ")
                append(state.potionCapacity)
            }
        }

        val useButton = TextButton(
            itemUseButtonText(stack),
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        useButton.isDisabled =
            !canUseItem(stack)

        useButton.addListener(
            clickListener {
                useSelectedItem(stack)
            }
        )
        val isPotion =
            PotionService.isPotion(
                stack.itemId
            )

        val dropButton = TextButton(
            "Drop One",
            skin,
            UiSkinNames.ButtonStyle.DANGER
        ).apply {
            isVisible = isPotion
            isDisabled =
                !isPotion ||
                    stack.amount <= 0
        }

        dropButton.addListener(
            clickListener {
                confirmDropPotion(stack)
            }
        )

        panel.add(
            Label(
                details,
                skin
            ).apply {
                setWrap(true)
                setAlignment(Align.left)
            }
        ).width(340f)
            .growY()
            .top()
            .left()

        panel.row()

        val actions = Table().apply {
            add(useButton)
                .width(
                    if (isPotion) {
                        155f
                    } else {
                        320f
                    }
                )
                .height(62f)

            if (isPotion) {
                add(dropButton)
                    .width(155f)
                    .height(62f)
                    .padLeft(10f)
            }
        }

        panel.add(actions)
            .width(320f)
            .padTop(20f)

        return panel
    }

    private fun itemUseButtonText(
        stack: ItemStackState
    ): String {
        return when {
            PotionService.isPotion(
                stack.itemId
            ) && inBattle ->
                "Use Potion"

            PotionService.isPotion(
                stack.itemId
            ) ->
                "Battle Only"

            stack.itemId ==
                "mimirs_tear" ->
                if (inBattle) {
                    "Cannot Use in Battle"
                } else {
                    "Use"
                }

            stack.itemId ==
                "dwarves_steel" ->
                if (inBattle) {
                    "Cannot Use in Battle"
                } else {
                    "Use"
                }

            else -> "Cannot Use"
        }
    }

    private fun canUseItem(
        stack: ItemStackState
    ): Boolean {
        return when {
            PotionService.isPotion(
                stack.itemId
            ) -> inBattle

            stack.itemId in setOf(
                "mimirs_tear",
                "dwarves_steel"
            ) -> !inBattle

            else -> false
        }
    }

    private fun useSelectedItem(
        stack: ItemStackState
    ) {
        if (
            PotionService.isPotion(
                stack.itemId
            )
        ) {
            val potionId = stack.itemId

            game.switchScreen(
                gameplayScreen
            )

            dispose()

            gameplayScreen.beginInventoryPotionUse(
                potionId
            )

            return
        }

        val result =
            when (stack.itemId) {
                "mimirs_tear" ->
                    gameplayScreen
                        .useMimirsTear()

                "dwarves_steel" ->
                    gameplayScreen
                        .useDwarvesSteel()

                else ->
                    InventoryOperationResult
                        .INVALID_ITEM
            }

        showOperationResult(result)

        if (
            result ==
            InventoryOperationResult.SUCCESS
        ) {
            repairItemSelection()
            refreshCurrentTab()
        }
    }

    private fun repairItemSelection() {
        val selectedExists =
            state.runItems.any {
                it.itemId ==
                    selectedItemId
            }

        if (!selectedExists) {
            selectedItemId =
                state.runItems
                    .firstOrNull()
                    ?.itemId
        }
    }


    private fun buildRunesTab() {
        val skin =
            game.uiFactory.skin

        val list = Table().apply {
            top()
            left()
            pad(12f)
        }

        if (state.runRunes.isEmpty()) {
            list.add(
                Label(
                    "No runes are active.",
                    skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setFontScale(1.15f)
                }
            ).pad(30f)
                .left()
        } else {
            state.runRunes.forEach { runeId ->
                val description =
                    RuneDescriptions.get(
                        runeId
                    )

                val row = Table().apply {
                    background =
                        skin.getDrawable(
                            UiSkinNames.Drawable
                                .PANEL_LIGHT
                        )

                    pad(18f)
                }

                val iconPath =
                    AssetPaths.RuneIcon.forId(
                        runeId
                    )

                if (iconPath != null) {
                    val icon = Image(
                        TextureRegionDrawable(
                            TextureRegion(
                                game.assets.texture(
                                    iconPath
                                )
                            )
                        )
                    ).apply {
                        setScaling(Scaling.fit)
                        touchable =
                            Touchable.disabled
                    }

                    row.add(icon)
                        .size(110f)
                        .padRight(22f)
                        .top()
                }

                val text = buildString {
                    append(description.name)

                    append("\n\nPositive:\n")
                    append(description.positive)

                    append("\n\nNegative:\n")
                    append(description.negative)
                }

                row.add(
                    Label(
                        text,
                        skin,
                        UiSkinNames.LabelStyle.DEFAULT
                    ).apply {
                        setWrap(true)
                        setAlignment(
                            Align.left
                        )
                        setFontScale(1.15f)
                    }
                ).width(850f)
                    .left()
                    .top()

                list.add(row)
                    .growX()
                    .padBottom(12f)

                list.row()
            }
        }

        contentTable.add(
            ScrollPane(
                list,
                skin
            ).apply {
                setFadeScrollBars(false)
            }
        ).grow()
    }

    private fun buildQuestItemsTab() {
        repairQuestItemSelection()

        val layout = Table()

        layout.add(buildQuestItemGrid())
            .grow()
            .top()
            .left()
            .padRight(16f)

        layout.add(
            buildQuestItemDetailsPanel()
        ).width(390f)
            .growY()
            .top()

        contentTable.add(layout)
            .grow()
    }

    private fun buildQuestItemGrid():
        ScrollPane {

        val skin =
            game.uiFactory.skin

        val grid = Table().apply {
            top()
            left()
            pad(10f)
        }

        if (state.questItems.isEmpty()) {
            grid.add(
                Label(
                    "No quest items owned.",
                    skin
                )
            ).pad(25f)

            return ScrollPane(grid, skin)
        }

        state.questItems.forEachIndexed { index, item ->

            val selected =
                item.itemId ==
                    selectedQuestItemId

            val iconPath =
                AssetPaths.QuestItemIcon.forId(
                    item.itemId
                ) ?: AssetPaths.InventoryIcon.item(
                    item.itemId
                )

            val button: Actor =
                if (iconPath != null) {
                    createIconGridButton(
                        iconPath = iconPath,
                        badgeText = "x${item.amount}",
                        selected = selected,
                        action = {
                            selectedQuestItemId =
                                item.itemId

                            refreshCurrentTab()
                        }
                    )
                } else {
                    TextButton(
                        buildString {
                            append(
                                InventoryFormatting
                                    .itemName(item.itemId)
                            )

                            append("\nx")
                            append(item.amount)
                        },
                        skin
                    ).apply {
                        label.setWrap(true)
                        label.setFontScale(1.2f)

                        addListener(
                            clickListener {
                                selectedQuestItemId =
                                    item.itemId

                                refreshCurrentTab()
                            }
                        )
                    }
                }

            grid.add(button)
                .size(150f, 150f)
                .pad(10f)

            if ((index + 1) % 4 == 0) {
                grid.row()
            }
        }

        return ScrollPane(
            grid,
            skin
        ).apply {
            setFadeScrollBars(false)
        }
    }

    private fun buildQuestItemDetailsPanel():
        Table {

        val skin =
            game.uiFactory.skin

        val panel = Table().apply {
            background =
                skin.getDrawable(
                    UiSkinNames.Drawable
                        .PANEL_LIGHT
                )

            pad(20f)
            top()
            left()
        }

        val stack =
            selectedQuestItemId?.let { selectedId ->

                state.questItems
                    .firstOrNull {
                        it.itemId ==
                            selectedId
                    }
            }

        if (stack == null) {
            panel.add(
                Label(
                    "Select a quest item to view details.",
                    skin
                )
            ).width(340f)
                .left()

            return panel
        }

        val definition =
            findItemDefinition(
                stack.itemId
            )

        val text = buildString {
            append(
                definition?.name
                    ?: InventoryFormatting
                        .itemName(
                            stack.itemId
                        )
            )

            append("\nOwned: ")
            append(stack.amount)

            append("\n\n")
            append(
                definition?.description
                    ?: "A permanent quest item."
            )

            append(
                "\n\nQuest items are consumed only " +
                    "when fulfilling their related quest."
            )
        }

        panel.add(
            Label(
                text,
                skin
            ).apply {
                setWrap(true)
                setAlignment(Align.left)
            }
        ).width(340f)
            .top()
            .left()

        return panel
    }

    private fun repairQuestItemSelection() {
        val selectedExists =
            state.questItems.any {
                it.itemId ==
                    selectedQuestItemId
            }

        if (!selectedExists) {
            selectedQuestItemId =
                state.questItems
                    .firstOrNull()
                    ?.itemId
        }
    }

    private fun buildPerksTab() {
        val skin =
            game.uiFactory.skin

        val list = Table().apply {
            top()
            left()
            pad(18f)
        }

        var hasEntries = false

        PerkService.ALL_PERKS
            .sorted()
            .forEach { perkId ->
                val tier =
                    PerkService.unlockedTier(
                        state,
                        perkId
                    )

                if (tier <= 0) {
                    return@forEach
                }

                hasEntries = true

                val selected =
                    state.runActive &&
                        state.selectedRunPerkId ==
                        perkId

                addPerkRow(
                    list = list,
                    iconPath =
                        AssetPaths.PerkIcon.forId(
                            perkId
                        ),
                    title = buildString {
                        append(
                            PerkService.displayName(
                                perkId
                            )
                        )
                        append(" — Tier ")
                        append(tier)
                    },
                    description =
                        PerkService.description(
                            perkId,
                            tier
                        ),
                    status =
                        if (selected) {
                            "Selected for current run"
                        } else {
                            ""
                        }
                )
            }

        if (state.terrainNegationRingActive) {
            hasEntries = true

            addPerkRow(
                list = list,
                iconPath =
                    AssetPaths.PerkIcon
                        .TERRAIN_NEGATION_RING,
                title =
                    "Terrain-Negation Ring",
                description =
                    "Puddles cost normal movement Stamina, " +
                        "and Scorched Ground does not apply Flame.",
                status =
                    "Active for current run"
            )
        }

        if (state.floorRestartUnlocked) {
            hasEntries = true
            val restartStatus = when {
                !state.runActive ->
                    "Available on the next Dungeon run"

                state.floorRestartUsedThisRun ->
                    "Already used during this run"

                else ->
                    "Available during this run"
            }
            addPerkRow(
                list = list,
                iconPath =
                    AssetPaths.PerkIcon
                        .ODINS_FINAL_BLESSING,
                title =
                    "Odin's Final Blessing",
                description =
                    "When defeated in the Dungeon, restart " +
                        "the current floor once per run.",
                status =
                    restartStatus
            )
        }

        if (!hasEntries) {
            list.add(
                Label(
                    "No perks or temporary run benefits " +
                        "are available.",
                    skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setFontScale(1.15f)
                }
            ).pad(30f)
        }

        contentTable.add(
            ScrollPane(
                list,
                skin
            ).apply {
                setFadeScrollBars(false)
            }
        ).grow()
    }

    private fun findWeaponDefinition(
        weaponType: String
    ): WeaponDefinition? {
        return game.data.weapons.weapons
            .firstOrNull {
                it.id.equals(
                    weaponType,
                    ignoreCase = true
                )
            }
    }

    private fun findItemDefinition(
        itemId: String
    ): ItemDefinition? {
        return game.data.items.items
            .firstOrNull {
                it.id.equals(
                    itemId,
                    ignoreCase = true
                )
            }
    }

    private fun confirmDropPotion(
        stack: ItemStackState
    ) {
        if (
            !PotionService.isPotion(
                stack.itemId
            )
        ) {
            showOperationResult(
                InventoryOperationResult.INVALID_ITEM
            )

            return
        }

        val potionName =
            findItemDefinition(
                stack.itemId
            )?.name
                ?: InventoryFormatting.itemName(
                    stack.itemId
                )

        Dialogs.confirm(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Drop Potion",
            message = buildString {
                append("Drop one ")
                append(potionName)
                append("?")

                append("\n\nOwned: ")
                append(stack.amount)

                append("\nPotion Capacity: ")
                append(
                    PotionService.totalPotionCount(
                        state
                    )
                )
                append(" / ")
                append(state.potionCapacity)

                append(
                    "\n\nDropped Potions cannot be recovered."
                )
            },
            confirmText = "Drop One",
            cancelText = "Cancel",
            onConfirmed = {

                dropPotion(stack.itemId)
            }, onCancelled = {}
        )
    }

    private fun dropPotion(
        potionId: String
    ) {
        val potionName =
            findItemDefinition(
                potionId
            )?.name
                ?: InventoryFormatting.itemName(
                    potionId
                )

        val result =
            gameplayScreen.dropPotion(
                potionId
            )

        if (
            result ==
            InventoryOperationResult.SUCCESS
        ) {
            statusLabel.setText(
                "Dropped one $potionName."
            )

            repairItemSelection()
            refreshCurrentTab()

            /*
             * refreshCurrentTab() clears the status text, so set it
             * afterward.
             */
            statusLabel.setText(
                "Dropped one $potionName."
            )
        } else {
            showOperationResult(result)
        }
    }

    private fun weaponBaseDamage(
        weapon: WeaponState,
        definition: WeaponDefinition?
    ): Int {
        if (definition == null) {
            return 0
        }

        val level =
            weapon.level.coerceIn(
                1,
                definition.maxLevel
            )

        return if (
            level ==
            WeaponService.MAX_WEAPON_LEVEL &&
            definition.level15BaseDamage > 0
        ) {
            definition.level15BaseDamage
        } else {
            definition.baseDamage +
                definition.damagePerLevel *
                (level - 1)
        }
    }

    private fun formatEffectName(
        effect: BattleEffectType
    ): String {
        return effect.name
            .lowercase()
            .replaceFirstChar {
                it.uppercase()
            }
    }

    // -------------------------------------------------------------------------
    // Operation feedback
    // -------------------------------------------------------------------------

    private fun showOperationResult(
        result: InventoryOperationResult
    ) {
        if (
            result ==
            InventoryOperationResult.SUCCESS
        ) {
            statusLabel.setText(
                "Operation completed."
            )

            updateSoulPoints()
            return
        }

        val message = when (result) {
            InventoryOperationResult.SUCCESS -> "Operation completed."

            InventoryOperationResult.NOT_FOUND -> "The selected inventory entry no longer exists."

            InventoryOperationResult.INVALID_AMOUNT -> "The requested amount is invalid."

            InventoryOperationResult.INVALID_ITEM -> "This item cannot be used."

            InventoryOperationResult.INVALID_WEAPON -> "The selected weapon is invalid."

            InventoryOperationResult.DIFFERENT_WEAPON_TYPES -> "Only weapons of the same type can be merged."

            InventoryOperationResult.SAME_WEAPON_SELECTED -> "The same weapon cannot occupy both merge slots."

            InventoryOperationResult.CANNOT_CHANGE_DURING_BATTLE -> "This operation is unavailable during battle."

            InventoryOperationResult.CANNOT_REMOVE_EQUIPPED_WEAPON -> "The equipped weapon cannot be removed."

            InventoryOperationResult.NO_EQUIPPED_WEAPON -> "No weapon is equipped."

            InventoryOperationResult.POTION_CAPACITY_FULL -> "Potion capacity is full."

            InventoryOperationResult.NOT_USABLE_HERE -> "This item cannot be used here."

            InventoryOperationResult.ALREADY_MAX_LEVEL -> "The equipped weapon is already at maximum level."
        }

        statusLabel.setText(message)

        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Inventory",
            message = message
        )
    }

    // -------------------------------------------------------------------------
    // Navigation
    // -------------------------------------------------------------------------

    private fun closeInventory(
        disposeScreen: Boolean = true,
        tutorialMergeCompleted: Boolean = false
    ) {
        if (
            mergeOnlyMode &&
            !tutorialMergeCompleted
        ) {
            statusLabel.setText(
                "Merge the two Swords to continue."
            )

            return
        }

        gameplayScreen.saveInventoryChanges()

        game.switchScreen(
            gameplayScreen
        )

        if (disposeScreen) {
            dispose()
        }
    }

    override fun hide() {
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

    private fun refreshCurrentTab() {
        if (!::contentTable.isInitialized) {
            return
        }

        /*
         * Clear actors and their Table cells before rebuilding.
         */
        contentTable.clear()

        if (::statusLabel.isInitialized) {
            statusLabel.setText("")
        }

        updateSoulPoints()

        when (selectedTab) {
            InventoryTab.STATUS ->
                buildStatusTab()

            InventoryTab.WEAPON ->
                buildWeaponTab()

            InventoryTab.MERGE ->
                buildMergeTab()

            InventoryTab.ITEMS ->
                buildItemsTab()

            InventoryTab.RUNES ->
                buildRunesTab()

            InventoryTab.QUEST_ITEMS ->
                buildQuestItemsTab()

            InventoryTab.PERKS ->
                buildPerksTab()
        }

        contentTable.invalidateHierarchy()
    }

    private fun createIconGridButton(
        iconPath: String,
        badgeText: String,
        selected: Boolean,
        equipped: Boolean = false,
        action: () -> Unit
    ): Button {
        val skin = game.uiFactory.skin

        val style = Button.ButtonStyle().apply {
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

        val button = Button(style).apply {
            isChecked = selected
        }

        val icon = Image(
            TextureRegionDrawable(
                TextureRegion(
                    game.assets.texture(
                        iconPath
                    )
                )
            )
        ).apply {
            setScaling(Scaling.fit)

            /*
             * The Button—not the image—must receive touches.
             */
            touchable = Touchable.disabled
        }

        val badge = Label(
            badgeText,
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(0.95f)
            setAlignment(Align.bottomRight)
            touchable = Touchable.disabled
        }

        val equippedLabel = Label(
            if (equipped) {
                "E"
            } else {
                ""
            },
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(1.05f)
            touchable = Touchable.disabled
        }

        val overlay = Table().apply {
            touchable = Touchable.disabled

            add().grow()

            row()

            add(equippedLabel)
                .left()
                .pad(5f)

            add(badge)
                .right()
                .pad(5f)
        }

        val stack = Stack().apply {
            touchable = Touchable.disabled

            add(icon)
            add(overlay)
        }

        button.add(stack)
            .grow()
            .pad(10f)

        button.addListener(
            clickListener {
                action()
            }
        )

        return button
    }

    private fun addPerkRow(
        list: Table,
        iconPath: String?,
        title: String,
        description: String,
        status: String = ""
    ) {
        val skin =
            game.uiFactory.skin

        val row = Table().apply {
            background =
                skin.getDrawable(
                    UiSkinNames.Drawable.PANEL_LIGHT
                )

            pad(18f)
        }

        if (iconPath != null) {
            val icon = Image(
                TextureRegionDrawable(
                    TextureRegion(
                        game.assets.texture(
                            iconPath
                        )
                    )
                )
            ).apply {
                setScaling(Scaling.fit)
                touchable =
                    Touchable.disabled
            }

            row.add(icon)
                .size(110f)
                .padRight(22f)
                .top()
        }

        val text = buildString {
            append(title)

            append("\n")
            append(description)

            if (status.isNotBlank()) {
                append("\n[")
                append(status)
                append("]")
            }
        }

        row.add(
            Label(
                text,
                skin,
                UiSkinNames.LabelStyle.DEFAULT
            ).apply {
                setWrap(true)
                setAlignment(Align.left)
                setFontScale(1.15f)
            }
        ).width(850f)
            .left()
            .top()

        list.add(row)
            .growX()
            .padBottom(12f)

        list.row()
    }
}
