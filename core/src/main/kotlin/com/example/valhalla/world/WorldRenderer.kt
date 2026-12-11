package com.example.valhalla.world

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.assets.GameAssets
import com.example.valhalla.graphics.EntityAnimationController
import com.example.valhalla.graphics.EntityAnimationFactory
import com.example.valhalla.graphics.FacingIndicator
import com.example.valhalla.graphics.GridPosition
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.example.valhalla.graphics.WeaponVisualType
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.example.valhalla.battle.BattleController
import com.example.valhalla.battle.BattleEffectType
import com.example.valhalla.battle.BattleEnemy
import com.example.valhalla.graphics.EntityVisualEffects
import com.example.valhalla.world.WorldEntity
import java.util.IdentityHashMap
import com.example.valhalla.data.definition.EntityDefinition


class WorldRenderer(
    private val assets: GameAssets,
    private var world: GeneratedWorld,
    private val enemyDefinitions:
    Map<String, EntityDefinition>,
    initialWeapon:
    WeaponVisualType? = null
) {
    private var playerAnimation =
        if (initialWeapon == null) {
            EntityAnimationFactory(
                assets
            ).createPlayerWithoutWeapon()
        } else {
            EntityAnimationFactory(
                assets
            ).createPlayer(
                initialWeapon
            )
        }
    private val normalAlertColor =
        Color(
            0.95f,
            0.80f,
            0.15f,
            0.10f
        )

    private val eliteAlertColor =
        Color(
            1f,
            0.45f,
            0.08f,
            0.13f
        )

    private val bossAlertColor =
        Color(
            0.95f,
            0.10f,
            0.10f,
            0.16f
        )
    private var battleController: BattleController? = null
    private val presentedEnemyHealth =
        IdentityHashMap<WorldEntity, Int>()

    private val presentedEnemyStamina =
        IdentityHashMap<WorldEntity, Int>()
    private val barTexture: Texture

    private data class EnemyVisual(
        val entity: WorldEntity,
        val animation: EntityAnimationController,
        val visualEffects: EntityVisualEffects =
            EntityVisualEffects(),

        var retainUntilDefeatEffect: Boolean = false,
        var retainedTime: Float = 0f,

        var renderX: Float =
            entity.position.x.toFloat(),

        var renderY: Float =
            entity.position.y.toFloat(),

        var movementStartX: Float =
            entity.position.x.toFloat(),

        var movementStartY: Float =
            entity.position.y.toFloat(),

        var movementTargetX: Float =
            entity.position.x.toFloat(),

        var movementTargetY: Float =
            entity.position.y.toFloat(),

        var movementElapsed: Float = 0f,
        var movementDuration: Float = 0f,
        var moving: Boolean = false,

        var visualPositionHeld: Boolean = false
    )

    private val statusFont = BitmapFont().apply {
        data.setScale(0.65f)
    }

    private val playerVisualEffects =
        EntityVisualEffects()

    private var playerRenderX =
        world.spawn.x.toFloat()

    private var playerRenderY =
        world.spawn.y.toFloat()

    private var playerMovementStartX =
        playerRenderX

    private var playerMovementStartY =
        playerRenderY

    private var playerMovementTargetX =
        playerRenderX

    private var playerMovementTargetY =
        playerRenderY

    private var playerMovementElapsed = 0f
    private var playerMovementDuration = 0f
    private var playerMovingVisually = false
    private var playerVisualPositionHeld = false
    private val scriptedInteractionNpcIds =
        mutableSetOf<String>()

    fun setScriptedInteractionNpcIds(
        runtimeIds: Set<String>
    ) {
        scriptedInteractionNpcIds.clear()
        scriptedInteractionNpcIds.addAll(
            runtimeIds
        )
    }

    fun setPlayerWeapon(
        weaponType: WeaponVisualType?
    ) {
        playerAnimation =
            if (weaponType == null) {
                EntityAnimationFactory(
                    assets
                ).createPlayerWithoutWeapon()
            } else {
                EntityAnimationFactory(
                    assets
                ).createPlayer(
                    weaponType
                )
            }
    }

    private val enemyVisuals = mutableListOf<EnemyVisual>()

    private val playerFacingIndicator = FacingIndicator(
        assets.texture(AssetPaths.Facing.PLAYER)
    )

    private val enemyFacingIndicator = FacingIndicator(
        assets.texture(AssetPaths.Facing.ENEMY)
    )
    private var playerPosition = world.spawn
    private var playerFacing = Direction.UP
    private val questReadyNpcIds =
        mutableSetOf<String>()

    private val questCompletedNpcIds =
        mutableSetOf<String>()

    init {
        val pixmap = Pixmap(
            1,
            1,
            Pixmap.Format.RGBA8888
        )

        try {
            pixmap.setColor(Color.WHITE)
            pixmap.fill()

            barTexture = Texture(pixmap)
        } finally {
            pixmap.dispose()
        }

        rebuildEnemyVisuals()
    }


    fun setWorld(
        newWorld: GeneratedWorld
    ) {
        world = newWorld

        playerPosition = world.spawn
        playerFacing = Direction.UP

        playerRenderX =
            playerPosition.x.toFloat()

        playerRenderY =
            playerPosition.y.toFloat()

        playerVisualPositionHeld = false
        playerMovingVisually = false

        battleController = null

        presentedEnemyHealth.clear()
        presentedEnemyStamina.clear()

        rebuildEnemyVisuals()
    }

    fun setPlayer(
        position: GridPoint,
        facing: Direction
    ) {
        playerPosition = position
        playerFacing = facing

        if (
            !playerVisualPositionHeld &&
            !playerMovingVisually
        ) {
            playerRenderX =
                position.x.toFloat()

            playerRenderY =
                position.y.toFloat()
        }
    }

    fun holdPlayerVisualPosition(
        position: GridPoint
    ) {
        if (playerVisualPositionHeld) {
            return
        }

        playerRenderX =
            position.x.toFloat()

        playerRenderY =
            position.y.toFloat()

        playerMovementStartX =
            playerRenderX

        playerMovementStartY =
            playerRenderY

        playerMovementTargetX =
            playerRenderX

        playerMovementTargetY =
            playerRenderY

        playerMovementElapsed = 0f
        playerMovementDuration = 0f
        playerMovingVisually = false
        playerVisualPositionHeld = true
    }

    fun animatePlayerMovement(
        from: GridPoint,
        to: GridPoint,
        duration: Float = 0.14f
    ) {
        playerVisualPositionHeld = true

        playerRenderX =
            from.x.toFloat()

        playerRenderY =
            from.y.toFloat()

        playerMovementStartX =
            from.x.toFloat()

        playerMovementStartY =
            from.y.toFloat()

        playerMovementTargetX =
            to.x.toFloat()

        playerMovementTargetY =
            to.y.toFloat()

        playerMovementElapsed = 0f

        playerMovementDuration =
            duration.coerceIn(
                0.05f,
                0.5f
            )

        playerMovingVisually = true
        playerAnimation.move()
    }

    fun update(delta: Float) {
        val safeDelta =
            delta.coerceIn(0f, 0.25f)

        playerAnimation.update(safeDelta)
        if (playerMovingVisually) {
            playerMovementElapsed +=
                safeDelta

            val progress = (
                playerMovementElapsed /
                    playerMovementDuration
                ).coerceIn(0f, 1f)

            val smooth =
                progress *
                    progress *
                    (3f - 2f * progress)

            playerRenderX =
                com.badlogic.gdx.math.MathUtils.lerp(
                    playerMovementStartX,
                    playerMovementTargetX,
                    smooth
                )

            playerRenderY =
                com.badlogic.gdx.math.MathUtils.lerp(
                    playerMovementStartY,
                    playerMovementTargetY,
                    smooth
                )

            if (progress >= 1f) {
                playerRenderX =
                    playerMovementTargetX

                playerRenderY =
                    playerMovementTargetY

                playerMovingVisually = false
                playerAnimation.idle()
            }
        } else if (!playerVisualPositionHeld) {
            playerRenderX =
                playerPosition.x.toFloat()

            playerRenderY =
                playerPosition.y.toFloat()
        }
        playerVisualEffects.update(safeDelta)

        enemyVisuals.forEach { visual ->
            visual.animation.update(safeDelta)
            visual.visualEffects.update(safeDelta)

            if (visual.moving) {
                visual.movementElapsed += safeDelta

                val progress = (
                    visual.movementElapsed /
                        visual.movementDuration
                    ).coerceIn(0f, 1f)

                /*
                 * Smoothstep avoids an abrupt start and stop.
                 */
                val smoothedProgress =
                    progress *
                        progress *
                        (3f - 2f * progress)

                visual.renderX =
                    com.badlogic.gdx.math.MathUtils.lerp(
                        visual.movementStartX,
                        visual.movementTargetX,
                        smoothedProgress
                    )

                visual.renderY =
                    com.badlogic.gdx.math.MathUtils.lerp(
                        visual.movementStartY,
                        visual.movementTargetY,
                        smoothedProgress
                    )

                if (progress >= 1f) {
                    visual.renderX =
                        visual.movementTargetX

                    visual.renderY =
                        visual.movementTargetY

                    visual.moving = false
                    visual.animation.idle()
                }
            } else if (
                visual.entity.active &&
                !visual.visualEffects.isDefeating &&
                !visual.visualPositionHeld
            ) {
                visual.renderX =
                    visual.entity.position.x.toFloat()

                visual.renderY =
                    visual.entity.position.y.toFloat()
            }

            if (visual.retainUntilDefeatEffect) {
                visual.retainedTime += safeDelta

                if (visual.retainedTime >= 2f) {
                    visual.retainUntilDefeatEffect = false

                    if (
                        !visual.visualEffects.isDefeating
                    ) {
                        visual.visualEffects.beginDefeat()
                    }
                }
            } else {
                visual.retainedTime = 0f
            }
        }
    }

    fun showPlayerMoving() {
        playerAnimation.move()
    }

    fun showPlayerIdle() {
        playerAnimation.idle()
    }

    fun render(
        batch: SpriteBatch,
        camera: OrthographicCamera,
        drawWorldEffects:
        ((SpriteBatch) -> Unit)? = null
    ) {
        batch.projectionMatrix =
            camera.combined

        batch.begin()

        drawTerrain(batch)

        /*
         * Alert overlays appear over floor tiles but below all world
         * entities and special blocks.
         */
        drawEnemyAlertTiles(batch)

        drawSpecialBlocks(batch)
        drawEntities(batch)
        drawFacingIndicators(batch)
        drawQuestMarkers(batch)

        drawWorldEffects?.invoke(batch)

        drawBattleBars(batch)

        batch.color = Color.WHITE
        batch.end()
    }

    private fun drawBattleBars(batch: SpriteBatch) {
        val controller = battleController ?: return

        if (!controller.isInBattle) {
            return
        }
        controller.allLivingEnemies()
            .filter { enemy ->
                enemy.joinedBattle ||
                    enemy.pendingJoin
            }
            .forEach { enemy ->
                val visual =
                    visualFor(enemy)

                val renderX =
                    visual?.renderX
                        ?: enemy.position.x.toFloat()

                val renderY =
                    visual?.renderY
                        ?: enemy.position.y.toFloat()

                val x =
                    renderX * TILE_SIZE

                val y =
                    renderY * TILE_SIZE +
                        TILE_SIZE + 4f
                val displayedHealth =
                    presentedEnemyHealth[
                        enemy.worldEntity
                    ] ?: enemy.health
                drawBar(
                    batch = batch,
                    x = x,
                    y = y,
                    width = TILE_SIZE,
                    height = 7f,
                    value = displayedHealth,
                    maximum = enemy.maxHealth,
                    color = Color.RED
                )
                val displayedStamina =
                    presentedEnemyStamina[
                        enemy.worldEntity
                    ] ?: enemy.stamina
                drawBar(
                    batch = batch,
                    x = x,
                    y = y - 9f,
                    width = TILE_SIZE,
                    height = 6f,
                    value = displayedStamina,
                    maximum = enemy.maxStamina,
                    color = Color(
                        0.22f,
                        0.72f,
                        0.95f,
                        1f
                    )
                )

                drawEnemyEffects(
                    batch,
                    enemy,
                    x,
                    y + 10f
                )
            }
    }

    private fun drawBar(
        batch: SpriteBatch,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        value: Int,
        maximum: Int,
        color: Color
    ) {
        batch.color = Color(
            0.08f,
            0.08f,
            0.08f,
            0.92f
        )

        batch.draw(
            barTexture,
            x,
            y,
            width,
            height
        )

        val ratio = if (maximum <= 0) {
            0f
        } else {
            value.toFloat()
                .div(maximum)
                .coerceIn(0f, 1f)
        }

        batch.color = color

        batch.draw(
            barTexture,
            x,
            y,
            width * ratio,
            height
        )

        batch.color = Color.WHITE

        statusFont.draw(
            batch,
            "$value/$maximum",
            x,
            y + height + 2f,
            width,
            com.badlogic.gdx.utils.Align.center,
            false
        )
    }

    private fun drawEnemyEffects(
        batch: SpriteBatch,
        enemy: BattleEnemy,
        startX: Float,
        y: Float
    ) {
        var x = startX

        enemy.effects.values.forEach { effect ->
            val iconPath = when (effect.type) {
                BattleEffectType.STRENGTHEN ->
                    AssetPaths.EffectIcon.STRENGTHEN

                BattleEffectType.ARMORED ->
                    AssetPaths.EffectIcon.ARMORED

                BattleEffectType.FRAGILE ->
                    AssetPaths.EffectIcon.FRAGILE

                BattleEffectType.WEAKNESS ->
                    AssetPaths.EffectIcon.WEAKNESS

                BattleEffectType.FLAME ->
                    AssetPaths.EffectIcon.FLAME

                BattleEffectType.STUN ->
                    AssetPaths.EffectIcon.STUN
            }

            batch.draw(
                texture(iconPath),
                x,
                y,
                15f,
                15f
            )

            statusFont.draw(
                batch,
                "x${effect.amount}",
                x + 11f,
                y + 13f
            )

            x += 31f
        }
    }

    fun dispose() {
        barTexture.dispose()
        statusFont.dispose()
    }

    fun showPlayerAttack() {
        playerAnimation.attack()
    }


    private fun drawTerrain(
        batch: SpriteBatch
    ) {
        for (x in 0 until world.width) {
            for (y in 0 until world.height) {
                val tile =
                    world.tiles[x][y]

                val texturePath =
                    AssetPaths.Terrain.textureFor(
                        tile.terrainId
                    )

                batch.draw(
                    texture(texturePath),
                    x * TILE_SIZE,
                    y * TILE_SIZE,
                    TILE_SIZE,
                    TILE_SIZE
                )
            }
        }
    }

    private fun drawSpecialBlocks(batch: SpriteBatch) {
        world.specialBlocks
            .filter { it.active }
            .forEach { block ->
                val x = block.position.x * TILE_SIZE
                val y = block.position.y * TILE_SIZE

                if (block.type == SpecialBlockType.NPC) {
                    val npcTexture = when (block.id) {
                        "dwarf" ->
                            texture(AssetPaths.Special.DWARF)

                        "merchant" ->
                            texture(AssetPaths.Special.MERCHANT)

                        "pixie",
                        "pixie2",
                        "prologue_pixie",
                        "hall_guide_pixie",
                        "ending_pixie" ->
                            texture(
                                AssetPaths.Special.PIXIE
                            )

                        "saehrimnir" ->
                            texture(
                                AssetPaths.Special.SAEHRIMNIR
                            )

                        "weapon_destroyer_9000" ->
                            texture(
                                AssetPaths.Special
                                    .WEAPON_DESTROYER_9000
                            )

                        "tyr" ->
                            texture(AssetPaths.Special.TYR)

                        "ullr" ->
                            texture(AssetPaths.Special.ULLR)

                        "njoror" ->
                            texture(AssetPaths.Special.NJOROR)

                        "magni" ->
                            texture(AssetPaths.Special.MAGNI)

                        "modi" ->
                            texture(AssetPaths.Special.MODI)

                        else ->
                            texture(AssetPaths.Special.ODIN)
                    }

                    batch.draw(
                        firstSquareFrame(npcTexture),
                        x,
                        y,
                        TILE_SIZE,
                        TILE_SIZE
                    )

                    return@forEach
                }

                val blockTexture = when (block.type) {
                    SpecialBlockType.NORMAL_CHEST ->
                        texture(AssetPaths.Special.NORMAL_CHEST)

                    SpecialBlockType.GREAT_CHEST ->
                        texture(AssetPaths.Special.GREAT_CHEST)

                    SpecialBlockType.PORTAL ->
                        texture(
                            if (world.portalOpen) {
                                AssetPaths.Terrain.PORTAL_OPEN
                            } else {
                                AssetPaths.Terrain.PORTAL_CLOSED
                            }
                        )

                    SpecialBlockType.SPAWN ->
                        texture(AssetPaths.Terrain.SPAWN_MARKER)

                    SpecialBlockType.NPC ->
                        return@forEach
                }

                batch.draw(
                    blockTexture,
                    x,
                    y,
                    TILE_SIZE,
                    TILE_SIZE
                )
            }
    }

    private fun drawEntities(batch: SpriteBatch) {
        enemyVisuals.forEach { visual ->
            val shouldDraw =
                visual.entity.active ||
                    visual.retainUntilDefeatEffect ||
                    visual.visualEffects.isDefeating

            if (!shouldDraw) {
                return@forEach
            }

            val previous = batch.color.cpy()
            batch.color =
                visual.visualEffects.drawColor()

            batch.draw(
                visual.animation.currentFrame(),
                visual.renderX * TILE_SIZE,
                visual.renderY * TILE_SIZE,
                TILE_SIZE,
                TILE_SIZE
            )

            batch.color = previous
        }

        val previous = batch.color.cpy()
        batch.color = playerVisualEffects.drawColor()

        val playerRenderSize =
            TILE_SIZE * PLAYER_RENDER_SCALE

        val playerOffset =
            (playerRenderSize - TILE_SIZE
                ) / 2f

        batch.draw(
            playerAnimation.currentFrame(),
            playerRenderX *
                TILE_SIZE -
                playerOffset,
            playerRenderY *
                TILE_SIZE - playerOffset,
            playerRenderSize,
            playerRenderSize
        )
        batch.color = previous
    }

    fun releaseHeldPlayerPosition() {
        playerVisualPositionHeld = false

        if (!playerMovingVisually) {
            playerRenderX =
                playerPosition.x.toFloat()

            playerRenderY =
                playerPosition.y.toFloat()
        }
    }

    fun retainDefeatedEnemy(
        enemy: BattleEnemy
    ) {
        enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }?.let { visual ->
            visual.retainUntilDefeatEffect = true
            visual.retainedTime = 0f
        }
    }

    private fun drawFacingIndicators(batch: SpriteBatch) {
        enemyVisuals
            .filter { it.entity.active }
            .forEach { visual ->
                enemyFacingIndicator.draw(
                    batch = batch,
                    entityPosition = GridPosition(
                        visual.entity.position.x,
                        visual.entity.position.y
                    ),
                    direction = visual.entity.facing,
                    tileSize = TILE_SIZE,
                    worldWidth = world.width,
                    worldHeight = world.height
                )
            }

        playerFacingIndicator.draw(
            batch = batch,
            entityPosition = GridPosition(
                playerPosition.x,
                playerPosition.y
            ),
            direction = playerFacing,
            tileSize = TILE_SIZE,
            worldWidth = world.width,
            worldHeight = world.height
        )
    }

    private fun rebuildEnemyVisuals() {
        enemyVisuals.clear()

        val factory =
            EntityAnimationFactory(assets)

        world.entities.forEach { entity ->
            val definition =
                enemyDefinitions[
                    entity.definitionId
                ] ?: error(
                    "No renderer definition exists for " +
                        "'${entity.definitionId}'."
                )

            enemyVisuals += EnemyVisual(
                entity = entity,
                animation =
                    factory.createStaticEnemy(
                        definition.sprite
                    ),
                renderX =
                    entity.position.x.toFloat(),
                renderY =
                    entity.position.y.toFloat(),
                movementStartX =
                    entity.position.x.toFloat(),
                movementStartY =
                    entity.position.y.toFloat(),
                movementTargetX =
                    entity.position.x.toFloat(),
                movementTargetY =
                    entity.position.y.toFloat()
            )
        }
    }

    fun synchronizeEnemyPosition(
        enemy: BattleEnemy
    ) {
        enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }?.let { visual ->
            visual.renderX =
                enemy.position.x.toFloat()

            visual.renderY =
                enemy.position.y.toFloat()

            visual.movementStartX =
                visual.renderX

            visual.movementStartY =
                visual.renderY

            visual.movementTargetX =
                visual.renderX

            visual.movementTargetY =
                visual.renderY

            visual.movementElapsed = 0f
            visual.movementDuration = 0f
            visual.moving = false
            visual.visualPositionHeld = false
        }
    }

    private fun texture(path: String): Texture {
        return assets.texture(path)
    }

    private fun firstSquareFrame(
        texture: Texture
    ): TextureRegion {
        val frameSize = texture.height

        require(texture.width % frameSize == 0) {
            "Expected a horizontal strip of square frames, but got " +
                "${texture.width}x${texture.height}."
        }

        return TextureRegion(
            texture,
            0,
            0,
            frameSize,
            frameSize
        )
    }

    fun setBattleController(
        controller: BattleController?
    ) {
        battleController = controller

        presentedEnemyHealth.clear()
        presentedEnemyStamina.clear()

        controller
            ?.allLivingEnemies()
            ?.forEach { enemy ->
                presentedEnemyHealth[
                    enemy.worldEntity
                ] = enemy.health

                presentedEnemyStamina[
                    enemy.worldEntity
                ] = enemy.stamina
            }
    }

    fun setPresentedEnemyHealth(
        enemy: BattleEnemy,
        health: Int
    ) {
        presentedEnemyHealth[
            enemy.worldEntity
        ] = health.coerceIn(
            0,
            enemy.maxHealth
        )
    }

    fun setPresentedEnemyStamina(
        enemy: BattleEnemy,
        stamina: Int
    ) {
        presentedEnemyStamina[
            enemy.worldEntity
        ] = stamina.coerceIn(
            0,
            enemy.maxStamina
        )
    }

    fun synchronizePresentedEnemyStatus(
        enemy: BattleEnemy
    ) {
        setPresentedEnemyHealth(
            enemy,
            enemy.health
        )

        setPresentedEnemyStamina(
            enemy,
            enemy.stamina
        )
    }

    fun synchronizeAllPresentedBattleStatus() {
        val controller =
            battleController ?: return

        controller
            .allLivingEnemies()
            .forEach { enemy ->
                synchronizePresentedEnemyStatus(
                    enemy
                )
            }
    }

    fun flashPlayer() {
        playerVisualEffects.triggerHitFlash()
    }

    fun flashEnemy(enemy: BattleEnemy) {
        enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }?.visualEffects?.triggerHitFlash()
    }

    fun defeatEnemy(
        enemy: BattleEnemy
    ) {
        setPresentedEnemyHealth(
            enemy,
            0
        )

        enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }?.let { visual ->
            visual.retainUntilDefeatEffect = false
            visual.retainedTime = 0f
            visual.visualEffects.beginDefeat()
        }
        presentedEnemyStamina.remove(
            enemy.worldEntity
        )
    }

    fun playEnemyAttack(enemy: BattleEnemy) {
        enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }?.animation?.attack()
    }

    fun showEnemyMoving(
        enemy: BattleEnemy
    ) {
        enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }?.animation?.move()
    }

    fun showEnemyIdle(
        enemy: BattleEnemy
    ) {
        enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }?.animation?.idle()
    }

    fun setQuestReadyNpcIds(
        npcIds: Set<String>
    ) {
        questReadyNpcIds.clear()

        npcIds.forEach { npcId ->
            questReadyNpcIds +=
                npcId.lowercase()
        }
    }

    private fun visualFor(
        enemy: BattleEnemy
    ): EnemyVisual? {
        return enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        }
    }

    private fun drawQuestReadyMarkers(
        batch: SpriteBatch
    ) {
        if (questReadyNpcIds.isEmpty()) {
            return
        }

        val icon = assets.texture(
            AssetPaths.Ui.ICON_ACTIVE_QUEST
        )

        val iconSize =
            TILE_SIZE * 0.42f

        world.specialBlocks
            .asSequence()
            .filter { block ->
                block.active &&
                    block.type ==
                    SpecialBlockType.NPC &&
                    block.id.lowercase() in
                    questReadyNpcIds
            }
            .forEach { block ->
                val x =
                    block.position.x *
                        TILE_SIZE +
                        (
                            TILE_SIZE -
                                iconSize
                            ) / 2f

                val y =
                    block.position.y *
                        TILE_SIZE +
                        TILE_SIZE -
                        iconSize * 0.45f

                batch.draw(
                    icon,
                    x,
                    y,
                    iconSize,
                    iconSize
                )
            }
    }

    fun setQuestMarkerNpcIds(
        readyToGrantNpcIds: Set<String>,
        readyToCompleteNpcIds: Set<String>
    ) {
        questReadyNpcIds.clear()
        questCompletedNpcIds.clear()

        readyToGrantNpcIds.forEach { npcId ->
            questReadyNpcIds +=
                npcId.lowercase()
        }

        readyToCompleteNpcIds.forEach { npcId ->
            questCompletedNpcIds +=
                npcId.lowercase()
        }
    }

    private fun drawQuestMarkers(
        batch: SpriteBatch
    ) {
        if (
            questReadyNpcIds.isEmpty() &&
            questCompletedNpcIds.isEmpty()
        ) {
            return
        }

        val activeQuestIcon =
            assets.texture(
                AssetPaths.Ui.ICON_ACTIVE_QUEST
            )

        val completedQuestIcon =
            assets.texture(
                AssetPaths.Ui.ICON_COMPLETED_QUEST
            )

        val iconSize =
            TILE_SIZE * 0.42f

        world.specialBlocks
            .asSequence()
            .filter { block ->
                block.active &&
                    block.type ==
                    SpecialBlockType.NPC
            }
            .forEach { block ->

                val npcId =
                    block.id.lowercase()

                val scriptedReady =
                    block.runtimeId in
                        scriptedInteractionNpcIds

                val icon = when {
                    scriptedReady ->
                        activeQuestIcon

                    npcId in questCompletedNpcIds ->
                        completedQuestIcon

                    npcId in questReadyNpcIds ->
                        activeQuestIcon

                    else -> null
                } ?: return@forEach

                val x =
                    block.position.x *
                        TILE_SIZE +
                        (
                            TILE_SIZE -
                                iconSize
                            ) / 2f

                val y =
                    block.position.y *
                        TILE_SIZE +
                        TILE_SIZE -
                        iconSize * 0.45f

                batch.draw(
                    icon,
                    x,
                    y,
                    iconSize,
                    iconSize
                )
            }
    }

    fun animateEnemyMovement(
        enemy: BattleEnemy,
        from: GridPoint,
        to: GridPoint,
        duration: Float = 0.16f
    ) {
        val visual = enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        } ?: return

        visual.visualPositionHeld = true

        visual.renderX =
            from.x.toFloat()

        visual.renderY =
            from.y.toFloat()

        visual.movementStartX =
            from.x.toFloat()

        visual.movementStartY =
            from.y.toFloat()

        visual.movementTargetX =
            to.x.toFloat()

        visual.movementTargetY =
            to.y.toFloat()

        visual.movementElapsed = 0f

        visual.movementDuration =
            duration.coerceIn(
                0.05f,
                0.5f
            )

        visual.moving = true
        visual.animation.move()
    }

    fun releaseHeldEnemyPositions() {
        enemyVisuals.forEach { visual ->
            visual.visualPositionHeld = false

            /*
             * If no interpolation is active, synchronize immediately.
             * If it is still active, allow it to finish naturally.
             */
            if (!visual.moving) {
                visual.renderX =
                    visual.entity.position.x.toFloat()

                visual.renderY =
                    visual.entity.position.y.toFloat()

                visual.movementStartX =
                    visual.renderX

                visual.movementStartY =
                    visual.renderY

                visual.movementTargetX =
                    visual.renderX

                visual.movementTargetY =
                    visual.renderY
            }
        }
    }

    fun holdEnemyVisualPosition(
        enemy: BattleEnemy,
        position: GridPoint
    ) {
        val visual = enemyVisuals.firstOrNull {
            it.entity === enemy.worldEntity
        } ?: return

        /*
         * Only the first movement callback establishes the visual
         * starting point. Later callbacks may already describe the
         * second or third tile of the same logical movement sequence.
         */
        if (visual.visualPositionHeld) {
            return
        }

        visual.renderX =
            position.x.toFloat()

        visual.renderY =
            position.y.toFloat()

        visual.movementStartX =
            visual.renderX

        visual.movementStartY =
            visual.renderY

        visual.movementTargetX =
            visual.renderX

        visual.movementTargetY =
            visual.renderY

        visual.movementElapsed = 0f
        visual.movementDuration = 0f
        visual.moving = false
        visual.visualPositionHeld = true
    }

    fun addEnemyVisual(
        enemy: BattleEnemy
    ) {
        if (
            enemyVisuals.any {
                it.entity ===
                    enemy.worldEntity
            }
        ) {
            return
        }

        val definition =
            enemyDefinitions[
                enemy.worldEntity
                    .definitionId
            ] ?: error(
                "No renderer definition exists for summoned " +
                    "enemy '${enemy.worldEntity.definitionId}'."
            )

        val animation =
            EntityAnimationFactory(assets)
                .createStaticEnemy(
                    definition.sprite
                )

        enemyVisuals += EnemyVisual(
            entity =
                enemy.worldEntity,
            animation =
                animation,
            renderX =
                enemy.position.x.toFloat(),
            renderY =
                enemy.position.y.toFloat(),
            movementStartX =
                enemy.position.x.toFloat(),
            movementStartY =
                enemy.position.y.toFloat(),
            movementTargetX =
                enemy.position.x.toFloat(),
            movementTargetY =
                enemy.position.y.toFloat()
        )

        setPresentedEnemyHealth(
            enemy,
            enemy.health
        )

        setPresentedEnemyStamina(
            enemy,
            enemy.stamina
        )
    }

    private fun alertCellsFor(
        entity: WorldEntity
    ): Set<GridPoint> {
        if (!entity.active) {
            return emptySet()
        }

        /*
         * Scripted and summoned Special enemies do not use ordinary
         * exploration alerts.
         */
        if (
            entity.tier ==
            EntityTier.SPECIAL
        ) {
            return emptySet()
        }

        if (
            entity.tier ==
            EntityTier.BOSS &&
            entity.alertBounds != null
        ) {
            return alertCellsInBounds(
                requireNotNull(
                    entity.alertBounds
                )
            )
        }

        val definition =
            enemyDefinitions[
                entity.definitionId
            ] ?: return emptySet()

        val radius =
            definition.alertRange
                .coerceAtLeast(0)

        val result =
            mutableSetOf<GridPoint>()

        for (
        x in
        entity.position.x - radius..
            entity.position.x + radius
        ) {
            for (
            y in
            entity.position.y - radius..
                entity.position.y + radius
            ) {
                val point =
                    GridPoint(x, y)

                if (
                    world.isInside(point) &&
                    world.tileAt(point)
                        ?.isWalkable == true
                ) {
                    result += point
                }
            }
        }

        return result
    }

    private fun alertCellsInBounds(
        bounds: GridBounds
    ): Set<GridPoint> {
        val result =
            mutableSetOf<GridPoint>()

        for (
        x in
        bounds.minX..bounds.maxX
        ) {
            for (
            y in
            bounds.minY..bounds.maxY
            ) {
                val point =
                    GridPoint(x, y)

                if (
                    world.isInside(point) &&
                    world.tileAt(point)
                        ?.isWalkable == true
                ) {
                    result += point
                }
            }
        }

        return result
    }

    private fun shouldDrawAlertFor(
        entity: WorldEntity
    ): Boolean {
        if (!entity.active) {
            return false
        }

        val controller =
            battleController ?: return true

        if (!controller.isInBattle) {
            return true
        }

        val runtimeEnemy =
            controller.allLivingEnemies()
                .firstOrNull {
                    it.worldEntity === entity
                } ?: return false


        return !runtimeEnemy.joinedBattle &&
            !runtimeEnemy.pendingJoin
    }

    private fun drawEnemyAlertTiles(
        batch: SpriteBatch
    ) {
        world.entities
            .asSequence()
            .filter(::shouldDrawAlertFor)
            .forEach { entity ->
                val color =
                    when (entity.tier) {
                        EntityTier.NORMAL ->
                            normalAlertColor

                        EntityTier.ELITE ->
                            eliteAlertColor

                        EntityTier.BOSS ->
                            bossAlertColor

                        EntityTier.SPECIAL ->
                            return@forEach
                    }

                val previousColor =
                    batch.color.cpy()

                batch.color = color

                alertCellsFor(entity)
                    .forEach { point ->
                        batch.draw(
                            barTexture,
                            point.x * TILE_SIZE,
                            point.y * TILE_SIZE,
                            TILE_SIZE,
                            TILE_SIZE
                        )
                    }

                batch.color =
                    previousColor
            }
    }

    companion object {
        const val TILE_SIZE = 64f
        const val PLAYER_RENDER_SCALE =
            2.3f
    }
}
