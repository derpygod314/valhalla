package com.example.valhalla.graphics

import com.badlogic.gdx.graphics.Color
import kotlin.math.max
import kotlin.math.min

class EntityVisualEffects {

    private var hitFlashRemaining = 0f
    private var defeatElapsed = 0f

    var isDefeating: Boolean = false
        private set

    fun update(delta: Float) {
        val safeDelta = max(0f, delta)

        hitFlashRemaining = max(
            0f,
            hitFlashRemaining - safeDelta
        )

        if (isDefeating) {
            defeatElapsed += safeDelta
        }
    }

    fun triggerHitFlash() {
        if (!isDefeating) {
            hitFlashRemaining = HIT_FLASH_DURATION
        }
    }

    fun beginDefeat() {
        isDefeating = true
        defeatElapsed = 0f
        hitFlashRemaining = 0f
    }

    /**
     * Apply this color to SpriteBatch before drawing the entity.
     */
    fun drawColor(): Color {
        if (isDefeating) {
            val progress = min(
                1f,
                defeatElapsed / DEFEAT_DURATION
            )

            return Color(
                1f,
                1f,
                1f,
                1f - progress
            )
        }

        if (hitFlashRemaining > 0f) {
            return Color(
                1f,
                0.25f,
                0.25f,
                1f
            )
        }

        return Color.WHITE
    }

    companion object {
        private const val HIT_FLASH_DURATION = 0.12f
        private const val DEFEAT_DURATION = 0.55f
    }
}
