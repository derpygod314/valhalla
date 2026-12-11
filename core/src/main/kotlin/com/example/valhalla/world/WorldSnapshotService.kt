package com.example.valhalla.world

import com.badlogic.gdx.Gdx
import com.example.valhalla.data.EntitySnapshotState
import com.example.valhalla.data.FloorSnapshotState
import com.example.valhalla.data.GameState
import com.example.valhalla.data.SpecialBlockSnapshotState

object WorldSnapshotService {

    fun capture(
        state: GameState,
        world: GeneratedWorld
    ): FloorSnapshotState {
        WorldIdentityService.ensureIds(
            world
        )

        return FloorSnapshotState().apply {
            schemaVersion = 1

            location = state.location
            floor = state.currentFloor
            mapSeed = state.mapSeed
            worldId = world.id

            portalOpen = world.portalOpen

            entities = world.entities.map { entity ->

                EntitySnapshotState().apply {
                    runtimeId =
                        entity.runtimeId
                    tier =
                        entity.tier.name
                    inheritedScalePercent =
                        entity.inheritedScalePercent
                    summonedByRuntimeId =
                        entity.summonedByRuntimeId
                    definitionId =
                        entity.definitionId

                    x = entity.position.x
                    y = entity.position.y
                    aiProfile =
                        entity.aiProfile
                    facing =
                        entity.facing.name

                    active =
                        entity.active

                    health =
                        entity.currentHealth

                    stamina =
                        entity.currentStamina
                }
            }.toMutableList()

            specialBlocks =
                world.specialBlocks.map { block ->

                    SpecialBlockSnapshotState()
                        .apply {
                            runtimeId =
                                block.runtimeId

                            type =
                                block.type.name

                            contentId =
                                block.id

                            x =
                                block.position.x

                            y =
                                block.position.y

                            active =
                                block.active
                        }
                }.toMutableList()

        }
    }

    fun matchesCurrentFloor(
        snapshot: FloorSnapshotState?,
        state: GameState,
        world: GeneratedWorld
    ): Boolean {
        if (snapshot == null) {
            return false
        }

        return snapshot.schemaVersion == 1 &&
            snapshot.location ==
            state.location &&
            snapshot.floor ==
            state.currentFloor &&
            snapshot.mapSeed ==
            state.mapSeed &&
            snapshot.worldId ==
            world.id
    }

    fun apply(
        snapshot: FloorSnapshotState,
        world: GeneratedWorld
    ) {
        WorldIdentityService.ensureIds(
            world
        )

        world.portalOpen =
            snapshot.portalOpen
        snapshot.entities.forEach { saved ->
            val exists =
                world.entities.any {
                    it.runtimeId ==
                        saved.runtimeId
                }

            if (!exists) {
                val tier =
                    runCatching {
                        EntityTier.valueOf(
                            saved.tier.uppercase()
                        )
                    }.getOrElse {
                        EntityTier.SPECIAL
                    }

                world.entities += WorldEntity(
                    definitionId =
                        saved.definitionId,
                    tier = tier,
                    position =
                        GridPoint(
                            saved.x,
                            saved.y
                        ),
                    facing =
                        Direction.fromSaveValue(
                            saved.facing
                        ),
                    active =
                        saved.active,
                    currentHealth =
                        saved.health,
                    currentStamina =
                        saved.stamina,
                    runtimeId =
                        saved.runtimeId,
                    summonedByRuntimeId =
                        saved.summonedByRuntimeId
                )
            }
        }
        val entitiesById =
            world.entities.associateBy {
                it.runtimeId
            }

        val occupiedPositions =
            mutableSetOf<GridPoint>()

        snapshot.entities.forEach { saved ->
            val entity =
                entitiesById[
                    saved.runtimeId
                ] ?: return@forEach

            val restoredPosition =
                GridPoint(
                    saved.x,
                    saved.y
                )

            val positionIsValid =
                world.isInside(
                    restoredPosition
                ) &&
                    world.tileAt(
                        restoredPosition
                    )?.terrain ==
                    TerrainType.FLOOR &&
                    (
                        !saved.active ||
                            occupiedPositions.add(
                                restoredPosition
                            )
                        )

            if (!positionIsValid) {
                Gdx.app.error(
                    "WorldSnapshot",
                    "Skipped invalid restored position for " +
                        "'${saved.runtimeId}'."
                )

                return@forEach
            }

            entity.position =
                restoredPosition
            entity.aiProfile =
                saved.aiProfile
            entity.facing =
                Direction.fromSaveValue(
                    saved.facing
                )

            entity.active =
                saved.active

            entity.currentHealth =
                saved.health

            entity.currentStamina =
                saved.stamina
        }

        val blocksById =
            world.specialBlocks.associateBy {
                it.runtimeId
            }

        snapshot.specialBlocks.forEach { saved ->

            val block =
                blocksById[
                    saved.runtimeId
                ] ?: findBlockFallback(
                    saved,
                    world
                )

            if (block == null) {
                Gdx.app.error(
                    "WorldSnapshot",
                    "Could not restore special block " +
                        "'${saved.runtimeId}'."
                )

                return@forEach
            }
            block.active =
                saved.active
        }
    }

    fun clear(
        state: GameState
    ) {
        state.currentFloorSnapshot = null
    }

    private fun findEntityFallback(
        saved: EntitySnapshotState,
        world: GeneratedWorld
    ): WorldEntity? {
        return world.entities.firstOrNull { entity ->

            entity.definitionId ==
                saved.definitionId &&
                entity.position ==
                GridPoint(
                    saved.x,
                    saved.y
                )
        }
    }

    private fun findBlockFallback(
        saved: SpecialBlockSnapshotState,
        world: GeneratedWorld
    ): SpecialBlock? {
        val savedType =
            runCatching {
                SpecialBlockType.valueOf(
                    saved.type
                )
            }.getOrNull()
                ?: return null

        return world.specialBlocks
            .firstOrNull { block ->
                block.type == savedType &&
                    block.id ==
                    saved.contentId &&
                    block.position ==
                    GridPoint(
                        saved.x,
                        saved.y
                    )
            }
    }
}
