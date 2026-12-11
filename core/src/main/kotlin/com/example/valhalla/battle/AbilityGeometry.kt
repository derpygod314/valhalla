package com.example.valhalla.battle

import com.example.valhalla.world.Direction
import com.example.valhalla.world.GridPoint
import kotlin.math.abs

object AbilityGeometry {

    fun meleeAffectedCells(
        pattern: List<String>,
        origin: GridPoint,
        facing: Direction,
        originSymbols: Set<Char> = setOf('P', 'E')
    ): Set<GridPoint> {
        if (pattern.isEmpty()) {
            return emptySet()
        }

        val localOrigin = findOrigin(
            pattern,
            originSymbols
        ) ?: error(
            "Ability pattern contains no P or E origin:\n" +
                pattern.joinToString("\n")
        )

        val result = mutableSetOf<GridPoint>()

        pattern.forEachIndexed { visualY, row ->
            row.forEachIndexed { x, symbol ->
                if (symbol == 'A') {
                    /*
                     * JSON row zero is the visual top. Convert it
                     * to a positive-up local coordinate.
                     */
                    val localY =
                        pattern.size - visualY - 1

                    val offsetX =
                        x - localOrigin.x

                    val offsetY =
                        localY - localOrigin.y

                    val rotated = rotateOffset(
                        offsetX,
                        offsetY,
                        facing
                    )

                    result += GridPoint(
                        origin.x + rotated.x,
                        origin.y + rotated.y
                    )
                }
            }
        }

        return result
    }

    /**
     * Returns affected cells around a selected ranged target.
     * T is treated as the center of the pattern.
     */
    fun rangedAffectedCells(
        pattern: List<String>,
        target: GridPoint
    ): Set<GridPoint> {
        if (pattern.isEmpty()) {
            return setOf(target)
        }

        val localTarget = findOrigin(
            pattern,
            setOf('T')
        ) ?: return setOf(target)

        val result = mutableSetOf<GridPoint>()

        pattern.forEachIndexed { visualY, row ->
            row.forEachIndexed { x, symbol ->
                if (symbol == 'A' || symbol == 'T') {
                    val localY =
                        pattern.size - visualY - 1

                    result += GridPoint(
                        x = target.x +
                            x -
                            localTarget.x,

                        y = target.y +
                            localY -
                            localTarget.y
                    )
                }
            }
        }

        return result
    }

    fun isWithinRangedRadius(
        origin: GridPoint,
        target: GridPoint,
        radius: Int
    ): Boolean {
        return abs(origin.x - target.x) <= radius &&
            abs(origin.y - target.y) <= radius
    }

    private fun findOrigin(
        pattern: List<String>,
        symbols: Set<Char>
    ): GridPoint? {
        pattern.forEachIndexed { visualY, row ->
            row.forEachIndexed { x, symbol ->
                if (symbol in symbols) {
                    return GridPoint(
                        x = x,
                        y = pattern.size - visualY - 1
                    )
                }
            }
        }

        return null
    }

    /**
     * Authored direction is RIGHT.
     */
    private fun rotateOffset(
        x: Int,
        y: Int,
        facing: Direction
    ): GridPoint {
        return when (facing) {
            Direction.RIGHT ->
                GridPoint(x, y)

            Direction.UP ->
                GridPoint(-y, x)

            Direction.LEFT ->
                GridPoint(-x, -y)

            Direction.DOWN ->
                GridPoint(y, -x)
        }
    }
}
