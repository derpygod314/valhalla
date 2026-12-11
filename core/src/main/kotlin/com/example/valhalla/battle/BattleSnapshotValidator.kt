package com.example.valhalla.battle

import com.example.valhalla.data.BattleSnapshotState
import com.example.valhalla.data.GameState
import com.example.valhalla.world.GeneratedWorld
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.TerrainType

object BattleSnapshotValidator {

    fun validate(
        snapshot: BattleSnapshotState,
        state: GameState,
        world: GeneratedWorld
    ): List<String> {
        val errors =
            mutableListOf<String>()

        if (snapshot.schemaVersion != 1) {
            errors +=
                "Unsupported battle snapshot version " +
                    "${snapshot.schemaVersion}."
        }

        if (
            snapshot.location !=
            state.location ||
            snapshot.floor !=
            state.currentFloor ||
            snapshot.mapSeed !=
            state.mapSeed ||
            snapshot.worldId !=
            world.id
        ) {
            errors +=
                "Battle snapshot does not match the " +
                    "current floor."
        }

        val phase =
            runCatching {
                BattlePhase.valueOf(
                    snapshot.phase
                )
            }.getOrNull()

        if (
            phase == null ||
            phase in setOf(
                BattlePhase.NOT_IN_BATTLE,
                BattlePhase.VICTORY,
                BattlePhase.DEFEAT
            )
        ) {
            errors +=
                "Battle snapshot has invalid phase " +
                    "'${snapshot.phase}'."
        }

        if (snapshot.roundNumber <= 0) {
            errors +=
                "Battle snapshot has an invalid round."
        }

        val playerPosition =
            GridPoint(
                snapshot.player.x,
                snapshot.player.y
            )

        if (
            !world.isInside(playerPosition) ||
            world.tileAt(
                playerPosition
            )?.terrain !=
            TerrainType.FLOOR
        ) {
            errors +=
                "Battle player position is invalid."
        }

        val knownIds =
            world.entities
                .map {
                    it.runtimeId
                }
                .toSet()

        val savedIds =
            snapshot.enemies
                .map {
                    it.runtimeId
                }

        if (
            savedIds.any {
                it.isBlank()
            }
        ) {
            errors +=
                "Battle snapshot has a blank enemy ID."
        }

        if (
            savedIds.size !=
            savedIds.distinct().size
        ) {
            errors +=
                "Battle snapshot has duplicate enemy IDs."
        }

        savedIds
            .filter {
                it !in knownIds
            }
            .forEach { id ->
                errors +=
                    "Battle enemy '$id' does not exist."
            }

        val orderIds =
            snapshot.battleOrderRuntimeIds

        if (
            orderIds.size !=
            orderIds.distinct().size
        ) {
            errors +=
                "Battle order contains duplicate enemies."
        }

        val pendingIds =
            snapshot.pendingEnemyRuntimeIds

        if (
            pendingIds.any {
                it in orderIds
            }
        ) {
            errors +=
                "An enemy is both active and pending."
        }

        if (
            orderIds.isEmpty() &&
            pendingIds.isEmpty()
        ) {
            errors +=
                "Battle snapshot has no participating enemies."
        }

        val activeEnemyPositions =
            snapshot.enemies
                .filter {
                    it.active &&
                        it.health > 0
                }
                .map {
                    GridPoint(
                        it.x,
                        it.y
                    )
                }

        if (
            activeEnemyPositions.size !=
            activeEnemyPositions
                .distinct()
                .size
        ) {
            errors +=
                "Battle snapshot has overlapping enemies."
        }

        if (
            playerPosition in
            activeEnemyPositions
        ) {
            errors +=
                "Player overlaps an active enemy."
        }

        return errors
    }
}
