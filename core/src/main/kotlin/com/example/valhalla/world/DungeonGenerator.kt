package com.example.valhalla.world

import com.example.valhalla.data.definition.MapDefinition
import com.example.valhalla.data.definition.RoomDefinition
import kotlin.random.Random

class DungeonGenerator(
    private val mapDefinitions: List<MapDefinition>,
    private val roomDefinitions: List<RoomDefinition>,
    private val biome: String,
    private val normalEnemyIds: List<String>,
    private val eliteEnemyIds: List<String>,
    private val bossEnemyId: String,
    private val dungeonNpcIds: List<String>
) {

    private data class PlacedRoom(
        val symbol: Char,
        val logicalX: Int,
        val logicalY: Int,
        val rows: List<String>,
        val origin: GridPoint
    ) {
        val width: Int
            get() = rows.firstOrNull()?.length ?: 0

        val height: Int
            get() = rows.size
    }

    private val normalizedBiome =
        biome.trim().lowercase()

    private val floorTerrainId =
        "floor_$normalizedBiome"

    private val wallTerrainId =
        "wall_$normalizedBiome"

    fun generate(
        seed: Long
    ): GeneratedWorld {
        require(mapDefinitions.isNotEmpty()) {
            "No Dungeon map structures are available."
        }

        require(roomDefinitions.isNotEmpty()) {
            "No room structures are available for biome " +
                "'$normalizedBiome'."
        }

        require(normalEnemyIds.size == 3) {
            "Biome '$normalizedBiome' must provide exactly " +
                "three Normal enemy IDs. Found " +
                normalEnemyIds.size
        }

        require(eliteEnemyIds.size == 3) {
            "Biome '$normalizedBiome' must provide exactly " +
                "three Elite enemy IDs. Found " +
                eliteEnemyIds.size
        }

        require(bossEnemyId.isNotBlank()) {
            "Biome '$normalizedBiome' has no Boss enemy ID."
        }

        val random = Random(seed)

        val mapDefinition =
            mapDefinitions.random(random)

        val layout =
            normalizeMapLayout(
                mapDefinition.layout
            )

        validateLogicalLayout(
            mapDefinition,
            layout
        )

        val enemyTemplates =
            roomDefinitions.filter {
                it.type.equals(
                    "ENEMY",
                    ignoreCase = true
                )
            }

        require(enemyTemplates.isNotEmpty()) {
            "Biome '$normalizedBiome' has no enemy-room " +
                "templates."
        }

        /*
         * Every enemy room occupies one logical map cell and must
         * have the same dimensions.
         */
        val enemyWidth =
            enemyTemplates.first()
                .tiles
                .firstOrNull()
                ?.length
                ?: error(
                    "Enemy room '${enemyTemplates.first().id}' " +
                        "has no tile rows."
                )

        val enemyHeight =
            enemyTemplates.first()
                .tiles
                .size

        require(
            enemyWidth > 1 &&
                enemyHeight > 1
        ) {
            "Enemy room dimensions must be at least 2x2."
        }

        enemyTemplates.forEach { room ->
            require(room.tiles.isNotEmpty()) {
                "Enemy room '${room.id}' has no tiles."
            }

            require(
                room.tiles.all {
                    it.length == enemyWidth
                } &&
                    room.tiles.size ==
                    enemyHeight
            ) {
                "All enemy rooms must have the same dimensions. " +
                    "Expected ${enemyWidth}x${enemyHeight}, but " +
                    "'${room.id}' is " +
                    "${room.tiles.firstOrNull()?.length ?: 0}x" +
                    "${room.tiles.size}."
            }
        }

        /*
         * Adjacent logical enemy rooms share one boundary line.
         * Their matching x exit tiles therefore occupy the same
         * world coordinate and require no corridor.
         */
        val strideX =
            enemyWidth - 1

        val strideY =
            enemyHeight - 1

        val placedRooms =
            mutableListOf<PlacedRoom>()

        placeEnemyRooms(
            layout = layout,
            strideX = strideX,
            strideY = strideY,
            random = random,
            output = placedRooms
        )

        placeAttachedRooms(
            layout = layout,
            placedRooms = placedRooms,
            random = random
        )

        return mergeRooms(
            mapDefinition = mapDefinition,
            rooms = placedRooms,
            random = random
        )
    }

    // -------------------------------------------------------------------------
    // Logical-map handling
    // -------------------------------------------------------------------------

    /**
     * Removes spaces and other whitespace, allowing map layouts
     * to be written either as:
     *
     * "SI4IP"
     *
     * or:
     *
     * "S I 4 I P"
     */
    private fun normalizeMapLayout(
        source: List<String>
    ): List<String> {
        return source.map { row ->
            row.filterNot {
                it.isWhitespace()
            }
        }
    }

    private fun validateLogicalLayout(
        definition: MapDefinition,
        layout: List<String>
    ) {
        require(layout.isNotEmpty()) {
            "Map '${definition.id}' has no layout."
        }

        val width =
            layout.first().length

        require(width > 0) {
            "Map '${definition.id}' has an empty first row."
        }

        layout.forEachIndexed { index, row ->
            require(row.length == width) {
                "Map '${definition.id}' row $index has width " +
                    "${row.length}; expected $width."
            }
        }

        val startingCount =
            layout.sumOf { row ->
                row.count { it == 'S' }
            }

        val portalCount =
            layout.sumOf { row ->
                row.count { it == 'P' }
            }

        require(startingCount == 1) {
            "Map '${definition.id}' must contain exactly one " +
                "Starting room S. Found $startingCount."
        }

        require(portalCount == 1) {
            "Map '${definition.id}' must contain exactly one " +
                "Portal room P. Found $portalCount."
        }
    }

    private fun isOccupiedSymbol(
        symbol: Char
    ): Boolean {
        return symbol != '_'
    }

    /**
     * Returns directions from the logical cell toward every
     * orthogonally adjacent occupied room.
     */
    private fun requiredDirections(
        layout: List<String>,
        x: Int,
        visualY: Int
    ): Set<Direction> {
        val result =
            mutableSetOf<Direction>()

        fun occupied(
            checkX: Int,
            checkVisualY: Int
        ): Boolean {
            if (
                checkVisualY !in
                layout.indices
            ) {
                return false
            }

            val row =
                layout[checkVisualY]

            if (checkX !in row.indices) {
                return false
            }

            return isOccupiedSymbol(
                row[checkX]
            )
        }

        /*
         * JSON row zero is visually at the top.
         */
        if (occupied(x, visualY - 1)) {
            result += Direction.UP
        }

        if (occupied(x + 1, visualY)) {
            result += Direction.RIGHT
        }

        if (occupied(x, visualY + 1)) {
            result += Direction.DOWN
        }

        if (occupied(x - 1, visualY)) {
            result += Direction.LEFT
        }

        return result
    }

    // -------------------------------------------------------------------------
    // Enemy room placement
    // -------------------------------------------------------------------------

    private fun placeEnemyRooms(
        layout: List<String>,
        strideX: Int,
        strideY: Int,
        random: Random,
        output: MutableList<PlacedRoom>
    ) {
        layout.forEachIndexed { visualY, row ->

            val logicalY =
                layout.size -
                    visualY -
                    1

            row.forEachIndexed { logicalX, symbol ->

                if (
                    symbol !in
                    setOf(
                        'I',
                        'L',
                        '3',
                        '4'
                    )
                ) {
                    return@forEachIndexed
                }

                val exits =
                    requiredDirections(
                        layout = layout,
                        x = logicalX,
                        visualY = visualY
                    )

                val room =
                    chooseEnemyRoom(
                        symbol = symbol,
                        requiredExits = exits,
                        random = random
                    )

                output += PlacedRoom(
                    symbol = symbol,
                    logicalX = logicalX,
                    logicalY = logicalY,
                    rows = room.rows,
                    origin = GridPoint(
                        logicalX * strideX,
                        logicalY * strideY
                    )
                )
            }
        }

        require(output.isNotEmpty()) {
            "The selected Dungeon map contains no enemy rooms."
        }
    }

    private fun chooseEnemyRoom(
        symbol: Char,
        requiredExits: Set<Direction>,
        random: Random
    ): RotatedRoom {
        val shape =
            when (symbol) {
                'I' -> "I"
                'L' -> "L"
                '3' -> "THREE"
                '4' -> "FOUR"

                else -> error(
                    "Unsupported enemy-room symbol '$symbol'."
                )
            }

        val candidates =
            roomDefinitions
                .filter { room ->
                    room.type.equals(
                        "ENEMY",
                        ignoreCase = true
                    ) &&
                        room.exitShape.equals(
                            shape,
                            ignoreCase = true
                        )
                }
                .shuffled(random)

        require(candidates.isNotEmpty()) {
            "Biome '$normalizedBiome' has no enemy-room " +
                "template for shape '$shape'."
        }

        candidates.forEach { candidate ->
            val rotations =
                allowedRotations(
                    candidate
                ).shuffled(random)

            rotations.forEach { rotation ->
                val rows =
                    RoomRotation.rotate(
                        candidate.tiles,
                        rotation
                    )

                val actualExits =
                    RoomRotation.findExits(
                        rows
                    )

                if (
                    actualExits ==
                    requiredExits
                ) {
                    return RotatedRoom(
                        rows = rows,
                        rotationQuarterTurns =
                            rotation
                    )
                }
            }
        }

        error(
            "No '$shape' enemy room in biome " +
                "'$normalizedBiome' can satisfy exits " +
                requiredExits.joinToString(
                    prefix = "[",
                    postfix = "]"
                )
        )
    }

    // -------------------------------------------------------------------------
    // Starting, Portal, and Reward room placement
    // -------------------------------------------------------------------------

    private fun placeAttachedRooms(
        layout: List<String>,
        placedRooms: MutableList<PlacedRoom>,
        random: Random
    ) {
        layout.forEachIndexed { visualY, row ->

            val logicalY =
                layout.size -
                    visualY -
                    1

            row.forEachIndexed { logicalX, symbol ->

                if (
                    symbol !in
                    setOf(
                        'S',
                        'P',
                        'R'
                    )
                ) {
                    return@forEachIndexed
                }

                val neighbors =
                    requiredDirections(
                        layout = layout,
                        x = logicalX,
                        visualY = visualY
                    )

                require(neighbors.size == 1) {
                    "Special room '$symbol' at logical cell " +
                        "($logicalX,$logicalY) must attach to " +
                        "exactly one enemy room. Found " +
                        "${neighbors.size} neighbors: $neighbors"
                }

                val directionToEnemy =
                    neighbors.first()

                val enemyLogicalX =
                    logicalX +
                        directionToEnemy.deltaX

                val enemyLogicalY =
                    logicalY +
                        directionToEnemy.deltaY

                val enemyRoom =
                    placedRooms.firstOrNull {
                        it.logicalX ==
                            enemyLogicalX &&
                            it.logicalY ==
                            enemyLogicalY &&
                            it.symbol in
                            setOf(
                                'I',
                                'L',
                                '3',
                                '4'
                            )
                    }
                        ?: error(
                            "Special room '$symbol' at " +
                                "($logicalX,$logicalY) does not " +
                                "attach to a generated enemy room."
                        )

                val specialRoom =
                    chooseSpecialRoom(
                        symbol = symbol,
                        directionToEnemy =
                            directionToEnemy,
                        random = random
                    )

                val specialExit =
                    RoomRotation.exitCoordinate(
                        specialRoom.rows,
                        directionToEnemy
                    )
                        ?: error(
                            "Special room '$symbol' has no exit " +
                                "toward $directionToEnemy after " +
                                "rotation."
                        )

                val enemyDirection =
                    directionToEnemy.opposite()

                val enemyExit =
                    RoomRotation.exitCoordinate(
                        enemyRoom.rows,
                        enemyDirection
                    )
                        ?: error(
                            "Enemy room at " +
                                "(${enemyRoom.logicalX}," +
                                "${enemyRoom.logicalY}) has no " +
                                "exit toward $enemyDirection."
                        )

                val enemyExitWorld =
                    GridPoint(
                        enemyRoom.origin.x +
                            enemyExit.x,
                        enemyRoom.origin.y +
                            enemyExit.y
                    )

                /*
                 * Both exit tiles occupy exactly the same world
                 * coordinate.
                 */
                val specialOrigin =
                    GridPoint(
                        enemyExitWorld.x -
                            specialExit.x,
                        enemyExitWorld.y -
                            specialExit.y
                    )

                placedRooms += PlacedRoom(
                    symbol = symbol,
                    logicalX = logicalX,
                    logicalY = logicalY,
                    rows = specialRoom.rows,
                    origin = specialOrigin
                )
            }
        }

        require(
            placedRooms.any {
                it.symbol == 'S'
            }
        ) {
            "No Starting room was placed."
        }

        require(
            placedRooms.any {
                it.symbol == 'P'
            }
        ) {
            "No Portal room was placed."
        }
    }

    private fun chooseSpecialRoom(
        symbol: Char,
        directionToEnemy: Direction,
        random: Random
    ): RotatedRoom {
        val type =
            when (symbol) {
                'S' -> "STARTING"
                'P' -> "PORTAL"
                'R' -> "REWARD"

                else -> error(
                    "Unsupported special-room symbol '$symbol'."
                )
            }

        val candidates =
            roomDefinitions
                .filter {
                    it.type.equals(
                        type,
                        ignoreCase = true
                    )
                }
                .shuffled(random)

        require(candidates.isNotEmpty()) {
            "Biome '$normalizedBiome' has no '$type' room " +
                "templates."
        }

        candidates.forEach { candidate ->
            val rotations =
                allowedRotations(
                    candidate
                ).shuffled(random)

            rotations.forEach { rotation ->
                val rows =
                    RoomRotation.rotate(
                        candidate.tiles,
                        rotation
                    )

                val exits =
                    RoomRotation.findExits(
                        rows
                    )

                if (
                    exits ==
                    setOf(directionToEnemy)
                ) {
                    return RotatedRoom(
                        rows = rows,
                        rotationQuarterTurns =
                            rotation
                    )
                }
            }
        }

        error(
            "No '$type' room in biome '$normalizedBiome' " +
                "can face $directionToEnemy."
        )
    }

    private fun allowedRotations(
        room: RoomDefinition
    ): List<Int> {
        return if (room.rotationAllowed) {
            listOf(
                0,
                1,
                2,
                3
            )
        } else {
            listOf(0)
        }
    }

    // -------------------------------------------------------------------------
    // World merging
    // -------------------------------------------------------------------------

    private fun mergeRooms(
        mapDefinition: MapDefinition,
        rooms: List<PlacedRoom>,
        random: Random
    ): GeneratedWorld {
        require(rooms.isNotEmpty()) {
            "Cannot merge an empty room list."
        }

        val runtimeMapId =
            "${mapDefinition.id}:$normalizedBiome"

        val minX =
            rooms.minOf {
                it.origin.x
            }

        val minY =
            rooms.minOf {
                it.origin.y
            }

        val maxX =
            rooms.maxOf {
                it.origin.x +
                    it.width -
                    1
            }

        val maxY =
            rooms.maxOf {
                it.origin.y +
                    it.height -
                    1
            }

        val width =
            maxX - minX + 1

        val height =
            maxY - minY + 1

        require(
            width > 0 &&
                height > 0
        ) {
            "Generated Dungeon dimensions are invalid: " +
                "${width}x${height}."
        }

        val tiles =
            Array(width) {
                Array(height) {
                    WorldTile(
                        terrain =
                            TerrainType.WALL,
                        terrainId =
                            wallTerrainId
                    )
                }
            }

        val blocks =
            mutableListOf<SpecialBlock>()

        val entities =
            mutableListOf<WorldEntity>()

        /*
         * Record the spawn independently from room-overlap tile
         * writes. Even if another room shares that floor tile, the
         * s marker remains captured.
         */
        var spawn: GridPoint? = null

        rooms.forEach { room ->
            val roomHeight =
                room.height

            val roomWidth =
                room.width

            require(
                room.rows.all {
                    it.length == roomWidth
                }
            ) {
                "Placed room '${room.symbol}' has uneven row " +
                    "widths."
            }

            val finalOriginX =
                room.origin.x - minX

            val finalOriginY =
                room.origin.y - minY

            val roomBounds =
                GridBounds(
                    minX = finalOriginX,
                    minY = finalOriginY,
                    maxX =
                        finalOriginX +
                            roomWidth -
                            1,
                    maxY =
                        finalOriginY +
                            roomHeight -
                            1
                )

            room.rows.forEachIndexed { visualY, row ->

                val localY =
                    roomHeight -
                        visualY -
                        1

                row.forEachIndexed { localX, symbol ->

                    val worldX =
                        finalOriginX +
                            localX

                    val worldY =
                        finalOriginY +
                            localY

                    require(
                        worldX in
                            0 until width &&
                            worldY in
                            0 until height
                    ) {
                        "Room '${room.symbol}' produced an " +
                            "out-of-bounds tile at " +
                            "($worldX,$worldY)."
                    }

                    val point =
                        GridPoint(
                            worldX,
                            worldY
                        )

                    /*
                     * Capture spawn before any terrain overlap
                     * decisions.
                     */
                    if (symbol == 's') {
                        if (
                            spawn != null &&
                            spawn != point
                        ) {
                            error(
                                "Generated Dungeon contains " +
                                    "multiple spawn points: " +
                                    "$spawn and $point."
                            )
                        }

                        spawn = point
                    }

                    val incomingTile =
                        tileForSymbol(symbol)

                    mergeTile(
                        existing =
                            tiles[worldX][worldY],
                        incoming =
                            incomingTile
                    ).also {
                        tiles[worldX][worldY] =
                            it
                    }

                    when (symbol) {
                        's' -> {
                            addSpecialBlockIfAbsent(
                                blocks,
                                SpecialBlock(
                                    type =
                                        SpecialBlockType.SPAWN,
                                    position =
                                        point,
                                    runtimeId =
                                        dungeonSpecialRuntimeId(
                                            runtimeMapId,
                                            symbol,
                                            point
                                        )
                                )
                            )
                        }

                        'c' -> {
                            val greatChest =
                                random.nextFloat() <
                                    0.10f

                            addSpecialBlockIfAbsent(
                                blocks,
                                SpecialBlock(
                                    type =
                                        if (greatChest) {
                                            SpecialBlockType
                                                .GREAT_CHEST
                                        } else {
                                            SpecialBlockType
                                                .NORMAL_CHEST
                                        },
                                    position =
                                        point,
                                    runtimeId =
                                        dungeonSpecialRuntimeId(
                                            runtimeMapId,
                                            symbol,
                                            point
                                        )
                                )
                            )
                        }

                        'g' -> {
                            addSpecialBlockIfAbsent(
                                blocks,
                                SpecialBlock(
                                    type =
                                        SpecialBlockType
                                            .GREAT_CHEST,
                                    position =
                                        point,
                                    runtimeId =
                                        dungeonSpecialRuntimeId(
                                            runtimeMapId,
                                            symbol,
                                            point
                                        )
                                )
                            )
                        }

                        'n' -> {
                            if (
                                dungeonNpcIds
                                    .isNotEmpty()
                            ) {
                                val npcId =
                                    dungeonNpcIds
                                        .random(random)

                                addSpecialBlockIfAbsent(
                                    blocks,
                                    SpecialBlock(
                                        type =
                                            SpecialBlockType.NPC,
                                        position =
                                            point,
                                        id = npcId,
                                        runtimeId =
                                            dungeonSpecialRuntimeId(
                                                runtimeMapId,
                                                symbol,
                                                point
                                            )
                                    )
                                )
                            }
                        }

                        'p' -> {
                            addSpecialBlockIfAbsent(
                                blocks,
                                SpecialBlock(
                                    type =
                                        SpecialBlockType.PORTAL,
                                    position =
                                        point,
                                    id = "next_floor",
                                    runtimeId =
                                        dungeonSpecialRuntimeId(
                                            runtimeMapId,
                                            symbol,
                                            point
                                        )
                                )
                            )
                        }

                        'e' -> {
                            val enemyId =
                                normalEnemyIds
                                    .random(random)

                            addEntityIfAbsent(
                                entities,
                                WorldEntity(
                                    definitionId =
                                        enemyId,
                                    tier =
                                        EntityTier.NORMAL,
                                    position =
                                        point,
                                    runtimeId =
                                        dungeonEntityRuntimeId(
                                            runtimeMapId,
                                            symbol,
                                            point
                                        )
                                )
                            )
                        }

                        'l' -> {
                            val enemyId =
                                eliteEnemyIds
                                    .random(random)

                            addEntityIfAbsent(
                                entities,
                                WorldEntity(
                                    definitionId =
                                        enemyId,
                                    tier =
                                        EntityTier.ELITE,
                                    position =
                                        point,
                                    runtimeId =
                                        dungeonEntityRuntimeId(
                                            runtimeMapId,
                                            symbol,
                                            point
                                        )
                                )
                            )
                        }

                        'b' -> {
                            addEntityIfAbsent(
                                entities,
                                WorldEntity(
                                    definitionId =
                                        bossEnemyId,
                                    tier =
                                        EntityTier.BOSS,
                                    position =
                                        point,
                                    alertBounds =
                                        if (
                                            room.symbol ==
                                            'P'
                                        ) {
                                            roomBounds
                                        } else {
                                            null
                                        },
                                    runtimeId =
                                        dungeonEntityRuntimeId(
                                            runtimeMapId,
                                            symbol,
                                            point
                                        )
                                )
                            )
                        }
                    }
                }
            }
        }

        val resolvedSpawn =
            spawn ?: findSpawnFallback(
                rooms = rooms,
                minX = minX,
                minY = minY,
                tiles = tiles
            )

        requireNotNull(resolvedSpawn) {
            buildString {
                append(
                    "Generated Dungeon contains no spawn tile. "
                )

                append("Biome=")
                append(normalizedBiome)

                append(", map=")
                append(mapDefinition.id)

                append(", placed rooms=")
                append(
                    rooms.joinToString { room ->
                        "${room.symbol}:" +
                            "${room.width}x${room.height}"
                    }
                )

                append(
                    ". Verify that a STARTING room contains " +
                        "exactly one lowercase 's' tile."
                )
            }
        }

        /*
         * Make absolutely sure the spawn is a walkable tile.
         */
        if (
            !tiles[
                resolvedSpawn.x
            ][
                resolvedSpawn.y
            ].isWalkable
        ) {
            tiles[
                resolvedSpawn.x
            ][
                resolvedSpawn.y
            ] = WorldTile(
                terrain =
                    TerrainType.FLOOR,
                terrainId =
                    floorTerrainId
            )
        }

        /*
         * Ensure the spawn marker exists even if a custom room
         * template omitted it after fallback resolution.
         */
        addSpecialBlockIfAbsent(
            blocks,
            SpecialBlock(
                type =
                    SpecialBlockType.SPAWN,
                position =
                    resolvedSpawn,
                runtimeId =
                    dungeonSpecialRuntimeId(
                        runtimeMapId,
                        's',
                        resolvedSpawn
                    )
            )
        )

        return GeneratedWorld(
            id =
                runtimeMapId,
            name = buildString {
                append(mapDefinition.name)
                append(" (")
                append(
                    normalizedBiome
                        .replaceFirstChar {
                            it.uppercase()
                        }
                )
                append(")")
            },
            biome =
                normalizedBiome,
            width =
                width,
            height =
                height,
            tiles =
                tiles,
            spawn =
                resolvedSpawn,
            specialBlocks =
                blocks,
            entities =
                entities,
            portalOpen =
                false
        )
    }

    /**
     * Defensive fallback for custom Starting room templates.
     *
     * First attempts to find the s marker again. If none exists,
     * chooses the nearest walkable tile inside the Starting room.
     */
    private fun findSpawnFallback(
        rooms: List<PlacedRoom>,
        minX: Int,
        minY: Int,
        tiles: Array<Array<WorldTile>>
    ): GridPoint? {
        val startingRoom =
            rooms.firstOrNull {
                it.symbol == 'S'
            } ?: return null

        val roomHeight =
            startingRoom.height

        /*
         * Retry the explicit marker.
         */
        startingRoom.rows.forEachIndexed { visualY, row ->

            val localY =
                roomHeight -
                    visualY -
                    1

            row.forEachIndexed { localX, symbol ->

                if (symbol == 's') {
                    return GridPoint(
                        startingRoom.origin.x -
                            minX +
                            localX,
                        startingRoom.origin.y -
                            minY +
                            localY
                    )
                }
            }
        }

        /*
         * Custom template has no s marker. Select a walkable tile
         * near the center of the Starting room so the game remains
         * loadable, while the error log still identifies the bad
         * data.
         */
        val candidates =
            mutableListOf<GridPoint>()

        for (
        localX in
        0 until startingRoom.width
        ) {
            for (
            localY in
            0 until startingRoom.height
            ) {
                val worldX =
                    startingRoom.origin.x -
                        minX +
                        localX

                val worldY =
                    startingRoom.origin.y -
                        minY +
                        localY

                if (
                    worldX !in tiles.indices ||
                    worldY !in
                    tiles[worldX].indices
                ) {
                    continue
                }

                if (
                    tiles[worldX][worldY]
                        .isWalkable
                ) {
                    candidates +=
                        GridPoint(
                            worldX,
                            worldY
                        )
                }
            }
        }

        if (candidates.isEmpty()) {
            return null
        }

        val centerX =
            startingRoom.origin.x -
                minX +
                startingRoom.width /
                2

        val centerY =
            startingRoom.origin.y -
                minY +
                startingRoom.height /
                2

        return candidates.minByOrNull { point ->

            kotlin.math.abs(
                point.x - centerX
            ) +
                kotlin.math.abs(
                    point.y - centerY
                )
        }
    }

    // -------------------------------------------------------------------------
    // Terrain merging
    // -------------------------------------------------------------------------

    private fun tileForSymbol(
        symbol: Char
    ): WorldTile {
        return when (symbol) {
            'w' -> {
                WorldTile(
                    terrain =
                        TerrainType.WALL,
                    terrainId =
                        wallTerrainId
                )
            }

            'q' -> {
                WorldTile(
                    terrain =
                        TerrainType.PUDDLE,
                    terrainId =
                        "puddle"
                )
            }

            'z' -> {
                WorldTile(
                    terrain =
                        TerrainType.SCORCHED_GROUND,
                    terrainId =
                        "scorched_ground"
                )
            }

            /*
             * x, s, p, enemies, NPCs, chests, and ordinary f are
             * all floor terrain.
             */
            else -> {
                WorldTile(
                    terrain =
                        TerrainType.FLOOR,
                    terrainId =
                        floorTerrainId
                )
            }
        }
    }

    /**
     * Walkable terrain wins over walls at overlapping room
     * boundaries. Special terrain wins over ordinary floor.
     */
    private fun mergeTile(
        existing: WorldTile,
        incoming: WorldTile
    ): WorldTile {
        if (
            !existing.isWalkable &&
            incoming.isWalkable
        ) {
            return incoming
        }

        if (
            existing.isWalkable &&
            !incoming.isWalkable
        ) {
            return existing
        }

        if (
            existing.terrain ==
            TerrainType.FLOOR &&
            incoming.terrain in
            setOf(
                TerrainType.PUDDLE,
                TerrainType.SCORCHED_GROUND
            )
        ) {
            return incoming
        }

        if (
            existing.terrain in
            setOf(
                TerrainType.PUDDLE,
                TerrainType.SCORCHED_GROUND
            ) &&
            incoming.terrain ==
            TerrainType.FLOOR
        ) {
            return existing
        }

        return incoming
    }

    // -------------------------------------------------------------------------
    // Runtime IDs and duplicate prevention
    // -------------------------------------------------------------------------

    private fun dungeonSpecialRuntimeId(
        mapId: String,
        symbol: Char,
        point: GridPoint
    ): String {
        return buildString {
            append("dungeon:")
            append(mapId)
            append(":special:")
            append(symbol)
            append(":")
            append(point.x)
            append(":")
            append(point.y)
        }
    }

    private fun dungeonEntityRuntimeId(
        mapId: String,
        symbol: Char,
        point: GridPoint
    ): String {
        return buildString {
            append("dungeon:")
            append(mapId)
            append(":entity:")
            append(symbol)
            append(":")
            append(point.x)
            append(":")
            append(point.y)
        }
    }

    private fun addSpecialBlockIfAbsent(
        blocks: MutableList<SpecialBlock>,
        block: SpecialBlock
    ) {
        val duplicate =
            blocks.any { existing ->
                existing.runtimeId
                    .isNotBlank() &&
                    existing.runtimeId ==
                    block.runtimeId
            } ||
                blocks.any { existing ->
                    existing.position ==
                        block.position &&
                        existing.type ==
                        block.type
                }

        if (!duplicate) {
            blocks += block
        }
    }

    private fun addEntityIfAbsent(
        entities: MutableList<WorldEntity>,
        entity: WorldEntity
    ) {
        val duplicate =
            entities.any { existing ->
                existing.runtimeId
                    .isNotBlank() &&
                    existing.runtimeId ==
                    entity.runtimeId
            } ||
                entities.any { existing ->
                    existing.position ==
                        entity.position
                }

        if (!duplicate) {
            entities += entity
        }
    }
}
