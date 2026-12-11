package com.example.valhalla.battle

import com.example.valhalla.world.Direction
import com.example.valhalla.world.GeneratedWorld
import com.example.valhalla.world.GridPoint
import java.util.ArrayDeque

object GridPathfinder {

    fun findShortestPath(
        world: GeneratedWorld,
        start: GridPoint,
        goal: GridPoint,
        additionalBlocked: Set<GridPoint> =
            emptySet(),
        allowGoalOccupied: Boolean = true
    ): List<GridPoint> {
        if (start == goal) {
            return emptyList()
        }

        val queue = ArrayDeque<GridPoint>()
        val cameFrom =
            mutableMapOf<GridPoint, GridPoint?>()

        queue.add(start)
        cameFrom[start] = null

        var reached: GridPoint? = null

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()

            if (current == goal) {
                reached = current
                break
            }

            for (direction in Direction.entries) {
                val next = current.moved(direction)

                if (next in cameFrom) {
                    continue
                }

                if (next in additionalBlocked) {
                    continue
                }

                val isGoal = next == goal

                val walkable = when {
                    isGoal && allowGoalOccupied -> {
                        world.tileAt(next)?.terrain ==
                            com.example.valhalla.world
                                .TerrainType.FLOOR
                    }

                    else -> world.isWalkable(next)
                }

                if (!walkable) {
                    continue
                }

                cameFrom[next] = current
                queue.add(next)
            }
        }

        val destination = reached ?: return emptyList()
        val reversed = mutableListOf<GridPoint>()

        var current: GridPoint? = destination

        while (
            current != null &&
            current != start
        ) {
            reversed += current
            current = cameFrom[current]
        }

        return reversed.asReversed()
    }

    fun findPathAdjacentToTarget(
        world: GeneratedWorld,
        start: GridPoint,
        target: GridPoint,
        blocked: Set<GridPoint>
    ): List<GridPoint> {
        val candidateGoals = Direction.entries
            .map { direction ->
                target.moved(direction)
            }
            .filter { point ->
                point == start ||
                    (
                        point !in blocked &&
                            world.tileAt(point)?.terrain ==
                            com.example.valhalla.world
                                .TerrainType.FLOOR
                        )
            }

        if (start in candidateGoals) {
            return emptyList()
        }

        return candidateGoals
            .mapNotNull { goal ->
                val path = findShortestPath(
                    world = world,
                    start = start,
                    goal = goal,
                    additionalBlocked = blocked,
                    allowGoalOccupied = false
                )

                if (path.isEmpty()) {
                    null
                } else {
                    path
                }
            }
            .minByOrNull { path ->
                path.size
            }
            ?: emptyList()
    }
}
