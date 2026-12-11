package com.example.valhalla.world

import com.example.valhalla.data.definition.FixedMapDefinition

object FixedMapLoader {
    private fun specialRuntimeId(
        mapId: String,
        symbol: Char,
        point: GridPoint
    ): String {
        return buildString {
            append("fixed:")
            append(mapId)
            append(":special:")
            append(symbol)
            append(":")
            append(point.x)
            append(":")
            append(point.y)
        }
    }

    private fun entityRuntimeId(
        mapId: String,
        symbol: Char,
        point: GridPoint
    ): String {
        return buildString {
            append("fixed:")
            append(mapId)
            append(":entity:")
            append(symbol)
            append(":")
            append(point.x)
            append(":")
            append(point.y)
        }
    }

    private fun fixedTerrainIds(
        definition: FixedMapDefinition
    ): Pair<String, String> {
        return when (
            definition.id.lowercase()
        ) {
            "prologue" ->
                "floor_prologue" to
                    "wall_prologue"

            "hall" ->
                "floor_hall" to
                    "wall_hall"

            "ending" ->
                "floor_ending" to
                    "wall_ending"

            else ->
                "floor_default" to
                    "wall_default"
        }
    }

    fun build(definition: FixedMapDefinition): GeneratedWorld {
        require(definition.rows.isNotEmpty()) {
            "Fixed map '${definition.id}' has no rows."
        }
        val (
            floorTerrainId,
            wallTerrainId
        ) = fixedTerrainIds(definition)


        val height = definition.rows.size
        val width = definition.rows.first().length

        val terrainSet = when (
            definition.terrainSet.uppercase()
        ) {
            "WOOD" -> TerrainSet.WOOD
            else -> TerrainSet.STONE
        }
        val tiles = Array(width) {
            Array(height) {
                WorldTile(
                    terrain =
                        TerrainType.WALL,
                    terrainId =
                        wallTerrainId
                )
            }
        }

        val blocks = mutableListOf<SpecialBlock>()
        val entities = mutableListOf<WorldEntity>()

        var spawn: GridPoint? = null

        definition.rows.forEachIndexed { visualY, row ->
            val worldY = height - visualY - 1

            row.forEachIndexed { x, symbol ->
                val point = GridPoint(x, worldY)

                tiles[x][worldY] =
                    when (symbol) {
                        'w' -> WorldTile(
                            terrain =
                                TerrainType.WALL,
                            terrainId =
                                wallTerrainId
                        )

                        'q' -> WorldTile(
                            terrain =
                                TerrainType.PUDDLE,
                            terrainId =
                                "puddle"
                        )

                        'z' -> WorldTile(
                            terrain =
                                TerrainType.SCORCHED_GROUND,
                            terrainId =
                                "scorched_ground"
                        )

                        else -> WorldTile(
                            terrain =
                                TerrainType.FLOOR,
                            terrainId =
                                floorTerrainId
                        )
                    }

                when (symbol) {
                    's' -> {
                        spawn = point
                        blocks += SpecialBlock(
                            type = SpecialBlockType.SPAWN,
                            position = point,
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'm' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.NPC,
                            position = point,
                            id = "magni",
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'n' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.NPC,
                            position = point,
                            id = "odin",
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'c' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.NORMAL_CHEST,
                            position = point,
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'g' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.GREAT_CHEST,
                            position = point,
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'o' -> {
                        entities += WorldEntity(
                            definitionId = "ending_odin",
                            tier = EntityTier.SPECIAL,
                            position = point,
                            facing = Direction.DOWN,
                            active = true,
                            currentHealth = -1,
                            currentStamina = -1,
                            runtimeId = entityRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'p' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.PORTAL,
                            position = point,
                            id = if (
                                definition.id == "hall"
                            ) {
                                "dungeon_entrance"
                            } else {
                                "portal"
                            },
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'e' -> {
                        entities += WorldEntity(
                            definitionId = "test_normal",
                            tier = EntityTier.NORMAL,
                            position = point,
                            runtimeId = entityRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'l' -> {
                        entities += WorldEntity(
                            definitionId = "test_elite",
                            tier = EntityTier.ELITE,
                            position = point,
                            runtimeId = entityRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'b' -> {
                        entities += WorldEntity(
                            definitionId = "test_boss",
                            tier = EntityTier.BOSS,
                            position = point,
                            runtimeId = entityRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    't' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.NPC,
                            position = point,
                            id = "tyr",
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'u' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.NPC,
                            position = point,
                            id = "ullr",
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }

                    'j' -> {
                        blocks += SpecialBlock(
                            type = SpecialBlockType.NPC,
                            position = point,
                            id = "njoror",
                            runtimeId = specialRuntimeId(
                                definition.id,
                                symbol,
                                point
                            )
                        )
                    }
                }
            }
        }

        return GeneratedWorld(
            id = definition.id,
            name = definition.name,
            biome = definition.id.lowercase(),
            width = width,
            height = height,
            tiles = tiles,
            spawn = requireNotNull(spawn),
            specialBlocks = blocks,
            entities = entities,
            portalOpen =
                definition.id == "hall"
        )
    }
}
