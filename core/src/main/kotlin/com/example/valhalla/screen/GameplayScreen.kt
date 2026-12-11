package com.example.valhalla.screen

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.input.GestureDetector
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Touchable
import com.badlogic.gdx.scenes.scene2d.ui.Image
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.example.valhalla.encounter.EncounterTriggerTypes
import com.example.valhalla.ValhallaGame
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.inventory.InventoryTab
import com.example.valhalla.world.WorldEntity
import com.example.valhalla.battle.AbilityGeometry
import com.example.valhalla.story.StoryEndingService
import com.example.valhalla.battle.AbilityUseResult
import com.example.valhalla.battle.BattleController
import com.example.valhalla.battle.BattleEffectType
import com.example.valhalla.battle.BattleEnemy
import com.example.valhalla.battle.BattleEvents
import com.example.valhalla.battle.BattlePhase
import com.example.valhalla.battle.BattlePlayer
import com.example.valhalla.battle.BattleResult
import com.example.valhalla.battle.BattleStatistics
import com.example.valhalla.battle.ForcedMovementResult
import com.example.valhalla.battle.PotionService
import com.example.valhalla.battle.PotionUseResult
import com.example.valhalla.ui.BattleHud
import com.example.valhalla.ui.EnemyDetailsDialog
import com.example.valhalla.data.QuestStates
import com.example.valhalla.battle.ui.TargetOverlayRenderer
import com.example.valhalla.battle.visual.BattleParticleSystem
import com.example.valhalla.data.definition.RoomDefinition
import com.example.valhalla.data.GameState
import com.example.valhalla.data.WeaponState
import com.example.valhalla.data.definition.EnemyAbilityDefinition
import com.example.valhalla.data.definition.WeaponAbilityDefinition
import com.example.valhalla.data.definition.WeaponDefinition
import com.example.valhalla.dialog.DialogRuntimeHost
import com.example.valhalla.graphics.WeaponVisualType
import com.example.valhalla.input.RepeatButtonListener
import com.example.valhalla.inventory.InventoryFormatting
import com.example.valhalla.inventory.InventoryOperationResult
import com.example.valhalla.inventory.ItemUseService
import com.example.valhalla.inventory.WeaponMergePreview
import com.example.valhalla.inventory.WeaponService
import com.example.valhalla.reward.GrantedReward
import com.example.valhalla.reward.RewardResolver
import com.example.valhalla.reward.RewardResult
import com.example.valhalla.run.RunStateService
import com.example.valhalla.ui.Dialogs
import com.example.valhalla.ui.UiSkinNames
import com.example.valhalla.world.Direction
import com.example.valhalla.world.DungeonGenerator
import com.example.valhalla.world.EntityTier
import com.example.valhalla.world.FixedMapLoader
import com.example.valhalla.world.GeneratedWorld
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.SafeSpawnFinder
import com.example.valhalla.world.SpecialBlock
import com.example.valhalla.world.SpecialBlockType
import com.example.valhalla.world.TerrainType
import com.example.valhalla.world.WorldRenderer
import java.util.ArrayDeque
import kotlin.math.floor
import kotlin.random.Random
import com.example.valhalla.inventory.InventoryService
import com.example.valhalla.dialog.DialogActionDefinition
import com.example.valhalla.dialog.DialogOverlay
import com.example.valhalla.quest.QuestService
import com.example.valhalla.dialog.DialogActionTypes
import com.example.valhalla.shop.MerchantService
import com.example.valhalla.shop.MerchantShopDialog
import com.example.valhalla.battle.RuneIds
import com.example.valhalla.skill.SkillService
import com.example.valhalla.skill.SkillPurchaseResult
import com.example.valhalla.battle.ui.AbilityAimListener
import com.example.valhalla.battle.BattleActionLog
import com.example.valhalla.battle.ui.BattleActionLogDialog
import com.example.valhalla.world.WorldIdentityService
import com.example.valhalla.world.WorldSnapshotService
import com.example.valhalla.data.PendingDropSnapshotState
import com.example.valhalla.data.SaveStateParticipant
import com.example.valhalla.world.WorldSnapshotValidator
import com.example.valhalla.battle.BattleSnapshotValidator
import com.example.valhalla.data.LOCATION_ENDING
import com.example.valhalla.perk.PerkService
import com.example.valhalla.inventory.WeaponDestroyerDialog
import com.example.valhalla.world.DungeonQuestNpcPlacement
import com.example.valhalla.encounter.EncounterDirector
import com.example.valhalla.encounter.EncounterEvent
import com.example.valhalla.encounter.EncounterRuntimeHost
import com.example.valhalla.encounter.EncounterActionRestriction
import com.example.valhalla.data.definition.ScriptActionDefinition
import com.example.valhalla.encounter.EncounterActionTypes
import com.example.valhalla.encounter.EncounterPlacementService

class GameplayScreen(
    game: ValhallaGame,
    private val initialState: GameState
) : BaseScreen(game),
    BattleEvents,
    DialogRuntimeHost,
    AbilityAimListener,
    SaveStateParticipant,
    EncounterRuntimeHost {
    private var activeScriptedBattleId:
        String = ""
    private var mergeTutorialActive =
        false
    private val encounterRestriction =
        EncounterActionRestriction()
    private var prologueDirector:
        EncounterDirector? = null

    private var activeEncounterDialog:
        DialogOverlay? = null
    override val encounterGameState:
        GameState
        get() = activeState()
    override val dialogGameState: GameState
        get() = activeState()
    private var abilityAimStartStage =
        Vector2()

    private var currentAbilityAimStage =
        Vector2()


    private var aimedDirection =
        Direction.UP

    private var aimedTarget:
        GridPoint? = null
    private var enemyPresentationActive = false
    private var enemyPresentationElapsed = 0f
    private var abilityDragActive = false
    private var presentedPlayerHealth = 0
    private var presentedPlayerStamina = 0
    private var playerStatusPresentationActive = false
    private val battleActionLog =
        BattleActionLog()
    private var activeDialogNpcBlock:
        SpecialBlock? = null

    override fun questState(
        questId: String
    ): String {
        return QuestService.stateOf(
            activeState(),
            questId
        )
    }

    override fun flagValue(
        flagId: String
    ): String? {
        return when {
            flagId.equals(
                "ending_odin_defeated",
                ignoreCase = true
            ) ->
                activeState()
                    .endingOdinDefeated
                    .toString()

            else ->
                QuestService.flagValue(
                    activeState(),
                    flagId
                )
        }
    }

    override fun executeDialogActions(
        actions: List<DialogActionDefinition>,
        onComplete: () -> Unit
    ) {
        executeDialogActionAt(
            actions = actions,
            index = 0,
            onComplete = onComplete
        )
    }

    private fun executeDialogActionAt(
        actions: List<DialogActionDefinition>,
        index: Int,
        onComplete: () -> Unit
    ) {
        if (index >= actions.size) {
            refreshStateLabels()
            refreshEquippedWeaponPresentation()
            refreshQuestMarkers()

            onComplete()
            return
        }

        val action = actions[index]

        fun continueActions() {
            executeDialogActionAt(
                actions,
                index + 1,
                onComplete
            )
        }


        when (action.type.uppercase()) {
            DialogActionTypes.START_ODIN_CHALLENGE -> {
                openOdinLoadoutSelection {
                    continueActions()
                }
            }

            DialogActionTypes.SAEHRIMNIR_FEAST -> {
                val granted =
                    applySaehrimnirFeast()

                QuestService.setFlag(
                    activeState(),
                    "last_saehrimnir_potions",
                    granted.toString()
                )

                continueActions()
            }

            DialogActionTypes
                .GRANT_TERRAIN_RING -> {

                val state = activeState()

                if (
                    state.runActive &&
                    !state.terrainNegationRingActive
                ) {
                    state.terrainNegationRingActive =
                        true

                    world.specialBlocks
                        .filter {
                            it.id == "pixie2"
                        }
                        .forEach {
                            it.active = false
                        }

                    refreshInteractionButton()
                    autosave()
                }

                continueActions()
            }

            DialogActionTypes.GRANT_QUEST -> {
                val granted =
                    QuestService.grant(
                        activeState(),
                        action.id
                    )

                if (granted) {
                    PerkService.beginQuestTracking(
                        state = activeState(),
                        questId = action.id
                    )
                }

                QuestService.updateAllFulfillment(
                    activeState()
                )

                refreshQuestMarkers()
                continueActions()
            }

            DialogActionTypes
                .SAEHRIMNIR_FEAST -> {

                val granted =
                    applySaehrimnirFeast()

                QuestService.setFlag(
                    activeState(),
                    "last_saehrimnir_potions",
                    granted.toString()
                )

                continueActions()
            }

            DialogActionTypes
                .DEACTIVATE_DIALOG_NPC -> {

                activeDialogNpcBlock
                    ?.active = false

                refreshInteractionButton()
                autosave()

                continueActions()
            }

            DialogActionTypes
                .GRANT_PIXIE_SOUL_POINT -> {

                val npcBlock =
                    activeDialogNpcBlock

                if (
                    npcBlock != null &&
                    npcBlock.active &&
                    npcBlock.id ==
                    "pixie"
                ) {
                    activeState().soulPoints++
                    npcBlock.active = false

                    refreshStateLabels()
                    refreshInteractionButton()

                    autosave()
                }

                continueActions()
            }

            DialogActionTypes.FULFILL_QUEST -> {
                QuestService.fulfill(
                    activeState(),
                    action.id
                )

                continueActions()
            }

            DialogActionTypes
                .OPEN_WEAPON_DESTROYER -> {

                openWeaponDestroyer {
                    continueActions()
                }
            }

            DialogActionTypes.COMPLETE_QUEST -> {
                QuestService.complete(
                    activeState(),
                    action.id
                )

                StoryEndingService.updateEndingUnlock(
                    activeState()
                )

                refreshQuestMarkers()
                continueActions()
            }

            DialogActionTypes.ADD_SOUL_POINTS -> {
                activeState().soulPoints +=
                    action.amount.coerceAtLeast(0)

                continueActions()
            }

            DialogActionTypes.SPEND_SOUL_POINTS -> {
                activeState().soulPoints =
                    (
                        activeState().soulPoints -
                            action.amount.coerceAtLeast(0)
                        ).coerceAtLeast(0)

                continueActions()
            }

            DialogActionTypes.ADD_ITEM -> {
                InventoryService.addRunItem(
                    activeState(),
                    action.id,
                    action.amount.coerceAtLeast(1)
                )

                continueActions()
            }

            DialogActionTypes.REMOVE_ITEM -> {
                InventoryService.removeRunItem(
                    activeState(),
                    action.id,
                    action.amount.coerceAtLeast(1)
                )

                continueActions()
            }

            DialogActionTypes.ADD_QUEST_ITEM -> {
                InventoryService.addQuestItem(
                    activeState(),
                    action.id,
                    action.amount.coerceAtLeast(1)
                )

                continueActions()
            }

            DialogActionTypes.REMOVE_QUEST_ITEM -> {
                InventoryService.consumeQuestItem(
                    activeState(),
                    action.id,
                    action.amount.coerceAtLeast(1)
                )

                continueActions()
            }

            DialogActionTypes.ADD_RANDOM_WEAPON -> {
                val type =
                    WeaponService.validWeaponTypes
                        .random()

                WeaponService.addWeapon(
                    activeState(),
                    type,
                    action.amount.coerceAtLeast(1)
                )

                continueActions()
            }

            DialogActionTypes.ADD_RANDOM_POTION -> {
                val potion =
                    PotionService.potionIds.random()

                InventoryService.addRunItem(
                    activeState(),
                    potion,
                    1
                )

                continueActions()
            }

            DialogActionTypes.ADD_RANDOM_RUNE -> {
                RunStateService.addRune(
                    activeState(),
                    RuneIds.ALL.random()
                )

                continueActions()
            }

            DialogActionTypes
                .UPGRADE_EQUIPPED_WEAPON -> {
                WeaponService
                    .upgradeEquippedWeapon(
                        activeState(),
                        action.amount.coerceAtLeast(1)
                    )

                continueActions()
            }

            DialogActionTypes
                .UPGRADE_EQUIPPED_WEAPON_RANDOM -> {
                val maximum =
                    action.amount.coerceAtLeast(1)

                WeaponService
                    .upgradeEquippedWeapon(
                        activeState(),
                        Random.nextInt(
                            from = 1,
                            until = maximum + 1
                        )
                    )

                continueActions()
            }

            DialogActionTypes.OPEN_MERCHANT_SHOP -> {
                openMerchantShop {
                    continueActions()
                }
            }

            DialogActionTypes.SET_FLAG -> {
                QuestService.setFlag(
                    activeState(),
                    action.id,
                    action.value
                )

                continueActions()
            }

            DialogActionTypes.CLEAR_FLAG -> {
                QuestService.clearFlag(
                    activeState(),
                    action.id
                )

                continueActions()
            }

            DialogActionTypes.AUTOSAVE -> {
                game.saveCurrentGame(
                    onSuccess = {
                        continueActions()
                    },
                    onFailure = { error ->
                        Gdx.app.error(
                            "Dialog",
                            "Dialog autosave failed.",
                            error
                        )

                        continueActions()
                    }
                )
            }

            DialogActionTypes.END_DIALOG -> {
                onComplete()
            }

            else -> {
                Gdx.app.error(
                    "Dialog",
                    "Unsupported action: ${action.type}"
                )

                continueActions()
            }
        }

    }

    private fun openMerchantShop(
        onClosed: () -> Unit
    ) {
        val offers =
            merchantService.generateOffers(
                activeState()
            )

        MerchantShopDialog(
            stage = stage,
            skin = game.uiFactory.skin,
            state = activeState(),
            offers = offers,
            service = merchantService,
            onPurchase = {
                refreshEquippedWeaponPresentation()
                autosave()
            },
            onClosed = onClosed
        )
    }

    private val merchantService =
        MerchantService()

    private val worldCamera =
        OrthographicCamera()

    private val worldViewport =
        ExtendViewport(
            WORLD_WIDTH,
            WORLD_HEIGHT,
            worldCamera
        )

    private val worldBatch =
        SpriteBatch()

    private lateinit var world:
        GeneratedWorld

    private lateinit var worldRenderer:
        WorldRenderer

    private var playerPosition =
        GridPoint(0, 0)

    private var playerFacing =
        Direction.UP

    private lateinit var battleController:
        BattleController

    private lateinit var battleHud:
        BattleHud
    private val targetOverlay =
        TargetOverlayRenderer()

    private val battleParticles by lazy {
        BattleParticleSystem(game.assets)
    }

    private var selectedAbility:
        WeaponAbilityDefinition? = null

    private var selectedPotionId:
        String? = null

    private var targetingMode = false
    private var potionTargeting = false

    private lateinit var explorationHudOverlay:
        Table

    private lateinit var healthLabel:
        Label

    private lateinit var staminaLabel:
        Label

    private lateinit var locationLabel:
        Label

    private lateinit var playerEffectsTable:
        Table

    private lateinit var interactButton:
        ImageButton

    private lateinit var endRunButton:
        TextButton

    private val movementButtons =
        mutableListOf<ImageButton>()

    private val repeatListeners =
        mutableListOf<RepeatButtonListener>()
    private lateinit var pauseButton:
        ImageButton
    private var activeDialog:
        DialogOverlay? = null
    private var initialPinchZoom = 1f
    private var pinchActive = false

    private var accumulatedPlayTime = 0f
    private var movementIdleTimer = 0f
    private var stepSoundCooldown = 0f

    private data class BattleVisualAction(
        val delay: Float,
        val action: () -> Unit
    )

    private data class ReaimAbilitySequence(
        val abilityId: String,
        var remainingExecutions: Int
    )

    private var activeReaimSequence:
        ReaimAbilitySequence? = null
    private val battleVisualQueue =
        ArrayDeque<BattleVisualAction>()

    private var currentBattleVisualDelay = 0f
    private var battleVisualQueueLifetime = 0f
    private var battleInputLockRemaining = 0f

    private data class PendingEnemyDrop(
        val enemyName: String,
        val rank: Int,
        val wasBoss: Boolean
    )

    private val pendingEnemyDrops =
        mutableListOf<PendingEnemyDrop>()

    private val rewardResolver by lazy {
        RewardResolver(game.data.rewards)
    }
    private var pendingBattleResult:
        BattleResult? = null

    private var pendingBattleStatistics:
        BattleStatistics? = null

    private var battleResultDelay = 0f

    private var processingBattleResult = false


    init {
        startupAction(
            "Ensure gameplay weapon"
        ) {
            ensureGameplayWeapon()
        }

        startupAction(
            "Load current world"
        ) {
            loadCurrentWorld()
        }

        startupAction(
            "Build exploration HUD"
        ) {
            buildHud()
        }

        startupAction(
            "Restore player state"
        ) {
            restorePlayerState()
        }

        startupAction(
            "Create battle controller"
        ) {
            createBattleController()
        }

        startupAction(
            "Create battle HUD"
        ) {
            createBattleHud()
        }

        startupAction(
            "Synchronize battle position"
        ) {
            battleController.updatePlayerPosition(
                position = playerPosition,
                facing = playerFacing
            )
        }

        startupAction(
            "Center camera"
        ) {
            centerCameraOnPlayer()
        }

        startupAction(
            "Refresh HUD"
        ) {
            refreshStateLabels()
            refreshInteractionButton()
            refreshMovementButtons()
            refreshEndRunButton()
            refreshQuestMarkers()
        }

        startupAction(
            "Start location music"
        ) {
            refreshLocationBgm()
        }

        startupAction(
            "Restore battle checkpoint"
        ) {
            restoreBattleCheckpoint()
        }

        startupAction(
            "Restore Prologue runtime state"
        ) {
            restorePrologueRuntimeState()
        }

        startupAction(
            "Initialize Prologue director"
        ) {
            initializePrologueDirector()
        }

        startupAction(
            "Begin Hall guidance"
        ) {
            beginHallPixieGuidanceIfNeeded()
        }
    }

    private fun startupCheckpoint(
        message: String
    ) {
        Gdx.app.log(
            "GameplayStartup",
            message
        )
    }

    private fun upgradedRewardRank(
        baseRank: Int
    ): Int {
        if (
            baseRank <= 0 ||
            !activeState().runActive
        ) {
            return baseRank
        }

        val chance =
            SkillService
                .rewardRankUpgradeChance(
                    state = activeState(),
                    catalog = game.data.skills
                )

        val succeeds =
            SkillService
                .percentageRollSucceeds(
                    percentage = chance,
                    randomValue =
                        Random.nextInt(100)
                )

        return if (succeeds) {
            (baseRank + 1)
                .coerceAtMost(4)
        } else {
            baseRank.coerceAtMost(4)
        }
    }

    private fun activeState(): GameState {
        val state = game.currentState

        check(state != null) { "GameplayScreen lost its active GameState." }

        check(state === initialState) { "GameplayScreen's state is no longer the " + "game's active state." }

        return state
    }

    private fun ensureGameplayWeapon() {
        val state = activeState()

        WeaponService.repairEquipment(state)

        val requiresWeapon =
            state.location in setOf(
                GameState.LOCATION_PROLOGUE,
                GameState.LOCATION_DUNGEON,
                GameState.LOCATION_ENDING
            )

        if (!requiresWeapon) {
            return
        }

        if (
            WeaponService.equippedWeapon(state) !=
            null
        ) {
            return
        }

        val fallbackType =
            state.equippedWeaponType
                .lowercase()
                .takeIf {
                    it in WeaponService.validWeaponTypes
                }
                ?: "sword"

        WeaponService.addWeapon(
            state = state,
            type = fallbackType,
            level = state.equippedWeaponLevel
                .coerceIn(
                    1,
                    WeaponService.MAX_WEAPON_LEVEL
                )
        )

        WeaponService.repairEquipment(state)
    }

    private fun loadCurrentWorld() {
        val state = activeState()
        if (
            state.prologueCompleted &&
            state.location ==
            GameState.LOCATION_PROLOGUE
        ) {
            state.location =
                GameState.LOCATION_HALL

            state.currentFloor = 0
            state.currentBiome = ""

            state.playerGridX = -1
            state.playerGridY = -1
        }

        val generatedWorld: GeneratedWorld =
            when (state.location) {
                GameState.LOCATION_PROLOGUE -> {
                    val definition =
                        game.data.fixedMaps.maps
                            .firstOrNull {
                                it.id == "prologue"
                            }
                            ?: error(
                                "The Prologue fixed map is missing."
                            )

                    FixedMapLoader.build(
                        definition
                    )
                }

                GameState.LOCATION_HALL -> {
                    val definition =
                        game.data.fixedMaps.maps
                            .firstOrNull {
                                it.id == "hall"
                            }
                            ?: error(
                                "The Hall fixed map is missing."
                            )

                    FixedMapLoader.build(
                        definition
                    )
                }

                GameState.LOCATION_DUNGEON -> {
                    if (
                        state.currentBiome.isBlank()
                    ) {
                        state.currentBiome =
                            biomeFromSeed(
                                state.mapSeed
                            )
                    }

                    val repository =
                        game.data.enemyRepository

                    val bossId =
                        repository.bossId(
                            state.currentBiome
                        ) ?: error(
                            "No Boss is defined for biome " +
                                "'${state.currentBiome}'."
                        )

                    DungeonGenerator(
                        mapDefinitions = game.data.maps.maps,
                        roomDefinitions =
                            roomCatalogForBiome(
                                state.currentBiome
                            ),
                        biome = state.currentBiome,
                        normalEnemyIds =
                            repository.normalIds(
                                state.currentBiome
                            ),
                        eliteEnemyIds =
                            repository.eliteIds(
                                state.currentBiome
                            ),

                        bossEnemyId =
                            bossId,

                        dungeonNpcIds =
                            dungeonNpcPool(state)
                    ).generate(
                        state.mapSeed
                    )
                }

                GameState.LOCATION_ENDING -> {
                    val definition =
                        game.data.fixedMaps.maps
                            .firstOrNull {
                                it.id == "ending"
                            }
                            ?: error(
                                "The Ending fixed map is missing."
                            )

                    FixedMapLoader.build(
                        definition
                    )
                }

                else -> {
                    error(
                        "Unsupported location: " +
                            "'${state.location}'."
                    )
                }
            }


        world = generatedWorld

        if (
            state.location ==
            GameState.LOCATION_HALL
        ) {
            applyHallEndingActors()
            ensureHallGuidePixie()
        }


        if (
            state.location ==
            GameState.LOCATION_DUNGEON
        ) {
            val snapshotContainsModi =
                state.currentFloorSnapshot
                    ?.specialBlocks
                    ?.any {
                        it.contentId == "modi"
                    } == true

            if (
                QuestService.shouldSpawnModi(
                    state
                ) ||
                snapshotContainsModi
            ) {
                DungeonQuestNpcPlacement.ensureNpc(
                    world = world,
                    npcId = "modi",
                    floor = state.currentFloor,
                    mapSeed = state.mapSeed
                )
            }
        }

        WorldIdentityService.ensureIds(
            world
        )
        val floorSnapshot =
            state.currentFloorSnapshot

        if (floorSnapshot != null) {
            val validation =
                WorldSnapshotValidator.validate(
                    snapshot = floorSnapshot,
                    state = state,
                    world = world
                )

            if (validation.valid) {
                WorldSnapshotService.apply(
                    snapshot = floorSnapshot,
                    world = world
                )

                Gdx.app.log(
                    "WorldSnapshot",
                    "Restored exact floor snapshot."
                )
            } else {
                validation.errors.forEach { message ->

                    Gdx.app.error(
                        "WorldSnapshot",
                        message
                    )
                }

                state.currentFloorSnapshot = null
                state.currentBattleSnapshot = null
                state.savedDuringBattle = false
                state.savedBattleRound = 0
            }
        }

        if (
            state.location ==
            GameState.LOCATION_HALL
        ) {
            applyHallEndingActors()
            ensureHallGuidePixie()

            WorldIdentityService.ensureIds(
                world
            )
        }
        if (!::worldRenderer.isInitialized) {
            worldRenderer = WorldRenderer(
                assets = game.assets,
                world = world,
                enemyDefinitions =
                    game.data.enemyRepository
                        .all()
                        .associateBy {
                            it.id
                        },
                initialWeapon =
                    currentWeaponVisualType()
            )
        }
    }

    private fun restorePlayerState() {
        val state = activeState()

        val savedPosition = GridPoint(
            state.playerGridX,
            state.playerGridY
        )

        val preferredPosition = if (
            state.playerGridX >= 0 &&
            state.playerGridY >= 0 &&
            world.isInside(savedPosition)
        ) {
            savedPosition
        } else {
            world.spawn
        }

        playerPosition =
            SafeSpawnFinder.findNearestWalkable(
                world = world,
                preferred = preferredPosition
            )

        playerFacing =
            Direction.fromSaveValue(
                state.playerFacing
            )

        savePlayerPosition()
        syncRenderer()
    }

    private fun spawnEncounterNpc(
        npcId: String,
        alias: String,
        desired: GridPoint
    ) {
        val runtimeId =
            "prologue:npc:$alias"

        if (
            world.specialBlocks.any {
                it.runtimeId == runtimeId
            }
        ) {
            return
        }

        val position =
            EncounterPlacementService
                .findAvailablePosition(
                    world,
                    desired
                ) ?: return

        world.specialBlocks +=
            SpecialBlock(
                type = SpecialBlockType.NPC,
                position = position,
                id = npcId,
                runtimeId = runtimeId
            )
    }

    private fun startupAction(
        name: String,
        action: () -> Unit
    ) {
        Gdx.app.log(
            "GameplayStartup",
            "BEGIN: $name"
        )

        try {
            action()

            Gdx.app.log(
                "GameplayStartup",
                "END: $name"
            )
        } catch (error: Throwable) {
            Gdx.app.error(
                "GameplayStartup",
                "FAILED: $name",
                error
            )

            throw IllegalStateException(
                "Gameplay initialization failed at: $name",
                error
            )
        }
    }

    private fun createBattleController() {
        val state = activeState()

        battleController = BattleController(
            world = world,
            gameState = state,
            entityDefinitions =
                game.data.enemyRepository.all(),
            weaponDefinitions =
                game.data.weapons.weapons,
            skillCatalog =
                game.data.skills,
            events = this
        )

        worldRenderer.setBattleController(
            battleController
        )
        synchronizePresentedPlayerStatus()
    }

    private fun synchronizePresentedPlayerStatus() {
        if (!::battleController.isInitialized) {
            val state = activeState()

            presentedPlayerHealth =
                state.playerHealth

            presentedPlayerStamina =
                state.playerStamina

            return
        }

        presentedPlayerHealth =
            battleController.player.health

        presentedPlayerStamina =
            battleController.player.stamina
    }

    private fun openOdinLoadoutSelection(
        onFinished: () -> Unit
    ) {
        game.switchScreen(
            OdinLoadoutScreen(
                game = game,
                onSelected = { weaponType ->

                    game.switchScreen(this)

                    startOdinChallenge(
                        weaponType
                    )

                    onFinished()
                },
                onCancel = {
                    game.switchScreen(this)
                    onFinished()
                }
            )
        )
    }

    private fun openProloguePixieBossWarning() {
        if (
            activeEncounterDialog
                ?.isShowing() == true ||
            !canTalkToProloguePixie()
        ) {
            return
        }

        val pixieBlock =
            world.specialBlocks
                .firstOrNull {
                    it.active &&
                        it.id ==
                        "prologue_pixie"
                } ?: return

        activeDialogNpcBlock =
            pixieBlock

        activeEncounterDialog =
            DialogOverlay(
                game = game,
                hostStage = stage,
                ownerId =
                    "prologue_pixie",
                conversationId =
                    "boss_warning",
                host = this,
                allowInputAt = { stageX, stageY ->

                    isPauseButtonAt(
                        stageX,
                        stageY
                    )
                },
                onClosed = {
                    activeEncounterDialog = null
                    activeDialogNpcBlock = null

                    /*
                     * The director is waiting for this exact event.
                     * It spawns the boss and starts the battle.
                     */
                    val handled =
                        prologueDirector?.signal(
                            EncounterEvent(
                                type =
                                    EncounterTriggerTypes
                                        .DIALOG_FINISHED,
                                id =
                                    "boss_warning"
                            )
                        ) == true

                    if (!handled) {
                        Gdx.app.error(
                            "Prologue",
                            "The boss-warning dialog closed, " +
                                "but the encounter director did " +
                                "not accept the event. Current " +
                                "step: ${activeState().prologueStepId}"
                        )
                    }

                    refreshInteractionButton()
                }
            )

        activeEncounterDialog?.show()
    }

    private fun createBattleHud() {
        battleHud = BattleHud(
            game = game,
            controllerProvider = {
                if (
                    ::battleController.isInitialized
                ) {
                    battleController
                } else {
                    null
                }
            },
            inputBlockedProvider = {
                isBattleInputBlocked()
            },
            continuationAbilityIdProvider = {
                sequenceAbilityId()
            },
            abilitySequencePendingProvider = {
                hasPendingAbilitySequence()
            },
            abilityAimListener = this,
            onDetailsPressed = {
                EnemyDetailsDialog.show(
                    stage = stage,
                    skin = game.uiFactory.skin,
                    controller = battleController
                )
            },
            onBattleLogPressed = {
                BattleActionLogDialog.show(
                    stage = stage,
                    skin = game.uiFactory.skin,
                    entries =
                        battleActionLog.entries()
                )
            },
            onEndTurnPressed = endTurn@{
                if (isBattleInputBlocked()) {
                    return@endTurn
                }

                cancelTargeting()
                beginEnemyPresentation()

                battleController.endPlayerTurn()

                syncFromBattleController()
                battleHud.refresh()
                refreshMovementButtons()
                refreshStateLabels()
            },
            onCancelTargetPressed = {
                clearAbilityAimPreview()
            },
            abilityAllowedProvider = { abilityId ->

                encounterRestriction
                    .allowsAbility(
                        abilityId
                    )
            },
            endTurnAllowedProvider = {
                !encounterRestriction.active ||
                    encounterRestriction.endTurnAllowed
            },
        )

        refreshBattleHudWeapon()

        battleHud.setBounds(
            0f,
            0f,
            stage.viewport.worldWidth,
            stage.viewport.worldHeight
        )

        stage.addActor(battleHud)

        explorationHudOverlay.toFront()
    }

    private fun refreshBattleHudWeapon() {
        if (!::battleHud.isInitialized) {
            return
        }

        val weapon =
            currentWeaponOrNull()

        val definition =
            currentWeaponDefinitionOrNull()

        if (
            weapon == null ||
            definition == null
        ) {
            battleHud.setWeapon(
                abilities = emptyList(),
                level = 0
            )

            battleHud.refresh()
            return
        }

        battleHud.setWeapon(
            abilities =
                definition.abilities,
            level =
                weapon.level
        )

        battleHud.refresh()
    }

    private fun buildHud() {
        explorationHudOverlay =
            Table().apply {
                setFillParent(true)
                touchable =
                    Touchable.childrenOnly
                pad(1f)
            }

        explorationHudOverlay
            .add(createTopHud())
            .growX()
            .top()

        explorationHudOverlay.row()

        explorationHudOverlay
            .add()
            .grow()

        explorationHudOverlay.row()

        explorationHudOverlay
            .add(createLowerHud())
            .growX()
            .bottom()

        stage.addActor(
            explorationHudOverlay
        )
    }

    private fun createTopHud(): Table {
        return Table().apply {
            touchable =
                Touchable.childrenOnly

            add(createStatusPanel())
                .left()
                .height(130f)
                .padLeft(20f)

            add().growX()

            add(createMenuButtons())
                .right()
                .top()
        }
    }

    private fun createStatusPanel(): Table {
        val skin = game.uiFactory.skin

        healthLabel = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.65f)
            setAlignment(
                com.badlogic.gdx.utils.Align.left
            )
        }

        staminaLabel = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.65f)
            setAlignment(
                com.badlogic.gdx.utils.Align.left
            )
        }

        locationLabel = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setFontScale(1.5f)
            setAlignment(
                com.badlogic.gdx.utils.Align.left
            )
        }

        playerEffectsTable = Table().apply {
            left()
        }

        val values = Table().apply {
            left()

            add(healthLabel)
                .minWidth(280f)
                .left()
                .padRight(28f)

            add(staminaLabel)
                .minWidth(290f)
                .left()
                .padRight(28f)

            add(locationLabel)
                .minWidth(260f)
                .left()
        }

        return Table().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )

            pad(
                14f,
                24f,
                14f,
                24f
            )

            add(values)
                .growX()
                .left()

            row()

            add(playerEffectsTable)
                .growX()
                .left()
                .minHeight(42f)
                .padTop(8f)
        }
    }

    private fun createMenuButtons(): Table {
        val table = Table().apply {
            touchable =
                Touchable.childrenOnly
        }

        val skillButton =
            createIconButton(
                UiSkinNames.Icon.SKILL_TREE
            )

        val inventoryButton =
            createIconButton(
                UiSkinNames.Icon.INVENTORY
            )

        val questButton =
            createIconButton(
                UiSkinNames.Icon.QUEST
            )

        val pauseButton =
            createIconButton(
                UiSkinNames.Icon.PAUSE
            )

        table.add(skillButton)
            .size(TOP_BUTTON_SIZE)
            .padRight(10f)

        table.add(inventoryButton)
            .size(TOP_BUTTON_SIZE)
            .padRight(10f)

        table.add(questButton)
            .size(TOP_BUTTON_SIZE)
            .padRight(10f)

        table.add(pauseButton)
            .size(TOP_BUTTON_SIZE)
            .padRight(40f)

        skillButton.addListener(
            clickListener {
                cancelTargeting()

                game.switchScreen(
                    SkillTreeScreen(
                        game = game,
                        gameplayScreen = this
                    )
                )
            }
        )

        inventoryButton.addListener(
            clickListener {
                cancelTargeting()

                game.switchScreen(
                    InventoryScreen(
                        game = game,
                        gameplayScreen = this
                    )
                )
            }
        )

        questButton.addListener(
            clickListener {
                cancelTargeting()

                refreshQuestProgress()

                game.switchScreen(
                    QuestScreen(
                        game = game,
                        gameplayScreen = this
                    )
                )
            }
        )
        pauseButton.addListener(
            clickListener {
                cancelTargeting()

                game.switchScreen(
                    PauseScreen(
                        game = game,
                        gameplayScreen = this
                    )
                )
            }
        )

        return table
    }

    override fun resolveDialogVariable(
        variableName: String
    ): String? {
        return when (
            variableName.lowercase()
        ) {
            "last_saehrimnir_potions" ->
                QuestService.flagValue(
                    activeState(),
                    "last_saehrimnir_potions"
                ) ?: "0"

            else -> null
        }
    }

    private fun createLowerHud(): Table {
        val table = Table().apply {
            touchable =
                Touchable.childrenOnly
        }

        endRunButton = TextButton(
            "End Run",
            game.uiFactory.skin,
            UiSkinNames.ButtonStyle.DANGER
        ).apply {
            isVisible = false
            isDisabled = true
        }

        endRunButton.addListener(
            clickListener {
                confirmEndRun()
            }
        )

        interactButton =
            createIconButton(
                UiSkinNames.Icon.INTERACT
            )

        interactButton.addListener(
            clickListener {
                interact()
            }
        )
        table.add(createMovementControls())
            .left()
            .bottom()
            .padLeft(
                MOVEMENT_CONTROLS_LEFT_PADDING
            )

        table.add(endRunButton)
            .width(180f).height(58f)
            .padLeft(24f)
            .bottom()

        table.add().growX()

        table.add(interactButton)
            .size(INTERACT_BUTTON_SIZE)
            .right()
            .bottom()
            .padRight(18f)
            .padBottom(14f)

        return table
    }

    private fun createMovementControls():
        Table {

        val table = Table().apply {
            touchable =
                Touchable.childrenOnly
        }

        val upButton =
            createIconButton(
                UiSkinNames.Icon.MOVE_UP
            )

        val downButton =
            createIconButton(
                UiSkinNames.Icon.MOVE_DOWN
            )

        val leftButton =
            createIconButton(
                UiSkinNames.Icon.MOVE_LEFT
            )

        val rightButton =
            createIconButton(
                UiSkinNames.Icon.MOVE_RIGHT
            )

        movementButtons += listOf(
            upButton,
            downButton,
            leftButton,
            rightButton
        )

        table.add()
            .size(MOVE_BUTTON_SIZE)

        table.add(upButton)
            .size(MOVE_BUTTON_SIZE)

        table.add()
            .size(MOVE_BUTTON_SIZE)

        table.row()

        table.add(leftButton)
            .size(MOVE_BUTTON_SIZE)

        table.add()
            .size(MOVE_BUTTON_SIZE)

        table.add(rightButton)
            .size(MOVE_BUTTON_SIZE)

        table.row()

        table.add()
            .size(MOVE_BUTTON_SIZE)

        table.add(downButton)
            .size(MOVE_BUTTON_SIZE)

        table.add()
            .size(MOVE_BUTTON_SIZE)

        addMovementListener(
            upButton,
            Direction.UP
        )

        addMovementListener(
            downButton,
            Direction.DOWN
        )

        addMovementListener(
            leftButton,
            Direction.LEFT
        )

        addMovementListener(
            rightButton,
            Direction.RIGHT
        )

        return table
    }

    private fun createIconButton(
        iconName: String
    ): ImageButton {
        val skin =
            game.uiFactory.skin

        val icon =
            skin.getDrawable(iconName)

        val style =
            ImageButton.ImageButtonStyle()
                .apply {
                    up = skin.getDrawable(
                        UiSkinNames.Drawable.BUTTON_UP
                    )

                    down = skin.getDrawable(
                        UiSkinNames.Drawable.BUTTON_DOWN
                    )

                    disabled = skin.getDrawable(
                        UiSkinNames.Drawable
                            .BUTTON_DISABLED
                    )

                    imageUp = icon

                    imageDown =
                        skin.newDrawable(
                            iconName,
                            com.badlogic.gdx.graphics
                                .Color.LIGHT_GRAY
                        )

                    imageDisabled =
                        skin.newDrawable(
                            iconName,
                            com.badlogic.gdx.graphics.Color(
                                0.4f,
                                0.4f,
                                0.4f,
                                0.7f
                            )
                        )
                }

        return ImageButton(style).apply {
            imageCell.pad(1f)
        }
    }

    private fun addMovementListener(
        button: ImageButton,
        direction: Direction
    ) {
        val listener =
            RepeatButtonListener {
                movePlayer(direction)
            }

        repeatListeners += listener
        button.addListener(listener)
    }

    override fun show() {
        val gestureDetector =
            GestureDetector(
                createGestureListener()
            )

        Gdx.input.inputProcessor =
            InputMultiplexer(
                stage,
                gestureDetector
            )

        if (
            !battleInputLockRemaining
                .isFinite()
        ) {
            battleInputLockRemaining = 0f
        }

        refreshLocationBgm()
    }

    private fun createGestureListener():
        GestureDetector.GestureListener {

        return object :
            GestureDetector.GestureAdapter() {

            override fun touchDown(
                x: Float,
                y: Float,
                pointer: Int,
                button: Int
            ): Boolean {
                if (pointer == 1) {
                    initialPinchZoom =
                        worldCamera.zoom

                    pinchActive = true
                }

                return false
            }

            override fun pan(
                x: Float,
                y: Float,
                deltaX: Float,
                deltaY: Float
            ): Boolean {
                if (pinchActive) {
                    return false
                }

                worldCamera.translate(
                    -deltaX *
                        worldCamera.zoom,
                    deltaY *
                        worldCamera.zoom
                )

                clampCamera()
                worldCamera.update()

                return true
            }

            override fun pinch(
                initialPointer1: Vector2,
                initialPointer2: Vector2,
                pointer1: Vector2,
                pointer2: Vector2
            ): Boolean {
                pinchActive = true

                val startingDistance =
                    initialPointer1.dst(
                        initialPointer2
                    )

                val currentDistance =
                    pointer1.dst(pointer2)

                if (
                    startingDistance <= 0f ||
                    currentDistance <= 0f
                ) {
                    return false
                }

                worldCamera.zoom = (
                    initialPinchZoom *
                        startingDistance /
                        currentDistance
                    ).coerceIn(
                        MIN_ZOOM,
                        MAX_ZOOM
                    )

                clampCamera()
                worldCamera.update()

                return true
            }

            override fun pinchStop() {
                pinchActive = false
                initialPinchZoom =
                    worldCamera.zoom
            }

            override fun tap(
                x: Float,
                y: Float,
                count: Int,
                button: Int
            ): Boolean {
                if (!targetingMode) {
                    return false
                }

                val target = screenToGrid(
                    screenX = x,
                    screenY = y
                ) ?: return true

                if (potionTargeting) {
                    if (
                        !AbilityGeometry
                            .isWithinRangedRadius(
                                origin =
                                    playerPosition,
                                target = target,
                                radius = 3
                            )
                    ) {
                        showPotionFailure(
                            "The selected tile is outside " +
                                "potion range."
                        )

                        return true
                    }

                    useSelectedPotion(target)
                    return true
                }

                val ability =
                    selectedAbility
                        ?: return true

                if (
                    ability.rangeType.equals(
                        "MELEE",
                        ignoreCase = true
                    )
                ) {
                    val projectedOrigin =
                        projectedPlayerAbilityOrigin(
                            ability = ability,
                            direction = playerFacing
                        )

                    val affected =
                        AbilityGeometry
                            .meleeAffectedCells(
                                pattern =
                                    ability.rangePattern,
                                origin =
                                    projectedOrigin,
                                facing =
                                    playerFacing
                            )

                    if (target !in affected) {
                        showAbilityFailure(
                            AbilityUseResult
                                .INVALID_TARGET
                        )

                        return true
                    }

                    useSelectedAbility(target)
                    return true
                }

                if (
                    ability.rangeType.equals(
                        "RANGED",
                        ignoreCase = true
                    )
                ) {
                    if (
                        !AbilityGeometry
                            .isWithinRangedRadius(
                                origin =
                                    playerPosition,
                                target = target,
                                radius =
                                    ability.rangeRadius
                            )
                    ) {
                        showAbilityFailure(
                            AbilityUseResult
                                .INVALID_TARGET
                        )

                        return true
                    }

                    useSelectedAbility(target)
                    return true
                }

                return false
            }
        }
    }

    private fun screenToGrid(
        screenX: Float,
        screenY: Float
    ): GridPoint? {
        val worldCoordinates =
            Vector2(
                screenX,
                screenY
            )

        worldViewport.unproject(
            worldCoordinates
        )

        val gridX = floor(
            worldCoordinates.x /
                WorldRenderer.TILE_SIZE
        ).toInt()

        val gridY = floor(
            worldCoordinates.y /
                WorldRenderer.TILE_SIZE
        ).toInt()

        val point =
            GridPoint(gridX, gridY)

        return point.takeIf {
            world.isInside(it)
        }
    }

    private fun centerCameraOnPlayer() {
        worldCamera.position.set(
            (
                playerPosition.x + 0.5f
                ) * WorldRenderer.TILE_SIZE,
            (
                playerPosition.y + 0.5f
                ) * WorldRenderer.TILE_SIZE,
            0f
        )

        worldCamera.zoom = 0.75f
        initialPinchZoom =
            worldCamera.zoom

        clampCamera()
        worldCamera.update()
    }

    private fun ensurePlayerSpriteVisible() {
        val tileSize =
            WorldRenderer.TILE_SIZE

        val spriteSize =
            tileSize *
                WorldRenderer.PLAYER_RENDER_SCALE

        val horizontalOffset =
            (
                spriteSize -
                    tileSize
                ) / 2f

        /*
         * This matches WorldRenderer's player drawing position.
         * The sprite expands left/right and upward from its tile.
         */
        val spriteLeft =
            playerPosition.x *
                tileSize -
                horizontalOffset

        val spriteRight =
            spriteLeft +
                spriteSize

        val spriteBottom =
            playerPosition.y *
                tileSize

        val spriteTop =
            spriteBottom +
                spriteSize

        val halfViewWidth =
            worldViewport.worldWidth *
                worldCamera.zoom /
                2f

        val halfViewHeight =
            worldViewport.worldHeight *
                worldCamera.zoom /
                2f

        val viewLeft =
            worldCamera.position.x -
                halfViewWidth

        val viewRight =
            worldCamera.position.x +
                halfViewWidth

        val viewBottom =
            worldCamera.position.y -
                halfViewHeight

        val viewTop =
            worldCamera.position.y +
                halfViewHeight

        /*
         * Recenter only when the complete sprite is outside the
         * visible camera rectangle.
         *
         * This lets the player manually pan to inspect the map without
         * immediately snapping back. Moving while the player is no
         * longer visible recenters the camera.
         */
        val completelyOutside =
            spriteRight < viewLeft ||
                spriteLeft > viewRight ||
                spriteTop < viewBottom ||
                spriteBottom > viewTop

        if (!completelyOutside) {
            return
        }

        worldCamera.position.set(
            (
                playerPosition.x +
                    0.5f
                ) * tileSize,
            (
                playerPosition.y +
                    0.5f
                ) * tileSize,
            0f
        )

        /*
         * Preserve the player's current zoom.
         */
        clampCamera()
        worldCamera.update()
    }

    private fun clampCamera() {
        val worldWidth =
            world.width *
                WorldRenderer.TILE_SIZE

        val worldHeight =
            world.height *
                WorldRenderer.TILE_SIZE

        val halfViewWidth =
            worldViewport.worldWidth *
                worldCamera.zoom /
                2f

        val halfViewHeight =
            worldViewport.worldHeight *
                worldCamera.zoom /
                2f

        val horizontalOverscroll =
            CAMERA_OVERSCROLL_X *
                worldCamera.zoom

        val verticalOverscroll =
            CAMERA_OVERSCROLL_Y *
                worldCamera.zoom

        worldCamera.position.x =
            clampAxisWithOverscroll(
                current =
                    worldCamera.position.x,
                contentSize = worldWidth,
                halfViewSize =
                    halfViewWidth,
                overscroll =
                    horizontalOverscroll
            )

        worldCamera.position.y =
            clampAxisWithOverscroll(
                current =
                    worldCamera.position.y,
                contentSize = worldHeight,
                halfViewSize =
                    halfViewHeight,
                overscroll =
                    verticalOverscroll
            )

        worldCamera.position.z = 0f
    }

    private fun clampAxisWithOverscroll(
        current: Float,
        contentSize: Float,
        halfViewSize: Float,
        overscroll: Float
    ): Float {
        val minimum =
            halfViewSize - overscroll

        val maximum =
            contentSize -
                halfViewSize +
                overscroll

        return if (minimum <= maximum) {
            current.coerceIn(
                minimum,
                maximum
            )
        } else {
            val center =
                contentSize / 2f

            current.coerceIn(
                center - overscroll,
                center + overscroll
            )
        }
    }

    private fun movePlayer(
        direction: Direction
    ) {
        if (
            encounterRestriction.active &&
            !encounterRestriction
                .movementAllowed
        ) {
            return
        }
        if (
            abilityDragActive ||
            hasPendingAbilitySequence() ||
            isBattleInputBlocked()
        ) {
            return
        }

        if (targetingMode) {
            clearAbilityAimPreview()
            return
        }

        if (targetOverlay.isVisible) {
            targetOverlay.clear()

            if (::battleHud.isInitialized) {
                battleHud.setTargeting(false)
            }
        }

        if (isBattleActive()) {
            if (
                battleController.phase !=
                BattlePhase.PLAYER_TURN
            ) {
                return
            }

            val onlyTurning =
                direction !=
                    battleController.player.facing

            if (
                !onlyTurning &&
                !isAllowedTutorialMovement(
                    direction
                )
            ) {
                worldRenderer.showPlayerIdle()
                return
            }

            val oldPosition =
                battleController.player.position

            val moved =
                battleController.tryMovePlayer(
                    direction
                )

            syncFromBattleController()

            if (moved) {
                worldRenderer.showPlayerMoving()
                movementIdleTimer = 0.12f

                playStepSound()
                savePlayerPosition()

                ensurePlayerSpriteVisible()
            } else {
                worldRenderer.showPlayerIdle()
                movementIdleTimer = 0f
            }

            refreshStateLabels()
            refreshInteractionButton()
            refreshMovementButtons()
            battleHud.refresh()

            return
        }

        playerFacing = direction

        val destination =
            playerPosition.moved(direction)

        if (world.isWalkable(destination)) {
            playerPosition = destination

            worldRenderer.showPlayerMoving()
            movementIdleTimer = 0.12f

            playStepSound()
            savePlayerPosition()

            ensurePlayerSpriteVisible()
        } else {
            worldRenderer
                .showPlayerIdle()

            movementIdleTimer = 0f
            savePlayerPosition()
        }

        syncRenderer()
        refreshInteractionButton()

        battleController.updatePlayerPosition(
            position = playerPosition,
            facing = playerFacing
        )
        if (
            activeState().location !=
            GameState.LOCATION_PROLOGUE
        ) {
            battleController
                .checkForBattleStart()
        }
        battleController.checkForBattleStart()
    }

    private fun playStepSound() {
        if (stepSoundCooldown > 0f) {
            return
        }

        game.audio.playSfx(
            AssetPaths.Audio.Sfx.PLAYER_STEP
        )

        stepSoundCooldown = 0.16f
    }

    private fun interact() {
        if (isBattleActive()) {
            return
        }

        val block =
            world.adjacentSpecialBlock(
                point = playerPosition,
                facing = playerFacing
            ) ?: return

        when (block.type) {
            SpecialBlockType.NORMAL_CHEST, SpecialBlockType.GREAT_CHEST -> {
                openChest(block)
            }

            SpecialBlockType.NPC -> {
                when (
                    block.id) {
                    "prologue_pixie" -> {
                        if (
                            canTalkToProloguePixie()
                        ) {
                            openProloguePixieBossWarning()
                        }
                    }

                    "hall_guide_pixie" -> {
                        val conversation =
                            if (
                                QuestService.stateOf(
                                    activeState(),
                                    "main_quest_1"
                                ) != QuestStates.LOCKED
                            ) {
                                "enter_dungeon"
                            } else {
                                "take_odins_quest"
                            }

                        openHallGuidePixieDialog(
                            conversation
                        )
                    }

                    "ending_pixie" -> {
                        openNpcDialog(block)
                    }

                    else -> {
                        openNpcDialog(block)
                    }
                }


            }

            SpecialBlockType.PORTAL -> handlePortal()
            SpecialBlockType.SPAWN -> Unit
        }
    }

    private fun openChest(
        block: SpecialBlock
    ) {
        block.active = false

        val state = activeState()

        if (state.runActive) {
            RunStateService
                .recordChestOpened(state)
        }
        PerkService.recordChestOpened(
            state
        )
        game.audio.playSfx(
            AssetPaths.Audio.Sfx.CHEST_OPEN
        )

        val rank = when (block.type) {
            SpecialBlockType.GREAT_CHEST -> {
                if (Random.nextBoolean()) {
                    3
                } else {
                    4
                }
            }

            else -> {
                Random.nextInt(from = 1, until = 4)
            }
        }
        val reward = rewardResolver.grant(rank, state)
        refreshInteractionButton()
        Dialogs.message(
            stage, game.uiFactory.skin,
            if (block.type == SpecialBlockType.GREAT_CHEST) {
                "Great Chest — Rank $rank"
            } else {
                "Chest — Rank $rank"
            }, reward.displayText()
        )
    }

    private fun validatePrologueRuntimeDependencies() {
        val specialIds =
            game.data.enemyRepository
                .all()
                .map {
                    it.id
                }
                .toSet()

        check(
            "special_soldier" in specialIds
        ) {
            "Special enemy 'special_soldier' is missing."
        }

        check(
            "prologue_boss" in specialIds
        ) {
            "Special enemy 'prologue_boss' is missing."
        }

        checkNotNull(
            game.dialogs.fileForOwner(
                "mysterious_voice"
            )
        ) {
            "Dialog owner 'mysterious_voice' is missing."
        }

        checkNotNull(
            game.dialogs.fileForOwner(
                "prologue_pixie"
            )
        ) {
            "Dialog owner 'prologue_pixie' is missing."
        }

        check(
            game.data.expanded.prologue
                .steps.isNotEmpty()
        ) {
            "Prologue script is empty."
        }
    }

    override fun executeEncounterAction(
        stepId: String,
        actionIndex: Int,
        action: ScriptActionDefinition,
        onComplete: () -> Unit
    ) {
        Gdx.app.log(
            "Prologue",
            "Action: step=$stepId, index=$actionIndex, " +
                "type=${action.type}, id=${action.id}, " +
                "value=${action.value}"
        )

        try {
            executeEncounterActionInternal(
                stepId = stepId,
                actionIndex = actionIndex,
                action = action,
                onComplete = onComplete
            )
        } catch (error: Throwable) {
            Gdx.app.error(
                "Prologue",
                "Action failed: step=$stepId, " +
                    "index=$actionIndex, " +
                    "type=${action.type}",
                error
            )

            throw error
        }
    }

    fun executeEncounterActionInternal(
        stepId: String,
        actionIndex: Int,
        action: ScriptActionDefinition,
        onComplete: () -> Unit
    ) {
        when (action.type.uppercase()) {
            EncounterActionTypes.GIVE_WEAPON -> {
                WeaponService
                    .replaceInventoryWithWeapon(
                        state = activeState(),
                        type = action.id,
                        level =
                            action.amount.coerceIn(
                                1,
                                WeaponService
                                    .MAX_WEAPON_LEVEL
                            )
                    )

                refreshEquippedWeaponPresentation()
                onComplete()
            }

            EncounterActionTypes
                .SPAWN_SPECIAL_ENEMY -> {
                spawnEncounterEnemy(
                    enemyId = action.id,
                    alias = action.value,
                    desired = GridPoint(
                        action.x,
                        action.y
                    )
                )

                onComplete()
            }

            EncounterActionTypes
                .SPAWN_SPECIAL_NPC -> {
                spawnEncounterNpc(
                    npcId = action.id,
                    alias = action.id,
                    desired = GridPoint(
                        action.x,
                        action.y
                    )
                )

                onComplete()
            }

            EncounterActionTypes
                .SET_ENEMY_AI_PROFILE -> {
                battleController
                    .setEnemyAiProfile(
                        runtimeId =
                            encounterEnemyRuntimeId(
                                action.id
                            ),
                        profile =
                            action.value
                    )

                onComplete()
            }

            EncounterActionTypes
                .SHOW_DIALOG -> {
                showEncounterDialog(
                    ownerId = action.id,
                    conversationId =
                        action.value,
                    onClosed = onComplete
                )
            }

            EncounterActionTypes
                .START_SCRIPTED_BATTLE -> {
                startEncounterBattle(
                    action.id
                )

                onComplete()
            }

            EncounterActionTypes
                .FORCE_ENEMY_ABILITY -> {
                battleController
                    .forceEnemyAbility(
                        runtimeId =
                            encounterEnemyRuntimeId(
                                action.id
                            ),
                        abilityId =
                            action.value
                    )

                syncFromBattleController()
                onComplete()
            }

            EncounterActionTypes
                .FORCE_ENEMY_MOVE -> {
                battleController
                    .forceEnemyMoveAwayFromPlayer(
                        runtimeId =
                            encounterEnemyRuntimeId(
                                action.id
                            ),
                        tiles =
                            action.amount
                    )

                onComplete()
            }

            EncounterActionTypes
                .SET_ENEMY_HEALTH -> {
                battleController
                    .setEnemyHealth(
                        runtimeId =
                            encounterEnemyRuntimeId(
                                action.id
                            ),
                        health =
                            action.amount
                    )

                onComplete()
            }

            EncounterActionTypes
                .LOCK_PLAYER_ACTIONS -> {
                applyEncounterRestriction(
                    action.value
                )

                onComplete()
            }

            EncounterActionTypes
                .UNLOCK_PLAYER_ACTIONS -> {
                applyEncounterRestriction(
                    action.value
                )

                onComplete()
            }

            EncounterActionTypes
                .GIVE_FIXED_WEAPON_DROP -> {
                WeaponService.addWeapon(
                    state = activeState(),
                    type = action.id,
                    level =
                        action.amount.coerceIn(
                            1,
                            WeaponService
                                .MAX_WEAPON_LEVEL
                        )
                )

                onComplete()
            }

            EncounterActionTypes
                .OPEN_MERGE_TUTORIAL -> {
                openMergeTutorial()
                onComplete()
            }

            EncounterActionTypes
                .TRANSITION_TO_HALL -> {
                transitionPrologueToHall()
                onComplete()
            }

            EncounterActionTypes.SET_FLAG -> {
                QuestService.setFlag(
                    activeState(),
                    action.id,
                    action.value
                )

                onComplete()
            }

            EncounterActionTypes.AUTOSAVE -> {
                autosave()
                onComplete()
            }

            else -> {
                Gdx.app.error(
                    "Encounter",
                    "Unsupported action '${action.type}'."
                )

                onComplete()
            }
        }
    }

    private fun encounterEnemyRuntimeId(
        alias: String
    ): String {
        return "prologue:$alias"
    }

    private fun spawnEncounterEnemy(
        enemyId: String,
        alias: String,
        desired: GridPoint
    ) {
        val runtimeId =
            encounterEnemyRuntimeId(alias)

        if (
            world.entities.any {
                it.runtimeId == runtimeId
            }
        ) {
            return
        }

        val position =
            EncounterPlacementService
                .findAvailablePosition(
                    world = world,
                    desired = desired
                ) ?: error(
                "No available position exists for '$alias'."
            )

        val entity =
            WorldEntity(
                definitionId =
                    enemyId.lowercase(),
                tier =
                    EntityTier.SPECIAL,
                position = position,
                facing = Direction.LEFT,
                active = true,
                currentHealth = -1,
                currentStamina = -1,
                runtimeId = runtimeId,
                aiProfile = "SCRIPTED"
            )

        world.entities += entity

        val enemy =
            battleController
                .addScriptedEnemy(entity)

        worldRenderer.addEnemyVisual(enemy)
    }

    private fun initializePrologueDirector() {
        val state = activeState()
        validatePrologueRuntimeDependencies()
        if (
            state.location !=
            GameState.LOCATION_PROLOGUE ||
            state.prologueCompleted
        ) {
            prologueDirector = null
            return
        }

        if (prologueDirector != null) {
            return
        }

        val script =
            game.data.expanded.prologue

        check(script.steps.isNotEmpty()) {
            "The Prologue encounter script contains no steps."
        }

        Gdx.app.log(
            "Prologue",
            "Initializing at step " +
                "'${state.prologueStepId}'."
        )

        prologueDirector = EncounterDirector(
            script = script,
            host = this,
            stateStepGetter = {
                state.prologueStepId
            },
            stateStepSetter = {
                state.prologueStepId = it

                Gdx.app.log(
                    "Prologue",
                    "Current step changed to '$it'."
                )
            },
            completedActionIds =
                state.completedPrologueActionIds
        )

        prologueDirector?.start()
    }

    private fun handlePortal(
    ) {
        val state = activeState()

        if (
            state.location ==
            GameState.LOCATION_HALL
        ) {
            openPerkSelection()
            return
        }

        if (
            state.location ==
            GameState.LOCATION_DUNGEON
        ) {
            if (!world.portalOpen) {
                Dialogs.message(
                    stage = stage,
                    skin =
                        game.uiFactory.skin,
                    title = "Portal",
                    message =
                        "The portal is sealed until " +
                            "the floor boss is defeated."
                )

                return
            }
            advanceDungeonFloor()
        }
    }

    private fun openPerkSelection() {
        val state = activeState()

        val unlocked =
            PerkService.unlockedPerks(
                state
            )

        if (unlocked.isEmpty()) {
            PerkService.selectForRun(
                state,
                null
            )

            enterDungeon()
            return
        }

        game.switchScreen(
            PerkSelectionScreen(
                game = game,
                state = state,
                onSelected = { perkId ->
                    val selected =
                        PerkService.selectForRun(
                            state,
                            perkId
                        )

                    if (selected) {
                        game.switchScreen(this)
                        enterDungeon()
                    }
                },
                onCancel = {
                    game.switchScreen(this)
                }
            )
        )
    }

    private fun enterDungeon() {

        val state = activeState()
        clearCurrentRuntimeSnapshots()
        WorldSnapshotService.clear(state)
        state.currentBattleSnapshot = null
        val startingWeapon =
            WeaponService.validWeaponTypes
                .random()
        state.currentBiome =
            randomBiome()
        state.mapSeed =
            System.nanoTime()
        RunStateService.startRun(
            state = state,
            startingWeaponType =
                startingWeapon
        )
        SkillService.applyStartingStats(
            state = state,
            catalog = game.data.skills,
            restoreFully = true
        )

        state.location =
            GameState.LOCATION_DUNGEON

        state.currentFloor = 1
        state.highestFloorReached =
            maxOf(
                state.highestFloorReached,
                1
            )
        state.mapSeed =
            System.nanoTime()

        game.audio.playSfx(
            AssetPaths.Audio.Sfx.PORTAL_OPEN
        )
        SkillService.applyStartingStats(
            state = state,
            catalog = game.data.skills,
            restoreFully = true
        )
        rebuildCurrentWorld()
        autosave()
    }

    private fun advanceDungeonFloor() {
        if (!world.portalOpen) {
            return
        }

        val state = activeState()

        clearCurrentRuntimeSnapshots()
        WorldSnapshotService.clear(state)
        state.currentBiome =
            randomBiome()

        state.mapSeed =
            System.nanoTime()
        state.currentBattleSnapshot = null
        RunStateService.recordFloorCleared(
            state = state,
            floor = state.currentFloor
        )

        game.audio.playSfx(
            AssetPaths.Audio.Sfx.PORTAL_OPEN
        )

        state.currentFloor++
        QuestService.updateAllFulfillment(state)
        state.highestFloorReached =
            maxOf(
                state.highestFloorReached,
                state.currentFloor
            )

        state.runHighestFloorReached =
            maxOf(
                state.runHighestFloorReached,
                state.currentFloor
            )
        PerkService.recordFloorCleared(
            state
        )
        QuestService.updateAllFulfillment(
            state
        )

        state.mapSeed =
            System.nanoTime()

        rebuildCurrentWorld()
        autosave()
    }

    private fun confirmEndRun() {
        val state = activeState()

        if (
            !state.runActive ||
            state.location !=
            GameState.LOCATION_DUNGEON ||
            isBattleActive()
        ) {
            refreshEndRunButton()
            return
        }

        Dialogs.confirm(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "End the Run",
            message =
                "End the current run?\n\n" +
                    "All temporary run items and " +
                    "weapons will be lost.",
            confirmText = "End Run",
            cancelText = "Cancel",
            onConfirmed = {
                handleRunDefeat()
            }, onCancelled = {}
        )
    }

    private fun rebuildCurrentWorld() {
        pendingBattleResult = null
        pendingBattleStatistics = null
        battleResultDelay = 0f
        processingBattleResult = false
        activeScriptedBattleId = ""
        resetBattleVisualState()
        discardPendingBattleDrops()
        cancelTargeting()
        val state = activeState()

        state.savedDuringBattle = false
        state.savedBattleRound = 0

        state.playerGridX = -1
        state.playerGridY = -1
        state.playerFacing =
            Direction.UP.name
        refreshBattleHudWeapon()
        ensureGameplayWeapon()
        loadCurrentWorld()

        playerPosition = world.spawn
        playerFacing = Direction.UP

        worldRenderer.setWorld(world)

        worldRenderer.setPlayerWeapon(
            currentWeaponVisualType()
        )

        syncRenderer()
        savePlayerPosition()

        battleController = BattleController(
            world = world,
            gameState = state,
            entityDefinitions =
                game.data.enemyRepository.all(),
            weaponDefinitions =
                game.data.weapons.weapons,
            skillCatalog =
                game.data.skills,
            events = this
        )
        worldRenderer.setBattleController(
            battleController
        )

        battleHud.hideBattle()

        refreshBattleHudWeapon()
        if (
            activeState().location ==
            GameState.LOCATION_HALL
        ) {
            battleController.player.health =
                activeState().playerMaxHealth

            battleController.player.stamina =
                activeState().playerMaxStamina

            activeState().playerHealth =
                activeState().playerMaxHealth

            activeState().playerStamina =
                activeState().playerMaxStamina

            synchronizePresentedPlayerStatus()
        }
        centerCameraOnPlayer()

        refreshStateLabels()
        refreshInteractionButton()
        refreshMovementButtons()
        refreshEndRunButton()
        refreshLocationBgm()
        refreshQuestMarkers()
    }

    private fun currentWeaponOrNull():
        WeaponState? {

        val state = activeState()

        WeaponService.repairEquipment(state)

        return WeaponService.equippedWeapon(
            state
        )
    }

    private fun requireCurrentWeapon():
        WeaponState {

        return currentWeaponOrNull()
            ?: error(
                "A weapon is required for this action, " +
                    "but no weapon is equipped."
            )
    }

    private fun currentWeaponLevel(): Int {
        return currentWeaponOrNull()
            ?.level
            ?: 0
    }

    private fun currentWeaponDefinitionOrNull():
        WeaponDefinition? {

        val weapon =
            currentWeaponOrNull()
                ?: return null

        return game.data.weapons.weapons
            .firstOrNull { definition ->
                definition.id.equals(
                    weapon.type,
                    ignoreCase = true
                )
            }
    }

    private fun requireCurrentWeaponDefinition():
        WeaponDefinition {

        val weapon =
            requireCurrentWeapon()

        return currentWeaponDefinitionOrNull()
            ?: error(
                "No weapon definition exists for " +
                    "'${weapon.type}'."
            )
    }

    private fun currentWeaponVisualType():
        WeaponVisualType? {

        val weapon =
            currentWeaponOrNull()
                ?: return null

        return when (weapon.type.lowercase()) {
            "lance" ->
                WeaponVisualType.LANCE

            "bow" ->
                WeaponVisualType.BOW

            "staff" ->
                WeaponVisualType.STAFF

            else ->
                WeaponVisualType.SWORD
        }
    }

    private fun currentWeaponBaseDamage(): Int {
        val weapon =
            requireCurrentWeapon()

        val definition =
            requireCurrentWeaponDefinition()

        val level = weapon.level.coerceIn(
            1,
            definition.maxLevel
        )

        val weaponDamage =
            if (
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

        val masteryBonus =
            SkillService.weaponMasteryBonus(
                state = activeState(),
                catalog = game.data.skills,
                weaponType = weapon.type
            )

        return weaponDamage +
            masteryBonus
    }

    private fun abilityEnhancementMultiplier(
        ability: WeaponAbilityDefinition
    ): Int {
        val bonus =
            SkillService
                .abilityDamageBonusPercent(
                    state = activeState(),
                    catalog = game.data.skills,
                    abilityId = ability.id
                )

        return 100 + bonus
    }

    private fun globalDamageMultiplier():
        Int {

        val bonus =
            SkillService
                .muscleTrainingPercent(
                    state = activeState(),
                    catalog = game.data.skills
                )

        return 100 + bonus
    }


    private fun staffEffectAmount(): Int {
        val weapon =
            currentWeaponOrNull()
                ?: return 1

        if (
            !weapon.type.equals(
                "staff",
                ignoreCase = true
            )
        ) {
            return 1
        }

        return when {
            weapon.level >= 15 -> 4
            weapon.level >= 10 -> 3
            weapon.level >= 5 -> 2
            else -> 1
        }
    }

    private fun lanceAdditionalRepeats(): Int {
        val weapon =
            currentWeaponOrNull()
                ?: return 0

        if (
            !weapon.type.equals(
                "lance",
                ignoreCase = true
            )
        ) {
            return 0
        }

        return when {
            weapon.level >= 15 -> 2
            weapon.level >= 8 -> 1
            else -> 0
        }
    }

    fun isBattleActive(): Boolean {
        return ::battleController.isInitialized && battleController.isInBattle
    }

    fun battleEffectSnapshot():
        Map<BattleEffectType, Int> {
        if (!::battleController.isInitialized || !battleController.isInBattle) {
            return emptyMap()
        }
        return battleController.player.effects.mapValues { (_, effect) -> effect.amount }
    }

    fun equipWeapon(
        instanceId: String
    ): InventoryOperationResult {
        val result = WeaponService.equip(
            state = activeState(),
            instanceId = instanceId,
            inBattle = isBattleActive()
        )

        if (
            result ==
            InventoryOperationResult.SUCCESS
        ) {
            refreshEquippedWeaponPresentation()
            autosave()
        }

        return result
    }

    fun previewWeaponMerge(
        firstInstanceId: String,
        secondInstanceId: String
    ): Result<WeaponMergePreview> {
        return WeaponService.previewMerge(
            state = activeState(),
            firstInstanceId =
                firstInstanceId,
            secondInstanceId =
                secondInstanceId
        )
    }

    fun mergeWeapons(
        firstInstanceId: String,
        secondInstanceId: String
    ): Pair<
        InventoryOperationResult,
        WeaponState?
        > {
        val result = WeaponService.merge(
            state = activeState(),
            firstInstanceId =
                firstInstanceId,
            secondInstanceId =
                secondInstanceId,
            inBattle = isBattleActive()
        )

        if (
            result.first ==
            InventoryOperationResult.SUCCESS
        ) {
            refreshEquippedWeaponPresentation()
            autosave()
            if (
                mergeTutorialActive &&
                result.second
                    ?.type
                    ?.equals(
                        "sword",
                        ignoreCase = true
                    ) == true && (
                    result.second?.level
                        ?: 0
                    ) >= 5
            ) {
                mergeTutorialActive = false

                prologueDirector?.signal(
                    EncounterEvent(
                        type =
                            EncounterTriggerTypes
                                .WEAPONS_MERGED,
                        id = "sword",
                        amount =
                            result.second
                                ?.level
                                ?: 0
                    )
                )
            }
        }

        return result
    }

    fun useMimirsTear():
        InventoryOperationResult {

        if (isBattleActive()) {
            return InventoryOperationResult
                .CANNOT_CHANGE_DURING_BATTLE
        }

        val result =
            ItemUseService.useMimirsTear(
                activeState()
            )

        if (
            result ==
            InventoryOperationResult.SUCCESS
        ) {
            refreshStateLabels()
            autosave()
        }

        return result
    }

    fun useDwarvesSteel():
        InventoryOperationResult {

        if (isBattleActive()) {
            return InventoryOperationResult
                .CANNOT_CHANGE_DURING_BATTLE
        }

        val result =
            ItemUseService.useDwarvesSteel(
                activeState()
            )

        if (
            result ==
            InventoryOperationResult.SUCCESS
        ) {
            refreshEquippedWeaponPresentation()
            autosave()
        }

        return result
    }

    fun refreshEquippedWeaponPresentation() {
        val state = activeState()

        WeaponService.repairEquipment(state)

        worldRenderer.setPlayerWeapon(
            currentWeaponVisualType()
        )

        refreshBattleHudWeapon()
        refreshStateLabels()
    }

    private fun startOdinChallenge(
        weaponType: String
    ) {
        val state = activeState()

        clearCurrentRuntimeSnapshots()
        resetBattleVisualState()
        discardPendingBattleDrops()

        /*
         * Odin challenge inventory is temporary and independent from
         * Dungeon runs.
         */
        InventoryService.clearTemporaryInventory(
            state
        )

        state.runActive = false

        state.selectedRunPerkId = ""
        state.selectedRunPerkTier = 0

        state.terrainNegationRingActive = false

        WeaponService.replaceInventoryWithWeapon(
            state = state,
            type = weaponType,
            level =
                WeaponService.MAX_WEAPON_LEVEL
        )

        grantOdinChallengePotions(state)

        state.location =
            GameState.LOCATION_ENDING

        state.currentFloor = 0
        state.currentBiome = ""

        state.playerGridX = -1
        state.playerGridY = -1
        state.playerFacing =
            Direction.UP.name

        SkillService.applyStartingStats(
            state = state,
            catalog = game.data.skills,
            restoreFully = true
        )

        rebuildCurrentWorld()

        refreshEquippedWeaponPresentation()

        battleController.updatePlayerPosition(
            position = playerPosition,
            facing = playerFacing
        )

        battleController.checkForBattleStart()

        autosave()
    }

    private fun grantOdinChallengePotions(
        state: GameState
    ) {
        /*
         * Temporary items were just cleared, so the default capacity
         * of three can accept all three Potions.
         */
        repeat(3) {
            val potionId =
                PotionService.potionIds
                    .random()

            val result =
                InventoryService.addRunItem(
                    state = state,
                    itemId = potionId,
                    amount = 1
                )

            if (
                result !=
                InventoryOperationResult.SUCCESS
            ) {
                Gdx.app.error(
                    "OdinLoadout",
                    "Could not grant Potion " +
                        "${it + 1}: $result"
                )
            }
        }
    }

    private fun buildRangedSelectionArea(
        radius: Int
    ): Set<GridPoint> {
        val result =
            mutableSetOf<GridPoint>()

        for (offsetX in -radius..radius) {
            for (offsetY in -radius..radius) {
                val point = GridPoint(
                    playerPosition.x + offsetX,
                    playerPosition.y + offsetY
                )

                if (
                    world.isInside(point) &&
                    world.tileAt(point)?.terrain ==
                    TerrainType.FLOOR
                ) {
                    result += point
                }
            }
        }

        return result
    }

    private fun projectedPlayerAbilityOrigin(
        ability: WeaponAbilityDefinition,
        direction: Direction
    ): GridPoint {
        var result = playerPosition

        repeat(
            ability.movementBeforeAttack
                .coerceAtLeast(0)
        ) {
            val next = result.moved(direction)

            val enemyOccupiesTile =
                world.entities.any { entity ->
                    entity.active &&
                        entity.position == next
                }

            val walkable =
                world.tileAt(next)?.terrain ==
                    TerrainType.FLOOR

            if (
                walkable &&
                !enemyOccupiesTile
            ) {
                result = next
            } else {
                return result
            }
        }

        return result
    }

    private fun useSelectedAbility(
        target: GridPoint
    ) {
        val ability =
            selectedAbility ?: return

        val visualOrigin =
            playerPosition

        val affectedCells =
            when {
                ability.rangeType.equals(
                    "MELEE",
                    ignoreCase = true
                ) -> {
                    val projectedOrigin =
                        projectedPlayerAbilityOrigin(
                            ability = ability,
                            direction =
                                playerFacing
                        )

                    AbilityGeometry
                        .meleeAffectedCells(
                            pattern =
                                ability.rangePattern,
                            origin =
                                projectedOrigin,
                            facing =
                                playerFacing
                        )
                }

                ability.rangeType.equals(
                    "RANGED",
                    ignoreCase = true
                ) -> {
                    if (
                        !AbilityGeometry
                            .isWithinRangedRadius(
                                origin =
                                    playerPosition,
                                target = target,
                                radius =
                                    ability.rangeRadius
                            )
                    ) {
                        showAbilityFailure(
                            AbilityUseResult
                                .INVALID_TARGET
                        )

                        return
                    }

                    AbilityGeometry
                        .rangedAffectedCells(
                            pattern =
                                ability.rangePattern,
                            target = target
                        )
                }

                else -> {
                    setOf(playerPosition)
                }
            }
        val existingSequence = activeReaimSequence
        if (
            encounterRestriction.active &&
            encounterRestriction
                .requireAllActiveEnemies
        ) {
            val activeEnemies =
                battleController.activeEnemies()

            val allEnemiesAffected =
                activeEnemies.isNotEmpty() &&
                    activeEnemies.all { enemy ->
                        enemy.position in
                            affectedCells
                    }

            if (!allEnemiesAffected) {
                Dialogs.message(
                    stage = stage,
                    skin = game.uiFactory.skin,
                    title = "Aim the Attack",
                    message = "Place all three Soldiers inside " +
                        "Heavy Attack's affected area."
                )
                clearAbilityAimPreview()
                return
            }
        }
        val staged =
            requiresStagedReaim(ability)

        val totalExecutions =
            totalExecutionsFor(ability)

        val sequenceContinuation = isSequenceContinuation(ability)
        val result = battleController.usePlayerAbility(
            perkDamagePercent = perkDamageMultiplier(ability),
            ability = ability,
            weaponBaseDamage = currentWeaponBaseDamage(),
            affectedCells = affectedCells,
            targetTile = target,
            effectAmount =
                if (currentWeaponOrNull()?.type?.equals("staff", ignoreCase = true) == true) {
                    staffEffectAmount()
                } else {
                    1
                },
            additionalRepeats =
                if (staged) {
                    0
                } else {
                    lanceAdditionalRepeats()
                },

            aimDirection =
                aimedDirection,

            chargedDamagePercent =
                currentBowChargeMultiplier(),

            abilityEnhancementPercent =
                abilityEnhancementMultiplier(
                    ability
                ),

            globalDamagePercent =
                globalDamageMultiplier(),
            executionCountOverride =
                if (staged) {
                    1
                } else {
                    null
                },
            sequenceContinuation = sequenceContinuation
        )

        if (result !=
            AbilityUseResult.SUCCESS
        ) {
            showAbilityFailure(result)
            return
        }

        val sequence = activeReaimSequence

        if (
            sequence != null &&
            sequence.abilityId == ability.id
        ) {
            battleActionLog.add(
                "Player repeated ${ability.name}."
            )
        } else {
            battleActionLog.add(
                "Player used ${ability.name}."
            )
        }
        queuePlayerAbilityVisual(
            ability = ability,
            origin = visualOrigin,
            target = target
        )
        lockBattleInput(
            abilityVisualLockDuration(
                ability.id
            )
        )

        worldRenderer.showPlayerAttack()

        syncFromBattleController()
        synchronizePresentedPlayerStatus()
        savePlayerPosition()
        ensurePlayerSpriteVisible()
        prologueDirector?.signal(
            EncounterEvent(
                type =
                    EncounterTriggerTypes
                        .PLAYER_ABILITY_USED,
                id = ability.id
            )
        )


        if (staged) {
            if (sequenceContinuation) {
                val sequence =
                    activeReaimSequence

                if (sequence != null) {
                    sequence.remainingExecutions =
                        (
                            sequence.remainingExecutions - 1
                            ).coerceAtLeast(0)

                    if (
                        sequence.remainingExecutions <= 0
                    ) {
                        activeReaimSequence = null
                    }
                }
            } else if (totalExecutions > 1) {
                activeReaimSequence =
                    ReaimAbilitySequence(
                        abilityId = ability.id,
                        remainingExecutions =
                            totalExecutions - 1
                    )
            }
        }
        queuePlayerAbilityVisual(
            ability = ability,
            origin = visualOrigin,
            target = target
        )

        lockBattleInput(
            abilityVisualLockDuration(
                ability.id
            )
        )

        worldRenderer.showPlayerAttack()

        syncFromBattleController()
        synchronizePresentedPlayerStatus()
        savePlayerPosition()
        ensurePlayerSpriteVisible()

        /*
         * Do not clear activeReaimSequence here.
         */
        cancelTargetingUi()

        battleHud.refresh()
        refreshMovementButtons()
        refreshStateLabels()
        cancelTargetingUi()

        if (
            ability.id.equals(
                "bow_charge",
                ignoreCase = true
            )
        ) {
            syncFromBattleController()
            synchronizePresentedPlayerStatus()
        }

        battleHud.refresh()
        refreshMovementButtons()
        refreshStateLabels()
        if (
            activeReaimSequence
                ?.remainingExecutions
                ?.let { it <= 0 } == true ||
            !battleController.isInBattle
        ) {
            activeReaimSequence = null
        }

        battleHud.refresh()
    }

    private fun showAbilityFailure(
        result: AbilityUseResult
    ) {
        val message = when (result) {
            AbilityUseResult.SUCCESS ->
                return

            AbilityUseResult.NOT_PLAYER_TURN ->
                "It is not the player's turn."

            AbilityUseResult.LOCKED ->
                "This ability is locked."

            AbilityUseResult.INSUFFICIENT_STAMINA ->
                "There is not enough Stamina."

            AbilityUseResult.ON_COOLDOWN ->
                "This ability is still cooling down."

            AbilityUseResult.INVALID_STATE ->
                "The required ability state is not active."

            AbilityUseResult.INVALID_TARGET ->
                "There is no valid target in the selected area."

            AbilityUseResult.STUNNED ->
                "The player is stunned."
        }

        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Cannot Use Ability",
            message = message
        )
    }

    private fun dungeonNpcPool(
        state: GameState
    ): List<String> {
        val result = mutableListOf(
            "dwarf",
            "merchant",
            "pixie",
            "weapon_destroyer_9000",
            "saehrimnir"
        )

        /*
         * Pixie2 is unavailable in Default and once the terrain ring
         * has been obtained during this run.
         */
        if (
            state.currentBiome != "default" &&
            !state.terrainNegationRingActive
        ) {
            result += "pixie2"
        }

        return result
    }

    private fun selectPotion(
        potionId: String
    ) {
        selectedPotionId =
            potionId.lowercase()

        if (
            PotionService.isTargetedPotion(
                potionId
            )
        ) {
            potionTargeting = true
            targetingMode = true

            targetOverlay.cells =
                buildRangedSelectionArea(3)

            targetOverlay.isVisible = true
            battleHud.setTargeting(true)

            return
        }

        useSelectedPotion(null)
    }

    private fun useSelectedPotion(
        target: GridPoint?
    ) {
        val potionId =
            selectedPotionId ?: return

        when (
            val result =
                battleController.usePotion(potionId, target)
        ) {
            PotionUseResult.SUCCESS -> {
                cancelTargeting()
                syncFromBattleController()
                synchronizePresentedPlayerStatus()
                refreshStateLabels()
                battleHud.refresh()
            }

            PotionUseResult.NOT_IN_BATTLE -> showPotionFailure("Potions can only be used in battle.")
            PotionUseResult.NOT_OWNED -> showPotionFailure("That potion is no longer available.")
            PotionUseResult.INVALID_TARGET -> showPotionFailure("Select a valid target within range.")
            PotionUseResult.PURITY_PREVENTED -> showPotionFailure("Rune of Purity prevents this effect.")
        }
    }

    private fun showPotionFailure(
        message: String
    ) {
        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Cannot Use Potion",
            message = message
        )
    }

    override fun onPlayerEffectsChanged() {
        queueBattleVisual(
            delay = 0f
        ) {
            refreshStateLabels()
        }
    }

    private fun queuePlayerAbilityVisual(
        ability: WeaponAbilityDefinition,
        origin: GridPoint,
        target: GridPoint
    ) {
        when (ability.id.lowercase()) {
            "bow_normal",
            "bow_heavy" -> {
                queueBattleVisualFirst(
                    0.25f
                ) {
                    battleParticles.spawnBowArrow(
                        origin,
                        target
                    )
                }
            }

            "bow_arrow_rain" -> {
                queueBattleVisualFirst(
                    0.70f
                ) {
                    battleParticles.spawnArrowRain(
                        origin,
                        target
                    )
                }
            }

            "staff_normal" -> {
                queueBattleVisualFirst(
                    0.35f
                ) {
                    battleParticles
                        .spawnStaffNormalAttack(
                            origin,
                            target
                        )
                }
            }

            "staff_firestorm" -> {
                val center = GridPoint(
                    origin.x +
                        playerFacing.deltaX * 2,
                    origin.y +
                        playerFacing.deltaY * 2
                )

                queueBattleVisualFirst(
                    0.55f
                ) {
                    battleParticles.spawnFirestorm(
                        center
                    )
                }
            }

            "staff_teleport" -> {
                val destination =
                    battleController
                        .player.position

                queueBattleVisualFirst(
                    0.55f
                ) {
                    battleParticles.spawnTeleport(
                        origin,
                        destination
                    )
                }
            }

            "staff_charged_thunder" -> {
                queueBattleVisualFirst(
                    0.55f
                ) {
                    battleParticles
                        .spawnChargedThunder(
                            target
                        )
                }
            }
        }
    }

    private fun abilityVisualLockDuration(
        abilityId: String
    ): Float {
        return when (abilityId.lowercase()) {
            "bow_normal" -> 0.28f
            "bow_heavy" -> 0.32f
            "bow_arrow_rain" -> 0.75f
            "staff_normal" -> 0.38f
            "staff_firestorm" -> 0.65f
            "staff_teleport" -> 0.60f
            "staff_charged_thunder" -> 0.65f
            else -> 0.20f
        }
    }

    override fun onBattleStarted(
        enemies: List<BattleEnemy>
    ) {
        pendingBattleResult = null
        pendingBattleStatistics = null
        battleResultDelay = 0f
        processingBattleResult = false
        clearAbilityAimPreview()
        battleActionLog.clear()

        battleActionLog.add(
            if (enemies.size == 1) {
                "Battle started against ${enemies.first().name}."
            } else {
                "Battle started against ${enemies.size} enemies."
            }
        )
        activeReaimSequence = null
        resetBattleVisualState()
        pendingEnemyDrops.clear()
        cancelTargeting()

        battleHud.showBattle()

        interactButton.isVisible = false
        interactButton.isDisabled = true

        worldRenderer.setBattleController(
            battleController
        )

        refreshMovementButtons()
        refreshEndRunButton()
        if (activeState().location != LOCATION_ENDING) {
            playBattleBgm()
        }
        battleActionLog.clear()

        battleActionLog.add(
            "Battle started against " +
                "${enemies.size} " +
                if (enemies.size == 1) {
                    "enemy."
                } else {
                    "enemies."
                }
        )
    }

    override fun onPlayerTurnStarted(
        player: BattlePlayer
    ) {
        battleActionLog.add(
            "Round ${battleController.roundNumber}: " +
                "Player turn."
        )
        syncFromBattleController()

        battleHud.showBattle()
        battleHud.refresh()

        refreshStateLabels()

        if (enemyPresentationActive) {
            queueBattleVisual(
                delay = 0f
            ) {
                finishEnemyPresentation()
            }
        } else {
            refreshMovementButtons()
        }
    }

    override fun onPlayerAbilityMoved(
        from: GridPoint,
        to: GridPoint
    ) {
        playerPosition = to
        syncFromBattleController()

        queueBattleVisual(
            delay = 0.10f
        ) {
            worldRenderer.showPlayerMoving()
        }
    }

    private fun sequenceAbilityId(): String? {
        val sequence =
            activeReaimSequence ?: return null

        return sequence.abilityId.takeIf {
            sequence.remainingExecutions > 0
        }
    }

    private fun hasPendingAbilitySequence(): Boolean {
        return sequenceAbilityId() != null
    }

    private fun isSequenceContinuation(
        ability: WeaponAbilityDefinition
    ): Boolean {
        return activeReaimSequence?.let { sequence ->
            sequence.remainingExecutions > 0 &&
                sequence.abilityId.equals(
                    ability.id,
                    ignoreCase = true
                )
        } == true
    }

    override fun onEnemyMoved(
        enemy: BattleEnemy,
        from: GridPoint,
        to: GridPoint
    ) {
        val staminaAfterMovement =
            enemy.stamina

        worldRenderer.holdEnemyVisualPosition(
            enemy = enemy,
            position = from
        )

        queueBattleVisual(
            delay = ENEMY_MOVE_DURATION
        ) {
            worldRenderer
                .setPresentedEnemyStamina(
                    enemy = enemy,
                    stamina =
                        staminaAfterMovement
                )

            worldRenderer.animateEnemyMovement(
                enemy = enemy,
                from = from,
                to = to,
                duration = ENEMY_MOVE_DURATION
            )
        }
    }

    override fun onEnemyForcedMoved(
        enemy: BattleEnemy,
        from: GridPoint,
        to: GridPoint
    ) {
        val staminaAfterMovement =
            enemy.stamina

        worldRenderer.holdEnemyVisualPosition(
            enemy = enemy,
            position = from
        )

        queueBattleVisual(
            delay = FORCED_MOVE_DURATION
        ) {
            worldRenderer
                .setPresentedEnemyStamina(
                    enemy = enemy,
                    stamina =
                        staminaAfterMovement
                )

            worldRenderer.animateEnemyMovement(
                enemy = enemy,
                from = from,
                to = to,
                duration =
                    FORCED_MOVE_DURATION
            )
        }
    }

    override fun onForcedMovementCollision(
        enemy: BattleEnemy,
        result: ForcedMovementResult
    ) {
        Gdx.app.log(
            "Battle",
            buildString {
                append(enemy.name)
                append(" forced movement:")

                if (result.lackedStamina) {
                    append(" no Stamina")
                }

                if (result.collided) {
                    append(" collision")
                }

                append("; damage=")
                append(result.damagePercent)
                append("%")
            }
        )
    }

    private fun startEncounterBattle(
        groupId: String
    ) {
        val runtimeIds =
            when (groupId) {
                "tutorial_group" -> {
                    listOf(
                        encounterEnemyRuntimeId(
                            "tutorial_group_1"
                        ),
                        encounterEnemyRuntimeId(
                            "tutorial_group_2"
                        ),
                        encounterEnemyRuntimeId(
                            "tutorial_group_3"
                        )
                    )
                }

                else -> {
                    listOf(
                        encounterEnemyRuntimeId(
                            groupId
                        )
                    )
                }
            }

        val started =
            battleController
                .startScriptedBattle(
                    runtimeIds
                )

        if (!started) {
            Gdx.app.error(
                "Encounter",
                "Could not start scripted battle '$groupId'."
            )

            return
        }

        activeScriptedBattleId =
            groupId

        refreshInteractionButton()
        refreshMovementButtons()
        refreshEndRunButton()
        playBattleBgm()
    }

    override fun onEnemyUsedAbility(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ) {
        battleActionLog.add(
            "${enemy.name} used ${ability.name}."
        )
        val staminaAfterAbility =
            enemy.stamina

        queueBattleVisual(
            delay = ENEMY_ATTACK_DURATION
        ) {
            worldRenderer
                .setPresentedEnemyStamina(
                    enemy = enemy,
                    stamina =
                        staminaAfterAbility
                )

            worldRenderer.playEnemyAttack(
                enemy
            )
        }
        prologueDirector?.signal(
            EncounterEvent(
                type =
                    EncounterTriggerTypes
                        .ENEMY_ABILITY_USED,
                id = ability.id
            )
        )
        if (
            ability.visualEffect.equals(
                "STAFF_NORMAL",
                ignoreCase = true
            )
        ) {
            val origin =
                enemy.position

            val target =
                battleController
                    .player.position

            queueBattleVisual(
                delay = ENEMY_ATTACK_DURATION
            ) {
                battleParticles
                    .spawnStaffNormalAttack(
                        origin = origin,
                        target = target
                    )

                worldRenderer
                    .setPresentedEnemyStamina(
                        enemy,
                        staminaAfterAbility
                    )
            }
        } else {
            queueBattleVisual(
                delay = ENEMY_ATTACK_DURATION
            ) {
                worldRenderer
                    .setPresentedEnemyStamina(
                        enemy,
                        staminaAfterAbility
                    )

                worldRenderer.playEnemyAttack(
                    enemy
                )
            }
        }

    }

    override fun onPlayerDamaged(
        amount: Int,
        remainingHealth: Int
    ) {
        battleActionLog.add(
            "Player took $amount damage. " +
                "Health: $remainingHealth/" +
                battleController.player.maxHealth
        )
        if (activeState().runActive) {
            RunStateService.recordDamageReceived(
                state = activeState(),
                amount = amount
            )
        }

        queueBattleVisual(
            delay = PLAYER_HIT_PRESENTATION_TIME
        ) {
            presentedPlayerHealth =
                remainingHealth.coerceIn(
                    0,
                    battleController
                        .player.maxHealth
                )

            presentedPlayerStamina =
                battleController
                    .player.stamina

            worldRenderer.flashPlayer()
            refreshStateLabels()
        }

        syncFromBattleController(
            updatePresentation = false
        )
    }

    override fun onEnemyDamaged(
        enemy: BattleEnemy,
        amount: Int,
        remainingHealth: Int
    ) {
        battleActionLog.add(
            "${enemy.name} took $amount damage. " +
                "Health: $remainingHealth/" +
                enemy.maxHealth
        )

        if (activeState().runActive) {
            RunStateService.recordDamageDealt(
                state = activeState(),
                amount = amount
            )
        }

        queueBattleVisual(
            delay = ENEMY_HIT_PRESENTATION_TIME
        ) {
            worldRenderer
                .setPresentedEnemyHealth(
                    enemy = enemy,
                    health = remainingHealth
                )

            worldRenderer
                .setPresentedEnemyStamina(
                    enemy = enemy,
                    stamina = enemy.stamina
                )

            worldRenderer.flashEnemy(enemy)
        }
    }

    override fun onEnemyDefeated(
        enemy: BattleEnemy
    ) {
        val runtimeId =
            enemy.worldEntity.runtimeId

        if (
            runtimeId.startsWith(
                "prologue:"
            )
        ) {
            val alias =
                runtimeId.removePrefix(
                    "prologue:"
                )

            prologueDirector?.signal(
                EncounterEvent(
                    type =
                        EncounterTriggerTypes
                            .ENEMY_DEFEATED,
                    id = alias
                )
            )
        }
        battleActionLog.add(
            "${enemy.name} was defeated."
        )
        worldRenderer.retainDefeatedEnemy(enemy)

        val state = activeState()


        if (state.runActive) {

            RunStateService.recordEnemyDefeat(
                state = state,
                tier = enemy.worldEntity.tier
            )
            PerkService.recordEnemyDefeat(
                state
            )
            val rewardRank = when (
                enemy.worldEntity.tier
            ) {
                EntityTier.NORMAL -> 1
                EntityTier.ELITE -> 2
                EntityTier.BOSS -> 3
                EntityTier.SPECIAL -> 0
            }
            val finalRewardRank =
                upgradedRewardRank(
                    rewardRank
                )
            if (
                state.runActive &&
                finalRewardRank > 0
            ) {
                pendingEnemyDrops +=
                    PendingEnemyDrop(
                        enemyName = enemy.name,
                        rank = finalRewardRank,
                        wasBoss =
                            enemy.worldEntity.tier ==
                                EntityTier.BOSS
                    )
            }
        }

        queueBattleVisual(
            delay = 0.55f
        ) {
            worldRenderer.defeatEnemy(enemy)
        }

        battleHud.refresh()
    }

    override fun onEnemyQueuedToJoin(
        enemy: BattleEnemy
    ) {
        Gdx.app.log(
            "Battle",
            "${enemy.name} will join next round."
        )

        battleHud.refresh()
    }

    override fun onEnemyJoined(
        enemy: BattleEnemy
    ) {
        battleActionLog.add(
            "${enemy.name} joined the battle."
        )

        battleHud.refresh()
    }

    private fun ensureHallGuidePixie() {
        val state = activeState()

        if (
            state.location !=
            GameState.LOCATION_HALL ||
            !state.prologueCompleted ||
            QuestService.flagValue(
                state,
                "hall_pixie_guidance_complete"
            ).equals(
                "true",
                ignoreCase = true
            )
        ) {
            return
        }

        val runtimeId =
            "hall:npc:hall_guide_pixie"

        if (
            world.specialBlocks.any {
                it.runtimeId == runtimeId
            }
        ) {
            return
        }

        val desired =
            world.spawn.moved(
                Direction.RIGHT
            )

        val position =
            EncounterPlacementService
                .findAvailablePosition(
                    world = world,
                    desired = desired
                ) ?: return

        world.specialBlocks +=
            SpecialBlock(
                type =
                    SpecialBlockType.NPC,
                position = position,
                id =
                    "hall_guide_pixie",
                runtimeId = runtimeId
            )
    }

    override fun onBattleFinished(
        result: BattleResult,
        statistics: BattleStatistics
    ) {
        if (
            result != BattleResult.VICTORY &&
            activeState().location ==
            GameState.LOCATION_PROLOGUE &&
            !activeState().prologueCompleted
        ) {
            pendingBattleResult = null
            pendingBattleStatistics = null
            processingBattleResult = false
            battleResultDelay = 0f

            discardPendingBattleDrops()
            resetBattleVisualState()

            val handled =
                prologueDirector?.signal(
                    EncounterEvent(
                        type =
                            EncounterTriggerTypes
                                .PLAYER_DEFEATED
                    )
                ) == true

            if (!handled) {
                transitionPrologueToHall()
            }

            return
        }

        if (
            result == BattleResult.VICTORY &&
            activeState().location ==
            GameState.LOCATION_PROLOGUE &&
            activeScriptedBattleId.isNotBlank()
        ) {
            val completedBattleId =
                activeScriptedBattleId

            activeScriptedBattleId = ""

            battleController
                .returnToExplorationAfterVictory()

            pendingEnemyDrops.clear()
            activeReaimSequence = null

            battleHud.hideBattle()
            interactButton.isVisible = true

            val handled =
                prologueDirector?.signal(
                    EncounterEvent(
                        type =
                            EncounterTriggerTypes
                                .BATTLE_WON,
                        id =
                            completedBattleId
                    )
                ) == true

            refreshInteractionButton()
            refreshMovementButtons()
            refreshEndRunButton()
            refreshLocationBgm()

            if (
                completedBattleId ==
                "tutorial_group" &&
                activeState().prologueStepId ==
                "talk_to_pixie_before_boss"
            ) {
                Dialogs.message(
                    stage = stage,
                    skin = game.uiFactory.skin,
                    title = "Pixie",
                    message =
                        "The Soldiers are defeated.\n\n" +
                            "Talk to the Pixie before moving on."
                )
            }

            if (!handled) {
                Gdx.app.log(
                    "Prologue",
                    "No encounter step consumed victory " +
                        "for '$completedBattleId'."
                )
            }

            return
        }
        val scriptedBattleId =
            activeScriptedBattleId
        if (
            pendingBattleResult != null ||
            processingBattleResult
        ) {
            return
        }
        if (
            result == BattleResult.VICTORY &&
            scriptedBattleId.isNotBlank()
        ) {
            activeScriptedBattleId = ""

            battleController
                .returnToExplorationAfterVictory()

            pendingEnemyDrops.clear()
            battleHud.hideBattle()
            interactButton.isVisible = true

            prologueDirector?.signal(
                EncounterEvent(
                    type =
                        EncounterTriggerTypes
                            .BATTLE_WON,
                    id = scriptedBattleId
                )
            )

            refreshInteractionButton()
            refreshMovementButtons()
            refreshEndRunButton()
            refreshLocationBgm()

            return
        }
        if (
            result ==
            BattleResult.VICTORY &&
            activeScriptedBattleId
                .isNotBlank()
        ) {
            val completedBattleId =
                activeScriptedBattleId

            activeScriptedBattleId = ""

            val consumed =
                prologueDirector?.signal(
                    EncounterEvent(
                        type =
                            EncounterTriggerTypes
                                .BATTLE_WON,
                        id =
                            completedBattleId
                    )
                ) == true

            if (consumed) {
                battleController
                    .returnToExplorationAfterVictory()

                pendingEnemyDrops.clear()

                battleHud.hideBattle()
                interactButton.isVisible = true

                refreshInteractionButton()
                refreshMovementButtons()
                refreshEndRunButton()
                refreshLocationBgm()

                return
            }
        }
        activeState().apply {
            savedDuringBattle = false
            savedBattleRound = 0
            currentBattleSnapshot = null
        }

        cancelTargeting()

        syncFromBattleController(
            updatePresentation = false
        )

        refreshStateLabels()

        pendingBattleResult = result
        pendingBattleStatistics =
            statistics.copy()

        battleResultDelay =
            BATTLE_RESULT_DELAY

        battleInputLockRemaining =
            maxOf(
                battleInputLockRemaining,
                BATTLE_RESULT_DELAY
            )

        enemyPresentationActive = false
        enemyPresentationElapsed = 0f

        refreshMovementButtons()
        battleHud.refresh()
    }

    private fun handleEndingOdinVictory() {
        val state = activeState()

        StoryEndingService.recordOdinVictory(
            state
        )

        discardPendingBattleDrops()

        returnPlayerToHall(
            clearTemporaryInventory = true
        )

        autosave()
        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Odin Defeated",
            message =
                "You have overcome Odin's final trial.\n\n" +
                    "Permanent Perk Unlocked:\n" +
                    "Once per Dungeon run, you may restart " +
                    "the current floor when defeated."
        )
    }

    private fun handleBattleVictory(
    ) {
        if (
            activeState().location ==
            GameState.LOCATION_ENDING
        ) {
            handleEndingOdinVictory()
            return
        }
        val rewards = grantPendingBattleDrops()

        val bossWasDefeated = pendingEnemyDrops.any { it.wasBoss }

        if (bossWasDefeated && activeState().location == GameState.LOCATION_DUNGEON) {
            world.portalOpen = true
        }

        val defeatedEnemyCount = pendingEnemyDrops.size

        val dropText = buildBattleDropText(rewards)

        pendingEnemyDrops.clear()

        battleController.returnToExplorationAfterVictory()

        synchronizePresentedPlayerStatus()
        worldRenderer.setBattleController(battleController)

        refreshInteractionButton()
        refreshMovementButtons()
        refreshEndRunButton()
        refreshStateLabels()

        val message = buildString {
            append("Battle won.")

            append("\n\nEnemies defeated: ")
            append(defeatedEnemyCount)

            append("\n\nDrops:\n")
            append(dropText)

            if (world.portalOpen) {
                append("\n\nThe floor portal is now open.")
            }
        }

        Dialogs.message(stage, game.uiFactory.skin, "Victory", message)
        autosave()
    }

    private fun grantPendingBattleDrops():
        List<RewardResult> {

        val state = activeState()

        if (!state.runActive) {
            return emptyList()
        }

        return pendingEnemyDrops.map { pendingDrop ->

            rewardResolver.grant(
                rank = pendingDrop.rank,
                state = state
            )
        }
    }

    private fun discardPendingBattleDrops() {
        if (pendingEnemyDrops.isNotEmpty()) {
            Gdx.app.log(
                "Rewards",
                "Discarded ${pendingEnemyDrops.size} " +
                    "pending enemy drops."
            )
        }

        pendingEnemyDrops.clear()
    }

    private fun buildBattleDropText(
        results: List<RewardResult>
    ): String {
        if (results.isEmpty()) {
            return "No drops were obtained."
        }

        val items =
            linkedMapOf<String, Int>()

        val weapons =
            mutableListOf<GrantedReward.Weapon>()

        results.forEach { result ->
            result.rewards.forEach { reward ->
                when (reward) {
                    is GrantedReward.Item -> {
                        items[reward.itemId] =
                            (
                                items[reward.itemId]
                                    ?: 0
                                ) + reward.amount
                    }

                    is GrantedReward.Weapon -> {
                        weapons += reward
                    }
                }
            }
        }

        return buildString {
            if (items.isNotEmpty()) {
                append("Items:\n")

                items.forEach { (itemId, amount) ->

                    append("• ")
                    append(
                        InventoryFormatting.itemName(
                            itemId
                        )
                    )
                    append(" x")
                    append(amount)
                    append("\n")
                }
            }

            if (weapons.isNotEmpty()) {
                if (items.isNotEmpty()) {
                    append("\n")
                }

                append("Weapons:\n")

                weapons.forEach { weapon ->
                    append("• ")
                    append(
                        InventoryFormatting.itemName(
                            weapon.type
                        )
                    )
                    append(" Lv.")
                    append(weapon.level)
                    append("\n")
                }
            }
        }.trimEnd()
    }

    private fun handlePrologueBattleDefeat() {
        val state = activeState()

        if (
            state.prologueCompleted &&
            state.location ==
            GameState.LOCATION_HALL
        ) {
            return
        }
        state.currentBiome = ""
        clearCurrentRuntimeSnapshots()

        state.prologueCompleted = true
        state.runActive = false

        state.location =
            GameState.LOCATION_HALL

        state.currentFloor = 0

        state.playerGridX = -1
        state.playerGridY = -1
        state.playerFacing =
            Direction.UP.name

        SkillService.applyStartingStats(
            state = state,
            catalog = game.data.skills,
            restoreFully = true
        )

        pendingEnemyDrops.clear()
        activeReaimSequence = null

        rebuildCurrentWorld()
        autosave()

        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "The Hall",
            message =
                "The guardian overwhelms you.\n\n" +
                    "You awaken in the Hall."
        )
    }

    private fun handleRunDefeat() {
        discardPendingBattleDrops()

        val state = activeState()

        StoryEndingService.onRunFinished(
            state
        )

        val summary =
            RunStateService.finishRun(state)

        /*
         * finishRun grants SP and clears run progress. This then
         * restores Health/Stamina and builds the Hall.
         */
        returnPlayerToHall(
            clearTemporaryInventory = true
        )

        game.saveCurrentGame(
            onSuccess = {
                Gdx.app.log(
                    "Run",
                    "Defeat state saved."
                )
            },
            onFailure = { error ->
                Gdx.app.error(
                    "Run",
                    "Could not save defeat state.",
                    error
                )
            }
        )

        game.switchScreen(
            DefeatScreen(
                game = game,
                summary = summary,
                onContinue = {
                    game.switchScreen(this)
                }
            )
        )
    }

    private fun returnToHallAfterDefeat() {
        game.switchScreen(this)

        refreshLocationBgm()
        refreshStateLabels()
    }

    override fun prepareStateForSave() {
        val state = activeState()

        if (::battleController.isInitialized && battleController.isInBattle) {
            syncFromBattleController(updatePresentation = false)
        } else {
            savePlayerPosition()
        }
        state.playerGridX = playerPosition.x
        state.playerGridY = playerPosition.y
        state.playerFacing = playerFacing.name
        if (::world.isInitialized) {
            state.currentFloorSnapshot = WorldSnapshotService.capture(state, world)
        }

        if (::battleController.isInitialized && battleController.isInBattle) {
            state.savedDuringBattle = true
            state.savedBattleRound = battleController.roundNumber
            state.playerHealth = battleController.player.health
            state.playerStamina = battleController.player.stamina

            val snapshot = battleController.captureSnapshot()

            snapshot.pendingDrops = pendingEnemyDrops.map { pending ->
                PendingDropSnapshotState().apply {
                    enemyName = pending.enemyName
                    rank = pending.rank
                    wasBoss = pending.wasBoss
                }
            }.toMutableList()

            activeReaimSequence?.let { sequence ->
                snapshot.reaimAbilityId = sequence.abilityId
                snapshot.reaimExecutionsRemaining = sequence.remainingExecutions.coerceAtLeast(0)
            }
            state.currentBattleSnapshot = snapshot
        } else {
            state.savedDuringBattle = false
            state.savedBattleRound = 0
            state.currentBattleSnapshot = null
        }
        logSnapshotDiagnostics(state)
    }

    private fun restoreBattleCheckpoint() {
        val state = activeState()

        battleController.updatePlayerPosition(
            position = playerPosition,
            facing = playerFacing
        )

        val exactSnapshot =
            state.currentBattleSnapshot

        if (
            exactSnapshot != null &&
            battleController.snapshotMatches(
                exactSnapshot
            )
        ) {
            val battleErrors =
                BattleSnapshotValidator.validate(
                    snapshot = exactSnapshot,
                    state = state,
                    world = world
                )

            if (battleErrors.isNotEmpty()) {
                battleErrors.forEach { message ->
                    Gdx.app.error(
                        "BattleSnapshot",
                        message
                    )
                }

                state.currentBattleSnapshot = null
                state.savedDuringBattle = false
                state.savedBattleRound = 0

                if (
                    state.location !=
                    GameState.LOCATION_PROLOGUE
                ) {
                    battleController.checkForBattleStart()
                }
                return
            }
            val restored =
                runCatching {
                    battleController
                        .restoreSnapshot(
                            exactSnapshot
                        )
                }.onFailure { error ->
                    Gdx.app.error(
                        "Battle",
                        "Exact battle restoration failed.",
                        error
                    )
                }.getOrDefault(false)

            if (restored) {
                restoreGameplayBattleState(
                    exactSnapshot
                )

                state.savedDuringBattle = false
                state.savedBattleRound = 0

                syncFromBattleController()
                synchronizePresentedPlayerStatus()

                worldRenderer
                    .synchronizeAllPresentedBattleStatus()

                refreshStateLabels()
                refreshMovementButtons()
                refreshEndRunButton()
                battleHud.refresh()
                playBattleBgm()

                return
            }

            state.currentBattleSnapshot = null
        }

        if (state.savedDuringBattle) {
            restoreLegacyBattleCheckpoint()
            return
        }

        battleController.checkForBattleStart()
    }

    private fun restoreLegacyBattleCheckpoint() {
        if (
            activeState().location ==
            GameState.LOCATION_PROLOGUE
        ) {
            clearInvalidBattleCheckpoint()
            return
        }
        val state = activeState()

        runCatching {
            state.playerStamina =
                state.playerMaxStamina

            battleController.player.stamina =
                battleController.player.maxStamina

            battleController
                .checkForBattleStart()
        }.onSuccess { resumed ->
            if (!resumed) {
                clearInvalidBattleCheckpoint()
                return@onSuccess
            }

            state.savedDuringBattle = false
            state.savedBattleRound = 0

            syncFromBattleController()
            synchronizePresentedPlayerStatus()

            refreshStateLabels()
            refreshMovementButtons()
            refreshEndRunButton()
            battleHud.refresh()
        }.onFailure { error ->
            Gdx.app.error(
                "Battle",
                "Legacy battle checkpoint could not be " +
                    "restored.",
                error
            )

            clearInvalidBattleCheckpoint()
        }
    }

    private fun restoreGameplayBattleState(
        snapshot:
        com.example.valhalla.data
        .BattleSnapshotState
    ) {
        pendingEnemyDrops.clear()

        snapshot.pendingDrops.forEach { saved ->

            pendingEnemyDrops +=
                PendingEnemyDrop(
                    enemyName =
                        saved.enemyName,
                    rank =
                        saved.rank.coerceIn(
                            1,
                            4
                        ),
                    wasBoss =
                        saved.wasBoss
                )
        }

        activeReaimSequence =
            if (
                snapshot.reaimAbilityId
                    .isNotBlank() &&
                snapshot
                    .reaimExecutionsRemaining > 0
            ) {
                ReaimAbilitySequence(
                    abilityId =
                        snapshot.reaimAbilityId,
                    remainingExecutions =
                        snapshot
                            .reaimExecutionsRemaining
                )
            } else {
                null
            }

        resetBattleVisualStatePreservingSequence()

        battleHud.showBattle()
        battleHud.refresh()
    }

    private fun resetBattleVisualStatePreservingSequence() {
        val sequence =
            activeReaimSequence

        resetBattleVisualState()

        activeReaimSequence =
            sequence
    }

    private fun clearInvalidBattleCheckpoint() {
        val state = activeState()

        state.savedDuringBattle = false
        state.savedBattleRound = 0
        state.currentBattleSnapshot = null
        battleController.forceFinishBattle()
        battleHud.hideBattle()

        interactButton.isVisible = true

        refreshStateLabels()
        refreshInteractionButton()
        refreshMovementButtons()
        refreshEndRunButton()
        refreshLocationBgm()
    }

    private fun syncRenderer() {
        worldRenderer.setPlayer(
            position = playerPosition,
            facing = playerFacing
        )
    }

    private fun syncFromBattleController(
        updatePresentation: Boolean = true
    ) {
        playerPosition =
            battleController.player.position

        playerFacing =
            battleController.player.facing

        val state = activeState()

        state.playerGridX =
            playerPosition.x

        state.playerGridY =
            playerPosition.y

        state.playerFacing =
            playerFacing.name

        state.playerHealth =
            battleController.player.health

        state.playerStamina =
            battleController.player.stamina

        if (
            updatePresentation &&
            !playerStatusPresentationActive
        ) {
            presentedPlayerHealth =
                battleController.player.health

            presentedPlayerStamina =
                battleController.player.stamina
        }

        syncRenderer()
        if (
            playerStatusPresentationActive ||
            enemyPresentationActive
        ) {
            ensurePlayerSpriteVisible()
        }
    }

    private fun savePlayerPosition() {
        activeState().apply {
            playerGridX =
                playerPosition.x

            playerGridY =
                playerPosition.y

            playerFacing =
                this@GameplayScreen
                    .playerFacing.name
        }
    }

    override fun onPlayerHealed(
        amount: Int,
        remainingHealth: Int
    ) {
        battleActionLog.add(
            "Player restored $amount Health."
        )

        if (!playerStatusPresentationActive) {
            presentedPlayerHealth =
                remainingHealth

            refreshStateLabels()
            return
        }

        queueBattleVisual(
            delay = 0.12f
        ) {
            presentedPlayerHealth =
                remainingHealth

            refreshStateLabels()
        }
    }

    private fun refreshStateLabels() {
        if (!::healthLabel.isInitialized) {
            return
        }

        val state = activeState()

        val health =
            if (
                playerStatusPresentationActive
            ) {
                presentedPlayerHealth
            } else if (isBattleActive()) {
                battleController.player.health
            } else {
                state.playerHealth
            }

        val stamina =
            if (
                playerStatusPresentationActive
            ) {
                presentedPlayerStamina
            } else if (isBattleActive()) {
                battleController.player.stamina
            } else {
                state.playerStamina
            }

        healthLabel.setText(
            "Health: $health / " +
                state.playerMaxHealth
        )

        staminaLabel.setText(
            "Stamina: $stamina / " +
                state.playerMaxStamina
        )

        val locationText =
            if (
                state.location ==
                GameState.LOCATION_DUNGEON
            ) {
                "Dungeon F${state.currentFloor}"
            } else {
                state.location
            }

        locationLabel.setText(
            "Location: $locationText"
        )

        refreshPlayerEffects()
    }

    private fun clearTemporaryLoadoutForHall() {
        val state = activeState()

        InventoryService.clearTemporaryInventory(
            state
        )

        state.runActive = false
        state.floorRestartUsedThisRun = false
    }

    private fun refreshPlayerEffects() {
        if (!::playerEffectsTable.isInitialized) {
            return
        }

        /*
         * clear() removes both actors and Table cells.
         */
        playerEffectsTable.clear()

        if (
            !::battleController.isInitialized ||
            !battleController.isInBattle
        ) {
            playerEffectsTable.invalidateHierarchy()
            return
        }

        battleController.player.effects.values
            .sortedBy { effect ->
                effect.type.name
            }
            .forEach { effect ->
                val drawableName = when (effect.type) {
                    BattleEffectType.STRENGTHEN ->
                        UiSkinNames.Effect.STRENGTHEN

                    BattleEffectType.ARMORED ->
                        UiSkinNames.Effect.ARMORED

                    BattleEffectType.FRAGILE ->
                        UiSkinNames.Effect.FRAGILE

                    BattleEffectType.WEAKNESS ->
                        UiSkinNames.Effect.WEAKNESS

                    BattleEffectType.FLAME ->
                        UiSkinNames.Effect.FLAME

                    BattleEffectType.STUN ->
                        UiSkinNames.Effect.STUN
                }

                val icon = Image(
                    game.uiFactory.skin.getDrawable(
                        drawableName
                    )
                ).apply {
                    touchable =
                        com.badlogic.gdx.scenes.scene2d
                            .Touchable.disabled
                }

                val amount = Label(
                    "x${effect.amount}",
                    game.uiFactory.skin,
                    UiSkinNames.LabelStyle.DEFAULT
                ).apply {
                    setFontScale(1.05f)
                    setAlignment(
                        com.badlogic.gdx.utils.Align.left
                    )

                    touchable =
                        com.badlogic.gdx.scenes.scene2d
                            .Touchable.disabled
                }

                val effectGroup = Table().apply {
                    touchable =
                        com.badlogic.gdx.scenes.scene2d
                            .Touchable.disabled

                    add(icon)
                        .size(34f)

                    add(amount)
                        .minWidth(42f)
                        .left()
                        .padLeft(5f)
                }

                playerEffectsTable.add(effectGroup)
                    .height(38f)
                    .padRight(16f)
            }

        playerEffectsTable.invalidateHierarchy()
    }

    private fun canTalkToProloguePixie(): Boolean {
        val state = activeState()

        return state.location ==
            GameState.LOCATION_PROLOGUE &&
            !state.prologueCompleted &&
            state.prologueStepId ==
            "talk_to_pixie_before_boss"
    }

    private fun refreshInteractionButton() {
        if (!::interactButton.isInitialized) {
            return
        }

        if (isBattleActive()) {
            interactButton.isVisible = false
            interactButton.isDisabled = true
            return
        }

        interactButton.isVisible = true

        val block =
            world.adjacentSpecialBlock(
                point = playerPosition,
                facing = playerFacing
            )

        val interactable = when {
            block == null ->
                false

            block.id == "prologue_pixie" ->
                canTalkToProloguePixie()

            else ->
                true
        }

        interactButton.isDisabled =
            !interactable
    }

    private fun refreshMovementButtons() {
        if (movementButtons.isEmpty()) {
            return
        }

        val disabled = when {
            isBattleInputBlocked() ->
                true

            isBattleActive() -> {
                battleController.phase !=
                    BattlePhase.PLAYER_TURN ||
                    battleController.player
                        .isStunned ||
                    (
                        encounterRestriction.active &&
                            !encounterRestriction
                                .movementAllowed &&
                            encounterRestriction
                                .allowedAbilityIds
                                .isNotEmpty()
                        )
            }

            else -> false
        }

        movementButtons.forEach { button ->
            val finalDisabled =
                if (
                    encounterRestriction.active &&
                    encounterRestriction
                        .movementAllowed &&
                    isBattleActive() &&
                    battleController.phase ==
                    BattlePhase.PLAYER_TURN
                ) {
                    false
                } else {
                    disabled
                }

            button.isDisabled =
                finalDisabled

            button.touchable =
                if (finalDisabled) {
                    com.badlogic.gdx.scenes.scene2d
                        .Touchable.disabled
                } else {
                    com.badlogic.gdx.scenes.scene2d
                        .Touchable.enabled
                }
        }
    }

    private fun refreshEndRunButton() {
        if (!::endRunButton.isInitialized) {
            return
        }

        val state = activeState()

        val available =
            state.runActive &&
                state.location ==
                GameState.LOCATION_DUNGEON &&
                !isBattleActive()

        endRunButton.isVisible = available
        endRunButton.isDisabled = !available
    }

    private fun safeVisualDelay(
        delay: Float
    ): Float {
        return if (delay.isFinite()) {
            delay.coerceIn(0f, 2.5f)
        } else {
            0f
        }
    }

    private fun queueBattleVisual(
        delay: Float,
        action: () -> Unit
    ) {
        battleVisualQueue.addLast(
            BattleVisualAction(
                delay = safeVisualDelay(delay),
                action = action
            )
        )
    }

    private fun queueBattleVisualFirst(
        delay: Float,
        action: () -> Unit
    ) {
        battleVisualQueue.addFirst(
            BattleVisualAction(
                delay = safeVisualDelay(delay),
                action = action
            )
        )
    }

    private fun updateBattleVisualQueue(
        delta: Float
    ) {
        val safeDelta =
            if (delta.isFinite()) {
                delta.coerceIn(0f, 0.25f)
            } else {
                0f
            }
        if (enemyPresentationActive) {
            enemyPresentationElapsed +=
                safeDelta

            if (
                enemyPresentationElapsed >=
                MAX_ENEMY_PRESENTATION_TIME
            ) {
                Gdx.app.error(
                    "BattlePresentation",
                    "Enemy presentation exceeded its maximum time."
                )

                flushBattleVisualQueue()
                finishEnemyPresentation()
            }
        }
        if (
            battleVisualQueue.isNotEmpty() ||
            currentBattleVisualDelay > 0f
        ) {
            battleVisualQueueLifetime +=
                safeDelta
        } else {
            battleVisualQueueLifetime = 0f
        }

        if (
            battleVisualQueueLifetime >=
            MAX_VISUAL_QUEUE_LIFETIME
        ) {
            Gdx.app.error(
                "BattleVisual",
                "Visual queue exceeded its lifetime."
            )

            flushBattleVisualQueue()
            return
        }

        if (
            !currentBattleVisualDelay.isFinite()
        ) {
            currentBattleVisualDelay = 0f
        }

        if (currentBattleVisualDelay > 0f) {
            currentBattleVisualDelay =
                (
                    currentBattleVisualDelay -
                        safeDelta
                    ).coerceAtLeast(0f)

            return
        }

        var actionsProcessed = 0

        while (
            currentBattleVisualDelay <= 0f &&
            battleVisualQueue.isNotEmpty() &&
            actionsProcessed < 32
        ) {
            val next =
                battleVisualQueue.pollFirst()
                    ?: break

            try {
                next.action()
            } catch (error: Throwable) {
                Gdx.app.error(
                    "BattleVisual",
                    "Battle visual action failed.",
                    error
                )
            }

            currentBattleVisualDelay =
                safeVisualDelay(next.delay)

            actionsProcessed++
        }

        if (
            battleVisualQueue.isEmpty() &&
            currentBattleVisualDelay <= 0f
        ) {
            onBattleVisualQueueFinished()
        }
    }

    private fun flushBattleVisualQueue() {
        var processed = 0

        while (
            battleVisualQueue.isNotEmpty() &&
            processed < 128
        ) {
            val action =
                battleVisualQueue.pollFirst()
                    ?: break

            runCatching {
                action.action()
            }.onFailure { error ->
                Gdx.app.error(
                    "BattleVisual",
                    "Flushed visual action failed.",
                    error
                )
            }

            processed++
        }

        battleVisualQueue.clear()
        currentBattleVisualDelay = 0f
        battleVisualQueueLifetime = 0f
        battleInputLockRemaining = 0f

        onBattleVisualQueueFinished()
    }

    private fun restorePrologueRuntimeState() {
        val state = activeState()

        if (
            state.location !=
            GameState.LOCATION_PROLOGUE ||
            state.prologueCompleted
        ) {
            return
        }

        activeScriptedBattleId =
            when (state.prologueStepId) {
                "first_player_attack",
                "second_player_attack",
                "third_player_attack",
                "first_soldier_defeated" ->
                    "tutorial_first_soldier"

                "group_defeated" ->
                    "tutorial_group"

                "prologue_defeat" ->
                    "tutorial_boss"

                /*
                 * Exploration checkpoint: no battle is active.
                 */
                "talk_to_pixie_before_boss" ->
                    ""

                else ->
                    ""
            }

        when (state.prologueStepId) {
            "first_player_attack",
            "second_player_attack",
            "third_player_attack" -> {
                applyEncounterRestriction(
                    "ABILITY:sword_normal"
                )
            }

            "first_soldier_defeated" -> {
                applyEncounterRestriction(
                    "MOVE_AND_ABILITY:sword_normal"
                )
            }

            "group_defeated" -> {
                applyEncounterRestriction(
                    "ABILITY_ALL_ACTIVE:sword_heavy"
                )
            }

            "talk_to_pixie_before_boss",
            "prologue_defeat" -> {
                applyEncounterRestriction("ALL")
            }
        }

        refreshInteractionButton()
    }

    private fun onBattleVisualQueueFinished() {
        if (::worldRenderer.isInitialized) {
            worldRenderer.releaseHeldEnemyPositions()
            worldRenderer.releaseHeldPlayerPosition()
        }

        refreshMovementButtons()

        if (::battleHud.isInitialized) {
            battleHud.refresh()
        }
    }

    override fun onPlayerForcedMoved(
        from: GridPoint,
        to: GridPoint
    ) {
        val staminaAfterMovement =
            battleController.player.stamina

        worldRenderer.holdPlayerVisualPosition(
            from
        )

        queueBattleVisual(
            delay =
                FORCED_PLAYER_MOVE_DURATION
        ) {
            presentedPlayerStamina =
                staminaAfterMovement

            worldRenderer.animatePlayerMovement(
                from = from,
                to = to,
                duration =
                    FORCED_PLAYER_MOVE_DURATION
            )

            refreshStateLabels()
        }

        playerPosition = to

        ensurePlayerSpriteVisible()
    }

    override fun onPlayerForcedMovementCollision(
        result: ForcedMovementResult
    ) {
        Gdx.app.log(
            "Battle",
            buildString {
                append("Player forced movement:")

                if (result.lackedStamina) {
                    append(" no Stamina")
                }

                if (result.collided) {
                    append(" collision")
                }

                append("; damage=")
                append(result.damagePercent)
                append("%")
            }
        )
    }

    private fun lockBattleInput(
        duration: Float
    ) {
        val safeDuration =
            if (duration.isFinite()) {
                duration.coerceIn(
                    0f,
                    MAX_BATTLE_INPUT_LOCK
                )
            } else {
                0f
            }

        battleInputLockRemaining =
            maxOf(
                battleInputLockRemaining,
                safeDuration
            )

        refreshMovementButtons()
    }

    private fun resetBattleVisualState() {
        activeReaimSequence = null
        battleVisualQueue.clear()

        currentBattleVisualDelay = 0f
        battleVisualQueueLifetime = 0f
        battleInputLockRemaining = 0f

        enemyPresentationActive = false
        enemyPresentationElapsed = 0f

        battleParticles.clear()

        if (::worldRenderer.isInitialized) {
            worldRenderer.releaseHeldEnemyPositions()
        }
    }


    private fun playBattleBgm() {
        game.audio.playBgm(
            AssetPaths.Audio.Bgm.BATTLE
        )
    }

    private fun refreshLocationBgm() {
        val state = activeState()
        if (isBattleActive() && state.location != GameState.LOCATION_ENDING) {
            playBattleBgm()
            return
        }

        val path = when (
            activeState().location
        ) {
            GameState.LOCATION_ENDING ->
                AssetPaths.Audio.Bgm.BOSS

            GameState.LOCATION_PROLOGUE ->
                AssetPaths.Audio.Bgm.PROLOGUE

            GameState.LOCATION_HALL ->
                AssetPaths.Audio.Bgm.HALL

            GameState.LOCATION_DUNGEON ->
                AssetPaths.Audio.Bgm.DUNGEON

            else ->
                AssetPaths.Audio.Bgm.TITLE
        }

        game.audio.playBgm(path)
    }

    private fun autosave() {
        prepareStateForSave()

        game.saveCurrentGame(
            onSuccess = {
                Gdx.app.log(
                    "Gameplay",
                    "Autosave completed."
                )
            },
            onFailure = { error ->
                Gdx.app.error(
                    "Gameplay",
                    "Autosave failed.",
                    error
                )
            }
        )
    }

    private fun applyEncounterRestriction(
        value: String
    ) {
        val normalized =
            value.trim()

        when {
            normalized.equals(
                "ALL",
                ignoreCase = true
            ) -> {
                encounterRestriction.clear()
            }

            normalized.startsWith(
                "ABILITY_ALL_ACTIVE:",
                ignoreCase = true
            ) -> {
                val abilityId =
                    normalized
                        .substringAfter(':')
                        .trim()
                        .lowercase()

                encounterRestriction.active = true
                encounterRestriction.movementAllowed = false
                encounterRestriction.endTurnAllowed = false
                encounterRestriction.requireAllActiveEnemies = true
                encounterRestriction.maximumSuccessfulMoves = 0
                encounterRestriction.successfulMovesUsed = 0
                encounterRestriction.movementTargetRuntimeId = ""
                encounterRestriction.reservedStamina =
                    abilityStaminaCost(abilityId)
                encounterRestriction
                    .allowedAbilityIds
                    .clear()

                if (abilityId.isNotBlank()) {
                    encounterRestriction
                        .allowedAbilityIds +=
                        abilityId
                }
            }

            normalized.startsWith(
                "ABILITY:",
                ignoreCase = true
            ) -> {
                val abilityId =
                    normalized
                        .substringAfter(':')
                        .trim()
                        .lowercase()
                encounterRestriction.maximumSuccessfulMoves = 0
                encounterRestriction.successfulMovesUsed = 0
                encounterRestriction.movementTargetRuntimeId = ""
                encounterRestriction.reservedStamina =
                    abilityStaminaCost(abilityId)
                encounterRestriction.active = true
                encounterRestriction
                    .movementAllowed = false
                encounterRestriction
                    .endTurnAllowed = false

                encounterRestriction
                    .allowedAbilityIds
                    .clear()

                if (abilityId.isNotBlank()) {
                    encounterRestriction
                        .allowedAbilityIds +=
                        abilityId
                }
                encounterRestriction.requireAllActiveEnemies =
                    false
            }

            normalized.startsWith(
                "MOVE_AND_ABILITY:",
                ignoreCase = true
            ) -> {
                encounterRestriction.successfulMovesUsed =
                    activeState()
                        .prologueTutorialMovesUsed
                        .coerceIn(0, 2)
                val abilityId =
                    normalized
                        .substringAfter(':')
                        .trim()
                        .lowercase()

                encounterRestriction.active = true
                encounterRestriction.movementAllowed = true
                encounterRestriction.endTurnAllowed = false
                encounterRestriction.requireAllActiveEnemies = false
                encounterRestriction.maximumSuccessfulMoves = 1
                encounterRestriction.successfulMovesUsed = 0

                encounterRestriction.movementTargetRuntimeId =
                    encounterEnemyRuntimeId(
                        "tutorial_first_soldier"
                    )

                encounterRestriction.reservedStamina =
                    abilityStaminaCost(abilityId)

                encounterRestriction
                    .allowedAbilityIds
                    .clear()

                if (abilityId.isNotBlank()) {
                    encounterRestriction
                        .allowedAbilityIds +=
                        abilityId
                }
            }

            else -> {
                Gdx.app.error(
                    "Encounter",
                    "Unknown action restriction '$value'."
                )

                encounterRestriction.clear()
            }

        }

        refreshMovementButtons()

        if (::battleHud.isInitialized) {
            battleHud.refresh()
        }
    }

    private fun abilityStaminaCost(
        abilityId: String
    ): Int {
        return currentWeaponDefinitionOrNull()
            ?.abilities
            ?.firstOrNull {
                it.id.equals(
                    abilityId,
                    ignoreCase = true
                )
            }
            ?.staminaCost
            ?.coerceAtLeast(0)
            ?: 0
    }

    private fun updatePendingBattleResult(
        delta: Float
    ) {
        val result =
            pendingBattleResult ?: return

        battleResultDelay =
            (
                battleResultDelay -
                    delta.coerceIn(0f, 0.25f)
                ).coerceAtLeast(0f)

        if (
            battleResultDelay > 0f ||
            processingBattleResult
        ) {
            return
        }

        processingBattleResult = true

        val statistics = pendingBattleStatistics ?: BattleStatistics()

        pendingBattleResult = null
        pendingBattleStatistics = null

        resetBattleVisualState()

        battleHud.hideBattle()
        interactButton.isVisible = true

        when (result) {
            BattleResult.VICTORY -> {
                battleHud.hideBattle()
                handleBattleVictory()

                refreshInteractionButton()
                refreshMovementButtons()
                refreshEndRunButton()
                refreshLocationBgm()
            }

            BattleResult.PROLOGUE_DEFEAT -> {
                discardPendingBattleDrops()
                handlePrologueBattleDefeat()
            }

            BattleResult.PLAYER_DEFEATED -> {
                discardPendingBattleDrops()

                when {
                    activeState().location ==
                        GameState.LOCATION_ENDING -> {
                        handleEndingDefeat()
                    }

                    canRestartCurrentFloor() -> {
                        promptFloorRestart()
                    }

                    else -> {
                        handleRunDefeat()
                    }
                }
            }
        }

        processingBattleResult = false
    }

    private fun handleEndingDefeat() {
        discardPendingBattleDrops()


        returnPlayerToHall(
            clearTemporaryInventory = true
        )

        autosave()

        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Defeat",
            message =
                "Odin's trial has defeated you.\n\n" +
                    "The Pixie can return you to the battle " +
                    "whenever you are ready."
        )
    }

    override fun render(
        delta: Float
    ) {
        val safeDelta =
            if (delta.isFinite()) {
                delta.coerceIn(0f, 0.25f)
            } else {
                0f
            }

        battleParticles.update(safeDelta)
        updateBattleVisualQueue(safeDelta)
        updatePendingBattleResult(safeDelta)


        val previousInputLock =
            battleInputLockRemaining

        battleInputLockRemaining =
            (
                battleInputLockRemaining -
                    safeDelta
                ).coerceAtLeast(0f)

        if (
            previousInputLock > 0f &&
            battleInputLockRemaining <= 0f
        ) {
            refreshMovementButtons()
            battleHud.refresh()
        }

        repeatListeners.forEach {
            it.update(safeDelta)
        }

        accumulatedPlayTime += safeDelta
        stepSoundCooldown =
            (
                stepSoundCooldown -
                    safeDelta
                ).coerceAtLeast(0f)

        if (accumulatedPlayTime >= 1f) {
            val seconds =
                accumulatedPlayTime.toLong()

            accumulatedPlayTime -=
                seconds.toFloat()

            activeState().apply {
                playTimeSeconds += seconds

                if (runActive) {
                    runTimeSeconds += seconds
                }
            }
        }

        if (movementIdleTimer > 0f) {
            movementIdleTimer -= safeDelta

            if (movementIdleTimer <= 0f) {
                worldRenderer.showPlayerIdle()
            }
        }

        worldRenderer.update(safeDelta)
        refreshStateLabels()

        Gdx.gl.glClearColor(
            0.02f,
            0.025f,
            0.035f,
            1f
        )

        Gdx.gl.glClear(
            GL20.GL_COLOR_BUFFER_BIT
        )

        worldViewport.apply()

        worldRenderer.render(
            batch = worldBatch,
            camera = worldCamera,
            drawWorldEffects = { batch ->
                battleParticles.render(batch)
            }
        )

        targetOverlay.render(worldCamera)

        stage.viewport.apply()
        stage.act(safeDelta)
        stage.draw()
    }

    override fun resize(
        width: Int,
        height: Int
    ) {
        super.resize(width, height)

        worldViewport.update(
            width,
            height,
            false
        )

        if (::battleHud.isInitialized) {
            battleHud.setSize(
                stage.viewport.worldWidth,
                stage.viewport.worldHeight
            )
        }

        clampCamera()
        worldCamera.update()
    }

    override fun dispose() {
        repeatListeners.forEach {
            it.cancel()
        }

        battleParticles.clear()
        targetOverlay.dispose()

        if (::worldRenderer.isInitialized) {
            worldRenderer.dispose()
        }

        worldBatch.dispose()

        super.dispose()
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

    fun beginInventoryPotionUse(
        potionId: String
    ) {
        if (!isBattleActive()) {
            return
        }

        game.switchScreen(this)

        selectPotion(potionId)
    }

    fun dropPotion(
        potionId: String
    ): InventoryOperationResult {
        if (!PotionService.isPotion(potionId)) {
            return InventoryOperationResult.INVALID_ITEM
        }

        val result =
            InventoryService.removeRunItem(
                state = activeState(),
                itemId = potionId,
                amount = 1
            )

        if (
            result ==
            InventoryOperationResult.SUCCESS
        ) {
            if (isBattleActive()) {
                prepareStateForSave()
            }

            autosave()
        }

        return result
    }

    fun inventoryState(): GameState {
        return activeState()
    }

    fun saveInventoryChanges() {
        autosave()
    }

    private fun isPauseButtonAt(
        stageX: Float,
        stageY: Float
    ): Boolean {
        if (
            !::pauseButton.isInitialized ||
            !pauseButton.isVisible ||
            pauseButton.stage == null
        ) {
            return false
        }

        val local =
            pauseButton.stageToLocalCoordinates(
                Vector2(stageX, stageY)
            )

        return local.x in 0f..pauseButton.width &&
            local.y in 0f..pauseButton.height
    }

    private fun openHallGuidePixieDialog(
        conversationId: String,
        onClosed: () -> Unit = {}
    ) {
        val block =
            world.specialBlocks
                .firstOrNull {
                    it.active &&
                        it.id ==
                        "hall_guide_pixie"
                } ?: return

        activeDialogNpcBlock = block

        activeDialog = DialogOverlay(
            game = game,
            hostStage = stage,
            ownerId =
                "hall_guide_pixie",
            conversationId =
                conversationId,
            host = this,
            allowInputAt = { stageX, stageY ->

                isPauseButtonAt(
                    stageX,
                    stageY
                )
            },
            onClosed = {
                activeDialog = null
                activeDialogNpcBlock = null

                refreshInteractionButton()

                onClosed()
            }
        )

        activeDialog?.show()
    }

    private fun beginHallPixieGuidanceIfNeeded() {
        val state = activeState()

        if (
            state.location !=
            GameState.LOCATION_HALL ||
            QuestService.flagValue(
                state,
                "hall_pixie_guidance_complete"
            ).equals(
                "true",
                ignoreCase = true
            ) ||
            QuestService.flagValue(
                state,
                "hall_pixie_intro_shown"
            ).equals(
                "true",
                ignoreCase = true
            )
        ) {
            return
        }

        Gdx.app.postRunnable {
            if (
                game.screen === this &&
                activeDialog?.isShowing() !=
                true
            ) {
                openHallGuidePixieDialog(
                    "take_odins_quest"
                )
            }
        }
    }

    private fun openNpcDialog(
        npcBlock: SpecialBlock
    ) {
        val openedOwnerId =
            npcBlock.id
        if (
            activeDialog?.isShowing() == true
        ) {
            return
        }

        activeDialogNpcBlock =
            npcBlock

        activeDialog = DialogOverlay(
            game = game,
            hostStage = stage,
            ownerId = npcBlock.id,
            host = this,
            allowInputAt = { stageX, stageY ->

                isPauseButtonAt(
                    stageX,
                    stageY
                )
            },
            onClosed = {
                activeDialog = null
                activeDialogNpcBlock = null

                refreshInteractionButton()
                refreshQuestMarkers()
                if (
                    openedOwnerId == "odin" &&
                    QuestService.stateOf(
                        activeState(),
                        "main_quest_1"
                    ) == QuestStates.ONGOING &&
                    !QuestService.flagValue(
                        activeState(),
                        "hall_pixie_guidance_complete"
                    ).equals(
                        "true",
                        ignoreCase = true
                    )
                ) {
                    Gdx.app.postRunnable {
                        openHallGuidePixieDialog(
                            "enter_dungeon"
                        )
                    }
                }
            }
        )

        activeDialog?.show()
    }

    private fun refreshQuestMarkers() {
        if (!::worldRenderer.isInitialized) {
            return
        }
        val scriptedNpcIds =
            if (
                canTalkToProloguePixie()
            ) {
                setOf(
                    "prologue:npc:prologue_pixie"
                )
            } else {
                emptySet()
            }

        worldRenderer
            .setScriptedInteractionNpcIds(
                scriptedNpcIds
            )
        val state = activeState()
        val questDefinitions =
            game.data.quests.quests

        val readyToGrant =
            QuestService
                .npcIdsWithQuestsReadyToGrant(
                    state = state,
                    questDefinitions =
                        questDefinitions
                )

        val readyToComplete =
            QuestService
                .npcIdsWithQuestsReadyToComplete(
                    state = state,
                    questDefinitions =
                        questDefinitions
                )

        worldRenderer.setQuestMarkerNpcIds(
            readyToGrantNpcIds =
                readyToGrant,
            readyToCompleteNpcIds =
                readyToComplete
        )
    }

    private fun manhattanDistance(
        first: GridPoint,
        second: GridPoint
    ): Int {
        return kotlin.math.abs(
            first.x - second.x
        ) + kotlin.math.abs(
            first.y - second.y
        )
    }

    private fun tutorialMovementTarget():
        BattleEnemy? {

        val runtimeId =
            encounterRestriction
                .movementTargetRuntimeId

        if (
            runtimeId.isBlank() ||
            !::battleController.isInitialized
        ) {
            return null
        }

        return battleController
            .enemyByRuntimeId(runtimeId)
            ?.takeUnless {
                it.isDefeated
            }
    }

    private fun isAllowedTutorialMovement(
        direction: Direction
    ): Boolean {
        if (!encounterRestriction.active) {
            return true
        }

        if (
            !encounterRestriction
                .canAttemptMovement()
        ) {
            return false
        }

        val destination =
            playerPosition.moved(direction)

        val movementCost =
            world.movementStaminaCost(
                destination
            )

        if (
            movementCost == Int.MAX_VALUE ||
            battleController.player.stamina -
            movementCost <
            encounterRestriction.reservedStamina
        ) {
            /*
             * Always preserve enough Stamina for the required attack.
             */
            return false
        }

        val target =
            tutorialMovementTarget()
                ?: return true

        val currentDistance =
            manhattanDistance(
                playerPosition,
                target.position
            )

        val destinationDistance =
            manhattanDistance(
                destination,
                target.position
            )

        return destinationDistance <
            currentDistance
    }

    fun questGameState(): GameState {
        return activeState()
    }

    fun refreshQuestProgress() {
        QuestService.updateAllFulfillment(
            activeState()
        )

        refreshQuestMarkers()
    }

    fun returnFromQuestScreen() {
        game.switchScreen(this)
    }

    private fun currentBowChargeMultiplier():
        Int {

        return SkillService
            .bowChargeMultiplierPercent(
                state = activeState(),
                catalog = game.data.skills
            )
    }

    fun skillGameState(): GameState {
        return activeState()
    }

    fun purchaseSkill(
        skillId: String
    ): SkillPurchaseResult {
        val state = activeState()

        val oldMaxHealth =
            state.playerMaxHealth

        val oldMaxStamina =
            state.playerMaxStamina

        val result =
            SkillService.purchase(
                state = state,
                catalog = game.data.skills,
                skillId = skillId,
                inBattle = isBattleActive()
            )

        if (
            result !=
            SkillPurchaseResult.SUCCESS
        ) {
            return result
        }

        val newMaxHealth =
            SkillService.calculatedPlayerMaxHealth(
                state,
                game.data.skills
            )

        val newMaxStamina =
            SkillService.calculatedPlayerMaxStamina(
                state,
                game.data.skills
            )

        val healthIncrease =
            (
                newMaxHealth -
                    oldMaxHealth
                ).coerceAtLeast(0)

        val staminaIncrease =
            (
                newMaxStamina -
                    oldMaxStamina
                ).coerceAtLeast(0)

        state.playerMaxHealth = newMaxHealth

        state.playerHealth =
            (
                state.playerHealth +
                    healthIncrease
                ).coerceIn(
                    0,
                    newMaxHealth
                )

        state.playerMaxStamina = newMaxStamina

        state.playerStamina =
            (
                state.playerStamina +
                    staminaIncrease
                ).coerceIn(
                    0,
                    newMaxStamina
                )

        refreshStateLabels()
        refreshEquippedWeaponPresentation()
        autosave()

        return result
    }

    fun returnFromSkillTree() {
        game.switchScreen(this)
    }

    private fun preparePlayerForHall() {
        val state = activeState()

        /*
         * Recalculate permanent maximums from Strong Body and
         * Durability Training, then restore both resources fully.
         */
        SkillService.applyStartingStats(
            state = state,
            catalog = game.data.skills,
            restoreFully = true
        )

        state.playerHealth =
            state.playerMaxHealth

        state.playerStamina =
            state.playerMaxStamina

        state.playerGridX = -1
        state.playerGridY = -1
        state.playerFacing =
            Direction.UP.name

        state.savedDuringBattle = false
        state.savedBattleRound = 0

        /*
         * Old battle/floor state must not restore depleted values
         * after the Hall has been loaded.
         */
        state.currentFloorSnapshot = null
        state.currentBattleSnapshot = null

        pendingBattleResult = null
        pendingBattleStatistics = null
        battleResultDelay = 0f
        processingBattleResult = false

        resetBattleVisualState()
        activeReaimSequence = null
        activeScriptedBattleId = ""

        /*
         * Keep the presentation summary synchronized until the new
         * Hall BattleController is constructed.
         */
        presentedPlayerHealth =
            state.playerHealth

        presentedPlayerStamina =
            state.playerStamina

        playerStatusPresentationActive = false
    }

    override fun onAbilityAimStarted(
        ability: WeaponAbilityDefinition,
        stageX: Float,
        stageY: Float
    ) {
        if (
            isBattleInputBlocked() ||
            !isBattleActive() ||
            battleController.phase !=
            BattlePhase.PLAYER_TURN || currentWeaponOrNull() == null
        ) {
            return
        }
        val sequenceId =
            sequenceAbilityId()

        if (
            sequenceId != null &&
            sequenceId != ability.id
        ) {
            return
        }
        cancelTargetingUi()

        selectedAbility = ability
        abilityDragActive = true

        abilityAimStartStage.set(
            stageX,
            stageY
        )

        currentAbilityAimStage.set(
            stageX,
            stageY
        )

        aimedDirection = playerFacing
        aimedTarget = null

        when {
            ability.rangeType.equals(
                "ENHANCEMENT",
                ignoreCase = true
            ) -> {
                targetOverlay.clear()
            }

            ability.rangeType.equals(
                "MELEE",
                ignoreCase = true
            ) -> {
                previewMeleeAbility(
                    ability,
                    aimedDirection
                )
            }

            ability.rangeType.equals(
                "RANGED",
                ignoreCase = true
            ) -> {
                aimedTarget =
                    playerPosition

                previewRangedAbility(
                    ability = ability,
                    target = aimedTarget
                )
            }
        }

        battleHud.setTargeting(true)
    }

    private fun transitionPrologueToHall() {
        val state = activeState()

        if (
            state.prologueCompleted &&
            state.location ==
            GameState.LOCATION_HALL
        ) {
            preparePlayerForHall()
            return
        }

        state.prologueCompleted = true
        state.prologueStepId = ""

        state.completedPrologueActionIds
            .clear()

        state.runActive = false

        encounterRestriction.clear()
        mergeTutorialActive = false

        returnPlayerToHall(
            clearTemporaryInventory = true
        )

        autosave()
        beginHallPixieGuidanceIfNeeded()
    }

    override fun onAbilityAimDragged(
        ability: WeaponAbilityDefinition,
        stageX: Float,
        stageY: Float
    ) {
        if (
            !abilityDragActive ||
            selectedAbility?.id != ability.id
        ) {
            return
        }

        currentAbilityAimStage.set(
            stageX,
            stageY
        )

        when {
            ability.rangeType.equals(
                "MELEE",
                ignoreCase = true
            ) -> {
                aimedDirection =
                    directionFromDrag(
                        start =
                            abilityAimStartStage,
                        current =
                            currentAbilityAimStage,
                        fallback =
                            playerFacing
                    )

                facePlayerForAbility(
                    aimedDirection
                )

                previewMeleeAbility(
                    ability,
                    aimedDirection
                )
            }

            ability.rangeType.equals(
                "RANGED",
                ignoreCase = true
            ) -> {
                aimedTarget =
                    rangedTargetFromDrag(
                        startStage =
                            abilityAimStartStage,
                        currentStage =
                            currentAbilityAimStage
                    )

                previewRangedAbility(
                    ability,
                    aimedTarget
                )
            }
        }
    }

    override fun onAbilityAimReleased(
        ability: WeaponAbilityDefinition,
        stageX: Float,
        stageY: Float
    ) {
        if (
            !abilityDragActive ||
            selectedAbility?.id != ability.id
        ) {
            cancelTargeting()
            return
        }

        abilityDragActive = false

        when {
            ability.rangeType.equals(
                "ENHANCEMENT",
                ignoreCase = true
            ) -> {
                useSelectedAbility(
                    playerPosition
                )
            }

            ability.rangeType.equals(
                "MELEE",
                ignoreCase = true
            ) -> {
                aimedDirection =
                    directionFromDrag(
                        start =
                            abilityAimStartStage,
                        current =
                            Vector2(stageX, stageY),
                        fallback =
                            playerFacing
                    )

                facePlayerForAbility(
                    aimedDirection
                )

                val affected =
                    currentMeleePreviewCells(
                        ability,
                        aimedDirection
                    )

                val confirmationTile =
                    affected.firstOrNull()
                        ?: playerPosition

                useSelectedAbility(
                    confirmationTile
                )
            }

            ability.rangeType.equals(
                "RANGED",
                ignoreCase = true
            ) -> {
                val releaseStage = Vector2(
                    stageX,
                    stageY
                )

                val target = rangedTargetFromDrag(
                    startStage = abilityAimStartStage,
                    currentStage = releaseStage
                )

                val validTarget =
                    world.isInside(target) &&
                        AbilityGeometry.isWithinRangedRadius(
                            origin = playerPosition,
                            target = target,
                            radius = ability.rangeRadius
                        )

                if (!validTarget) {
                    clearAbilityAimPreview()
                    return
                }

                useSelectedAbility(target)
            }

            else -> {
                cancelTargeting()
            }
        }
    }

    override fun onEnemyStaminaChanged(
        enemy: BattleEnemy,
        remainingStamina: Int
    ) {
        queueBattleVisual(
            delay = 0f
        ) {
            worldRenderer
                .setPresentedEnemyStamina(
                    enemy = enemy,
                    stamina =
                        remainingStamina
                )
        }
    }

    override fun onAbilityAimCancelled(
        ability: WeaponAbilityDefinition
    ) {
        if (
            selectedAbility?.id == ability.id ||
            abilityDragActive
        ) {
            clearAbilityAimPreview()
        } else {
            targetOverlay.clear()

            if (::battleHud.isInitialized) {
                battleHud.setTargeting(false)
            }
        }
    }


    private fun directionFromDrag(
        start: Vector2,
        current: Vector2,
        fallback: Direction
    ): Direction {
        val deltaX =
            current.x - start.x

        val deltaY =
            current.y - start.y

        if (
            kotlin.math.abs(deltaX) <
            ABILITY_DRAG_THRESHOLD &&
            kotlin.math.abs(deltaY) <
            ABILITY_DRAG_THRESHOLD
        ) {
            return fallback
        }

        return if (
            kotlin.math.abs(deltaX) >=
            kotlin.math.abs(deltaY)
        ) {
            if (deltaX >= 0f) {
                Direction.RIGHT
            } else {
                Direction.LEFT
            }
        } else {
            if (deltaY >= 0f) {
                Direction.UP
            } else {
                Direction.DOWN
            }
        }
    }

    private fun returnPlayerToHall(
        clearTemporaryInventory: Boolean = true
    ) {
        val state = activeState()

        if (clearTemporaryInventory) {
            clearTemporaryLoadoutForHall()
        }

        state.location =
            GameState.LOCATION_HALL

        state.currentFloor = 0
        state.currentBiome = ""

        preparePlayerForHall()

        rebuildCurrentWorld()
        synchronizePresentedPlayerStatus()

        refreshStateLabels()
        refreshInteractionButton()
        refreshMovementButtons()
        refreshEndRunButton()
        refreshQuestMarkers()
        refreshLocationBgm()
    }

    private fun facePlayerForAbility(
        direction: Direction
    ) {
        playerFacing = direction

        if (
            ::battleController.isInitialized
        ) {
            battleController.updatePlayerPosition(
                position = playerPosition,
                facing = direction
            )

            syncFromBattleController()

        } else {
            savePlayerPosition()
            syncRenderer()
        }
    }

    private fun currentMeleePreviewCells(
        ability: WeaponAbilityDefinition,
        direction: Direction
    ): Set<GridPoint> {
        val projectedOrigin =
            projectedPlayerAbilityOrigin(
                ability = ability,
                direction = direction
            )

        return AbilityGeometry
            .meleeAffectedCells(
                pattern =
                    ability.rangePattern,
                origin =
                    projectedOrigin,
                facing = direction
            )
    }

    private fun previewMeleeAbility(
        ability: WeaponAbilityDefinition,
        direction: Direction
    ) {
        targetOverlay.cells =
            currentMeleePreviewCells(
                ability,
                direction
            )

        targetOverlay.isVisible = true
    }

    private fun openMergeTutorial() {
        mergeTutorialActive = true

        game.switchScreen(
            InventoryScreen(
                game = game,
                gameplayScreen = this,
                initialTab =
                    InventoryTab.MERGE,
                mergeOnlyMode = true
            )
        )
    }

    private fun previewRangedAbility(
        ability: WeaponAbilityDefinition,
        target: GridPoint?
    ) {
        val validTarget =
            target != null &&
                world.isInside(target) &&
                AbilityGeometry.isWithinRangedRadius(
                    origin = playerPosition,
                    target = target,
                    radius = ability.rangeRadius
                )

        if (!validTarget) {
            targetOverlay.clear()
            return
        }

        targetOverlay.cells =
            AbilityGeometry.rangedAffectedCells(
                pattern = ability.rangePattern,
                target = target
            ).filter { cell ->
                world.isInside(cell)
            }.toSet()

        targetOverlay.isVisible = true
    }

    private fun rangedTargetFromDrag(
        startStage: Vector2,
        currentStage: Vector2
    ): GridPoint {
        val stageWidth =
            stage.viewport.worldWidth
                .coerceAtLeast(1f)

        val stageHeight =
            stage.viewport.worldHeight
                .coerceAtLeast(1f)

        val stageDeltaX =
            applyAimDeadZone(
                currentStage.x -
                    startStage.x
            )

        val stageDeltaY =
            applyAimDeadZone(
                currentStage.y -
                    startStage.y
            )
        val worldDeltaX =
            stageDeltaX * (worldViewport.worldWidth / stageWidth) * worldCamera.zoom * RANGED_AIM_SENSITIVITY

        val worldDeltaY =
            stageDeltaY * (worldViewport.worldHeight / stageHeight) * worldCamera.zoom * RANGED_AIM_SENSITIVITY
        val playerCenterX = (playerPosition.x + 0.5f) * WorldRenderer.TILE_SIZE

        val playerCenterY = (playerPosition.y + 0.5f) * WorldRenderer.TILE_SIZE

        val targetWorldX = playerCenterX + worldDeltaX

        val targetWorldY = playerCenterY + worldDeltaY

        return GridPoint(
            x = kotlin.math.floor(targetWorldX / WorldRenderer.TILE_SIZE).toInt(),
            y = kotlin.math.floor(targetWorldY / WorldRenderer.TILE_SIZE).toInt()
        )
    }

    private fun applyAimDeadZone(
        value: Float
    ): Float {
        return if (kotlin.math.abs(value) < RANGED_AIM_DEAD_ZONE) {
            0f
        } else {
            value
        }
    }

    private fun beginEnemyPresentation() {
        enemyPresentationActive = true
        enemyPresentationElapsed = 0f

        playerStatusPresentationActive = true

        presentedPlayerHealth = battleController.player.health

        presentedPlayerStamina = battleController.player.stamina

        worldRenderer.synchronizeAllPresentedBattleStatus()

        refreshMovementButtons()
        refreshStateLabels()

        if (::battleHud.isInitialized) {
            battleHud.refresh()
        }
    }

    private fun finishEnemyPresentation() {
        enemyPresentationActive = false
        enemyPresentationElapsed = 0f

        playerStatusPresentationActive = false

        synchronizePresentedPlayerStatus()

        worldRenderer
            .synchronizeAllPresentedBattleStatus()

        refreshMovementButtons()
        refreshStateLabels()

        if (::battleHud.isInitialized) {
            battleHud.refresh()
        }
    }

    private fun restartCurrentFloor() {
        val state = activeState()

        if (!canRestartCurrentFloor()) {
            handleRunDefeat()
            return
        }

        state.floorRestartUsedThisRun = true

        discardPendingBattleDrops()

        state.currentFloorSnapshot = null
        state.currentBattleSnapshot = null

        state.savedDuringBattle = false
        state.savedBattleRound = 0

        state.playerGridX = -1
        state.playerGridY = -1
        state.playerFacing = Direction.UP.name

        SkillService.applyStartingStats(
            state = state,
            catalog = game.data.skills,
            restoreFully = true
        )

        resetBattleVisualState()
        activeReaimSequence = null
        activeScriptedBattleId = ""

        /*
         * currentFloor, currentBiome, and mapSeed intentionally remain
         * unchanged, recreating the same floor layout.
         */
        rebuildCurrentWorld()

        autosave()

        Dialogs.message(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Floor Restarted",
            message =
                "Odin's Final Blessing restored you at the " +
                    "beginning of the current floor.\n\n" +
                    "It cannot be used again during this run."
        )
    }

    private fun promptFloorRestart() {
        Dialogs.confirm(
            stage = stage,
            skin = game.uiFactory.skin,
            title = "Restart Floor",
            message =
                "Odin's Final Blessing can restart this floor.\n\n" +
                    "This can be used only once during the run. " +
                    "Enemies, chests, and the portal on this floor " +
                    "will be reset.",
            confirmText = "Restart Floor",
            cancelText = "End Run",
            onConfirmed = {
                restartCurrentFloor()
            },
            onCancelled = {
                handleRunDefeat()
            }
        )
    }

    private fun isBattleInputBlocked():
        Boolean {

        return battleInputLockRemaining > 0f ||
            enemyPresentationActive
    }


    private fun totalExecutionsFor(
        ability: WeaponAbilityDefinition
    ): Int {
        val weaponType =
            currentWeaponOrNull()
                ?.type
                .orEmpty()

        return when {
            ability.id.equals(
                "sword_confrontation",
                ignoreCase = true
            ) -> {
                ability.repeatCount
                    .coerceAtLeast(3)
            }

            weaponType.equals(
                "lance",
                ignoreCase = true
            ) -> {
                1 +
                    lanceAdditionalRepeats()
            }

            else -> {
                ability.repeatCount
                    .coerceAtLeast(1)
            }
        }
    }

    private fun requiresStagedReaim(
        ability: WeaponAbilityDefinition
    ): Boolean {
        val weaponType =
            currentWeaponOrNull()
                ?.type
                .orEmpty()

        return ability.id.equals(
            "sword_confrontation",
            ignoreCase = true
        ) ||
            (
                weaponType.equals(
                    "lance",
                    ignoreCase = true
                ) &&
                    lanceAdditionalRepeats() > 0
                )
    }

    private fun clearAbilityAimPreview() {
        selectedAbility = null
        selectedPotionId = null

        targetingMode = false
        potionTargeting = false
        abilityDragActive = false

        aimedTarget = null
        aimedDirection = playerFacing

        targetOverlay.clear()

        if (::battleHud.isInitialized) {
            battleHud.setTargeting(false)
        }
    }

    private fun cancelTargetingUi() {
        clearAbilityAimPreview()
    }

    private fun cancelTargeting() {
        clearAbilityAimPreview()
        activeReaimSequence = null

        if (::battleHud.isInitialized) {
            battleHud.refresh()
        }
    }

    private fun randomBiome(): String {
        return listOf(
            "default",
            "rainy",
            "hot"
        ).random()
    }

    private fun roomCatalogForBiome(
        biome: String
    ): List<RoomDefinition> {
        return game.data.expanded
            .roomCatalogs[
            biome.lowercase()
        ]
            ?.rooms
            ?: error(
                "No room catalog exists for biome '$biome'."
            )
    }

    private fun logSnapshotDiagnostics(
        state: GameState
    ) {
        val floorSnapshot =
            state.currentFloorSnapshot

        val battleSnapshot =
            state.currentBattleSnapshot

        Gdx.app.log(
            "Snapshot",
            buildString {
                append("Prepared save snapshot: ")
                append("location=")
                append(state.location)

                append(", floor=")
                append(state.currentFloor)

                append(", seed=")
                append(state.mapSeed)

                append(", entities=")
                append(
                    floorSnapshot
                        ?.entities
                        ?.size
                        ?: 0
                )

                append(", blocks=")
                append(
                    floorSnapshot
                        ?.specialBlocks
                        ?.size
                        ?: 0
                )

                append(", battle=")
                append(
                    battleSnapshot != null
                )

                if (battleSnapshot != null) {
                    append(", phase=")
                    append(
                        battleSnapshot.phase
                    )

                    append(", round=")
                    append(
                        battleSnapshot.roundNumber
                    )

                    append(", order=")
                    append(
                        battleSnapshot
                            .battleOrderRuntimeIds
                            .size
                    )

                    append(", pending=")
                    append(
                        battleSnapshot
                            .pendingEnemyRuntimeIds
                            .size
                    )
                }
            }
        )
    }

    private fun clearCurrentRuntimeSnapshots() {
        val state = activeState()

        state.currentFloorSnapshot = null
        state.currentBattleSnapshot = null

        state.savedDuringBattle = false
        state.savedBattleRound = 0
    }

    private fun perkDamageMultiplier(
        ability: WeaponAbilityDefinition
    ): Int {
        return when {
            ability.rangeType.equals(
                "MELEE",
                ignoreCase = true
            ) ->
                PerkService.meleeDamageMultiplier(
                    activeState()
                )

            ability.rangeType.equals(
                "RANGED",
                ignoreCase = true
            ) ->
                PerkService.rangedDamageMultiplier(
                    activeState()
                )

            else -> 100
        }
    }

    private fun applySaehrimnirFeast():
        Int {

        val state = activeState()

        state.playerHealth =
            state.playerMaxHealth

        if (
            ::battleController.isInitialized
        ) {
            battleController.player.health =
                battleController.player.maxHealth
        }

        val availableSlots =
            (
                state.potionCapacity -
                    PotionService
                        .totalPotionCount(state)
                ).coerceAtLeast(0)

        val amountToGrant =
            minOf(
                3,
                availableSlots
            )

        var granted = 0

        repeat(amountToGrant) {
            val potionId =
                PotionService.potionIds
                    .random()

            val added =
                InventoryService.addRunItem(
                    state = state,
                    itemId = potionId,
                    amount = 1
                )

            if (
                added ==
                InventoryOperationResult.SUCCESS
            ) {
                granted++
            }
        }

        activeDialogNpcBlock
            ?.takeIf {
                it.id == "saehrimnir"
            }
            ?.active = false

        synchronizePresentedPlayerStatus()
        refreshStateLabels()
        refreshInteractionButton()

        autosave()

        return granted
    }

    private fun openWeaponDestroyer(
        onClosed: () -> Unit
    ) {
        WeaponDestroyerDialog(
            hostStage = stage,
            skin = game.uiFactory.skin,
            state = activeState(),
            inBattle = isBattleActive(),
            onWeaponDevoured = { outcome ->
                activeDialogNpcBlock
                    ?.takeIf {
                        it.id ==
                            "weapon_destroyer_9000"
                    }
                    ?.active = false
                refreshEquippedWeaponPresentation()
                refreshInteractionButton()
                autosave()
            },
            onClosed = onClosed
        )
    }

    private fun biomeFromSeed(
        seed: Long
    ): String {
        val biomes = listOf(
            "default",
            "rainy",
            "hot"
        )

        val index =
            ((seed xor (seed ushr 32)) and
                Long.MAX_VALUE)
                .rem(biomes.size.toLong())
                .toInt()

        return biomes[index]
    }

    override fun onEnemySummoned(
        summoner: BattleEnemy,
        summoned: BattleEnemy
    ) {
        battleActionLog.add(
            "${summoner.name} summoned " +
                "${summoned.name}."
        )

        queueBattleVisual(
            delay = SUMMON_PRESENTATION_TIME
        ) {
            worldRenderer.addEnemyVisual(
                summoned
            )

            battleHud.refresh()
        }
    }

    override fun onEnemyHealed(
        enemy: BattleEnemy,
        amount: Int,
        remainingHealth: Int
    ) {
        battleActionLog.add(
            "${enemy.name} restored $amount Health."
        )

        queueBattleVisual(
            delay = 0.16f
        ) {
            worldRenderer
                .setPresentedEnemyHealth(
                    enemy,
                    remainingHealth
                )
        }
    }

    private fun canRestartCurrentFloor():
        Boolean {

        val state = activeState()

        return state.location ==
            GameState.LOCATION_DUNGEON &&
            state.runActive &&
            state.floorRestartUnlocked &&
            !state.floorRestartUsedThisRun
    }

    override fun onEnemyEffectsChanged(
        enemy: BattleEnemy
    ) {
        queueBattleVisual(
            delay = 0f
        ) {
            battleHud.refresh()
        }
    }

    private fun isPrologueTutorialBattle():
        Boolean {

        return activeState().location ==
            GameState.LOCATION_PROLOGUE &&
            activeScriptedBattleId
                .isNotBlank()
    }

    private fun applyHallEndingActors() {
        val state = activeState()

        if (
            state.location !=
            GameState.LOCATION_HALL ||
            !StoryEndingService
                .shouldReplaceHallOdin(state)
        ) {
            return
        }

        val odinBlock =
            world.specialBlocks
                .firstOrNull {
                    it.type ==
                        SpecialBlockType.NPC &&
                        it.id == "odin"
                }

        val pixieRuntimeId =
            "hall:npc:ending_pixie"

        if (
            world.specialBlocks.any {
                it.runtimeId ==
                    pixieRuntimeId
            }
        ) {
            odinBlock?.active = false
            return
        }

        val position =
            odinBlock?.position
                ?: EncounterPlacementService
                    .findAvailablePosition(
                        world = world,
                        desired =
                            world.spawn.moved(
                                Direction.UP
                            )
                    )
                ?: return

        odinBlock?.active = false

        world.specialBlocks +=
            SpecialBlock(
                type = SpecialBlockType.NPC,
                position = position,
                id = "ending_pixie",
                active = true,
                runtimeId =
                    pixieRuntimeId
            )
    }

    private fun showEncounterDialog(
        ownerId: String,
        conversationId: String,
        onClosed: () -> Unit
    ) {
        if (
            activeEncounterDialog?.isShowing() ==
            true
        ) {
            return
        }

        activeEncounterDialog =
            DialogOverlay(
                game = game,
                hostStage = stage,
                ownerId = ownerId,
                conversationId =
                    conversationId,
                host = this,
                allowInputAt = { stageX, stageY ->

                    isPauseButtonAt(
                        stageX,
                        stageY
                    )
                },
                onClosed = {
                    activeEncounterDialog = null

                    refreshInteractionButton()

                    prologueDirector?.signal(
                        EncounterEvent(
                            type =
                                EncounterTriggerTypes
                                    .DIALOG_FINISHED,
                            id =
                                conversationId
                        )
                    )

                    onClosed()
                }
            )

        activeEncounterDialog?.show()
    }

    companion object {
        private const val TOP_BUTTON_SIZE =
            76f

        private const val MOVE_BUTTON_SIZE =
            90f

        private const val INTERACT_BUTTON_SIZE =
            112f

        private const val MIN_ZOOM =
            0.35f

        private const val MAX_ZOOM =
            2.25f

        private const val CAMERA_OVERSCROLL_X =
            330f

        private const val CAMERA_OVERSCROLL_Y =
            220f

        private const val MAX_BATTLE_INPUT_LOCK =
            0.85f

        private const val MAX_VISUAL_QUEUE_LIFETIME =
            4f
        private const val ABILITY_DRAG_THRESHOLD =
            12f
        private const val RANGED_AIM_SENSITIVITY =
            1.5f
        private const val RANGED_AIM_DEAD_ZONE =
            5f
        private const val MAX_ENEMY_PRESENTATION_TIME =
            8f
        private const val ENEMY_MOVE_DURATION =
            0.16f
        private const val FORCED_MOVE_DURATION =
            0.12f
        private const val ENEMY_ATTACK_DURATION =
            0.30f
        private const val FORCED_PLAYER_MOVE_DURATION =
            0.14f
        private const val PLAYER_HIT_PRESENTATION_TIME =
            0.18f
        private const val ENEMY_HIT_PRESENTATION_TIME =
            0.16f
        private const val BATTLE_RESULT_DELAY =
            0.55f
        private const val MOVEMENT_CONTROLS_LEFT_PADDING =
            110f
        private const val SUMMON_PRESENTATION_TIME =
            0.25f
    }
}
