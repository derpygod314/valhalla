package com.example.valhalla.battle.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.Disposable
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.WorldRenderer

class TargetOverlayRenderer : Disposable {

    private val shapes = ShapeRenderer()

    var cells: Set<GridPoint> = emptySet()

    var isVisible: Boolean = false

    fun render(
        camera: OrthographicCamera
    ) {
        if (!isVisible || cells.isEmpty()) {
            return
        }

        shapes.projectionMatrix = camera.combined

        /*
         * Alpha in ShapeRenderer colors only works when OpenGL
         * blending is enabled.
         */
        Gdx.gl.glEnable(GL20.GL_BLEND)

        Gdx.gl.glBlendFunc(
            GL20.GL_SRC_ALPHA,
            GL20.GL_ONE_MINUS_SRC_ALPHA
        )

        drawTransparentFill()
        drawBorders()

        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    private fun drawTransparentFill() {
        shapes.begin(
            ShapeRenderer.ShapeType.Filled
        )

        shapes.color = Color(
            0.95f,
            0.16f,
            0.10f,
            0.14f
        )

        cells.forEach { point ->
            shapes.rect(
                point.x * WorldRenderer.TILE_SIZE,
                point.y * WorldRenderer.TILE_SIZE,
                WorldRenderer.TILE_SIZE,
                WorldRenderer.TILE_SIZE
            )
        }

        shapes.end()
    }

    private fun drawBorders() {
        shapes.begin(
            ShapeRenderer.ShapeType.Line
        )

        shapes.color = Color(
            1f,
            0.28f,
            0.16f,
            0.72f
        )

        cells.forEach { point ->
            shapes.rect(
                point.x * WorldRenderer.TILE_SIZE + 1f,
                point.y * WorldRenderer.TILE_SIZE + 1f,
                WorldRenderer.TILE_SIZE - 2f,
                WorldRenderer.TILE_SIZE - 2f
            )
        }

        shapes.end()
    }

    fun clear() {
        cells = emptySet()
        isVisible = false
    }

    override fun dispose() {
        shapes.dispose()
    }
}
