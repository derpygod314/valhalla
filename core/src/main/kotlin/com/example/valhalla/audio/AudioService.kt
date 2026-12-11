package com.example.valhalla.audio

import com.badlogic.gdx.audio.Music
import com.example.valhalla.assets.GameAssets
import com.example.valhalla.data.SettingsRepository

class AudioService(
    private val assets: GameAssets,
    private val settings: SettingsRepository
) {

    private var currentMusic: Music? = null
    private var currentMusicPath: String? = null

    fun playBgm(
        path: String,
        looping: Boolean = true,
        restart: Boolean = false
    ) {
        if (
            currentMusicPath == path &&
            currentMusic != null
        ) {
            val music = currentMusic!!

            music.isLooping = looping
            music.volume = settings.effectiveBgmVolume

            if (restart) {
                music.stop()
                music.play()
            } else if (!music.isPlaying) {
                music.play()
            }

            return
        }

        currentMusic?.stop()

        val newMusic = assets.music(path).apply {
            isLooping = looping
            volume = settings.effectiveBgmVolume
            play()
        }

        currentMusic = newMusic
        currentMusicPath = path
    }

    fun playSfx(
        path: String,
        pitch: Float = 1f,
        pan: Float = 0f
    ): Long {
        val volume = settings.effectiveSfxVolume

        if (volume <= 0f) {
            return -1L
        }

        return assets.sound(path).play(
            volume,
            pitch.coerceIn(0.5f, 2f),
            pan.coerceIn(-1f, 1f)
        )
    }

    fun refreshVolumes() {
        currentMusic?.volume =
            settings.effectiveBgmVolume
    }

    fun pauseBgm() {
        currentMusic?.pause()
    }

    fun resumeBgm() {
        currentMusic?.let { music ->
            music.volume = settings.effectiveBgmVolume

            if (!music.isPlaying) {
                music.play()
            }
        }
    }

    fun stopBgm() {
        currentMusic?.stop()
        currentMusic = null
        currentMusicPath = null
    }
}
