package com.example.valhalla.world

data class RotatedRoom(
    val rows: List<String>,
    val rotationQuarterTurns: Int
) {
    val width: Int
        get() = rows.firstOrNull()?.length ?: 0

    val height: Int
        get() = rows.size
}

object RoomRotation {

    fun rotateClockwise(rows: List<String>): List<String> {
        require(rows.isNotEmpty()) {
            "Cannot rotate an empty room."
        }

        val oldHeight = rows.size
        val oldWidth = rows.first().length

        require(rows.all { it.length == oldWidth }) {
            "Room rows must have equal width."
        }

        return List(oldWidth) { newRow ->
            buildString {
                for (oldRow in oldHeight - 1 downTo 0) {
                    append(rows[oldRow][newRow])
                }
            }
        }
    }

    fun rotate(
        rows: List<String>,
        quarterTurnsClockwise: Int
    ): List<String> {
        var result = rows
        val turns = ((quarterTurnsClockwise % 4) + 4) % 4

        repeat(turns) {
            result = rotateClockwise(result)
        }

        return result
    }

    /**
     * Input JSON rows are top-to-bottom. Exit directions are
     * determined using that visual orientation.
     */
    fun findExits(rows: List<String>): Set<Direction> {
        if (rows.isEmpty()) {
            return emptySet()
        }

        val height = rows.size
        val width = rows.first().length
        val exits = mutableSetOf<Direction>()

        for (x in 0 until width) {
            if (rows[0][x] == 'x') {
                exits += Direction.UP
            }

            if (rows[height - 1][x] == 'x') {
                exits += Direction.DOWN
            }
        }

        for (y in 0 until height) {
            if (rows[y][0] == 'x') {
                exits += Direction.LEFT
            }

            if (rows[y][width - 1] == 'x') {
                exits += Direction.RIGHT
            }
        }

        return exits
    }

    fun exitCoordinate(
        rows: List<String>,
        direction: Direction
    ): GridPoint? {
        if (rows.isEmpty()) {
            return null
        }

        val height = rows.size
        val width = rows.first().length

        return when (direction) {
            Direction.UP -> {
                val x = rows[0].indexOf('x')
                if (x >= 0) GridPoint(x, height - 1) else null
            }

            Direction.DOWN -> {
                val x = rows[height - 1].indexOf('x')
                if (x >= 0) GridPoint(x, 0) else null
            }

            Direction.LEFT -> {
                val visualY = rows.indexOfFirst {
                    it.firstOrNull() == 'x'
                }

                if (visualY >= 0) {
                    GridPoint(0, height - visualY - 1)
                } else {
                    null
                }
            }

            Direction.RIGHT -> {
                val visualY = rows.indexOfFirst {
                    it.lastOrNull() == 'x'
                }

                if (visualY >= 0) {
                    GridPoint(width - 1, height - visualY - 1)
                } else {
                    null
                }
            }
        }
    }
}
