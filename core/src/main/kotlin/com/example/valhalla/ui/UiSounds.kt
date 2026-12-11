package com.example.valhalla.ui

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.ValhallaGame
import com.example.valhalla.assets.AssetPaths

object UiSounds {

    fun click(
        game: ValhallaGame,
        action: () -> Unit
    ): ChangeListener {
        return object : ChangeListener() {
            override fun changed(
                event: ChangeEvent?,
                actor: Actor?
            ) {
                game.audio.playSfx(
                    AssetPaths.Audio.Sfx.BUTTON_PRESS
                )

                action()
            }
        }
    }
}
