package com.example.valhalla.graphics

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.example.valhalla.world.Direction

data class GridPosition(
    val x: Int,
    val y: Int
)

class FacingIndicator(
    private val texture: Texture
) {

    fun targetTile(
        entityPosition: GridPosition,
        direction: Direction
    ): GridPosition {
        return GridPosition(
            entityPosition.x + direction.deltaX,
            entityPosition.y + direction.deltaY
        )
    }
    fun draw(
        batch: SpriteBatch,
        entityPosition: GridPosition,
        direction: Direction,
        tileSize: Float,
        worldWidth: Int? = null,
        worldHeight: Int? = null
    ) {
        val target = targetTile(
            entityPosition,
            direction
        )

        if (
            worldWidth != null &&
            target.x !in 0 until worldWidth
        ) {
            return
        }

        if (
            worldHeight != null &&
            target.y !in 0 until worldHeight
        ) {
            return
        }

        val x = target.x * tileSize
        val y = target.y * tileSize

        batch.draw(
            texture,
            x,
            y,
            tileSize / 2f,
            tileSize / 2f,
            tileSize,
            tileSize,
            1f,
            1f,
            direction.rotationDegrees,
            0,
            0,
            texture.width,
            texture.height,
            false,
            false
        )
    }
}
