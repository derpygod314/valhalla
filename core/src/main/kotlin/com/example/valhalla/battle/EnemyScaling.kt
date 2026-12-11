package com.example.valhalla.battle

import com.example.valhalla.data.GameState
import kotlin.math.ceil

object EnemyScaling {

    private const val BASE_PERCENT = 100
    private const val PERCENT_PER_FLOOR = 10
    private const val MAX_SCALED_FLOORS = 14

    fun floorsClimbed(
        state: GameState
    ): Int {
        if (
            state.location !=
            GameState.LOCATION_DUNGEON
        ) {
            return 0
        }

        return (
            state.currentFloor - 1
            ).coerceIn(
                0,
                MAX_SCALED_FLOORS
            )
    }

    fun scalingPercent(
        state: GameState
    ): Int {
        return BASE_PERCENT +
            floorsClimbed(state) *
            PERCENT_PER_FLOOR
    }

    fun scale(
        baseValue: Int,
        scalingPercent: Int
    ): Int {
        if (baseValue <= 0) {
            return 0
        }
        return ceil(
            baseValue *
                scalingPercent /
                100.0
        ).toInt()
    }
}
