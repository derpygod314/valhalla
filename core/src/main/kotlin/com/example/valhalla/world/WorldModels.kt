package com.example.valhalla.world

enum class TerrainType {
    FLOOR,
    WALL,
    PUDDLE,
    SCORCHED_GROUND
}

enum class TerrainSet {
    STONE,
    WOOD
}

data class GridBounds(
    val minX: Int,
    val minY: Int,
    val maxX: Int,
    val maxY: Int
) {
    fun contains(point: GridPoint): Boolean {
        return point.x in minX..maxX &&
            point.y in minY..maxY
    }
}

enum class SpecialBlockType {
    NORMAL_CHEST,
    GREAT_CHEST,
    NPC,
    PORTAL,
    SPAWN
}

enum class EntityTier {
    NORMAL,
    ELITE,
    BOSS,
    SPECIAL
}

data class GridPoint(
    val x: Int,
    val y: Int
) {
    fun moved(direction: Direction): GridPoint {
        return GridPoint(
            x + direction.deltaX,
            y + direction.deltaY
        )
    }
}

data class WorldTile(
    var terrain: TerrainType,

    var terrainId: String = "floor_default"
) {
    val isWalkable: Boolean
        get() = terrain != TerrainType.WALL

    val movementStaminaCost: Int
        get() {
            return when (terrain) {
                TerrainType.WALL ->
                    Int.MAX_VALUE

                TerrainType.PUDDLE ->
                    2

                TerrainType.FLOOR,
                TerrainType.SCORCHED_GROUND ->
                    1
            }
        }
}

data class SpecialBlock(
    val type: SpecialBlockType,
    val position: GridPoint,
    val id: String = "",
    var active: Boolean = true,
    var runtimeId: String = ""
)

data class WorldEntity(
    val definitionId: String,
    val tier: EntityTier,
    var position: GridPoint,
    var facing: Direction = Direction.UP,
    var active: Boolean = true,
    var currentHealth: Int = -1,
    var currentStamina: Int = -1,
    var alertBounds: GridBounds? = null,
    var runtimeId: String = "",
    var summonedByRuntimeId: String = "",
    var inheritedScalePercent: Int = 100,
    var aiProfile: String = ""
)

class GeneratedWorld(
    val id: String,
    val name: String,
    val biome: String,

    val width: Int,
    val height: Int,

    val tiles:
    Array<Array<WorldTile>>,

    val spawn: GridPoint,

    val specialBlocks:
    MutableList<SpecialBlock>,

    val entities:
    MutableList<WorldEntity>,

    var portalOpen: Boolean = false
) {
    fun isInside(point: GridPoint): Boolean {
        return point.x in 0 until width &&
            point.y in 0 until height
    }

    fun tileAt(point: GridPoint): WorldTile? {
        if (!isInside(point)) {
            return null
        }

        return tiles[point.x][point.y]
    }

    fun isWalkable(
        point: GridPoint,
        ignoreEntities: Boolean = false,
        ignoreSpecialBlocks: Boolean = false
    ): Boolean {
        val tile =
            tileAt(point) ?: return false

        if (!tile.isWalkable) {
            return false
        }

        if (!ignoreEntities) {
            val occupiedByEntity =
                entities.any { entity ->
                    entity.active &&
                        entity.position == point
                }

            if (occupiedByEntity) {
                return false
            }
        }

        if (!ignoreSpecialBlocks) {
            val occupiedByBlock =
                specialBlocks.any { block ->
                    block.active &&
                        block.position == point &&
                        block.type in setOf(
                        SpecialBlockType.NORMAL_CHEST,
                        SpecialBlockType.GREAT_CHEST,
                        SpecialBlockType.NPC,
                        SpecialBlockType.PORTAL
                    )
                }

            if (occupiedByBlock) {
                return false
            }
        }

        return true
    }

    fun adjacentSpecialBlock(
        point: GridPoint
    ): SpecialBlock? {
        return Direction.entries.firstNotNullOfOrNull { direction ->
            val target = point.moved(direction)

            specialBlocks.firstOrNull { block ->
                block.active &&
                    block.position == target &&
                    block.type != SpecialBlockType.SPAWN
            }
        }
    }

    fun specialBlockAt(point: GridPoint): SpecialBlock? {
        return specialBlocks.firstOrNull { block ->
            block.active &&
                block.position == point &&
                block.type != SpecialBlockType.SPAWN
        }
    }

    fun adjacentSpecialBlock(
        point: GridPoint,
        facing: Direction? = null
    ): SpecialBlock? {
        if (facing != null) {
            val facedTile = point.moved(facing)
            val facedBlock = specialBlockAt(facedTile)

            if (facedBlock != null) {
                return facedBlock
            }
        }

        return Direction.entries.firstNotNullOfOrNull { direction ->
            specialBlockAt(
                point.moved(direction)
            )
        }
    }

    fun adjacentEntity(
        point: GridPoint,
        facing: Direction? = null
    ): WorldEntity? {
        if (facing != null) {
            val facedPosition = point.moved(facing)

            val facedEntity = entities.firstOrNull {
                it.active &&
                    it.position == facedPosition
            }

            if (facedEntity != null) {
                return facedEntity
            }
        }

        return Direction.entries.firstNotNullOfOrNull { direction ->
            val target = point.moved(direction)

            entities.firstOrNull {
                it.active &&
                    it.position == target
            }
        }
    }

    fun activeEntityAt(
        point: GridPoint
    ): WorldEntity? {
        return entities.firstOrNull { entity ->
            entity.active &&
                entity.position == point
        }
    }

    fun isOccupiedByEntity(
        point: GridPoint,
        excluding: WorldEntity? = null
    ): Boolean {
        return entities.any { entity ->
            entity.active &&
                entity !== excluding &&
                entity.position == point
        }
    }

    fun movementStaminaCost(
        point: GridPoint
    ): Int {
        return tileAt(point)
            ?.movementStaminaCost
            ?: Int.MAX_VALUE
    }
}

