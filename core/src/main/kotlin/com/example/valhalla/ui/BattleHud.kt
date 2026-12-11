package com.example.valhalla.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Group
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.Touchable
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Scaling
import com.example.valhalla.ValhallaGame
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.battle.BattleController
import com.example.valhalla.battle.BattlePhase
import com.example.valhalla.battle.ui.AbilityAimListener
import com.example.valhalla.data.definition.WeaponAbilityDefinition

class BattleHud(
    private val game: ValhallaGame,
    private val controllerProvider:
        () -> BattleController?,
    private val inputBlockedProvider:
        () -> Boolean = { false },
    private val continuationAbilityIdProvider:
        () -> String? = { null },
    private val abilitySequencePendingProvider:
        () -> Boolean = { false },
    private val abilityAllowedProvider:
        (String) -> Boolean = { true },
    private val endTurnAllowedProvider:
        () -> Boolean = { true },
    private val abilityAimListener:
    AbilityAimListener,
    private val onDetailsPressed: () -> Unit,
    private val onBattleLogPressed: () -> Unit,
    private val onEndTurnPressed: () -> Unit,
    private val onCancelTargetPressed: () -> Unit
) : Group() {
    private val battleLogButton:
        TextButton
    private val root = Table()

    private val abilityButtons =
        mutableListOf<ImageButton>()

    private val abilityStatusLabels =
        mutableListOf<Label>()

    private val detailsButton:
        TextButton

    private val endTurnButton:
        TextButton


    private val cancelButton:
        TextButton

    private var weaponAbilities:
        List<WeaponAbilityDefinition> =
        emptyList()

    private var weaponLevel = 1

    private var weaponType = ""

    init {
        touchable = Touchable.childrenOnly

        val skin = game.uiFactory.skin

        root.setFillParent(true)
        root.touchable = Touchable.childrenOnly

        /*
         * No panel background is used. The controls float over
         * the map.
         */
        val rightControls = Table().apply {
            touchable = Touchable.childrenOnly
        }
        battleLogButton = TextButton(
            "Battle Log",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        ).apply {
            label.setFontScale(1f)
        }
        battleLogButton.addListener(
            clickListener {
                onBattleLogPressed()
            }
        )
        val abilityGrid = Table().apply {
            touchable = Touchable.childrenOnly
        }

        repeat(4) { index ->
            val abilityButton =
                createAbilityButton(
                    AssetPaths.Battle.NO_ABILITY
                )

            val statusLabel = Label(
                "",
                skin,
                UiSkinNames.LabelStyle.DEFAULT
            ).apply {
                setFontScale(1f)
                setAlignment(
                    Align.center
                )
                touchable = Touchable.disabled
            }

            abilityButtons += abilityButton
            abilityStatusLabels += statusLabel

            abilityButton.addListener(
                createAbilityInputListener(
                    index
                )
            )

            val cell = Table().apply {
                touchable = Touchable.childrenOnly

                add(abilityButton)
                    .size(ABILITY_BUTTON_SIZE)

                row()

                add(statusLabel)
                    .width(ABILITY_BUTTON_SIZE)
                    .height(30f)
                    .padTop(4f)
            }

            abilityGrid.add(cell)
                .pad(ABILITY_BUTTON_GAP)

            if ((index + 1) % 2 == 0) {
                abilityGrid.row()
            }
        }

        detailsButton = TextButton(
            "Enemy Details",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        ).apply {
            label.setFontScale(0.9f)
        }

        endTurnButton = TextButton(
            "End Turn",
            skin,
            UiSkinNames.ButtonStyle.DANGER
        ).apply {
            label.setFontScale(1f)
        }

        cancelButton = TextButton(
            "Cancel Target",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        ).apply {
            label.setFontScale(0.88f)
            isVisible = false
        }

        detailsButton.addListener(
            clickListener {
                onDetailsPressed()
            }
        )

        endTurnButton.addListener(
            clickListener {
                onEndTurnPressed()
            }
        )

        cancelButton.addListener(
            clickListener {
                onCancelTargetPressed()
            }
        )

        rightControls.add(abilityGrid)
            .right()

        rightControls.row()

        rightControls.add(cancelButton)
            .width(190f)
            .height(48f)

        rightControls.row()

        rightControls.add(detailsButton)
            .width(190f)
            .height(52f)
            .padTop(7f)

        rightControls.row()

        rightControls.add(battleLogButton)
            .width(190f)
            .height(52f)
            .padTop(7f)

        rightControls.row()

        rightControls.add(endTurnButton)
            .width(190f)
            .height(52f)
            .padTop(8f)

        root.add().grow()

        root.add(rightControls)
            .right()
            .bottom()
            .padRight(RIGHT_EDGE_PADDING)
            .padBottom(50f)
            .padTop(50f)
        addActor(root)

        isVisible = false
    }

    fun setWeapon(
        abilities: List<WeaponAbilityDefinition>,
        level: Int
    ) {
        weaponAbilities = abilities
        weaponLevel = level.coerceIn(1, 15)

        weaponType =
            abilities.firstOrNull()
                ?.id
                ?.substringBefore('_')
                ?.lowercase()
                .orEmpty()

        refresh()
    }

    fun refresh() {

        val controller =
            controllerProvider()

        val inputBlocked =
            inputBlockedProvider()
        battleLogButton.isDisabled =
            controller == null
        val playerTurn =
            controller?.phase ==
                BattlePhase.PLAYER_TURN &&
                !inputBlocked
        abilityButtons.forEachIndexed { index, button ->

            val ability =
                weaponAbilities.getOrNull(index)
            val allowedByEncounter = if (ability != null && ability.id.isNotEmpty()) {
                abilityAllowedProvider(ability.id)
            } else {
                false
            }
            if (ability == null) {
                setAbilityButtonIcon(
                    button = button,
                    path =
                        AssetPaths.Battle.NO_ABILITY,
                    disabled = true
                )

                abilityStatusLabels[index]
                    .setText("")

                button.isDisabled = true
                return@forEachIndexed
            }
            val isContinuation =
                continuationAbilityIdProvider()
                    ?.equals(
                        ability.id,
                        ignoreCase = true
                    ) == true
            val levelUnlocked =
                weaponLevel >=
                    ability.unlockLevel

            val runeLocked =
                controller?.lockedAbilityId() ==
                    ability.id

            val cooldown =
                controller?.cooldownRemaining(
                    ability.id
                ) ?: 0

            val enoughStamina =
                controller == null ||
                    controller.player.stamina >=
                    ability.staminaCost

            val useNoAbilityIcon =
                !levelUnlocked ||
                    (
                        runeLocked &&
                            !isContinuation
                        ) ||
                    weaponType.isBlank()
            val iconPath =
                if (useNoAbilityIcon) {
                    AssetPaths.Battle.NO_ABILITY
                } else {
                    AssetPaths.Battle.ability(
                        weaponType = weaponType,
                        abilityNumber =
                            index + 1
                    )
                }

            abilityStatusLabels[index].setText(
                when {
                    isContinuation ->
                        "Repeat"

                    !levelUnlocked ->
                        "Lv.${ability.unlockLevel}"

                    runeLocked ->
                        "Locked"

                    cooldown > 0 ->
                        "CD $cooldown"

                    else ->
                        "STA ${ability.staminaCost}"
                }
            )
            val disabled = !playerTurn || !allowedByEncounter || useNoAbilityIcon ||
                ((runeLocked || cooldown > 0 || !enoughStamina || abilitySequencePendingProvider()) && !isContinuation)

            setAbilityButtonIcon(
                button = button,
                path = iconPath,
                disabled = disabled,
                cooldown = cooldown > 0
            )

            button.isDisabled = disabled

            abilityStatusLabels[index]
                .setText(
                    when {
                        !allowedByEncounter ->
                            "Tutorial"

                        isContinuation ->
                            "Repeat"

                        !levelUnlocked ->
                            "Lv.${ability.unlockLevel}"

                        runeLocked ->
                            "Locked"

                        cooldown > 0 ->
                            "CD $cooldown"

                        else ->
                            "STA ${ability.staminaCost}"
                    }
                )
        }
        endTurnButton.isDisabled =
            !playerTurn ||
                abilitySequencePendingProvider() ||
                !endTurnAllowedProvider()

        detailsButton.isDisabled =
            controller?.activeEnemies()
                ?.isEmpty() != false
    }

    fun showBattle() {
        isVisible = true
        refresh()
    }

    fun hideBattle() {
        isVisible = false
        cancelButton.isVisible = false
    }

    fun setTargeting(
        targeting: Boolean
    ) {
        cancelButton.isVisible = targeting
    }

    private fun createAbilityButton(
        iconPath: String
    ): ImageButton {
        val style =
            createAbilityStyle(
                path = iconPath,
                disabled = false
            )

        return ImageButton(style).apply {
            imageCell.pad(1f)
            image.setScaling(Scaling.fit)
        }
    }

    private fun setAbilityButtonIcon(
        button: ImageButton,
        path: String,
        disabled: Boolean,
        cooldown: Boolean = false
    ) {
        val tint =
            if (cooldown) {
                Color(
                    0.28f,
                    0.52f,
                    0.95f,
                    0.82f
                )
            } else {
                Color(
                    0.38f,
                    0.38f,
                    0.38f,
                    0.78f
                )
            }

        button.style =
            createAbilityStyle(
                path = path,
                disabled = disabled,
                disabledTint = tint
            )

        button.image.setScaling(
            Scaling.fit
        )
    }

    private fun createAbilityStyle(
        path: String,
        disabled: Boolean,
        disabledTint: Color =
            Color(
                0.38f,
                0.38f,
                0.38f,
                0.78f
            )
    ): ImageButton.ImageButtonStyle {
        val skin = game.uiFactory.skin

        val normalIcon =
            textureDrawable(path)

        val pressedIcon =
            tintedDrawable(
                path,
                Color(
                    0.78f,
                    0.78f,
                    0.78f,
                    1f
                )
            )

        val disabledIcon =
            tintedDrawable(
                path,
                disabledTint
            )

        return ImageButton
            .ImageButtonStyle()
            .apply {
                up = skin.getDrawable(
                    UiSkinNames.Drawable.BUTTON_UP
                )

                down = skin.getDrawable(
                    UiSkinNames.Drawable.BUTTON_DOWN
                )

                this.disabled =
                    skin.getDrawable(
                        UiSkinNames.Drawable
                            .BUTTON_DISABLED
                    )

                imageUp =
                    if (disabled) {
                        disabledIcon
                    } else {
                        normalIcon
                    }

                imageDown = pressedIcon
                imageDisabled = disabledIcon
            }
    }

    private fun textureDrawable(
        path: String
    ): Drawable {
        return TextureRegionDrawable(
            TextureRegion(
                game.assets.texture(path)
            )
        )
    }

    private fun tintedDrawable(
        path: String,
        color: Color
    ): Drawable {
        return TextureRegionDrawable(
            TextureRegion(
                game.assets.texture(path)
            )
        ).tint(color)
    }

    private fun createAbilityInputListener(
        abilityIndex: Int
    ): InputListener {
        return object : InputListener() {

            private var activeAbility:
                WeaponAbilityDefinition? = null

            private var activePointer = -1


            override fun touchDown(
                event: InputEvent?,
                x: Float,
                y: Float,
                pointer: Int,
                button: Int
            ): Boolean {

                val controller =
                    controllerProvider()
                        ?: return false

                if (
                    controller.phase !=
                    BattlePhase.PLAYER_TURN
                ) {
                    return false
                }

                val ability =
                    weaponAbilities.getOrNull(
                        abilityIndex
                    ) ?: return false
                if (
                    !abilityAllowedProvider(
                        ability.id
                    )
                ) {
                    return false
                }
                val actor =
                    abilityButtons.getOrNull(
                        abilityIndex
                    ) ?: return false
                val isContinuation =
                    continuationAbilityIdProvider()
                        ?.equals(
                            ability.id,
                            ignoreCase = true
                        ) == true
                if (
                    actor.isDisabled &&
                    !isContinuation
                ) {
                    return false
                }

                activeAbility = ability
                activePointer = pointer

                val stagePoint =
                    actor.localToStageCoordinates(
                        Vector2(x, y)
                    )

                abilityAimListener.onAbilityAimStarted(
                    ability,
                    stagePoint.x,
                    stagePoint.y
                )
                if (inputBlockedProvider()) {
                    return false
                }
                return true
            }

            override fun touchDragged(
                event: InputEvent?,
                x: Float,
                y: Float,
                pointer: Int
            ) {
                if (pointer != activePointer) {
                    return
                }

                val ability =
                    activeAbility ?: return

                val actor =
                    event?.listenerActor
                        ?: return

                val stagePoint =
                    actor.localToStageCoordinates(
                        Vector2(x, y)
                    )

                abilityAimListener
                    .onAbilityAimDragged(
                        ability,
                        stagePoint.x,
                        stagePoint.y
                    )
            }

            override fun touchUp(
                event: InputEvent?,
                x: Float,
                y: Float,
                pointer: Int,
                button: Int
            ) {
                if (pointer != activePointer) {
                    return
                }

                val ability = activeAbility
                activeAbility = null
                activePointer = -1

                if (ability == null) {
                    return
                }

                val actor =
                    event?.listenerActor

                if (actor == null) {
                    abilityAimListener
                        .onAbilityAimCancelled(
                            ability
                        )
                    return
                }

                val stagePoint =
                    actor.localToStageCoordinates(
                        Vector2(x, y)
                    )

                abilityAimListener
                    .onAbilityAimReleased(
                        ability,
                        stagePoint.x,
                        stagePoint.y
                    )
            }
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

    override fun sizeChanged() {
        super.sizeChanged()

        root.setBounds(
            0f,
            0f,
            width,
            height
        )
    }

    companion object {
        private const val ABILITY_BUTTON_SIZE =
            108f
        private const val ABILITY_BUTTON_GAP =
            10f

        private const val RIGHT_EDGE_PADDING =
            100f
    }
}
