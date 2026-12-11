package com.example.valhalla.screen

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.example.valhalla.ValhallaGame

abstract class BaseScreen(
    protected val game: ValhallaGame
) : ScreenAdapter() {

    protected val viewport = ExtendViewport(
        WORLD_WIDTH,
        WORLD_HEIGHT
    )

    protected val stage = Stage(viewport)

    override fun show() {
        Gdx.input.inputProcessor = stage
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(
            0.025f,
            0.03f,
            0.045f,
            1f
        )
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        stage.act(delta.coerceAtMost(1f / 15f))
        stage.draw()
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
    }

    override fun dispose() {
        stage.dispose()
    }

    companion object {
        const val WORLD_WIDTH = 1280f
        const val WORLD_HEIGHT = 720f
    }
}
