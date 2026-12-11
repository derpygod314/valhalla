package com.example.valhalla.input

import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener

class RepeatButtonListener(
    private val initialDelay: Float = 0.28f,
    private val repeatInterval: Float = 0.10f,
    private val action: () -> Unit
) : InputListener() {

    private var pressed = false
    private var elapsed = 0f
    private var nextTrigger = initialDelay

    override fun touchDown(
        event: InputEvent?,
        x: Float,
        y: Float,
        pointer: Int,
        button: Int
    ): Boolean {
        if (pressed) {
            return true
        }

        pressed = true
        elapsed = 0f
        nextTrigger = initialDelay

        action()
        return true
    }

    override fun touchUp(
        event: InputEvent?,
        x: Float,
        y: Float,
        pointer: Int,
        button: Int
    ) {
        pressed = false
    }

    fun update(delta: Float) {
        if (!pressed) {
            return
        }

        elapsed += delta

        while (elapsed >= nextTrigger) {
            action()
            nextTrigger += repeatInterval
        }
    }

    fun cancel() {
        pressed = false
    }
}
