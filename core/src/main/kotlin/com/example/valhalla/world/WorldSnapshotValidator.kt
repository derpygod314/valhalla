package com.example.valhalla.world

import com.example.valhalla.data.FloorSnapshotState
import com.example.valhalla.data.GameState

data class SnapshotValidationResult(
    val valid: Boolean,
    val errors: List<String>
)

object WorldSnapshotValidator {

    fun validate(
        snapshot: FloorSnapshotState,
        state: GameState,
        world: GeneratedWorld
    ): SnapshotValidationResult {
        val errors =
            mutableListOf<String>()
        if (
            snapshot.location !=
            state.location
        ) {
            errors +=
                "Snapshot location does not match."
        }

        if (
            snapshot.floor !=
            state.currentFloor
        ) {
            errors +=
                "Snapshot floor does not match."
        }

        if (
            snapshot.mapSeed !=
            state.mapSeed
        ) {
            errors +=
                "Snapshot map seed does not match."
        }

        if (
            snapshot.worldId !=
            world.id
        ) {
            errors +=
                "Snapshot world ID does not match."
        }

        validateEntitySnapshots(
            snapshot,
            world,
            errors
        )

        validateSpecialSnapshots(
            snapshot,
            world,
            errors
        )

        return SnapshotValidationResult(
            valid = errors.isEmpty(),
            errors = errors
        )
    }

    private fun validateEntitySnapshots(
        snapshot: FloorSnapshotState,
        world: GeneratedWorld,
        errors: MutableList<String>
    ) {
        val duplicateIds =
            snapshot.entities
                .map {
                    it.runtimeId
                }
                .filter {
                    it.isNotBlank()
                }
                .groupingBy {
                    it
                }
                .eachCount()
                .filterValues {
                    it > 1
                }
                .keys

        duplicateIds.forEach { id ->
            errors +=
                "Duplicate entity runtime ID '$id'."
        }

        val activePositions =
            mutableSetOf<GridPoint>()

        snapshot.entities.forEach { entity ->

            if (entity.runtimeId.isBlank()) {
                errors +=
                    "Entity snapshot has a blank runtime ID."

                return@forEach
            }

            val existsNaturally =
                world.entities.any {
                    it.runtimeId ==
                        entity.runtimeId
                }

            val dynamicSummon =
                entity.summonedByRuntimeId
                    .isNotBlank() ||
                    entity.runtimeId.startsWith(
                        "summon:"
                    )

            if (
                !existsNaturally &&
                !dynamicSummon
            ) {
                errors +=
                    "Entity '${entity.runtimeId}' does not exist in " +
                        "the regenerated world."
            }

            val position =
                GridPoint(
                    entity.x,
                    entity.y
                )

            if (!world.isInside(position)) {
                errors +=
                    "Entity '${entity.runtimeId}' is outside " +
                        "the world at " +
                        "(${entity.x},${entity.y})."

                return@forEach
            }

            if (
                world.tileAt(position)?.terrain !=
                TerrainType.FLOOR
            ) {
                errors +=
                    "Entity '${entity.runtimeId}' is on a " +
                        "non-floor tile."
            }

            if (
                entity.active &&
                !activePositions.add(position)
            ) {
                errors +=
                    "Multiple active entities occupy " +
                        "(${position.x},${position.y})."
            }
        }
    }

    private fun validateSpecialSnapshots(
        snapshot: FloorSnapshotState,
        world: GeneratedWorld,
        errors: MutableList<String>
    ) {
        val duplicateIds =
            snapshot.specialBlocks
                .map {
                    it.runtimeId
                }
                .filter {
                    it.isNotBlank()
                }
                .groupingBy {
                    it
                }
                .eachCount()
                .filterValues {
                    it > 1
                }
                .keys

        duplicateIds.forEach { id ->
            errors +=
                "Duplicate special-block runtime ID '$id'."
        }

        snapshot.specialBlocks.forEach { block ->

            if (block.runtimeId.isBlank()) {
                errors +=
                    "Special-block snapshot has a blank " +
                        "runtime ID."

                return@forEach
            }

            if (
                world.specialBlocks.none {
                    it.runtimeId ==
                        block.runtimeId
                }
            ) {
                errors +=
                    "Special block '${block.runtimeId}' does " +
                        "not exist in the regenerated world."
            }
        }
    }
}
