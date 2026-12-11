package com.example.valhalla.graphics

import com.badlogic.gdx.graphics.g2d.Animation
import com.badlogic.gdx.graphics.g2d.TextureRegion

enum class EntityVisualState {
    IDLE,
    MOVE,
    ATTACK
}

class EntityAnimationController(
    private val idleAnimation: Animation<TextureRegion>,
    private val moveAnimation: Animation<TextureRegion>,
    private val attackAnimation: Animation<TextureRegion>
) {

    var state: EntityVisualState = EntityVisualState.IDLE
        private set

    private var stateTime = 0f

    fun update(delta: Float) {
        stateTime += delta.coerceAtLeast(0f)

        if (state == EntityVisualState.ATTACK &&
            attackAnimation.isAnimationFinished(stateTime)
        ) {
            setState(EntityVisualState.IDLE)
        }
    }

    fun idle() {
        setState(EntityVisualState.IDLE)
    }

    fun move() {
        setState(EntityVisualState.MOVE)
    }

    fun attack() {
        state = EntityVisualState.ATTACK
        stateTime = 0f
    }

    fun currentFrame(): TextureRegion {
        return when (state) {
            EntityVisualState.IDLE -> idleAnimation.getKeyFrame(stateTime, true)
            EntityVisualState.MOVE -> moveAnimation.getKeyFrame(stateTime, true)
            EntityVisualState.ATTACK -> attackAnimation.getKeyFrame(stateTime, false)
        }
    }

    private fun setState(newState: EntityVisualState) {
        if (state == newState) {
            return
        }
        state = newState
        stateTime = 0f
    }
}
