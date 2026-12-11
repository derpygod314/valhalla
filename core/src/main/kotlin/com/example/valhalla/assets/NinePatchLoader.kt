package com.example.valhalla.assets

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable
import com.badlogic.gdx.utils.Disposable

/**
 * Loads an Android-style .9.png file and removes its one-pixel
 * guide border.
 *
 * The actual LibGDX split values are supplied explicitly instead
 * of parsing the guide pixels.
 */
class NinePatchLoader : Disposable {

    private val generatedTextures = mutableListOf<Texture>()

    fun loadDrawable(
        path: String,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int
    ): NinePatchDrawable {
        val file = Gdx.files.internal(path)

        require(file.exists()) {
            "Nine-patch file does not exist: $path"
        }

        val source = Pixmap(file)

        try {
            require(source.width > 2 && source.height > 2) {
                "Nine-patch image is too small: $path " +
                    "(${source.width}x${source.height})"
            }

            // Remove the one-pixel guide border from all sides.
            val innerWidth = source.width - 2
            val innerHeight = source.height - 2

            require(left >= 0 && right >= 0) {
                "Horizontal split values cannot be negative for $path"
            }

            require(top >= 0 && bottom >= 0) {
                "Vertical split values cannot be negative for $path"
            }

            require(left + right < innerWidth) {
                "Invalid horizontal splits for $path. " +
                    "Interior width is $innerWidth, but left + right " +
                    "is ${left + right}."
            }

            require(top + bottom < innerHeight) {
                "Invalid vertical splits for $path. " +
                    "Interior height is $innerHeight, but top + bottom " +
                    "is ${top + bottom}."
            }

            val cropped = Pixmap(
                innerWidth,
                innerHeight,
                Pixmap.Format.RGBA8888
            )

            try {
                cropped.drawPixmap(
                    source,
                    1,
                    1,
                    innerWidth,
                    innerHeight,
                    0,
                    0,
                    innerWidth,
                    innerHeight
                )

                val texture = Texture(cropped).apply {
                    setFilter(
                        Texture.TextureFilter.Linear,
                        Texture.TextureFilter.Linear
                    )
                }

                generatedTextures += texture

                val patch = NinePatch(
                    texture,
                    left,
                    right,
                    top,
                    bottom
                )

                return NinePatchDrawable(patch)
            } finally {
                cropped.dispose()
            }
        } finally {
            source.dispose()
        }
    }

    override fun dispose() {
        generatedTextures.forEach { texture ->
            texture.dispose()
        }

        generatedTextures.clear()
    }
}
