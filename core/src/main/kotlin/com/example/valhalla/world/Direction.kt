package com.example.valhalla.world

enum class Direction(
    val deltaX: Int,
    val deltaY: Int,
    val rotationDegrees: Float
) {
    UP(0, 1, 0f),
    RIGHT(1, 0, -90f),
    DOWN(0, -1, 180f),
    LEFT(-1, 0, 90f);

    fun opposite(): Direction {
        return when (this) {
            UP -> DOWN
            RIGHT -> LEFT
            DOWN -> UP
            LEFT -> RIGHT
        }
    }

    companion object {
        fun fromSaveValue(value: String): Direction {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true)
            } ?: UP
        }
    }
}
