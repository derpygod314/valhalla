package com.example.valhalla.dialog

import com.badlogic.gdx.Gdx

object GdxDialogWarnings {

    fun warn(message: String) {
        Gdx.app.log(
            "DialogValidation",
            "Warning: $message"
        )
    }
}
