package com.example.valhalla.battle

import com.example.valhalla.world.Direction
import com.example.valhalla.world.GeneratedWorld
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.SpecialBlockType
import kotlin.math.abs
import kotlin.random.Random

object SummonPlacementService {

    fun findPosition(
        world: GeneratedWorld,
        summoner: BattleEnemy,
        playerPosition: GridPoint,
        placement: String,
        occupiedPositions: Set<GridPoint>,
        random: Random
    ): GridPoint? {
        val desired = desiredPositions(
            summoner = summoner,
            placement = placement
        )

        /*
         * Try requested positions first.
         */
        val immediatelyValid =
            desired.filter { point ->
                isAvailable(
                    world = world,
                    point = point,
                    playerPosition =
                        playerPosition,
                    occupiedPositions =
                        occupiedPositions
                )
            }

        if (immediatelyValid.isNotEmpty()) {
            return immediatelyValid.random(
                random
            )
        }

        /*
         * If requested positions are occupied, select among the
         * nearest available floor tiles. Equally close positions
         * are randomized.
         */
        val allAvailable =
            mutableListOf<GridPoint>()

        for (x in 0 until world.width) {
            for (y in 0 until world.height) {
                val point = GridPoint(x, y)

                if (
                    isAvailable(
                        world = world,
                        point = point,
                        playerPosition =
                            playerPosition,
                        occupiedPositions =
                            occupiedPositions
                    )
                ) {
                    allAvailable += point
                }
            }
        }

        if (allAvailable.isEmpty()) {
            return null
        }

        val minimumDistance =
            allAvailable.minOf { point ->
                manhattanDistance(
                    summoner.position,
                    point
                )
            }

        return allAvailable
            .filter { point ->
                manhattanDistance(
                    summoner.position,
                    point
                ) == minimumDistance
            }
            .random(random)
    }

    private fun desiredPositions(
        summoner: BattleEnemy,
        placement: String
    ): List<GridPoint> {
        return when (
            placement.uppercase()
        ) {
            "FACING_TILE" -> {
                listOf(
                    summoner.position.moved(
                        summoner.facing
                    )
                )
            }

            "BEHIND" -> {
                listOf(
                    summoner.position.moved(
                        summoner.facing.opposite()
                    )
                )
            }

            "NEXT_TO_SUMMONER",
            "ADJACENT" -> {
                /*
                 * Prefer facing, then the two sides, then behind.
                 */
                val left =
                    turnLeft(summoner.facing)

                val right =
                    turnRight(summoner.facing)

                listOf(
                    summoner.position.moved(
                        summoner.facing
                    ),
                    summoner.position.moved(left),
                    summoner.position.moved(right),
                    summoner.position.moved(
                        summoner.facing.opposite()
                    )
                )
            }

            else -> {
                Direction.entries.map { direction ->

                    summoner.position.moved(
                        direction
                    )
                }
            }
        }
    }

    private fun isAvailable(
        world: GeneratedWorld,
        point: GridPoint,
        playerPosition: GridPoint,
        occupiedPositions: Set<GridPoint>
    ): Boolean {
        if (!world.isInside(point)) {
            return false
        }

        if (
            world.tileAt(point)
                ?.isWalkable != true
        ) {
            return false
        }

        if (point == playerPosition) {
            return false
        }

        if (point in occupiedPositions) {
            return false
        }

        val blockedBySpecial =
            world.specialBlocks.any { block ->
                block.active &&
                    block.position == point &&
                    block.type in setOf(
                    SpecialBlockType.NORMAL_CHEST,
                    SpecialBlockType.GREAT_CHEST,
                    SpecialBlockType.NPC,
                    SpecialBlockType.PORTAL
                )
            }

        return !blockedBySpecial
    }

    private fun turnLeft(
        direction: Direction
    ): Direction {
        return when (direction) {
            Direction.UP -> Direction.LEFT
            Direction.LEFT -> Direction.DOWN
            Direction.DOWN -> Direction.RIGHT
            Direction.RIGHT -> Direction.UP
        }
    }

    private fun turnRight(
        direction: Direction
    ): Direction {
        return when (direction) {
            Direction.UP -> Direction.RIGHT
            Direction.RIGHT -> Direction.DOWN
            Direction.DOWN -> Direction.LEFT
            Direction.LEFT -> Direction.UP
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
