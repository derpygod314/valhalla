package com.example.valhalla.world

import kotlin.math.abs

object DungeonQuestNpcPlacement {

    fun ensureNpc(
        world: GeneratedWorld,
        npcId: String,
        floor: Int,
        mapSeed: Long
    ) {
        if (
            world.specialBlocks.any {
                it.id == npcId
            }
        ) {
            return
        }

        val occupied = mutableSetOf<GridPoint>()

        occupied += world.spawn

        world.entities
            .filter { it.active }
            .forEach {
                occupied += it.position
            }

        world.specialBlocks
            .filter { it.active }
            .forEach {
                occupied += it.position
            }

        val candidate = buildList {
            for (x in 0 until world.width) {
                for (y in 0 until world.height) {
                    val point = GridPoint(x, y)

                    if (world.tileAt(point)?.terrain ==
                        TerrainType.FLOOR &&
                        point !in occupied &&
                        manhattanDistance(
                            point,
                            world.spawn
                        ) >= 3
                    ) {
                        add(point)
                    }
                }
            }
        }.sortedWith(
            compareBy<GridPoint> {
                manhattanDistance(
                    it,
                    world.spawn
                )
            }.thenBy {
                it.y
            }.thenBy {
                it.x
            }
        ).firstOrNull()
            ?: return

        world.specialBlocks += SpecialBlock(
            type = SpecialBlockType.NPC,
            position = candidate,
            id = npcId,
            runtimeId = buildString {
                append("quest-npc:")
                append(npcId)
                append(":floor:")
                append(floor)
                append(":seed:")
                append(mapSeed)
            }
        )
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
