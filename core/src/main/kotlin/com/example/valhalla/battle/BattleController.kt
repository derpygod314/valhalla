package com.example.valhalla.battle

import com.example.valhalla.data.GameState
import com.example.valhalla.data.definition.EnemyAbilityDefinition
import com.example.valhalla.data.definition.EntityDefinition
import com.example.valhalla.world.Direction
import com.example.valhalla.world.EntityTier
import com.example.valhalla.world.GeneratedWorld
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.WorldEntity
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random
import com.example.valhalla.data.definition.WeaponAbilityDefinition
import com.example.valhalla.data.definition.WeaponDefinition
import com.example.valhalla.data.definition.SkillCatalog
import com.example.valhalla.skill.SkillService
import com.example.valhalla.data.AbilityCooldownSnapshotState
import com.example.valhalla.data.BattleEnemySnapshotState
import com.example.valhalla.data.BattlePlayerSnapshotState
import com.example.valhalla.data.BattleSnapshotState
import com.example.valhalla.data.BattleStatisticsSnapshotState
import com.example.valhalla.world.TerrainType
import com.example.valhalla.data.definition.AbilityEffectDefinition
import com.example.valhalla.data.definition.SummonDefinition
import com.example.valhalla.perk.PerkService

interface BattleEvents {
    fun onPlayerEffectsChanged() = Unit
    fun onBattleStarted(

        enemies: List<BattleEnemy>
    ) = Unit

    fun onEnemyStaminaChanged(
        enemy: BattleEnemy,
        remainingStamina: Int
    ) = Unit

    fun onPlayerTurnStarted(
        player: BattlePlayer
    ) = Unit

    fun onPlayerHealed(
        amount: Int,
        remainingHealth: Int
    ) = Unit

    fun onEnemyMoved(
        enemy: BattleEnemy,
        from: GridPoint,
        to: GridPoint
    ) = Unit

    fun onEnemyUsedAbility(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ) = Unit

    fun onPlayerDamaged(
        amount: Int,
        remainingHealth: Int
    ) = Unit

    fun onEnemyDamaged(
        enemy: BattleEnemy,
        amount: Int,
        remainingHealth: Int
    ) = Unit

    fun onEnemyDefeated(
        enemy: BattleEnemy
    ) = Unit

    fun onEnemyQueuedToJoin(
        enemy: BattleEnemy
    ) = Unit

    fun onEnemyJoined(
        enemy: BattleEnemy
    ) = Unit

    fun onBattleFinished(
        result: BattleResult,
        statistics: BattleStatistics
    ) = Unit

    fun onPlayerAbilityMoved(
        from: GridPoint,
        to: GridPoint
    ) = Unit

    fun onPlayerForcedMoved(
        from: GridPoint,
        to: GridPoint
    ) = Unit

    fun onPlayerForcedMovementCollision(
        result: ForcedMovementResult
    ) = Unit

    fun onEnemyForcedMoved(
        enemy: BattleEnemy,
        from: GridPoint,
        to: GridPoint
    ) = Unit

    fun onForcedMovementCollision(
        enemy: BattleEnemy,
        result: ForcedMovementResult
    ) = Unit

    fun onEnemySummoned(
        summoner: BattleEnemy,
        summoned: BattleEnemy
    ) = Unit

    fun onEnemyHealed(
        enemy: BattleEnemy,
        amount: Int,
        remainingHealth: Int
    ) = Unit

    fun onEnemyEffectsChanged(
        enemy: BattleEnemy
    ) = Unit
}

class BattleController(
    private var world: GeneratedWorld,
    private val gameState: GameState,
    entityDefinitions:
    List<EntityDefinition>,
    weaponDefinitions:
    List<WeaponDefinition> =
        emptyList(),
    private val skillCatalog:
    SkillCatalog? = null,
    private val events:
    BattleEvents =
        object : BattleEvents {},
    private val random:
    Random = Random.Default
) {
    private var terminalResultDispatched = false
    private val definitionsById =
        entityDefinitions.associateBy { it.id }


    val player = BattlePlayer(
        position = GridPoint(
            gameState.playerGridX,
            gameState.playerGridY
        ),
        facing = Direction.fromSaveValue(
            gameState.playerFacing
        ),
        health = gameState.playerHealth,
        maxHealth = gameState.playerMaxHealth,
        stamina = gameState.playerStamina,
        maxStamina = gameState.playerMaxStamina
    )

    val enemies: MutableList<BattleEnemy> =
        world.entities.mapTo(mutableListOf()) {
            createBattleEnemy(it)
        }

    val battleOrder: MutableList<BattleEnemy> =
        mutableListOf()

    val statistics = BattleStatistics()

    private val playerAbilityAvailableRound =
        mutableMapOf<String, Int>()

    private val playerStates =
        mutableSetOf<String>()

    var phase: BattlePhase =
        BattlePhase.NOT_IN_BATTLE
        private set

    var roundNumber: Int = 0
        private set

    val isInBattle: Boolean
        get() = battleOrder.any {
            !it.isDefeated
        } && phase !in setOf(
            BattlePhase.NOT_IN_BATTLE,
            BattlePhase.VICTORY,
            BattlePhase.DEFEAT
        )
    private var acceleratedRoundPending = false

    private var extraPlayerTurnsRemaining = 0

    private var ruthlessnessLockedAbilityId:
        String? = null
    private var summonSequence = 0
    private val weaponDefinitionsById =
        weaponDefinitions.associateBy {
            it.id.lowercase()
        }
    private var playerOnlyRoundActive = false
    fun checkForBattleStart(): Boolean {
        if (terminalResultDispatched) {
            return false
        }

        if (isInBattle) {
            queueNewAlerts()
            return true
        }

        val alerted = enemies
            .filter {
                !it.isDefeated &&
                    isPlayerInAlertRange(it)
            }
            .shuffled(random)

        if (alerted.isEmpty()) {
            return false
        }

        battleOrder.clear()

        alerted.forEach { enemy ->
            enemy.joinedBattle = true
            enemy.pendingJoin = false
            battleOrder += enemy
        }
        if (hasRune(RuneIds.PURITY)) {
            player.effects.clear()
        }
        phase = BattlePhase.PLAYER_TURN
        roundNumber = 1

        refreshRoundStamina()
        preparePlayerTurnsForRound()
        applyBattleStartWeaponSkills()
        applyBattleStartEffectSkills()
        events.onBattleStarted(
            battleOrder.toList()
        )

        events.onPlayerTurnStarted(player)
        return true
    }

    private fun preparePlayerTurnsForRound() {
        extraPlayerTurnsRemaining =
            if (hasRune(RuneIds.RUTHLESSNESS)) {
                1
            } else {
                0
            }

        chooseRuthlessnessLock()
    }

    fun updatePlayerPosition(
        position: GridPoint,
        facing: Direction
    ) {
        player.position = position
        player.facing = facing

        gameState.playerGridX = position.x
        gameState.playerGridY = position.y
        gameState.playerFacing = facing.name

        if (isInBattle) {
            queueNewAlerts()
        }
    }


    fun tryMovePlayer(
        direction: Direction
    ): Boolean {
        if (phase != BattlePhase.PLAYER_TURN) {
            return false
        }
        if (direction != player.facing) {
            player.facing = direction
            gameState.playerFacing = direction.name

            syncPlayerState()
            return false
        }

        if (player.isStunned) {
            return false
        }

        if ("CANNOT_MOVE" in playerStates) {
            return false
        }

        val destination =
            player.position.moved(direction)

        if (!world.isWalkable(destination)) {
            return false
        }
        val staminaCost =
            playerMovementStaminaCost(
                destination
            )

        if (
            staminaCost == Int.MAX_VALUE ||
            player.stamina < staminaCost
        ) {
            return false
        }

        player.position = destination
        player.stamina -= staminaCost
        player.movedThisTurn = true

        applyTerrainEntryToPlayer()
        syncPlayerState()
        queueNewAlerts()

        return true
    }


    fun endPlayerTurn() {
        if (
            terminalResultDispatched ||
            phase != BattlePhase.PLAYER_TURN
        ) {
            return
        }
        applyLoomingPresence()
        applyEndTurnTerrainToPlayer()
        if (playerOnlyRoundActive) {
            playerOnlyRoundActive = false
            roundNumber++
            refreshRoundStamina()
            preparePlayerTurnsForRound()

            player.movedThisTurn = false
            playerStates.remove("CANNOT_MOVE")

            phase = BattlePhase.PLAYER_TURN

            syncPlayerState()
            events.onPlayerTurnStarted(player)
            return
        }
        if (extraPlayerTurnsRemaining > 0) {
            extraPlayerTurnsRemaining--

            beginAdditionalPlayerTurn(
                refreshStamina = false
            )

            return
        }


        phase = BattlePhase.ENEMY_TURNS


        val currentEnemies =
            battleOrder.toList()

        for (enemy in currentEnemies) {
            if (phase == BattlePhase.DEFEAT) {
                return
            }

            if (enemy.isDefeated) {
                continue
            }

            executeEnemyTurn(enemy)

            if (player.isDefeated) {
                finishPlayerDefeat()
                return
            }
        }

        if (finishBattleIfResolved()) {
            return
        }
        applyEndTurnTerrainToPlayer()
        finishRound()
    }


    fun forceFinishBattle() {
        terminalResultDispatched = true

        clearBattleEffects()
        battleOrder.clear()

        phase = BattlePhase.NOT_IN_BATTLE
    }

    private fun executeEnemyTurn(
        enemy: BattleEnemy
    ) {
        if (
            terminalResultDispatched ||
            enemy.isDefeated ||
            enemy.isStunned
        ) {
            applyEndTurnTerrainToEnemy(
                enemy
            )
            return
        }
        val aiProfile =
            enemy.worldEntity.aiProfile
                .trim()

        if (
            aiProfile.equals(
                "SCRIPTED",
                ignoreCase = true
            )
        ) {
            applyEndTurnTerrainToEnemy(enemy)
            return
        }
        if (enemy.abilities.isEmpty()) {
            applyEndTurnTerrainToEnemy(
                enemy
            )
            return
        }

        val usedAbilityIds =
            mutableSetOf<String>()

        val maximumActions =
            enemy.abilitiesPerTurn
                .coerceAtLeast(1)

        for (
        actionIndex in
        0 until maximumActions
        ) {
            if (
                terminalResultDispatched ||
                enemy.isDefeated ||
                player.isDefeated
            ) {
                break
            }

            var possible =
                testPossibleAbilities(enemy)
                    .filter { ability ->
                        !enemy
                            .abilitiesMustBeDistinct ||
                            ability.id !in
                            usedAbilityIds
                    }

            var nonEnhancement =
                possible.filterNot {
                    it.type.equals(
                        "ENHANCEMENT",
                        ignoreCase = true
                    )
                }

            /*
             * Move only when no attack is currently possible.
             */
            if (nonEnhancement.isEmpty()) {
                val path =
                    pathTowardPlayer(enemy)

                for (nextPosition in path) {
                    val movementCost =
                        world.movementStaminaCost(
                            nextPosition
                        )

                    if (
                        movementCost ==
                        Int.MAX_VALUE ||
                        enemy.stamina <
                        movementCost
                    ) {
                        break
                    }

                    val from =
                        enemy.position

                    enemy.facing =
                        directionBetween(
                            from,
                            nextPosition
                        )

                    enemy.position =
                        nextPosition

                    enemy.stamina -=
                        movementCost

                    enemy.worldEntity
                        .currentStamina =
                        enemy.stamina

                    applyTerrainEntryToEnemy(
                        enemy
                    )

                    events.onEnemyMoved(
                        enemy,
                        from,
                        nextPosition
                    )

                    possible =
                        testPossibleAbilities(
                            enemy
                        ).filter { ability ->
                            !enemy
                                .abilitiesMustBeDistinct ||
                                ability.id !in
                                usedAbilityIds
                        }

                    nonEnhancement =
                        possible.filterNot {
                            it.type.equals(
                                "ENHANCEMENT",
                                true
                            )
                        }

                    if (
                        nonEnhancement
                            .isNotEmpty()
                    ) {
                        break
                    }
                }
            }

            possible =
                testPossibleAbilities(enemy)
                    .filter { ability ->
                        !enemy
                            .abilitiesMustBeDistinct ||
                            ability.id !in
                            usedAbilityIds
                    }

            val attacks =
                possible.filterNot {
                    it.type.equals(
                        "ENHANCEMENT",
                        true
                    )
                }

            val selected =
                when {
                    attacks.isNotEmpty() ->
                        attacks.random(random)

                    possible.isNotEmpty() ->
                        possible.random(random)

                    else -> null
                } ?: break

            useEnemyAbility(
                enemy,
                selected
            )

            usedAbilityIds +=
                selected.id
        }

        applyEndTurnTerrainToEnemy(
            enemy
        )
    }

    private fun endingOdinDefeated():
        Boolean {

        val odin =
            enemies.firstOrNull {
                it.worldEntity.definitionId ==
                    "ending_odin"
            } ?: return false

        return odin.isDefeated
    }

    private fun testPossibleAbilities(
        enemy: BattleEnemy
    ): List<EnemyAbilityDefinition> {
        return abilitiesAllowedByProfile(enemy)
            .filter { ability ->
                if (enemy.stamina < ability.staminaCost) {
                    return@filter false
                }

                when {
                    ability.type.equals(
                        "ENHANCEMENT",
                        ignoreCase = true
                    ) -> true

                    ability.type.equals(
                        "MELEE",
                        ignoreCase = true
                    ) -> {
                        val affected =
                            AbilityGeometry.meleeAffectedCells(
                                pattern =
                                    ability.rangePattern,
                                origin = enemy.position,
                                facing = enemy.facing
                            )

                        player.position in affected
                    }

                    ability.type.equals(
                        "RANGED",
                        ignoreCase = true
                    ) -> {
                        player.position in
                            AbilityGeometry
                                .rangedAffectedCells(
                                    pattern =
                                        ability.rangePattern,
                                    target =
                                        player.position
                                )
                    }

                    else -> false
                }
            }
    }

    private fun useEnemyAbility(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ) {
        if (
            enemy.stamina <
            ability.staminaCost
        ) {
            return
        }

        enemy.stamina -=
            ability.staminaCost

        enemy.worldEntity.currentStamina =
            enemy.stamina

        val isEnhancement =
            ability.type.equals(
                "ENHANCEMENT",
                ignoreCase = true
            )

        if (isEnhancement) {
            events.onEnemyUsedAbility(
                enemy,
                ability
            )

            if (ability.clearOwnDebuffs) {
                clearEnemyDebuffs(enemy)
            }

            applyEnemySelfEffects(
                enemy,
                ability
            )

            applyEnemyAllyEffects(
                source = enemy,
                ability = ability
            )

            applyEnemyHealing(
                source = enemy,
                ability = ability
            )
            applyEnhancementPlayerEffects(
                ability
            )
            executeSummons(
                summoner = enemy,
                summons = ability.summons
            )

            applyEndTurnTerrainToEnemy(
                enemy
            )

            return
        }

        val aimDirection =
            if (
                ability.type.equals(
                    "MELEE",
                    ignoreCase = true
                )
            ) {
                enemyAimDirection(
                    enemy,
                    ability
                ) ?: enemy.facing
            } else {
                directionToward(
                    enemy.position,
                    player.position,
                    enemy.facing
                )
            }

        enemy.facing = aimDirection

        if (
            ability.movementBeforeAttack > 0
        ) {
            moveEnemyForAbility(
                enemy = enemy,
                direction = aimDirection,
                tiles =
                    ability.movementBeforeAttack
            )
        }
        var rangedTarget =
            player.position

        if (
            ability.type.equals(
                "RANGED",
                ignoreCase = true
            ) &&
            ability.teleportToTarget
        ) {
            val destination =
                rangedTeleportTarget(
                    enemy,
                    ability
                ) ?: return

            val from =
                enemy.position

            enemy.position =
                destination

            rangedTarget =
                destination

            events.onEnemyMoved(
                enemy = enemy,
                from = from,
                to = destination
            )

            applyTerrainEntryToEnemy(
                enemy
            )
        }
        val playerIsAffected =
            when {
                ability.type.equals(
                    "MELEE",
                    ignoreCase = true
                ) -> {
                    player.position in
                        AbilityGeometry
                            .meleeAffectedCells(
                                pattern =
                                    ability.rangePattern,
                                origin =
                                    enemy.position,
                                facing =
                                    enemy.facing,
                                originSymbols =
                                    setOf('E', 'P')
                            )
                }

                ability.type.equals(
                    "RANGED",
                    ignoreCase = true
                ) -> true

                else -> false
            }

        if (!playerIsAffected) {
            return
        }

        events.onEnemyUsedAbility(
            enemy,
            ability
        )
        val prologueForcedDefeat =
            gameState.location ==
                GameState.LOCATION_PROLOGUE &&
                enemy.worldEntity.tier ==
                EntityTier.BOSS

        if (prologueForcedDefeat) {
            val damage =
                player.health.coerceAtLeast(1)

            player.health = 0
            gameState.playerHealth = 0

            statistics.totalDamageReceived +=
                damage.toLong()

            events.onPlayerDamaged(
                damage,
                0
            )

            return
        }

        val forcedMovement =
            if (ability.knockbackTiles > 0) {
                forceMovePlayer(
                    direction =
                        enemy.facing,
                    tiles =
                        ability.knockbackTiles
                )
            } else {
                null
            }

        val scaledBaseDamage =
            EnemyScaling.scale(
                baseValue =
                    ability.damage,
                scalingPercent =
                    enemy.scalingPercent
            )

        var damage =
            DamageCalculator.calculate(
                DamageContext(
                    baseDamage =
                        scaledBaseDamage,
                    abilityPercent = 100,
                    attackerEffects =
                        enemy.effects,
                    defenderEffects =
                        player.effects,
                    defenderHasMadnessRune =
                        hasRune(RuneIds.MADNESS),
                    globalDamagePercent =
                        enduranceDamageMultiplier()
                )
            )

        if (forcedMovement != null) {
            damage =
                DamageCalculator.multiplyRoundedUp(
                    value = damage,
                    percent =
                        forcedMovement
                            .damagePercent
                )

            if (
                forcedMovement
                    .bonusConditions > 0
            ) {
                events
                    .onPlayerForcedMovementCollision(
                        forcedMovement
                    )
            }
        }

        repeat(
            ability.repeatCount
                .coerceAtLeast(1)
        ) {
            if (
                enemy.isDefeated ||
                player.isDefeated
            ) {
                return@repeat
            }

            resolveEnemyDamagingExecution(
                enemy = enemy,
                ability = ability,
                aimDirection =
                    aimDirection
            )
        }

        syncPlayerState()

        val effect =
            BattleEffectType.fromId(
                ability.effectId
            )

        if (
            effect != null &&
            !player.isDefeated &&
            !hasRune(RuneIds.PURITY)
        ) {
            BattleEffectService.addEffect(
                player.effects,
                effect,
                maxOf(
                    1,
                    ability.effectAmount
                )
            )
        }

        syncPlayerState()
    }

    private fun directionToward(
        from: GridPoint,
        to: GridPoint,
        fallback: Direction
    ): Direction {
        val deltaX =
            to.x - from.x

        val deltaY =
            to.y - from.y

        if (
            deltaX == 0 &&
            deltaY == 0
        ) {
            return fallback
        }

        return if (
            kotlin.math.abs(deltaX) >=
            kotlin.math.abs(deltaY)
        ) {
            if (deltaX >= 0) {
                Direction.RIGHT
            } else {
                Direction.LEFT
            }
        } else {
            if (deltaY >= 0) {
                Direction.UP
            } else {
                Direction.DOWN
            }
        }
    }

    private fun forceMovePlayer(
        direction: Direction,
        tiles: Int
    ): ForcedMovementResult {
        val original =
            player.position

        var current =
            player.position

        var moved = 0
        var lackedStamina = false
        var collided = false

        for (
        step in
        0 until tiles.coerceAtLeast(0)
        ) {
            val destination =
                current.moved(direction)

            if (player.stamina > 0) {
                player.stamina--
            } else {
                lackedStamina = true
            }

            if (
                !canPlayerBeForcedTo(
                    destination
                )
            ) {
                collided = true
                break
            }

            val from = current

            current = destination
            player.position = destination
            player.movedThisTurn = true
            moved++

            events.onPlayerForcedMoved(
                from = from,
                to = destination
            )
        }

        gameState.playerStamina =
            player.stamina

        gameState.playerGridX =
            player.position.x

        gameState.playerGridY =
            player.position.y
        applyTerrainEntryToPlayer()
        return ForcedMovementResult(
            originalPosition = original,
            finalPosition = current,
            tilesMoved = moved,
            lackedStamina =
                lackedStamina,
            collided = collided
        )
    }

    private fun canPlayerBeForcedTo(
        destination: GridPoint
    ): Boolean {
        if (!world.isInside(destination)) {
            return false
        }

        if (
            world.tileAt(destination)?.terrain !=
            com.example.valhalla.world
                .TerrainType.FLOOR
        ) {
            return false
        }

        val occupiedByEnemy =
            enemies.any { enemy ->
                !enemy.isDefeated &&
                    enemy.position ==
                    destination
            }

        if (occupiedByEnemy) {
            return false
        }

        return !isBlockingSpecialAt(
            destination
        )
    }

    private fun damagePlayer(amount: Int) {
        val applied = amount.coerceAtLeast(0)

        player.health = max(
            0,
            player.health - applied
        )

        gameState.playerHealth =
            player.health

        statistics.totalDamageReceived +=
            applied.toLong()

        events.onPlayerDamaged(
            applied,
            player.health
        )
    }

    private fun damageEnemy(
        enemy: BattleEnemy,
        amount: Int
    ) {
        val applied = amount.coerceAtLeast(0)

        enemy.health = max(
            0,
            enemy.health - applied
        )

        enemy.worldEntity.currentHealth =
            enemy.health

        statistics.totalDamageDealt +=
            applied.toLong()

        events.onEnemyDamaged(
            enemy,
            applied,
            enemy.health
        )
        events.onEnemyDamaged(
            enemy,
            applied,
            enemy.health
        )

        if (enemy.health > 0) {
            processHealthTriggers(enemy)
        }

        if (enemy.health <= 0) {
            defeatEnemy(enemy)
        }
        if (enemy.health <= 0) {
            defeatEnemy(enemy)
        }

    }

    private fun defeatEnemy(
        enemy: BattleEnemy
    ) {
        enemy.health = 0

        enemy.worldEntity.currentHealth = 0
        enemy.worldEntity.active = false

        enemy.joinedBattle = false
        enemy.pendingJoin = false

        when (enemy.worldEntity.tier) {
            EntityTier.NORMAL ->
                statistics.normalEnemiesDefeated++

            EntityTier.ELITE ->
                statistics.eliteEnemiesDefeated++

            EntityTier.BOSS ->
                statistics.bossesDefeated++

            EntityTier.SPECIAL ->
                Unit
        }

        battleOrder.remove(enemy)
        applyMomentum()
        events.onEnemyDefeated(enemy)
    }

    private fun projectedEnemyAbilityOrigin(
        enemy: BattleEnemy,
        direction: Direction,
        tiles: Int
    ): GridPoint {
        var result =
            enemy.position

        repeat(
            tiles.coerceAtLeast(0)
        ) {
            val next =
                result.moved(direction)

            if (
                canEnemyAbilityMoveTo(
                    enemy = enemy,
                    destination = next
                )
            ) {
                result = next
            } else {
                return result
            }
        }

        return result
    }

    private fun enemyAimDirection(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ): Direction? {
        /*
         * Prefer the current facing to avoid unnecessary rotation.
         */
        val directions = buildList {
            add(enemy.facing)

            Direction.entries.forEach {
                if (it != enemy.facing) {
                    add(it)
                }
            }
        }

        return directions.firstOrNull { direction ->
            val projectedOrigin =
                projectedEnemyAbilityOrigin(
                    enemy = enemy,
                    direction = direction,
                    tiles =
                        ability.movementBeforeAttack
                )

            val affected =
                AbilityGeometry.meleeAffectedCells(
                    pattern =
                        ability.rangePattern,
                    origin =
                        projectedOrigin,
                    facing =
                        direction,
                    originSymbols =
                        setOf('E', 'P')
                )

            player.position in affected
        }
    }

    private fun canEnemyAbilityMoveTo(
        enemy: BattleEnemy,
        destination: GridPoint
    ): Boolean {
        if (!world.isInside(destination)) {
            return false
        }

        if (
            world.tileAt(destination)?.terrain !=
            com.example.valhalla.world
                .TerrainType.FLOOR
        ) {
            return false
        }

        if (destination == player.position) {
            return false
        }

        val occupiedByEnemy =
            enemies.any { other ->
                other !== enemy &&
                    !other.isDefeated &&
                    other.position ==
                    destination
            }

        if (occupiedByEnemy) {
            return false
        }

        return !isBlockingSpecialAt(
            destination
        )
    }

    private fun moveEnemyForAbility(
        enemy: BattleEnemy,
        direction: Direction,
        tiles: Int
    ): Int {
        var moved = 0

        repeat(
            tiles.coerceAtLeast(0)
        ) {
            val destination =
                enemy.position.moved(
                    direction
                )

            if (
                !canEnemyAbilityMoveTo(
                    enemy,
                    destination
                )
            ) {
                return moved
            }

            val from =
                enemy.position

            enemy.position =
                destination

            enemy.facing =
                direction

            moved++

            /*
             * Ability movement uses only the ability's listed Stamina
             * cost. It does not spend ordinary movement Stamina.
             */
            events.onEnemyMoved(
                enemy = enemy,
                from = from,
                to = destination
            )
        }

        return moved
    }

    private fun isBlockingSpecialAt(
        point: GridPoint
    ): Boolean {
        return world.specialBlocks.any { block ->
            block.active &&
                block.position == point &&
                block.type in setOf(
                com.example.valhalla.world
                    .SpecialBlockType.NORMAL_CHEST,

                com.example.valhalla.world
                    .SpecialBlockType.GREAT_CHEST,

                com.example.valhalla.world
                    .SpecialBlockType.NPC,

                com.example.valhalla.world
                    .SpecialBlockType.PORTAL
            )
        }
    }

    private fun finishRound() {
        if (terminalResultDispatched) {
            return
        }
        phase = BattlePhase.ROUND_END

        applyFlameDamage()
        reduceRoundEffects()

        if (player.isDefeated) {
            finishPlayerDefeat()
            return
        }

        if (finishBattleIfResolved()) {
            return
        }

        addPendingEnemies()

        /*
         * An alerted enemy may have been defeated by an effect before
         * joining. Check the battle again after processing pending
         * enemies.
         */
        if (finishBattleIfResolved()) {
            return
        }

        if (acceleratedRoundPending) {
            acceleratedRoundPending = false

            player.stamina =
                player.maxStamina

            player.movedThisTurn = false
            playerStates.remove("CANNOT_MOVE")

            phase = BattlePhase.PLAYER_TURN
            playerOnlyRoundActive = true

            chooseRuthlessnessLock()
            syncPlayerState()

            events.onPlayerTurnStarted(player)
            return
        }

        roundNumber++

        refreshRoundStamina()
        preparePlayerTurnsForRound()

        player.movedThisTurn = false
        playerStates.remove("CANNOT_MOVE")

        phase = BattlePhase.PLAYER_TURN

        syncPlayerState()
        events.onPlayerTurnStarted(player)
    }

    private fun applyFlameDamage() {
        val playerFlame =
            player.effects[BattleEffectType.FLAME]

        if (
            playerFlame != null &&
            playerFlame.amount > 0
        ) {
            val playerFlamePercent =
                skillCatalog?.let {
                    SkillService.playerFlamePercent(
                        gameState,
                        it
                    )
                } ?: 10
            val damage =
                BattleEffectService.flameDamage(
                    maxHealth =
                        player.maxHealth,
                    percentage =
                        playerFlamePercent
                )

            /*
             * Effect damage bypasses normal multipliers and has
             * no damage source.
             */
            player.health = max(
                0,
                player.health - damage
            )

            gameState.playerHealth =
                player.health

            events.onPlayerDamaged(
                damage,
                player.health
            )
        }

        battleOrder
            .filterNot { it.isDefeated }
            .toList()
            .forEach { enemy ->
                val flame =
                    enemy.effects[
                        BattleEffectType.FLAME
                    ]

                if (
                    flame != null &&
                    flame.amount > 0
                ) {
                    val enemyFlamePercent =
                        skillCatalog?.let {
                            SkillService.surtrFlamePercent(
                                gameState,
                                it
                            )
                        } ?: 10
                    val damage =
                        BattleEffectService.flameDamage(
                            maxHealth =
                                enemy.maxHealth,
                            percentage =
                                enemyFlamePercent
                        )

                    enemy.health = max(
                        0,
                        enemy.health - damage
                    )

                    enemy.worldEntity.currentHealth =
                        enemy.health

                    events.onEnemyDamaged(
                        enemy,
                        damage,
                        enemy.health
                    )

                    if (enemy.health <= 0) {
                        defeatEnemy(enemy)
                    }
                }
            }
    }

    private fun reduceRoundEffects() {
        BattleEffectService.reduceRoundEffect(
            player.effects,
            BattleEffectType.FLAME
        )

        BattleEffectService.reduceRoundEffect(
            player.effects,
            BattleEffectType.STUN
        )

        enemies.forEach { enemy ->
            BattleEffectService.reduceRoundEffect(
                enemy.effects,
                BattleEffectType.FLAME
            )

            BattleEffectService.reduceRoundEffect(
                enemy.effects,
                BattleEffectType.STUN
            )
        }
    }

    private fun refreshRoundStamina() {
        player.stamina = player.maxStamina
        gameState.playerStamina =
            player.stamina

        battleOrder
            .filterNot { it.isDefeated }
            .forEach { enemy ->
                enemy.stamina = enemy.maxStamina
                enemy.worldEntity.currentStamina =
                    enemy.stamina
            }
    }

    private fun applyLoomingPresence() {
        val catalog =
            skillCatalogOrNull() ?: return

        val amount =
            SkillService
                .loomingPresenceWeakness(
                    state = gameState,
                    catalog = catalog
                )

        if (
            amount <= 0 ||
            hasRune(RuneIds.PURITY)
        ) {
            return
        }

        val affectedCells =
            mutableSetOf<GridPoint>()

        for (offsetX in -1..1) {
            for (offsetY in -1..1) {
                if (
                    offsetX == 0 &&
                    offsetY == 0
                ) {
                    continue
                }

                affectedCells += GridPoint(
                    player.position.x +
                        offsetX,
                    player.position.y +
                        offsetY
                )
            }
        }

        enemies
            .filter {
                !it.isDefeated &&
                    it.position in
                    affectedCells
            }
            .forEach { enemy ->
                applyPlayerDebuff(
                    enemy = enemy,
                    type =
                        BattleEffectType.WEAKNESS,
                    amount = amount
                )
            }
    }

    private fun addPendingEnemies() {
        enemies
            .filter { enemy ->
                enemy.pendingJoin &&
                    !enemy.isDefeated
            }
            .shuffled(random)
            .forEach { enemy ->
                enemy.pendingJoin = false
                enemy.joinedBattle = true

                if (enemy !in battleOrder) {
                    battleOrder += enemy
                }

                events.onEnemyJoined(enemy)
            }
    }

    private fun queueNewAlerts() {
        enemies
            .filter {
                !it.isDefeated &&
                    !it.joinedBattle &&
                    !it.pendingJoin &&
                    isPlayerInAlertRange(it)
            }
            .shuffled(random)
            .forEach { enemy ->
                enemy.pendingJoin = true
                events.onEnemyQueuedToJoin(enemy)
            }
    }

    private fun playerMovementStaminaCost(
        destination: GridPoint
    ): Int {
        val tile =
            world.tileAt(destination)
                ?: return Int.MAX_VALUE

        if (
            gameState.terrainNegationRingActive &&
            tile.terrain ==
            TerrainType.PUDDLE
        ) {
            return 1
        }

        return tile.movementStaminaCost
    }

    private fun isPlayerInAlertRange(
        enemy: BattleEnemy
    ): Boolean {
        val definition =
            definitionsById[
                enemy.worldEntity.definitionId
            ]

        val configuredRange =
            definition?.alertRange ?: 2

        if (
            enemy.worldEntity.tier ==
            EntityTier.BOSS
        ) {
            /*
             * Generated Dungeon bosses are alerted by entering the
             * Portal room, not by distance from several rooms away.
             */
            val roomBounds =
                enemy.worldEntity.alertBounds

            if (roomBounds != null) {
                return roomBounds.contains(
                    player.position
                )
            }

            /*
             * Fixed-map bosses, including the Prologue boss, use
             * their configured numeric range.
             */
            return chebyshevDistance(
                enemy.position,
                player.position
            ) <= configuredRange
        }

        /*
         * Normal and Elite enemies normally use radius two, which
         * produces their 5x5 alert area.
         */
        return chebyshevDistance(
            enemy.position,
            player.position
        ) <= configuredRange
    }

    private fun pathTowardPlayer(
        enemy: BattleEnemy
    ): List<GridPoint> {
        val occupiedByEnemies = enemies
            .filter {
                !it.isDefeated &&
                    it !== enemy
            }
            .mapTo(mutableSetOf()) {
                it.position
            }

        return GridPathfinder.findPathAdjacentToTarget(
            world = world,
            start = enemy.position,
            target = player.position,
            blocked = occupiedByEnemies
        )
    }

    private fun isBuff(
        type: BattleEffectType
    ): Boolean {
        return type in setOf(
            BattleEffectType.STRENGTHEN,
            BattleEffectType.ARMORED
        )
    }

    private fun isDebuff(
        type: BattleEffectType
    ): Boolean {
        return type in setOf(
            BattleEffectType.FRAGILE,
            BattleEffectType.WEAKNESS,
            BattleEffectType.FLAME,
            BattleEffectType.STUN
        )
    }

    private fun grantPlayerBuff(
        type: BattleEffectType,
        amount: Int
    ): Boolean {
        if (
            amount <= 0 ||
            !isBuff(type) ||
            hasRune(RuneIds.PURITY)
        ) {
            return false
        }

        val catalog =
            skillCatalogOrNull()

        val runicBonus =
            if (catalog != null) {
                SkillService.runicArmorBonus(
                    state = gameState,
                    catalog = catalog
                )
            } else {
                0
            }

        BattleEffectService.addEffect(
            effects = player.effects,
            type = type,
            amount = amount + runicBonus
        )
        events.onPlayerEffectsChanged()
        return true
    }

    private fun applyPlayerDebuff(
        enemy: BattleEnemy,
        type: BattleEffectType,
        amount: Int
    ): Boolean {
        if (
            amount <= 0 ||
            enemy.isDefeated ||
            !isDebuff(type) ||
            hasRune(RuneIds.PURITY)
        ) {
            return false
        }

        val catalog =
            skillCatalogOrNull()

        /*
         * Envenom Weapon adds one to the original application.
         * This additional algebra does not trigger Envenom again.
         */
        val envenomBonus =
            if (catalog != null) {
                SkillService.envenomWeaponBonus(
                    state = gameState,
                    catalog = catalog
                )
            } else {
                0
            }

        BattleEffectService.addEffect(
            effects = enemy.effects,
            type = type,
            amount = amount + envenomBonus
        )

        events.onEnemyEffectsChanged(enemy)

        return true
    }

    private fun applyBattleStartEffectSkills() {
        val catalog =
            skillCatalogOrNull() ?: return
        if (hasRune(RuneIds.PURITY)) {
            return
        }

        val armored =
            SkillService.planAheadAmount(
                state = gameState,
                catalog = catalog
            )

        if (armored > 0) {
            grantPlayerBuff(
                type = BattleEffectType.ARMORED,
                amount = armored
            )
        }

        val fragile =
            SkillService.lastStandLevel(
                gameState
            )

        if (fragile > 0) {
            BattleEffectService.addEffect(
                effects = player.effects,
                type = BattleEffectType.FRAGILE,
                amount = fragile
            )
        }
        events.onPlayerEffectsChanged()
    }

    private fun finishBattleIfResolved(): Boolean {
        if (terminalResultDispatched) {
            return true
        }

        if (player.isDefeated) {
            finishPlayerDefeat()
            return true
        }
        if (
            gameState.location ==
            GameState.LOCATION_ENDING &&
            endingOdinDefeated()
        ) {
            terminalResultDispatched = true
            phase = BattlePhase.VICTORY

            clearBattleEffects()

            events.onBattleFinished(
                BattleResult.VICTORY,
                statistics.copy()
            )

            return true
        }
        val hasActiveBattleEnemy =
            battleOrder.any { enemy ->
                !enemy.isDefeated
            }

        val hasPendingEnemy =
            enemies.any { enemy ->
                enemy.pendingJoin &&
                    !enemy.isDefeated
            }

        if (
            !hasActiveBattleEnemy &&
            !hasPendingEnemy
        ) {
            terminalResultDispatched = true
            phase = BattlePhase.VICTORY

            clearBattleEffects()

            events.onBattleFinished(
                BattleResult.VICTORY,
                statistics.copy()
            )

            return true
        }

        return false
    }

    private fun finishPlayerDefeat() {
        if (terminalResultDispatched) {
            return
        }

        terminalResultDispatched = true
        phase = BattlePhase.DEFEAT

        clearBattleEffects()

        val result = if (
            gameState.location ==
            GameState.LOCATION_PROLOGUE
        ) {
            BattleResult.PROLOGUE_DEFEAT
        } else {
            BattleResult.PLAYER_DEFEATED
        }

        events.onBattleFinished(
            result,
            statistics.copy()
        )
    }

    private fun clearBattleEffects() {
        BattleEffectService.clearBattleEffects(
            player.effects
        )

        enemies.forEach { enemy ->
            BattleEffectService.clearBattleEffects(
                enemy.effects
            )
        }

        playerStates.clear()
        playerAbilityAvailableRound.clear()
        acceleratedRoundPending = false
        playerOnlyRoundActive = false
        extraPlayerTurnsRemaining = 0
        ruthlessnessLockedAbilityId = null
    }

    fun scaledEnemyAbilityDamage(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ): Int {
        return EnemyScaling.scale(
            baseValue = ability.damage,
            scalingPercent =
                enemy.scalingPercent
        )
    }

    private fun createBattleEnemy(
        worldEntity: WorldEntity
    ): BattleEnemy {
        val definition =
            definitionsById[
                worldEntity.definitionId
            ] ?: error(
                "No entity definition exists for " +
                    "'${worldEntity.definitionId}'."
            )

        val floorScalingPercent =
            EnemyScaling.scalingPercent(
                gameState
            )

        val inheritedScaling =
            worldEntity.inheritedScalePercent
                .coerceAtLeast(1)

        val combinedScalingPercent =
            kotlin.math.ceil(
                floorScalingPercent *
                    inheritedScaling /
                    100.0
            ).toInt()
        val resolvedAbilities =
            definition.abilities

        val scalingPercent =
            EnemyScaling.scalingPercent(
                gameState
            )

        val scaledMaxHealth =
            EnemyScaling.scale(
                baseValue =
                    definition.maxHealth,
                scalingPercent =
                    combinedScalingPercent
            )

        val health =
            if (
                worldEntity.currentHealth >= 0
            ) {
                worldEntity.currentHealth
                    .coerceIn(
                        0,
                        scaledMaxHealth
                    )
            } else {
                scaledMaxHealth
            }

        /*
         * Enemy Stamina does not scale with floor.
         */
        val stamina =
            if (
                worldEntity.currentStamina >= 0
            ) {
                worldEntity.currentStamina
                    .coerceIn(
                        0,
                        definition.maxStamina
                    )
            } else {
                definition.maxStamina
            }

        worldEntity.currentHealth = health
        worldEntity.currentStamina = stamina

        return BattleEnemy(
            worldEntity = worldEntity,
            name = definition.name,
            abilities = definition.abilities,
            scalingPercent =
                combinedScalingPercent,
            health = health,
            maxHealth =
                scaledMaxHealth,
            stamina = stamina,
            maxStamina =
                definition.maxStamina,
            abilitiesPerTurn =
                definition.abilitiesPerTurn
                    .coerceAtLeast(1),
            abilitiesMustBeDistinct =
                definition.abilitiesMustBeDistinct
        )
    }

    private fun syncPlayerState() {
        gameState.playerGridX = player.position.x
        gameState.playerGridY = player.position.y
        gameState.playerFacing = player.facing.name

        gameState.playerHealth = player.health
        gameState.playerStamina = player.stamina
    }

    private fun directionBetween(
        from: GridPoint,
        to: GridPoint
    ): Direction {
        val deltaX = to.x - from.x
        val deltaY = to.y - from.y

        return when {
            deltaX > 0 -> Direction.RIGHT
            deltaX < 0 -> Direction.LEFT
            deltaY > 0 -> Direction.UP
            deltaY < 0 -> Direction.DOWN
            else -> Direction.UP
        }
    }

    private fun chebyshevDistance(
        first: GridPoint,
        second: GridPoint
    ): Int {
        return max(
            abs(first.x - second.x),
            abs(first.y - second.y)
        )
    }


    fun cooldownRemaining(
        abilityId: String
    ): Int {
        val availableRound =
            playerAbilityAvailableRound[abilityId]
                ?: return 0

        return (
            availableRound - roundNumber
            ).coerceAtLeast(0)
    }

    fun activeEnemies(): List<BattleEnemy> {
        return battleOrder.filterNot {
            it.isDefeated
        }
    }

    fun allLivingEnemies(): List<BattleEnemy> {
        return enemies.filterNot {
            it.isDefeated
        }
    }

    private fun alertEnemyHitByPlayer(
        enemy: BattleEnemy
    ) {
        if (
            enemy.isDefeated ||
            enemy.joinedBattle ||
            enemy.pendingJoin
        ) {
            return
        }

        enemy.pendingJoin = true

        events.onEnemyQueuedToJoin(enemy)
    }

    private fun livingEnemiesInCells(
        cells: Set<GridPoint>
    ): List<BattleEnemy> {
        val result = mutableListOf<BattleEnemy>()

        battleOrder.forEach { enemy ->
            if (
                !enemy.isDefeated &&
                enemy.position in cells
            ) {
                result += enemy
            }
        }

        enemies.forEach { enemy ->
            if (
                !enemy.isDefeated &&
                enemy.position in cells &&
                enemy !in result
            ) {
                result += enemy
            }
        }

        return result
    }

    fun usePlayerAbility(
        ability: WeaponAbilityDefinition,
        weaponBaseDamage: Int,
        affectedCells: Set<GridPoint>,
        targetTile: GridPoint? = null,
        effectAmount: Int = 1,
        additionalRepeats: Int = 0,
        aimDirection: Direction = player.facing,
        chargedDamagePercent: Int = 200,
        abilityEnhancementPercent: Int = 100,
        globalDamagePercent: Int = 100,
        executionCountOverride: Int? = null,
        sequenceContinuation: Boolean = false,
        perkDamagePercent: Int = 100
    ): AbilityUseResult {
        if (phase != BattlePhase.PLAYER_TURN) {
            return AbilityUseResult.NOT_PLAYER_TURN
        }
        if (ability.id ==
            ruthlessnessLockedAbilityId
        ) {
            return AbilityUseResult.LOCKED
        }
        if (player.isStunned) {
            return AbilityUseResult.STUNNED
        }

        if (
            !sequenceContinuation &&
            cooldownRemaining(ability.id) > 0
        ) {
            return AbilityUseResult.ON_COOLDOWN
        }

        if (!sequenceContinuation && player.stamina < ability.staminaCost
        ) {
            return AbilityUseResult.INSUFFICIENT_STAMINA
        }
        if (!sequenceContinuation && !requiredStateSatisfied(ability.requiredState)) {
            return AbilityUseResult.INVALID_STATE
        }
        val isEnhancement =
            ability.rangeType.equals(
                "ENHANCEMENT",
                ignoreCase = true
            )

        val isMelee = ability.rangeType.equals(
            "MELEE",
            ignoreCase = true
        )

        val isRanged = ability.rangeType.equals(
            "RANGED",
            ignoreCase = true
        )

        val isTeleport = ability.grantsState.equals(
            "TELEPORT_TO_TARGET",
            ignoreCase = true
        )

        if (
            isTeleport &&
            (
                targetTile == null ||
                    !isValidTeleportDestination(
                        targetTile
                    )
                )
        ) {
            return AbilityUseResult.INVALID_TARGET
        }

        if (
            !sequenceContinuation &&
            !isEnhancement &&
            !isTeleport &&
            ability.damagePercent > 0
        ) {
            val validationCells =
                if (isMelee) {
                    projectedMeleeCells(
                        ability = ability,
                        aimDirection = aimDirection
                    )
                } else {
                    affectedCells
                }

            val containsTarget =
                enemies.any { enemy ->
                    !enemy.isDefeated &&
                        enemy.position in validationCells
                }

            if (!containsTarget) {
                return AbilityUseResult.INVALID_TARGET
            }
        }

        if (!sequenceContinuation) {
            player.stamina -=
                ability.staminaCost
        }

        player.facing = aimDirection
        gameState.playerFacing = aimDirection.name

        var resolvedDamagePercent = ability.damagePercent


        val chargedAttack =
            !sequenceContinuation && "CHARGED" in playerStates && resolvedDamagePercent > 0

        if (chargedAttack) {
            resolvedDamagePercent = DamageCalculator.multiplyRoundedUp(
                value = resolvedDamagePercent,
                percent = chargedDamagePercent.coerceAtLeast(100)
            )

            playerStates.remove("CHARGED")
        }

        if (isEnhancement) {
            applyGrantedState(
                ability.grantsState
            )
        } else {
            val totalExecutions =
                executionCountOverride
                    ?.coerceAtLeast(1)
                    ?: (
                        ability.repeatCount +
                            additionalRepeats
                        ).coerceAtLeast(1)
            for (
            executionIndex in
            0 until totalExecutions
            ) {
                if (player.isDefeated) {
                    break
                }

                val shouldMoveBeforeAttack =
                    when {
                        ability.movementBeforeAttack <= 0 ->
                            false

                        ability.id.equals(
                            "sword_confrontation",
                            ignoreCase = true
                        ) ->
                            true

                        additionalRepeats > 0 ->
                            true

                        executionIndex == 0 ->
                            true

                        else ->
                            false
                    }

                if (shouldMoveBeforeAttack) {
                    movePlayerForAbility(
                        direction = aimDirection,
                        tiles =
                            ability.movementBeforeAttack
                    )
                }

                val executionCells =
                    when {
                        isMelee -> {
                            AbilityGeometry.meleeAffectedCells(
                                pattern =
                                    ability.rangePattern,
                                origin =
                                    player.position,
                                facing =
                                    aimDirection
                            )
                        }

                        isRanged -> affectedCells

                        else -> emptySet()
                    }
                val targets = livingEnemiesInCells(executionCells)

                for (enemy in targets) {
                    if (enemy.isDefeated) {
                        continue
                    }

                    alertEnemyHitByPlayer(enemy)

                    executePlayerHit(
                        enemy = enemy,
                        ability = ability,
                        weaponBaseDamage =
                            weaponBaseDamage,
                        damagePercent =
                            resolvedDamagePercent,
                        effectAmount =
                            effectAmount,
                        aimDirection =
                            aimDirection,
                        chargedKnockback =
                            chargedAttack,
                        abilityEnhancementPercent =
                            abilityEnhancementPercent,
                        globalDamagePercent =
                            globalDamagePercent
                    )
                }

                if (
                    ability.movementAfterAttack > 0
                ) {
                    movePlayerForAbility(
                        direction = aimDirection,
                        tiles =
                            ability.movementAfterAttack
                    )
                }

            }

            if (isTeleport) {
                val destination = requireNotNull(targetTile)

                val from = player.position

                player.position = destination
                player.movedThisTurn = true

                applyTerrainEntryToPlayer()

                events.onPlayerAbilityMoved(
                    from = from,
                    to = destination
                )
            }

            applyGrantedState(ability.grantsState)
        }


        if (
            !sequenceContinuation &&
            ability.cooldownRounds > 0
        ) {
            playerAbilityAvailableRound[
                ability.id
            ] = roundNumber +
                ability.cooldownRounds
        }
        if (
            chargedAttack &&
            !sequenceContinuation
        ) {
            restoreAgileArrowsStamina()
        }
        syncPlayerState()
        queueNewAlerts()
        finishBattleIfResolved()

        return AbilityUseResult.SUCCESS
    }

    private fun enduranceDamageMultiplier():
        Int {

        val catalog =
            skillCatalogOrNull()
                ?: return 100

        return SkillService
            .incomingDamageMultiplier(
                state = gameState,
                catalog = catalog
            )
    }

    private fun forceMoveEnemy(
        enemy: BattleEnemy,
        direction: Direction,
        tiles: Int
    ): ForcedMovementResult {
        val original =
            enemy.position

        var current =
            enemy.position

        var moved = 0
        var lackedStamina = false
        var collided = false

        for (step in 0 until tiles.coerceAtLeast(0)) {
            val destination =
                current.moved(direction)

            if (enemy.stamina > 0) {
                enemy.stamina--
            } else {
                lackedStamina = true
            }

            enemy.worldEntity.currentStamina =
                enemy.stamina

            if (
                !canEnemyBeForcedTo(
                    enemy = enemy,
                    destination = destination
                )
            ) {
                collided = true
                break
            }

            val from = current

            current = destination
            enemy.position = destination
            applyTerrainEntryToEnemy(enemy)
            moved++

            events.onEnemyForcedMoved(
                enemy = enemy,
                from = from,
                to = destination
            )
        }

        return ForcedMovementResult(
            originalPosition = original,
            finalPosition = current,
            tilesMoved = moved,
            lackedStamina = lackedStamina,
            collided = collided
        )
    }

    private fun canEnemyBeForcedTo(
        enemy: BattleEnemy,
        destination: GridPoint
    ): Boolean {
        if (!world.isInside(destination)) {
            return false
        }

        val tile =
            world.tileAt(destination)
                ?: return false

        if (
            tile.terrain ==
            com.example.valhalla.world
                .TerrainType.WALL
        ) {
            return false
        }

        if (destination == player.position) {
            return false
        }

        val occupiedByAnotherEnemy =
            enemies.any { other ->
                other !== enemy &&
                    !other.isDefeated &&
                    other.position ==
                    destination
            }

        if (occupiedByAnotherEnemy) {
            return false
        }

        val blockingSpecial =
            world.specialBlocks.any { block ->
                block.active &&
                    block.position ==
                    destination &&
                    block.type in setOf(
                    com.example.valhalla.world
                        .SpecialBlockType.NORMAL_CHEST,

                    com.example.valhalla.world
                        .SpecialBlockType.GREAT_CHEST,

                    com.example.valhalla.world
                        .SpecialBlockType.NPC,

                    com.example.valhalla.world
                        .SpecialBlockType.PORTAL
                )
            }

        return !blockingSpecial
    }

    private fun movePlayerForAbility(
        direction: Direction,
        tiles: Int
    ): Int {
        var moved = 0

        repeat(tiles.coerceAtLeast(0)) {
            val destination =
                player.position.moved(direction)

            if (
                !canPlayerAbilityMoveTo(
                    destination
                )
            ) {
                return moved
            }

            val from =
                player.position

            player.position =
                destination

            player.movedThisTurn = true
            moved++

            events.onPlayerAbilityMoved(
                from,
                destination
            )
        }

        return moved
    }

    private fun canPlayerAbilityMoveTo(
        destination: GridPoint
    ): Boolean {
        if (!world.isInside(destination)) {
            return false
        }

        val tile =
            world.tileAt(destination)
                ?: return false

        if (
            tile.terrain ==
            com.example.valhalla.world
                .TerrainType.WALL
        ) {
            return false
        }

        val occupiedByEnemy =
            enemies.any { enemy ->
                !enemy.isDefeated &&
                    enemy.position ==
                    destination
            }

        if (occupiedByEnemy) {
            return false
        }

        val blockingSpecial =
            world.specialBlocks.any { block ->
                block.active &&
                    block.position ==
                    destination &&
                    block.type in setOf(
                    com.example.valhalla.world
                        .SpecialBlockType.NORMAL_CHEST,

                    com.example.valhalla.world
                        .SpecialBlockType.GREAT_CHEST,

                    com.example.valhalla.world
                        .SpecialBlockType.NPC,

                    com.example.valhalla.world
                        .SpecialBlockType.PORTAL
                )
            }

        return !blockingSpecial
    }

    private fun projectedMeleeCells(
        ability: WeaponAbilityDefinition,
        aimDirection: Direction
    ): Set<GridPoint> {
        var projectedPosition =
            player.position

        val movement =
            ability.movementBeforeAttack
                .coerceAtLeast(0)

        repeat(movement) {
            val next =
                projectedPosition.moved(
                    aimDirection
                )

            if (
                canPlayerAbilityMoveTo(next)
            ) {
                projectedPosition = next
            } else {
                return@repeat
            }
        }

        return AbilityGeometry.meleeAffectedCells(
            pattern = ability.rangePattern,
            origin = projectedPosition,
            facing = aimDirection
        )
    }

    private fun isValidTeleportDestination(
        destination: GridPoint
    ): Boolean {
        if (!world.isInside(destination)) {
            return false
        }

        return canPlayerAbilityMoveTo(
            destination
        )
    }

    private fun executePlayerHit(
        enemy: BattleEnemy,
        ability: WeaponAbilityDefinition,
        weaponBaseDamage: Int,
        damagePercent: Int,
        effectAmount: Int,
        aimDirection: Direction,
        chargedKnockback: Boolean,
        abilityEnhancementPercent: Int,
        globalDamagePercent: Int
    ) {
        if (enemy.isDefeated) {
            return
        }

        val fearlessBladeKnockback =
            playerSkillKnockback(ability)

        val knockbackTiles = maxOf(
            ability.knockbackTiles,
            if (chargedKnockback) {
                1
            } else {
                0
            },
            fearlessBladeKnockback
        )

        val forcedMovement =
            if (knockbackTiles > 0) {
                forceMoveEnemy(
                    enemy = enemy,
                    direction = aimDirection,
                    tiles = knockbackTiles
                )
            } else {
                null
            }

        var damage =
            DamageCalculator.calculate(
                DamageContext(
                    baseDamage =
                        weaponBaseDamage,
                    abilityPercent =
                        damagePercent,
                    abilityEnhancementPercent =
                        abilityEnhancementPercent,
                    attackerEffects =
                        player.effects,
                    defenderEffects =
                        enemy.effects,
                    attackerHasMadnessRune =
                        hasRune(RuneIds.MADNESS),
                    globalDamagePercent =
                        globalDamagePercent
                )
            )
        damage =
            DamageCalculator.multiplyRoundedUp(
                value = damage,
                percent =
                    lastStandDamageMultiplier()
            )
        if (forcedMovement != null) {
            damage =
                DamageCalculator.multiplyRoundedUp(
                    value = damage,
                    percent =
                        forcedMovement.damagePercent
                )

            if (
                forcedMovement.bonusConditions > 0
            ) {
                events.onForcedMovementCollision(
                    enemy,
                    forcedMovement
                )
            }
        }

        val actualDamage =
            damageEnemyFromPlayer(
                enemy = enemy,
                amount = damage
            )

        if (actualDamage > 0) {

            applyManaDrain(
                actualDamage
            )

            applyCrushingBlow(
                enemy = enemy,
                actualDamage = actualDamage
            )

            applyPiercingStrike(
                enemy = enemy,
                ability = ability,
                actualDamage = actualDamage
            )
            applyStickySituation(
                enemy = enemy,
                actualDamage = actualDamage
            )
        }

        val effectType =
            BattleEffectType.fromId(
                ability.effectId
            )

        if (
            effectType != null &&
            !enemy.isDefeated
        ) {
            applyPlayerDebuff(
                enemy = enemy,
                type = effectType,
                amount =
                    effectAmount.coerceAtLeast(1)
            )
        }
    }

    private fun requiredStateSatisfied(
        requiredState: String
    ): Boolean {
        if (requiredState.isBlank()) {
            return true
        }

        return when (requiredState.uppercase()) {
            "NOT_CHARGED" ->
                "CHARGED" !in playerStates

            "CHARGED" ->
                "CHARGED" in playerStates

            "HAS_NOT_MOVED" ->
                !player.movedThisTurn

            else ->
                requiredState.uppercase() in playerStates
        }
    }

    private fun applyGrantedState(
        grantedState: String
    ) {
        if (grantedState.isBlank()) {
            return
        }

        when (grantedState.uppercase()) {
            "CANNOT_MOVE" -> {
                playerStates += "CANNOT_MOVE"
            }

            "TELEPORT_TO_TARGET" -> Unit

            else ->
                playerStates += grantedState.uppercase()
        }
    }

    fun hasRune(runeId: String): Boolean {
        return runeId.lowercase() in
            gameState.runRunes
    }

    fun lockedAbilityId(): String? {
        return ruthlessnessLockedAbilityId
    }

    fun usePotion(
        potionId: String,
        targetTile: GridPoint? = null
    ): PotionUseResult {
        if (!isInBattle) {
            return PotionUseResult.NOT_IN_BATTLE
        }

        val normalized =
            potionId.lowercase()

        val owned = gameState.runItems.any {
            it.itemId.equals(
                normalized,
                ignoreCase = true
            ) &&
                it.amount > 0
        }

        if (!owned) {
            return PotionUseResult.NOT_OWNED
        }

        val effectAmount =
            random.nextInt(
                from = 1,
                until = 4
            )

        when (normalized) {
            "health_potion" -> {
                player.health =
                    player.maxHealth
            }

            "stamina_potion" -> {
                player.stamina =
                    player.maxStamina
            }

            "accelerate_potion" -> {
                acceleratedRoundPending = true
            }

            "strength_potion" -> {
                val granted = grantPlayerBuff(
                    type =
                        BattleEffectType.STRENGTHEN,
                    amount = effectAmount
                )

                if (!granted) {
                    return PotionUseResult.PURITY_PREVENTED
                }
            }

            "armor_potion" -> {
                val granted = grantPlayerBuff(
                    type =
                        BattleEffectType.ARMORED,
                    amount = effectAmount
                )

                if (!granted) {
                    return PotionUseResult.PURITY_PREVENTED
                }
            }

            "fragile_potion",
            "weakness_potion",
            "flame_potion",
            "stun_potion" -> {
                if (targetTile == null) {
                    return PotionUseResult.INVALID_TARGET
                }

                if (
                    !AbilityGeometry.isWithinRangedRadius(
                        origin = player.position,
                        target = targetTile,
                        radius = 3
                    )
                ) {
                    return PotionUseResult.INVALID_TARGET
                }

                if (hasRune(RuneIds.PURITY)) {
                    return PotionUseResult.PURITY_PREVENTED
                }

                val type = when (normalized) {
                    "fragile_potion" ->
                        BattleEffectType.FRAGILE

                    "weakness_potion" ->
                        BattleEffectType.WEAKNESS

                    "flame_potion" ->
                        BattleEffectType.FLAME

                    else ->
                        BattleEffectType.STUN
                }

                val affectedCells =
                    buildThreeByThreeArea(
                        targetTile
                    )

                enemies
                    .filter {
                        !it.isDefeated &&
                            it.position in
                            affectedCells
                    }
                    .forEach { enemy ->
                        applyPlayerDebuff(
                            enemy = enemy,
                            type = type,
                            amount = effectAmount
                        )
                    }
            }

            else -> {
                return PotionUseResult.NOT_OWNED
            }
        }

        PotionService.consumePotion(
            gameState,
            normalized
        )

        syncPlayerState()

        return PotionUseResult.SUCCESS
    }

    private fun buildThreeByThreeArea(
        center: GridPoint
    ): Set<GridPoint> {
        val result = mutableSetOf<GridPoint>()

        for (offsetX in -1..1) {
            for (offsetY in -1..1) {
                result += GridPoint(
                    center.x + offsetX,
                    center.y + offsetY
                )
            }
        }

        return result
    }

    private fun beginAdditionalPlayerTurn(
        refreshStamina: Boolean
    ) {
        phase = BattlePhase.PLAYER_TURN

        player.movedThisTurn = false
        playerStates.remove("CANNOT_MOVE")

        if (refreshStamina) {
            player.stamina =
                player.maxStamina
        }

        chooseRuthlessnessLock()
        syncPlayerState()

        events.onPlayerTurnStarted(player)
    }

    private fun chooseRuthlessnessLock() {
        if (!hasRune(RuneIds.RUTHLESSNESS)) {
            ruthlessnessLockedAbilityId = null
            return
        }

        val weaponDefinition =
            weaponDefinitionsById[
                gameState.equippedWeaponType
                    .lowercase()
            ]

        val unlocked = weaponDefinition
            ?.abilities
            ?.filter {
                gameState.equippedWeaponLevel >=
                    it.unlockLevel
            }
            .orEmpty()

        ruthlessnessLockedAbilityId =
            if (unlocked.size >= 2) {
                unlocked.random(random).id
            } else {
                null
            }
    }

    private fun halfRoundedUp(
        value: Int
    ): Int {
        return if (value <= 0) {
            0
        } else {
            (value + 1) / 2
        }
    }

    private fun reducePlayerStaminaFromSloth(
        damage: Int
    ) {
        if (!hasRune(RuneIds.SLOTH)) {
            return
        }

        player.stamina = maxOf(
            0,
            player.stamina -
                halfRoundedUp(damage)
        )

        gameState.playerStamina =
            player.stamina
    }

    private fun reduceEnemyStaminaFromSloth(
        enemy: BattleEnemy,
        damage: Int
    ) {
        if (!hasRune(RuneIds.SLOTH)) {
            return
        }

        enemy.stamina = maxOf(
            0,
            enemy.stamina -
                halfRoundedUp(damage)
        )

        enemy.worldEntity.currentStamina =
            enemy.stamina
    }


    private fun damagePlayerFromEnemy(
        attacker: BattleEnemy,
        amount: Int
    ) {
        if (
            amount <= 0 ||
            player.isDefeated
        ) {
            return
        }

        val previousHealth =
            player.health

        damagePlayer(amount)

        val actualDamage = (
            previousHealth - player.health
            ).coerceAtLeast(0)

        reducePlayerStaminaFromSloth(
            actualDamage
        )

        /*
         * The damaged player reflects half the damage to the enemy.
         * The direct damage helper does not trigger Thorns again.
         */
        if (
            hasRune(RuneIds.THORNS) &&
            actualDamage > 0 &&
            !attacker.isDefeated
        ) {
            val reflected =
                halfRoundedUp(actualDamage)

            damageEnemyDirect(
                enemy = attacker,
                amount = reflected,
                applySloth = true
            )
        }
    }

    private fun damagePlayerDirect(
        amount: Int,
        applySloth: Boolean
    ) {
        if (
            amount <= 0 ||
            player.isDefeated
        ) {
            return
        }

        val previousHealth =
            player.health

        damagePlayer(amount)

        val actualDamage = (
            previousHealth - player.health
            ).coerceAtLeast(0)

        if (applySloth) {
            reducePlayerStaminaFromSloth(
                actualDamage
            )
        }

        /*
         * Deliberately do not trigger Thorns here.
         */
    }

    private fun damageEnemyDirect(
        enemy: BattleEnemy,
        amount: Int,
        applySloth: Boolean
    ) {
        if (
            amount <= 0 ||
            enemy.isDefeated
        ) {
            return
        }

        val previousHealth =
            enemy.health

        damageEnemy(
            enemy,
            amount
        )

        val actualDamage = (
            previousHealth - enemy.health
            ).coerceAtLeast(0)

        if (applySloth) {
            reduceEnemyStaminaFromSloth(
                enemy,
                actualDamage
            )
        }
    }

    private fun captureEffects(
        effects: Map<
            BattleEffectType,
            ActiveBattleEffect
            >
    ): MutableList<
        com.example.valhalla.data
        .BattleEffectSnapshotState
        > {
        return effects.values
            .filter {
                it.amount > 0
            }
            .map { effect ->
                com.example.valhalla.data
                    .BattleEffectSnapshotState()
                    .apply {
                        type =
                            effect.type.name

                        amount =
                            effect.amount
                    }
            }
            .toMutableList()
    }

    private fun restoreEffects(
        snapshots: List<
            com.example.valhalla.data
            .BattleEffectSnapshotState
            >,
        destination: MutableMap<
            BattleEffectType,
            ActiveBattleEffect
            >
    ) {
        destination.clear()

        snapshots.forEach { saved ->
            val type =
                BattleEffectType.fromId(
                    saved.type
                ) ?: return@forEach

            if (saved.amount > 0) {
                destination[type] =
                    ActiveBattleEffect(
                        type = type,
                        amount = saved.amount
                    )
            }
        }
    }

    private fun damageEnemyFromPlayer(
        enemy: BattleEnemy,
        amount: Int
    ): Int {
        if (
            amount <= 0 ||
            enemy.isDefeated
        ) {
            return 0
        }

        val previousHealth =
            enemy.health

        damageEnemy(
            enemy = enemy,
            amount = amount
        )

        val actualDamage = (
            previousHealth - enemy.health
            ).coerceAtLeast(0)

        if (actualDamage <= 0) {
            return 0
        }

        reduceEnemyStaminaFromSloth(
            enemy,
            actualDamage
        )

        val armoredAmount =
            PerkService
                .armoredAfterDamageAmount(
                    gameState
                )

        if (armoredAmount > 0) {
            grantPlayerBuff(
                type = BattleEffectType.ARMORED,
                amount = armoredAmount
            )
        }
        if (
            hasRune(RuneIds.THORNS) &&
            !player.isDefeated
        ) {
            val reflected =
                halfRoundedUp(actualDamage)

            damagePlayerDirect(
                amount = reflected,
                applySloth = true
            )
        }

        return actualDamage
    }

    fun captureSnapshot():
        BattleSnapshotState {

        return BattleSnapshotState().apply {
            schemaVersion = 1
            summonSequence =
                this@BattleController
                    .summonSequence
            location =
                gameState.location

            floor =
                gameState.currentFloor

            mapSeed =
                gameState.mapSeed

            worldId =
                world.id

            phase =
                this@BattleController
                    .phase.name

            roundNumber =
                this@BattleController
                    .roundNumber

            player =
                BattlePlayerSnapshotState()
                    .apply {
                        x =
                            this@BattleController
                                .player.position.x

                        y =
                            this@BattleController
                                .player.position.y

                        facing =
                            this@BattleController
                                .player.facing.name

                        health =
                            this@BattleController
                                .player.health

                        maxHealth =
                            this@BattleController
                                .player.maxHealth

                        stamina =
                            this@BattleController
                                .player.stamina

                        maxStamina =
                            this@BattleController
                                .player.maxStamina

                        movedThisTurn =
                            this@BattleController
                                .player.movedThisTurn

                        effects = captureEffects(
                            this@BattleController
                                .player.effects
                        )
                    }

            enemies =
                this@BattleController
                    .enemies
                    .map { enemy ->
                        BattleEnemySnapshotState()
                            .apply {
                                runtimeId =
                                    enemy.worldEntity
                                        .runtimeId
                                triggeredHealthThresholds =
                                    enemy.triggeredHealthThresholds
                                        .toMutableList()
                                x =
                                    enemy.position.x

                                y =
                                    enemy.position.y

                                facing =
                                    enemy.facing.name

                                health =
                                    enemy.health

                                maxHealth =
                                    enemy.maxHealth

                                stamina =
                                    enemy.stamina

                                maxStamina =
                                    enemy.maxStamina

                                active =
                                    enemy.worldEntity
                                        .active

                                joinedBattle =
                                    enemy.joinedBattle

                                pendingJoin =
                                    enemy.pendingJoin

                                effects =
                                    captureEffects(
                                        enemy.effects
                                    )
                            }
                    }
                    .toMutableList()

            battleOrderRuntimeIds =
                this@BattleController
                    .battleOrder
                    .filterNot {
                        it.isDefeated
                    }
                    .map {
                        it.worldEntity.runtimeId
                    }
                    .toMutableList()

            pendingEnemyRuntimeIds =
                this@BattleController
                    .enemies
                    .filter {
                        it.pendingJoin &&
                            !it.isDefeated
                    }
                    .map {
                        it.worldEntity.runtimeId
                    }
                    .toMutableList()

            abilityAvailableRounds =
                playerAbilityAvailableRound
                    .map { (abilityId, availableRound) ->

                        AbilityCooldownSnapshotState()
                            .apply {
                                this.abilityId =
                                    abilityId

                                this.availableRound =
                                    availableRound
                            }
                    }
                    .toMutableList()

            playerStates =
                this@BattleController
                    .playerStates
                    .toMutableList()

            acceleratedRoundPending =
                this@BattleController
                    .acceleratedRoundPending

            playerOnlyRoundActive =
                this@BattleController
                    .playerOnlyRoundActive

            extraPlayerTurnsRemaining =
                this@BattleController
                    .extraPlayerTurnsRemaining

            ruthlessnessLockedAbilityId =
                this@BattleController
                    .ruthlessnessLockedAbilityId
                    .orEmpty()

            statistics =
                BattleStatisticsSnapshotState()
                    .apply {
                        normalEnemiesDefeated =
                            this@BattleController
                                .statistics
                                .normalEnemiesDefeated

                        eliteEnemiesDefeated =
                            this@BattleController
                                .statistics
                                .eliteEnemiesDefeated

                        bossesDefeated =
                            this@BattleController
                                .statistics
                                .bossesDefeated

                        totalDamageDealt =
                            this@BattleController
                                .statistics
                                .totalDamageDealt

                        totalDamageReceived =
                            this@BattleController
                                .statistics
                                .totalDamageReceived
                    }
        }
    }

    fun snapshotMatches(
        snapshot: BattleSnapshotState
    ): Boolean {
        return snapshot.schemaVersion == 1 &&
            snapshot.location ==
            gameState.location &&
            snapshot.floor ==
            gameState.currentFloor &&
            snapshot.mapSeed ==
            gameState.mapSeed &&
            snapshot.worldId ==
            world.id
    }

    fun restoreSnapshot(
        snapshot: BattleSnapshotState
    ): Boolean {
        if (!snapshotMatches(snapshot)) {
            return false
        }

        val restoredPhase =
            runCatching {
                BattlePhase.valueOf(
                    snapshot.phase
                )
            }.getOrNull()
                ?: return false

        if (
            restoredPhase in setOf(
                BattlePhase.NOT_IN_BATTLE,
                BattlePhase.VICTORY,
                BattlePhase.DEFEAT
            )
        ) {
            return false
        }

        summonSequence =
            maxOf(
                snapshot.summonSequence,
                enemies.count {
                    it.worldEntity
                        .summonedByRuntimeId
                        .isNotBlank()
                }
            )
        phase = when (restoredPhase) {
            BattlePhase.ENEMY_TURNS,
            BattlePhase.ROUND_END ->
                BattlePhase.PLAYER_TURN

            else -> restoredPhase
        }

        roundNumber =
            snapshot.roundNumber
                .coerceAtLeast(1)

        player.position =
            GridPoint(
                snapshot.player.x,
                snapshot.player.y
            )

        player.facing =
            Direction.fromSaveValue(
                snapshot.player.facing
            )

        player.maxHealth =
            snapshot.player.maxHealth
                .coerceAtLeast(1)

        player.health =
            snapshot.player.health.coerceIn(
                0,
                player.maxHealth
            )

        player.maxStamina =
            snapshot.player.maxStamina
                .coerceAtLeast(0)

        player.stamina =
            snapshot.player.stamina.coerceIn(
                0,
                player.maxStamina
            )

        player.movedThisTurn =
            snapshot.player.movedThisTurn

        restoreEffects(
            snapshots =
                snapshot.player.effects,
            destination =
                player.effects
        )

        val enemiesById =
            enemies.associateBy {
                it.worldEntity.runtimeId
            }

        snapshot.enemies.forEach { saved ->
            val enemy =
                enemiesById[
                    saved.runtimeId
                ] ?: return@forEach
            enemy.triggeredHealthThresholds.clear()

            enemy.triggeredHealthThresholds +=
                saved.triggeredHealthThresholds
                    .filter {
                        it > 0
                    }
            enemy.position =
                GridPoint(
                    saved.x,
                    saved.y
                )

            enemy.facing =
                Direction.fromSaveValue(
                    saved.facing
                )

            enemy.health =
                saved.health.coerceIn(
                    0,
                    enemy.maxHealth
                )

            enemy.stamina =
                saved.stamina.coerceIn(
                    0,
                    enemy.maxStamina
                )

            enemy.worldEntity.active =
                saved.active &&
                    enemy.health > 0

            enemy.worldEntity.currentHealth =
                enemy.health

            enemy.worldEntity.currentStamina =
                enemy.stamina

            enemy.joinedBattle =
                saved.joinedBattle &&
                    !enemy.isDefeated

            enemy.pendingJoin =
                saved.pendingJoin &&
                    !enemy.isDefeated

            restoreEffects(
                snapshots =
                    saved.effects,
                destination =
                    enemy.effects
            )
        }

        battleOrder.clear()

        snapshot.battleOrderRuntimeIds
            .forEach { runtimeId ->
                val enemy =
                    enemiesById[runtimeId]
                        ?: return@forEach

                if (
                    !enemy.isDefeated &&
                    enemy !in battleOrder
                ) {
                    enemy.joinedBattle = true
                    enemy.pendingJoin = false
                    battleOrder += enemy
                }
            }

        snapshot.pendingEnemyRuntimeIds
            .forEach { runtimeId ->
                val enemy =
                    enemiesById[runtimeId]
                        ?: return@forEach

                if (
                    !enemy.isDefeated &&
                    enemy !in battleOrder
                ) {
                    enemy.joinedBattle = false
                    enemy.pendingJoin = true
                }
            }

        if (
            battleOrder.isEmpty() &&
            enemies.none {
                it.pendingJoin &&
                    !it.isDefeated
            }
        ) {
            return false
        }

        playerAbilityAvailableRound.clear()

        snapshot.abilityAvailableRounds
            .forEach { saved ->
                if (
                    saved.abilityId.isNotBlank() &&
                    saved.availableRound >
                    roundNumber
                ) {
                    playerAbilityAvailableRound[
                        saved.abilityId
                    ] = saved.availableRound
                }
            }

        playerStates.clear()

        snapshot.playerStates
            .filter {
                it.isNotBlank()
            }
            .forEach {
                playerStates +=
                    it.uppercase()
            }

        acceleratedRoundPending =
            snapshot.acceleratedRoundPending

        playerOnlyRoundActive =
            snapshot.playerOnlyRoundActive

        extraPlayerTurnsRemaining =
            snapshot.extraPlayerTurnsRemaining
                .coerceAtLeast(0)

        ruthlessnessLockedAbilityId =
            snapshot
                .ruthlessnessLockedAbilityId
                .takeIf {
                    it.isNotBlank()
                }

        statistics.normalEnemiesDefeated =
            snapshot.statistics
                .normalEnemiesDefeated
                .coerceAtLeast(0)

        statistics.eliteEnemiesDefeated =
            snapshot.statistics
                .eliteEnemiesDefeated
                .coerceAtLeast(0)

        statistics.bossesDefeated =
            snapshot.statistics
                .bossesDefeated
                .coerceAtLeast(0)

        statistics.totalDamageDealt =
            snapshot.statistics
                .totalDamageDealt
                .coerceAtLeast(0L)

        statistics.totalDamageReceived =
            snapshot.statistics
                .totalDamageReceived
                .coerceAtLeast(0L)

        syncPlayerState()

        events.onBattleStarted(
            battleOrder.toList()
        )

        if (
            phase ==
            BattlePhase.PLAYER_TURN
        ) {
            events.onPlayerTurnStarted(
                player
            )
        }

        return true
    }

    fun returnToExplorationAfterVictory() {
        if (phase != BattlePhase.VICTORY) {
            return
        }

        battleOrder.clear()

        enemies.forEach { enemy ->
            enemy.joinedBattle = false
            enemy.pendingJoin = false

            enemy.effects.clear()
        }

        player.effects.clear()
        player.movedThisTurn = false

        playerStates.clear()
        playerAbilityAvailableRound.clear()

        acceleratedRoundPending = false
        playerOnlyRoundActive = false
        extraPlayerTurnsRemaining = 0
        ruthlessnessLockedAbilityId = null

        resetBattleStatistics()

        roundNumber = 0
        phase = BattlePhase.NOT_IN_BATTLE

        terminalResultDispatched = false

        syncPlayerState()
    }

    private fun resetBattleStatistics() {
        statistics.normalEnemiesDefeated = 0
        statistics.eliteEnemiesDefeated = 0
        statistics.bossesDefeated = 0

        statistics.totalDamageDealt = 0L
        statistics.totalDamageReceived = 0L
    }

    private fun applyTerrainEntryToPlayer() {
        if (
            gameState
                .terrainNegationRingActive
        ) {
            return
        }

        val tile =
            world.tileAt(
                player.position
            ) ?: return

        if (
            tile.terrain ==
            TerrainType.SCORCHED_GROUND &&
            !hasRune(RuneIds.PURITY)
        ) {
            BattleEffectService.addEffect(
                effects = player.effects,
                type =
                    BattleEffectType.FLAME,
                amount = 1
            )
        }
    }

    private fun applyTerrainEntryToEnemy(
        enemy: BattleEnemy
    ) {
        val tile =
            world.tileAt(
                enemy.position
            ) ?: return

        if (
            tile.terrain ==
            TerrainType.SCORCHED_GROUND
        ) {
            BattleEffectService.addEffect(
                effects = enemy.effects,
                type = BattleEffectType.FLAME,
                amount = 1
            )
        }
    }

    private fun applyEndTurnTerrainToPlayer() {
        if (
            gameState
                .terrainNegationRingActive
        ) {
            return
        }

        val tile =
            world.tileAt(
                player.position
            ) ?: return

        if (
            tile.terrain ==
            TerrainType.SCORCHED_GROUND &&
            !hasRune(RuneIds.PURITY)
        ) {
            BattleEffectService.addEffect(
                effects = player.effects,
                type =
                    BattleEffectType.FLAME,
                amount = 1
            )
        }
    }

    private fun applyEndTurnTerrainToEnemy(
        enemy: BattleEnemy
    ) {
        val tile =
            world.tileAt(
                enemy.position
            ) ?: return

        if (
            tile.terrain ==
            TerrainType.SCORCHED_GROUND
        ) {
            BattleEffectService.addEffect(
                effects = enemy.effects,
                type = BattleEffectType.FLAME,
                amount = 1
            )
        }
    }

    private fun resolvedTargetEffects(
        ability: EnemyAbilityDefinition
    ): List<AbilityEffectDefinition> {
        if (ability.effects.isNotEmpty()) {
            return ability.effects
        }

        if (
            ability.effectId.isNotBlank() &&
            ability.effectAmount > 0
        ) {
            return listOf(
                AbilityEffectDefinition().apply {
                    effectId =
                        ability.effectId

                    amount =
                        ability.effectAmount

                    target = "TARGET"
                }
            )
        }

        return emptyList()
    }

    private fun applyEnemySelfEffects(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ) {
        /*
         * New selfEffects.
         */
        ability.selfEffects.forEach { effectDefinition ->

            val effectType =
                BattleEffectType.fromId(
                    effectDefinition.effectId
                ) ?: return@forEach

            BattleEffectService.addEffect(
                effects = enemy.effects,
                type = effectType,
                amount =
                    effectDefinition.amount
                        .coerceAtLeast(1)
            )
        }

        /*
         * Legacy enhancement effect.
         */
        if (
            ability.selfEffects.isEmpty() &&
            ability.type.equals(
                "ENHANCEMENT",
                ignoreCase = true
            ) &&
            ability.effectId.isNotBlank()
        ) {
            val effectType =
                BattleEffectType.fromId(
                    ability.effectId
                )

            if (effectType != null) {
                BattleEffectService.addEffect(
                    effects = enemy.effects,
                    type = effectType,
                    amount =
                        ability.effectAmount
                            .coerceAtLeast(1)
                )
            }
        }
    }

    private fun rangedEnemyAbilityAffectsPlayer(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ): Boolean {
        if (
            !AbilityGeometry
                .isWithinRangedRadius(
                    origin = enemy.position,
                    target = player.position,
                    radius =
                        ability.rangeRadius
                )
        ) {
            return false
        }

        return player.position in
            AbilityGeometry
                .rangedAffectedCells(
                    pattern =
                        ability.rangePattern,
                    target =
                        player.position
                )
    }

    private fun activeSummonCount(
        summoner: BattleEnemy,
        enemyId: String
    ): Int {
        return enemies.count { enemy ->
            !enemy.isDefeated &&
                enemy.worldEntity
                    .summonedByRuntimeId ==
                summoner.worldEntity.runtimeId &&
                enemy.worldEntity
                    .definitionId.equals(
                        enemyId,
                        ignoreCase = true
                    )
        }
    }

    private fun occupiedBattlePositions():
        Set<GridPoint> {

        return enemies
            .filterNot {
                it.isDefeated
            }
            .mapTo(
                mutableSetOf()
            ) {
                it.position
            }
    }

    private fun createSummonedEnemy(
        summoner: BattleEnemy,
        enemyId: String,
        position: GridPoint
    ): BattleEnemy {
        val definition =
            definitionsById[
                enemyId.lowercase()
            ] ?: error(
                "No summoned enemy definition exists for " +
                    "'$enemyId'."
            )

        summonSequence++
        val inheritedScalePercent =
            if (
                summoner.worldEntity.tier ==
                EntityTier.ELITE
            ) {
                200
            } else {
                100
            }
        val tier =
            runCatching {
                EntityTier.valueOf(
                    definition.tier.uppercase()
                )
            }.getOrElse {
                EntityTier.SPECIAL
            }

        val worldEntity =
            WorldEntity(
                definitionId =
                    definition.id,
                tier = tier,
                position = position,
                facing =
                    summoner.facing,
                active = true,
                currentHealth = -1,
                currentStamina = -1,
                alertBounds = null,
                runtimeId = buildString {
                    append("summon:")
                    append(
                        summoner.worldEntity
                            .runtimeId
                    )
                    append(":")
                    append(definition.id)
                    append(":")
                    append(summonSequence)
                },
                summonedByRuntimeId =
                    summoner.worldEntity
                        .runtimeId,
                inheritedScalePercent =
                    inheritedScalePercent
            )

        world.entities += worldEntity

        val battleEnemy =
            createBattleEnemy(
                worldEntity
            ).apply {
                joinedBattle = true
                pendingJoin = false
            }

        enemies += battleEnemy

        /*
         * Summons join at the end of battle order. Because enemy turn
         * iteration uses a copied list, they act starting next round.
         */
        battleOrder += battleEnemy

        events.onEnemySummoned(
            summoner = summoner,
            summoned = battleEnemy
        )

        return battleEnemy
    }

    private fun applyBattleStartWeaponSkills() {
        val catalog =
            skillCatalogOrNull() ?: return

        if (
            isCurrentWeapon("bow") &&
            SkillService.alwaysReadyUnlocked(
                gameState
            )
        ) {
            playerStates += "CHARGED"
        }
    }

    private fun executeSummons(
        summoner: BattleEnemy,
        summons: List<SummonDefinition>
    ) {
        summons.forEach { summon ->
            val requestedAmount =
                summon.amount.coerceAtLeast(0)

            repeat(requestedAmount) {
                val currentCount =
                    activeSummonCount(
                        summoner = summoner,
                        enemyId =
                            summon.enemyId
                    )

                if (
                    summon.maximumActive > 0 &&
                    currentCount >=
                    summon.maximumActive
                ) {
                    return@repeat
                }

                val position =
                    SummonPlacementService
                        .findPosition(
                            world = world,
                            summoner = summoner,
                            playerPosition =
                                player.position,
                            occupiedPositions =
                                occupiedBattlePositions(),
                            placement =
                                summon.placement,
                            random = random
                        )
                        ?: return@repeat

                createSummonedEnemy(
                    summoner = summoner,
                    enemyId =
                        summon.enemyId,
                    position = position
                )
            }
        }
    }

    private fun clearEnemyDebuffs(
        enemy: BattleEnemy
    ) {
        listOf(
            BattleEffectType.FRAGILE,
            BattleEffectType.WEAKNESS,
            BattleEffectType.FLAME,
            BattleEffectType.STUN
        ).forEach { effectType ->
            enemy.effects.remove(
                effectType
            )
        }

        events.onEnemyEffectsChanged(
            enemy
        )
    }

    private fun applyManaDrain(
        actualDamage: Int
    ) {
        if (
            actualDamage <= 0 ||
            !isCurrentWeapon("staff") ||
            player.isDefeated
        ) {
            return
        }

        val catalog =
            skillCatalogOrNull() ?: return

        val percent =
            SkillService.manaDrainPercent(
                state = gameState,
                catalog = catalog
            )

        if (percent <= 0) {
            return
        }

        val requestedHealing =
            kotlin.math.ceil(
                actualDamage *
                    percent /
                    100.0
            ).toInt()

        val previousHealth =
            player.health

        player.health = (
            player.health +
                requestedHealing
            ).coerceAtMost(
                player.maxHealth
            )

        gameState.playerHealth =
            player.health

        val appliedHealing =
            player.health - previousHealth

        if (appliedHealing > 0) {
            events.onPlayerHealed(
                amount = appliedHealing,
                remainingHealth =
                    player.health
            )
        }
    }

    private fun applyCrushingBlow(
        enemy: BattleEnemy,
        actualDamage: Int
    ) {
        if (
            actualDamage <= 0 ||
            enemy.isDefeated
        ) {
            return
        }

        val catalog =
            skillCatalogOrNull() ?: return

        val chance =
            SkillService.crushingBlowChance(
                state = gameState,
                catalog = catalog
            )

        val succeeds =
            SkillService.percentageRollSucceeds(
                percentage = chance,
                randomValue =
                    random.nextInt(100)
            )

        if (!succeeds) {
            return
        }

        enemy.stamina =
            (
                enemy.stamina - 1
                ).coerceAtLeast(0)

        enemy.worldEntity.currentStamina =
            enemy.stamina
        events.onEnemyStaminaChanged(
            enemy = enemy,
            remainingStamina =
                enemy.stamina
        )
    }

    private fun applyPiercingStrike(
        enemy: BattleEnemy,
        ability: WeaponAbilityDefinition,
        actualDamage: Int
    ) {
        if (
            actualDamage <= 0 ||
            enemy.isDefeated ||
            !isCurrentWeapon("lance") ||
            !ability.id.startsWith(
                "lance_",
                ignoreCase = true
            ) ||
            hasRune(RuneIds.PURITY)
        ) {
            return
        }

        val fragileAmount =
            SkillService.piercingStrikeFragile(
                gameState
            )

        if (fragileAmount <= 0) {
            return
        }
        val applied =
            applyPlayerDebuff(
                enemy = enemy,
                type = BattleEffectType.FRAGILE,
                amount = fragileAmount
            )

        if (!applied) {
            return
        }

        val threshold =
            SkillService
                .piercingStrikeExecuteThreshold(
                    gameState
                ) ?: return

        val currentFragile =
            enemy.effects[
                BattleEffectType.FRAGILE
            ]?.amount ?: 0

        if (
            currentFragile >= threshold &&
            !enemy.isDefeated
        ) {
            defeatEnemy(enemy)
        }
    }

    private fun applyEnemyAllyEffects(
        source: BattleEnemy,
        ability: EnemyAbilityDefinition
    ) {
        if (ability.allyEffects.isEmpty()) {
            return
        }

        ability.allyEffects.forEach { effectDefinition ->

            val type =
                BattleEffectType.fromId(
                    effectDefinition.effectId
                ) ?: return@forEach

            val targets =
                when (
                    effectDefinition.target
                        .uppercase()
                ) {
                    "SELF" ->
                        listOf(source)

                    "SUMMONER" -> {
                        val summonerId =
                            source.worldEntity
                                .summonedByRuntimeId

                        enemies.filter {
                            !it.isDefeated &&
                                it.worldEntity
                                    .runtimeId ==
                                summonerId
                        }
                    }

                    "ODIN" ->
                        enemies.filter {
                            !it.isDefeated &&
                                it.worldEntity
                                    .definitionId ==
                                "ending_odin"
                        }

                    "ALL_ALLIES" ->
                        enemies.filterNot {
                            it.isDefeated
                        }

                    else ->
                        emptyList()
                }

            targets.forEach { target ->
                BattleEffectService.addEffect(
                    effects = target.effects,
                    type = type,
                    amount =
                        effectDefinition.amount
                            .coerceAtLeast(1)
                )

                events.onEnemyEffectsChanged(
                    target
                )
            }
        }
    }

    private fun applyEnemyHealing(
        source: BattleEnemy,
        ability: EnemyAbilityDefinition
    ) {
        ability.healing.forEach { healing ->

            val targets =
                when (
                    healing.target.uppercase()
                ) {
                    "SELF" ->
                        listOf(source)

                    "SUMMONER" -> {
                        val summonerId =
                            source.worldEntity
                                .summonedByRuntimeId

                        enemies.filter {
                            !it.isDefeated &&
                                it.worldEntity
                                    .runtimeId ==
                                summonerId
                        }
                    }

                    "ODIN" ->
                        enemies.filter {
                            !it.isDefeated &&
                                it.worldEntity
                                    .definitionId ==
                                "ending_odin"
                        }

                    "ALL_ALLIES" ->
                        enemies.filterNot {
                            it.isDefeated
                        }

                    else ->
                        emptyList()
                }

            targets.distinct().forEach { target ->

                healEnemy(
                    enemy = target,
                    amount =
                        healing.amount
                )
            }
        }
    }

    private fun healEnemy(
        enemy: BattleEnemy,
        amount: Int
    ) {
        if (
            enemy.isDefeated ||
            amount <= 0
        ) {
            return
        }

        val previous =
            enemy.health

        enemy.health =
            (
                enemy.health + amount
                ).coerceAtMost(
                    enemy.maxHealth
                )

        enemy.worldEntity.currentHealth =
            enemy.health

        val applied =
            enemy.health - previous

        if (applied > 0) {
            events.onEnemyHealed(
                enemy = enemy,
                amount = applied,
                remainingHealth =
                    enemy.health
            )
        }
    }

    private fun rangedTeleportTarget(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition
    ): GridPoint? {
        if (!ability.teleportToTarget) {
            return null
        }

        val candidates =
            mutableListOf<GridPoint>()

        for (x in 0 until world.width) {
            for (y in 0 until world.height) {
                val point = GridPoint(x, y)

                if (
                    !AbilityGeometry
                        .isWithinRangedRadius(
                            origin =
                                enemy.position,
                            target = point,
                            radius =
                                ability.rangeRadius
                        )
                ) {
                    continue
                }

                if (
                    !canEnemyAbilityMoveTo(
                        enemy = enemy,
                        destination = point
                    )
                ) {
                    continue
                }

                val affected =
                    AbilityGeometry
                        .rangedAffectedCells(
                            pattern =
                                ability.rangePattern,
                            target = point
                        )

                if (player.position in affected) {
                    candidates += point
                }
            }
        }

        if (candidates.isEmpty()) {
            return null
        }

        val minimumDistance =
            candidates.minOf { point ->
                kotlin.math.abs(
                    point.x -
                        player.position.x
                ) +
                    kotlin.math.abs(
                        point.y -
                            player.position.y
                    )
            }

        return candidates
            .filter { point ->
                kotlin.math.abs(
                    point.x -
                        player.position.x
                ) +
                    kotlin.math.abs(
                        point.y -
                            player.position.y
                    ) == minimumDistance
            }
            .random(random)
    }

    private fun processHealthTriggers(
        enemy: BattleEnemy
    ) {
        if (enemy.isDefeated) {
            return
        }

        val definition =
            definitionsById[
                enemy.worldEntity.definitionId
            ] ?: return

        definition.healthTriggers
            .sortedByDescending {
                it.healthAtOrBelow
            }
            .forEach { trigger ->
                val threshold =
                    trigger.healthAtOrBelow

                if (
                    threshold <= 0 ||
                    enemy.health > threshold
                ) {
                    return@forEach
                }

                if (
                    trigger.triggerOnce &&
                    threshold in
                    enemy.triggeredHealthThresholds
                ) {
                    return@forEach
                }

                if (trigger.triggerOnce) {
                    enemy.triggeredHealthThresholds +=
                        threshold
                }

                executeSummons(
                    summoner = enemy,
                    summons = trigger.summons
                )
            }
    }

    private fun applyEnhancementPlayerEffects(
        ability: EnemyAbilityDefinition
    ) {
        if (
            player.isDefeated ||
            hasRune(RuneIds.PURITY)
        ) {
            return
        }

        ability.effects
            .filter {
                it.target.equals(
                    "PLAYER",
                    ignoreCase = true
                ) ||
                    it.target.equals(
                        "TARGET",
                        ignoreCase = true
                    )
            }
            .forEach { effect ->
                val type =
                    BattleEffectType.fromId(
                        effect.effectId
                    ) ?: return@forEach

                BattleEffectService.addEffect(
                    effects = player.effects,
                    type = type,
                    amount =
                        effect.amount
                            .coerceAtLeast(1)
                )
            }
    }

    private fun resolveEnemyDamagingExecution(
        enemy: BattleEnemy,
        ability: EnemyAbilityDefinition,
        aimDirection: Direction
    ): Boolean {
        if (
            enemy.isDefeated ||
            player.isDefeated
        ) {
            return false
        }

        enemy.facing = aimDirection

        if (
            ability.movementBeforeAttack > 0
        ) {
            moveEnemyForAbility(
                enemy = enemy,
                direction = aimDirection,
                tiles =
                    ability.movementBeforeAttack
            )
        }

        var selectedTarget =
            player.position

        if (
            ability.type.equals(
                "RANGED",
                ignoreCase = true
            ) &&
            ability.teleportToTarget
        ) {
            val destination =
                rangedTeleportTarget(
                    enemy,
                    ability
                ) ?: return false

            val from = enemy.position

            enemy.position = destination
            selectedTarget = destination

            events.onEnemyMoved(
                enemy = enemy,
                from = from,
                to = destination
            )

            applyTerrainEntryToEnemy(enemy)
        }

        val playerAffected =
            when {
                ability.type.equals(
                    "MELEE",
                    ignoreCase = true
                ) -> {
                    player.position in
                        AbilityGeometry
                            .meleeAffectedCells(
                                pattern =
                                    ability.rangePattern,
                                origin =
                                    enemy.position,
                                facing =
                                    enemy.facing,
                                originSymbols =
                                    setOf('E', 'P')
                            )
                }

                ability.type.equals(
                    "RANGED",
                    ignoreCase = true
                ) -> {
                    player.position in
                        AbilityGeometry
                            .rangedAffectedCells(
                                pattern =
                                    ability.rangePattern,
                                target =
                                    selectedTarget
                            )
                }

                else -> false
            }

        if (!playerAffected) {
            return false
        }

        events.onEnemyUsedAbility(
            enemy,
            ability
        )

        val prologueForcedDefeat =
            gameState.location ==
                GameState.LOCATION_PROLOGUE &&
                enemy.worldEntity
                    .definitionId ==
                "prologue_boss"

        if (prologueForcedDefeat) {
            val damage =
                player.health.coerceAtLeast(1)

            player.health = 0
            gameState.playerHealth = 0

            statistics.totalDamageReceived +=
                damage.toLong()

            events.onPlayerDamaged(
                damage,
                0
            )

            return true
        }

        val forcedMovement =
            if (ability.knockbackTiles > 0) {
                forceMovePlayer(
                    direction =
                        enemy.facing,
                    tiles =
                        ability.knockbackTiles
                )
            } else {
                null
            }

        val scaledBaseDamage =
            EnemyScaling.scale(
                baseValue =
                    ability.damage,
                scalingPercent =
                    enemy.scalingPercent
            )

        var damage =
            DamageCalculator.calculate(
                DamageContext(
                    baseDamage =
                        scaledBaseDamage,
                    abilityPercent = 100,
                    attackerEffects =
                        enemy.effects,
                    defenderEffects =
                        player.effects,
                    defenderHasMadnessRune =
                        hasRune(
                            RuneIds.MADNESS
                        )
                )
            )

        if (forcedMovement != null) {
            damage =
                DamageCalculator.multiplyRoundedUp(
                    value = damage,
                    percent =
                        forcedMovement
                            .damagePercent
                )

            if (
                forcedMovement
                    .bonusConditions > 0
            ) {
                events
                    .onPlayerForcedMovementCollision(
                        forcedMovement
                    )
            }
        }

        damagePlayerFromEnemy(
            attacker = enemy,
            amount = damage
        )

        if (
            !player.isDefeated &&
            !hasRune(RuneIds.PURITY)
        ) {
            resolvedTargetEffects(
                ability
            ).forEach { effect ->
                val type =
                    BattleEffectType.fromId(
                        effect.effectId
                    ) ?: return@forEach

                BattleEffectService.addEffect(
                    effects = player.effects,
                    type = type,
                    amount =
                        effect.amount
                            .coerceAtLeast(1)
                )
            }
        }

        applyEnemySelfEffects(
            enemy,
            ability
        )

        applyEnemyAllyEffects(
            source = enemy,
            ability = ability
        )

        applyEnemyHealing(
            source = enemy,
            ability = ability
        )

        executeSummons(
            summoner = enemy,
            summons = ability.summons
        )

        if (
            ability.movementAfterAttack > 0 &&
            !enemy.isDefeated
        ) {
            moveEnemyForAbility(
                enemy = enemy,
                direction =
                    enemy.facing,
                tiles =
                    ability.movementAfterAttack
            )
        }

        return true
    }

    fun addScriptedEnemy(
        worldEntity: WorldEntity
    ): BattleEnemy {
        val existing =
            enemies.firstOrNull {
                it.worldEntity.runtimeId ==
                    worldEntity.runtimeId
            }

        if (existing != null) {
            return existing
        }

        if (
            worldEntity !in world.entities
        ) {
            world.entities += worldEntity
        }

        val enemy =
            createBattleEnemy(worldEntity)

        enemies += enemy

        return enemy
    }

    fun enemyByRuntimeId(
        runtimeId: String
    ): BattleEnemy? {
        return enemies.firstOrNull {
            it.worldEntity.runtimeId ==
                runtimeId
        }
    }

    fun startScriptedBattle(
        runtimeIds: Collection<String>
    ): Boolean {
        if (
            phase !in setOf(
                BattlePhase.NOT_IN_BATTLE,
                BattlePhase.VICTORY
            )
        ) {
            return false
        }

        val selected = runtimeIds
            .mapNotNull(::enemyByRuntimeId)
            .filterNot {
                it.isDefeated
            }
            .distinct()

        if (selected.isEmpty()) {
            return false
        }

        terminalResultDispatched = false

        battleOrder.clear()

        enemies.forEach { enemy ->
            enemy.joinedBattle = false
            enemy.pendingJoin = false
            enemy.effects.clear()
        }

        selected.forEach { enemy ->
            enemy.joinedBattle = true
            battleOrder += enemy
        }

        player.effects.clear()
        playerStates.clear()
        playerAbilityAvailableRound.clear()

        roundNumber = 1
        phase = BattlePhase.PLAYER_TURN

        refreshRoundStamina()
        preparePlayerTurnsForRound()
        applyBattleStartWeaponSkills()
        applyBattleStartEffectSkills()
        player.movedThisTurn = false

        events.onBattleStarted(
            battleOrder.toList()
        )

        events.onPlayerTurnStarted(player)

        return true
    }

    private fun applyMomentum() {
        val catalog =
            skillCatalogOrNull() ?: return

        val amount =
            SkillService
                .momentumStrengthenAmount(
                    state = gameState,
                    catalog = catalog
                )

        if (amount <= 0) {
            return
        }

        grantPlayerBuff(
            type =
                BattleEffectType.STRENGTHEN,
            amount = amount
        )
    }

    private fun restoreAgileArrowsStamina() {
        if (!isCurrentWeapon("bow")) {
            return
        }

        val catalog =
            skillCatalogOrNull() ?: return

        val amount =
            SkillService.agileArrowsStamina(
                state = gameState,
                catalog = catalog
            )

        if (amount <= 0) {
            return
        }

        player.stamina = (
            player.stamina + amount
            ).coerceAtMost(
                player.maxStamina
            )

        gameState.playerStamina =
            player.stamina
    }

    fun setEnemyAiProfile(
        runtimeId: String,
        profile: String
    ): Boolean {
        val enemy =
            enemyByRuntimeId(runtimeId)
                ?: return false

        enemy.worldEntity.aiProfile =
            profile.trim()

        return true
    }

    fun setEnemyHealth(
        runtimeId: String,
        health: Int
    ): Boolean {
        val enemy =
            enemyByRuntimeId(runtimeId)
                ?: return false

        enemy.health =
            health.coerceIn(
                0,
                enemy.maxHealth
            )

        enemy.worldEntity.currentHealth =
            enemy.health

        if (enemy.health <= 0) {
            defeatEnemy(enemy)
        } else {
            events.onEnemyDamaged(
                enemy = enemy,
                amount = 0,
                remainingHealth =
                    enemy.health
            )
        }

        return true
    }

    fun forceEnemyAbility(
        runtimeId: String,
        abilityId: String
    ): Boolean {
        if (terminalResultDispatched) {
            return false
        }

        val enemy =
            enemyByRuntimeId(runtimeId)
                ?: return false

        if (enemy.isDefeated) {
            return false
        }

        val ability =
            enemy.abilities.firstOrNull {
                it.id.equals(
                    abilityId,
                    ignoreCase = true
                )
            } ?: return false

        enemy.stamina =
            maxOf(
                enemy.stamina,
                ability.staminaCost
            )

        useEnemyAbility(
            enemy,
            ability
        )

        syncPlayerState()

        if (player.isDefeated) {
            finishPlayerDefeat()
        }

        return true
    }

    fun forceEnemyMoveAwayFromPlayer(
        runtimeId: String,
        tiles: Int
    ): Int {
        val enemy =
            enemyByRuntimeId(runtimeId)
                ?: return 0

        if (enemy.isDefeated) {
            return 0
        }

        var moved = 0

        repeat(
            tiles.coerceAtLeast(0)
        ) {
            val direction =
                directionAwayFrom(
                    enemy.position,
                    player.position,
                    enemy.facing
                )

            val destination =
                enemy.position.moved(
                    direction
                )

            if (
                !canEnemyAbilityMoveTo(
                    enemy,
                    destination
                )
            ) {
                return moved
            }

            val from = enemy.position

            enemy.position =
                destination

            enemy.facing =
                direction

            applyTerrainEntryToEnemy(enemy)

            events.onEnemyMoved(
                enemy,
                from,
                destination
            )

            moved++
        }

        return moved
    }

    private fun directionAwayFrom(
        from: GridPoint,
        threat: GridPoint,
        fallback: Direction
    ): Direction {
        val deltaX =
            from.x - threat.x

        val deltaY =
            from.y - threat.y

        if (
            deltaX == 0 &&
            deltaY == 0
        ) {
            return fallback
        }

        return if (
            kotlin.math.abs(deltaX) >=
            kotlin.math.abs(deltaY)
        ) {
            if (deltaX >= 0) {
                Direction.RIGHT
            } else {
                Direction.LEFT
            }
        } else {
            if (deltaY >= 0) {
                Direction.UP
            } else {
                Direction.DOWN
            }
        }
    }

    private fun abilitiesAllowedByProfile(
        enemy: BattleEnemy
    ): List<EnemyAbilityDefinition> {
        val profile =
            enemy.worldEntity.aiProfile
                .trim()

        if (
            profile.startsWith(
                "ABILITY_ONLY:",
                ignoreCase = true
            )
        ) {
            val abilityId =
                profile.substringAfter(':')
                    .trim()

            return enemy.abilities.filter {
                it.id.equals(
                    abilityId,
                    ignoreCase = true
                )
            }
        }

        if (
            profile.equals(
                "SCRIPTED",
                ignoreCase = true
            )
        ) {
            return emptyList()
        }

        return enemy.abilities
    }

    private fun skillCatalogOrNull():
        SkillCatalog? {

        return skillCatalog
    }

    private fun isCurrentWeapon(
        weaponType: String
    ): Boolean {
        return gameState.equippedWeaponType.equals(
            weaponType,
            ignoreCase = true
        )
    }

    private fun playerSkillKnockback(
        ability: WeaponAbilityDefinition
    ): Int {
        if (!isCurrentWeapon("sword")) {
            return 0
        }

        return SkillService.swordSkillKnockback(
            state = gameState,
            abilityId = ability.id
        )
    }

    private fun lastStandDamageMultiplier():
        Int {

        val catalog =
            skillCatalogOrNull()
                ?: return 100

        val hasFragile =
            (
                player.effects[
                    BattleEffectType.FRAGILE
                ]?.amount ?: 0
                ) > 0

        if (!hasFragile) {
            return 100
        }

        val bonus =
            SkillService.lastStandDamageBonus(
                state = gameState,
                catalog = catalog
            )

        return 100 + bonus
    }

    private fun applyStickySituation(
        enemy: BattleEnemy,
        actualDamage: Int
    ) {
        if (
            actualDamage <= 0 ||
            enemy.isDefeated ||
            !SkillService
                .stickySituationUnlocked(
                    gameState
                )
        ) {
            return
        }

        applyPlayerDebuff(
            enemy = enemy,
            type = BattleEffectType.STUN,
            amount = 1
        )
    }
}
