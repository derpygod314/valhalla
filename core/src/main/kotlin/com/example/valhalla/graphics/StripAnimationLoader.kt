package com.example.valhalla.graphics

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Animation
import com.badlogic.gdx.graphics.g2d.TextureRegion

object StripAnimationLoader {

    fun fromSquareHorizontalStrip(
        texture: Texture,
        frameDuration: Float,
        playMode: Animation.PlayMode
    ): Animation<TextureRegion> {
        require(frameDuration > 0f) {
            "Frame duration must be greater than zero."
        }

        require(texture.width > 0 && texture.height > 0) {
            "Texture dimensions must be positive."
        }

        require(texture.width % texture.height == 0) {
            "Animation strip must contain square frames. " +
                "Texture was ${texture.width}x${texture.height}."
        }

        val frameSize = texture.height
        val frameCount = texture.width / frameSize

        require(frameCount >= 1) {
            "Animation requires at least one frame."
        }

        val frames = Array(frameCount) { frameIndex ->
            TextureRegion(
                texture,
                frameIndex * frameSize,
                0,
                frameSize,
                frameSize
            )
        }

        return Animation(
            frameDuration,
            *frames
        ).apply {
            this.playMode = playMode
        }
    }

    fun looping(
        texture: Texture,
        frameDuration: Float
    ): Animation<TextureRegion> {
        return fromSquareHorizontalStrip(
            texture,
            frameDuration,
            Animation.PlayMode.LOOP
        )
    }

    fun once(
        texture: Texture,
        frameDuration: Float
    ): Animation<TextureRegion> {
        return fromSquareHorizontalStrip(
            texture,
            frameDuration,
            Animation.PlayMode.NORMAL
        )
    }
}
