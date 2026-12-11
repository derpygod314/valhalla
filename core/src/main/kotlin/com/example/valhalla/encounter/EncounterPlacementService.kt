package com.example.valhalla.encounter

import com.example.valhalla.world.GeneratedWorld
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.SpecialBlockType
import kotlin.math.abs
import kotlin.random.Random

object EncounterPlacementService {

    fun findAvailablePosition(
        world: GeneratedWorld,
        desired: GridPoint,
        random: Random = Random.Default
    ): GridPoint? {
        if (
            isAvailable(
                world,
                desired
            )
        ) {
            return desired
        }

        val available =
            mutableListOf<GridPoint>()

        for (x in 0 until world.width) {
            for (y in 0 until world.height) {
                val point = GridPoint(x, y)

                if (
                    isAvailable(
                        world,
                        point
                    )
                ) {
                    available += point
                }
            }
        }

        if (available.isEmpty()) {
            return null
        }

        val minimum =
            available.minOf {
                manhattanDistance(
                    desired,
                    it
                )
            }

        return available
            .filter {
                manhattanDistance(
                    desired,
                    it
                ) == minimum
            }
            .random(random)
    }

    private fun isAvailable(
        world: GeneratedWorld,
        point: GridPoint
    ): Boolean {
        if (
            !world.isInside(point) ||
            world.tileAt(point)
                ?.isWalkable != true
        ) {
            return false
        }

        if (
            world.entities.any {
                it.active &&
                    it.position == point
            }
        ) {
            return false
        }

        return world.specialBlocks.none {
            it.active &&
                it.position == point &&
                it.type in setOf(
                SpecialBlockType.NORMAL_CHEST,
                SpecialBlockType.GREAT_CHEST,
                SpecialBlockType.NPC,
                SpecialBlockType.PORTAL
            )
        }
    }

    private fun manhattanDistance(
        first: GridPoint,
        second: GridPoint
    ): Int {
        return abs(
            first.x - second.x
        ) + abs(
            first.y - second.y
        )
    }
}
