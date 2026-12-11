package com.example.valhalla.data

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences
import kotlin.math.sqrt

class SettingsRepository {

    private val preferences: Preferences =
        Gdx.app.getPreferences(
            PREFERENCES_NAME
        )

    var masterVolume: Float =
        preferences.getFloat(
            KEY_MASTER_VOLUME,
            1f
        ).coerceIn(0f, 1f)
        set(value) {
            field = value.coerceIn(0f, 1f)
            save()
        }

    var bgmVolume: Float =
        preferences.getFloat(
            KEY_BGM_VOLUME,
            1f
        ).coerceIn(0f, 1f)
        set(value) {
            field = value.coerceIn(0f, 1f)
            save()
        }

    var sfxVolume: Float =
        preferences.getFloat(
            KEY_SFX_VOLUME,
            1f
        ).coerceIn(0f, 1f)
        set(value) {
            field = value.coerceIn(0f, 1f)
            save()
        }

    var dialogOpacity: Float =
        loadDialogOpacity()
        set(value) {
            field = value.coerceIn(0f, 1f)
            save()
        }

    val effectiveBgmVolume: Float
        get() {
            val combined =
                masterVolume * bgmVolume

            return sqrt(
                combined.coerceIn(0f, 1f)
            )
        }

    val effectiveSfxVolume: Float
        get() {
            val combined =
                masterVolume * sfxVolume

            return sqrt(
                combined.coerceIn(0f, 1f)
            )
        }

    private fun loadDialogOpacity(): Float {
        if (
            preferences.contains(
                KEY_DIALOG_OPACITY
            )
        ) {
            return preferences.getFloat(
                KEY_DIALOG_OPACITY,
                DEFAULT_DIALOG_OPACITY
            ).coerceIn(0f, 1f)
        }

        if (
            preferences.contains(
                LEGACY_KEY_DIALOG_TRANSPARENCY
            )
        ) {
            val oldTransparency =
                preferences.getFloat(
                    LEGACY_KEY_DIALOG_TRANSPARENCY,
                    0.15f
                ).coerceIn(0f, 1f)

            val migratedOpacity =
                1f - oldTransparency

            preferences.putFloat(
                KEY_DIALOG_OPACITY,
                migratedOpacity
            )

            preferences.remove(
                LEGACY_KEY_DIALOG_TRANSPARENCY
            )

            preferences.flush()

            return migratedOpacity
        }

        return DEFAULT_DIALOG_OPACITY
    }

    private fun save() {
        preferences.putFloat(
            KEY_MASTER_VOLUME,
            masterVolume
        )

        preferences.putFloat(
            KEY_BGM_VOLUME,
            bgmVolume
        )

        preferences.putFloat(
            KEY_SFX_VOLUME,
            sfxVolume
        )

        preferences.putFloat(
            KEY_DIALOG_OPACITY,
            dialogOpacity
        )

        preferences.remove(
            LEGACY_KEY_DIALOG_TRANSPARENCY
        )

        preferences.flush()
    }

    companion object {
        private const val PREFERENCES_NAME =
            "valhalla-options"

        private const val KEY_MASTER_VOLUME =
            "masterVolume"

        private const val KEY_BGM_VOLUME =
            "bgmVolume"

        private const val KEY_SFX_VOLUME =
            "sfxVolume"

        private const val KEY_DIALOG_OPACITY =
            "dialogOpacity"

        private const val LEGACY_KEY_DIALOG_TRANSPARENCY =
            "dialogTransparency"

        /*
         * Dialogs begin mostly opaque on new installations.
         */
        private const val DEFAULT_DIALOG_OPACITY =
            0.90f
    }
}
