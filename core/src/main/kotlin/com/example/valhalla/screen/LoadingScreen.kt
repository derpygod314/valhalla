package com.example.valhalla.screen

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.example.valhalla.ValhallaGame

class LoadingScreen(
    private val game: ValhallaGame
) : ScreenAdapter() {

    private val viewport = ExtendViewport(
        BaseScreen.WORLD_WIDTH,
        BaseScreen.WORLD_HEIGHT
    )

    private val batch = SpriteBatch()
    private val shapes = ShapeRenderer()

    private val font = BitmapFont().apply {
        data.setScale(1.5f)
    }

    private var errorMessage: String? = null
    private var assetsQueued = false
    private var bootstrapStarted = false

    override fun show() {
        if (assetsQueued) {
            return
        }

        assetsQueued = true

        runCatching {
            game.assets.queueAssets()
        }.onFailure { error ->
            Gdx.app.error(
                "LoadingScreen",
                "Failed while queueing assets.",
                error
            )

            errorMessage = buildErrorMessage(error)
        }
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(
            0.025f,
            0.03f,
            0.045f,
            1f
        )

        Gdx.gl.glClear(
            GL20.GL_COLOR_BUFFER_BIT
        )

        if (
            errorMessage == null &&
            !bootstrapStarted
        ) {
            runCatching {
                if (game.assets.update()) {
                    bootstrapStarted = true
                    game.finishBootstrap()
                    return
                }
            }.onFailure { error ->
                Gdx.app.error(
                    "LoadingScreen",
                    "Failed while loading or initializing.",
                    error
                )

                errorMessage = buildErrorMessage(error)
            }
        }

        viewport.apply()

        val width = viewport.worldWidth
        val height = viewport.worldHeight

        val progress = game.assets.progress
            .coerceIn(0f, 1f)

        shapes.projectionMatrix =
            viewport.camera.combined

        shapes.begin(
            ShapeRenderer.ShapeType.Filled
        )

        shapes.color = Color(
            0.15f,
            0.17f,
            0.22f,
            1f
        )

        shapes.rect(
            width * 0.20f,
            height * 0.42f,
            width * 0.60f,
            40f
        )

        shapes.color = Color(
            0.85f,
            0.66f,
            0.20f,
            1f
        )

        shapes.rect(
            width * 0.20f,
            height * 0.42f,
            width * 0.60f * progress,
            40f
        )

        shapes.end()

        batch.projectionMatrix =
            viewport.camera.combined

        batch.begin()

        if (errorMessage == null) {
            font.color = Color.WHITE

            font.draw(
                batch,
                "Loading Valhalla...",
                0f,
                height * 0.58f,
                width,
                Align.center,
                false
            )

            font.draw(
                batch,
                "${(progress * 100f).toInt()}%",
                0f,
                height * 0.38f,
                width,
                Align.center,
                false
            )
        } else {
            font.color = Color.SALMON

            font.draw(
                batch,
                "Valhalla could not be loaded.\n\n" +
                    errorMessage,
                width * 0.10f,
                height * 0.78f,
                width * 0.80f,
                Align.center,
                true
            )
        }

        batch.end()
    }

    private fun buildErrorMessage(
        error: Throwable
    ): String {
        val messages = mutableListOf<String>()

        var current: Throwable? = error
        var depth = 0

        while (current != null && depth < 6) {
            val message = current.message
                ?.takeIf { it.isNotBlank() }
                ?: current.javaClass.simpleName

            messages +=
                "${current.javaClass.simpleName}: $message"

            current = current.cause
            depth++
        }

        return messages.joinToString(
            separator = "\nCaused by: "
        )
    }

    override fun resize(
        width: Int,
        height: Int
    ) {
        viewport.update(
            width,
            height,
            true
        )
    }

    override fun dispose() {
        batch.dispose()
        shapes.dispose()
        font.dispose()
    }
}
