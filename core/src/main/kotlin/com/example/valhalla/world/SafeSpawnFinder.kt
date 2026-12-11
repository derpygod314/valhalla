package com.example.valhalla.world

import java.util.ArrayDeque

object SafeSpawnFinder {

    fun findNearestWalkable(
        world: GeneratedWorld,
        preferred: GridPoint
    ): GridPoint {
        if (
            world.isInside(preferred) &&
            world.isWalkable(preferred)
        ) {
            return preferred
        }

        val start = if (world.isInside(preferred)) {
            preferred
        } else {
            world.spawn
        }

        val queue = ArrayDeque<GridPoint>()
        val visited = mutableSetOf<GridPoint>()

        queue.add(start)
        visited += start

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()

            if (world.isWalkable(current)) {
                return current
            }

            Direction.entries.forEach { direction ->
                val next = current.moved(direction)

                if (
                    world.isInside(next) &&
                    visited.add(next)
                ) {
                    queue.addLast(next)
                }
            }
        }

        check(world.isWalkable(world.spawn)) {
            "World '${world.id}' has no unoccupied walkable tile."
        }

        return world.spawn
    }
}
