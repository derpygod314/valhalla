package com.example.valhalla.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.Slider
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.ui.Window
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable
import com.badlogic.gdx.utils.Disposable
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.assets.GameAssets
import com.example.valhalla.assets.NinePatchLoader

class UiFactory(
    private val assets: GameAssets
) : Disposable {

    val skin = Skin()

    private val ninePatchLoader = NinePatchLoader()

    init {
        /*
         * createSkin() completes before the UiFactory constructor
         * returns. TitleScreen must only be created afterward.
         */
        createSkin()
    }

    private fun createSkin() {
        registerFont()
        registerDrawables()
        registerLabelStyles()
        registerButtonStyles()
        registerSliderStyles()
        registerWindowStyles()
        registerScrollPaneStyles()

        validateSkin()
    }

    /**
     * Resources needed by styles must be registered before any
     * styles are constructed.
     */
    private fun registerFont() {
        val font = BitmapFont().apply {
            data.setScale(1.35f)
        }

        skin.add(
            DEFAULT_FONT,
            font,
            BitmapFont::class.java
        )
    }

    private fun registerDrawables() {
        /*
         * Explicitly register all resources as Drawable.
         *
         * Without Drawable::class.java, Skin may register a
         * TextureRegionDrawable under its concrete class, while
         * getDrawable() searches for Drawable.
         */
        registerTextureDrawable(
            UiSkinNames.Effect.STRENGTHEN,
            AssetPaths.EffectIcon.STRENGTHEN
        )

        registerTextureDrawable(
            UiSkinNames.Effect.ARMORED,
            AssetPaths.EffectIcon.ARMORED
        )

        registerTextureDrawable(
            UiSkinNames.Effect.FRAGILE,
            AssetPaths.EffectIcon.FRAGILE
        )

        registerTextureDrawable(
            UiSkinNames.Effect.WEAKNESS,
            AssetPaths.EffectIcon.WEAKNESS
        )

        registerTextureDrawable(
            UiSkinNames.Effect.FLAME,
            AssetPaths.EffectIcon.FLAME
        )

        registerTextureDrawable(
            UiSkinNames.Effect.STUN,
            AssetPaths.EffectIcon.STUN
        )
        val titleBackground: Drawable =
            TextureRegionDrawable(
                TextureRegion(
                    assets.texture(
                        AssetPaths.Ui.TITLE_BACKGROUND
                    )
                )
            )

        val panel: Drawable =
            ninePatchLoader.loadDrawable(
                path = AssetPaths.Ui.PANEL,
                left = 16,
                right = 16,
                top = 16,
                bottom = 16
            )

        val dialog: Drawable =
            ninePatchLoader.loadDrawable(
                path = AssetPaths.Ui.DIALOG,
                left = 16,
                right = 16,
                top = 16,
                bottom = 16
            )

        val buttonUp: Drawable =
            ninePatchLoader.loadDrawable(
                path = AssetPaths.Ui.BUTTON_NORMAL,
                left = 16,
                right = 16,
                top = 12,
                bottom = 12
            )

        val buttonDown: Drawable =
            ninePatchLoader.loadDrawable(
                path = AssetPaths.Ui.BUTTON_PRESSED,
                left = 16,
                right = 16,
                top = 12,
                bottom = 12
            )

        val buttonDisabled: Drawable =
            ninePatchLoader.loadDrawable(
                path = AssetPaths.Ui.BUTTON_DISABLED,
                left = 16,
                right = 16,
                top = 12,
                bottom = 12
            )

        val sliderBackground: Drawable =
            ninePatchLoader.loadDrawable(
                path = AssetPaths.Ui.SLIDER_TRACK,
                left = 12,
                right = 12,
                top = 4,
                bottom = 4
            ).apply {
                leftWidth = 0f
                rightWidth = 0f
            }

        val sliderKnob: Drawable =
            TextureRegionDrawable(
                TextureRegion(
                    assets.texture(
                        AssetPaths.Ui.SLIDER_KNOB
                    )
                )
            )

        skin.add(
            UiSkinNames.Drawable.TITLE_BACKGROUND,
            titleBackground,
            Drawable::class.java
        )

        skin.add(
            UiSkinNames.Drawable.PANEL,
            panel,
            Drawable::class.java
        )

        skin.add(
            UiSkinNames.Drawable.DIALOG,
            dialog,
            Drawable::class.java
        )

        skin.add(
            UiSkinNames.Drawable.BUTTON_UP,
            buttonUp,
            Drawable::class.java
        )

        skin.add(
            UiSkinNames.Drawable.BUTTON_DOWN,
            buttonDown,
            Drawable::class.java
        )

        skin.add(
            UiSkinNames.Drawable.BUTTON_DISABLED,
            buttonDisabled,
            Drawable::class.java
        )

        skin.add(
            UiSkinNames.Drawable.SLIDER_BACKGROUND,
            sliderBackground,
            Drawable::class.java
        )

        skin.add(
            UiSkinNames.Drawable.SLIDER_KNOB,
            sliderKnob,
            Drawable::class.java
        )
        val panelLight = skin.newDrawable(
            UiSkinNames.Drawable.PANEL,
            Color(
                0.78f,
                0.82f,
                0.92f,
                1f
            )
        )

        skin.add(
            UiSkinNames.Drawable.PANEL_LIGHT,
            panelLight,
            Drawable::class.java
        )
        registerTextureDrawable(
            UiSkinNames.Icon.PAUSE,
            AssetPaths.Ui.ICON_PAUSE
        )

        registerTextureDrawable(
            UiSkinNames.Icon.QUEST,
            AssetPaths.Ui.ICON_QUEST
        )

        registerTextureDrawable(
            UiSkinNames.Icon.INVENTORY,
            AssetPaths.Ui.ICON_INVENTORY
        )

        registerTextureDrawable(
            UiSkinNames.Icon.SKILL_TREE,
            AssetPaths.Ui.ICON_SKILL_TREE
        )

        registerTextureDrawable(
            UiSkinNames.Icon.INTERACT,
            AssetPaths.Ui.ICON_INTERACT
        )

        registerTextureDrawable(
            UiSkinNames.Icon.MOVE_UP,
            AssetPaths.Ui.ICON_MOVE_UP
        )

        registerTextureDrawable(
            UiSkinNames.Icon.MOVE_DOWN,
            AssetPaths.Ui.ICON_MOVE_DOWN
        )

        registerTextureDrawable(
            UiSkinNames.Icon.MOVE_LEFT,
            AssetPaths.Ui.ICON_MOVE_LEFT
        )

        registerTextureDrawable(
            UiSkinNames.Icon.MOVE_RIGHT,
            AssetPaths.Ui.ICON_MOVE_RIGHT
        )
    }

    private fun registerLabelStyles() {
        val font = skin.getFont(DEFAULT_FONT)

        val defaultStyle = Label.LabelStyle(
            font,
            Color.DARK_GRAY
        )

        val titleStyle = Label.LabelStyle(
            font,
            Color(
                0.95f,
                0.78f,
                0.28f,
                1f
            )
        )

        skin.add(
            UiSkinNames.LabelStyle.DEFAULT,
            defaultStyle,
            Label.LabelStyle::class.java
        )

        skin.add(
            UiSkinNames.LabelStyle.TITLE,
            titleStyle,
            Label.LabelStyle::class.java
        )
    }

    private fun registerButtonStyles() {
        val font = skin.getFont(DEFAULT_FONT)

        val buttonUp = skin.getDrawable(
            UiSkinNames.Drawable.BUTTON_UP
        )

        val buttonDown = skin.getDrawable(
            UiSkinNames.Drawable.BUTTON_DOWN
        )

        val buttonDisabled = skin.getDrawable(
            UiSkinNames.Drawable.BUTTON_DISABLED
        )

        val defaultStyle =
            TextButton.TextButtonStyle().apply {
                up = buttonUp
                down = buttonDown
                disabled = buttonDisabled

                this.font = font

                fontColor = Color.DARK_GRAY
                downFontColor = Color.DARK_GRAY
                disabledFontColor = Color.GRAY
            }

        skin.add(
            UiSkinNames.ButtonStyle.DEFAULT,
            defaultStyle,
            TextButton.TextButtonStyle::class.java
        )

        val dangerStyle =
            TextButton.TextButtonStyle().apply {
                up = skin.newDrawable(
                    UiSkinNames.Drawable.BUTTON_UP,
                    Color(
                        0.85f,
                        0.32f,
                        0.32f,
                        1f
                    )
                )

                down = skin.newDrawable(
                    UiSkinNames.Drawable.BUTTON_DOWN,
                    Color(
                        0.65f,
                        0.18f,
                        0.18f,
                        1f
                    )
                )

                disabled = skin.newDrawable(
                    UiSkinNames.Drawable.BUTTON_DISABLED,
                    Color(
                        0.45f,
                        0.30f,
                        0.30f,
                        1f
                    )
                )

                this.font = font

                fontColor = Color.LIGHT_GRAY
                downFontColor = Color.LIGHT_GRAY
                disabledFontColor = Color.LIGHT_GRAY
            }

        skin.add(
            UiSkinNames.ButtonStyle.DANGER,
            dangerStyle,
            TextButton.TextButtonStyle::class.java
        )
    }

    private fun registerSliderStyles() {
        val style = Slider.SliderStyle().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.SLIDER_BACKGROUND
            )

            knob = skin.getDrawable(
                UiSkinNames.Drawable.SLIDER_KNOB
            )
        }

        skin.add(
            UiSkinNames.SliderStyle.DEFAULT_HORIZONTAL,
            style,
            Slider.SliderStyle::class.java
        )
    }

    private fun registerWindowStyles() {
        val style = Window.WindowStyle(
            skin.getFont(DEFAULT_FONT),
            Color.WHITE,
            skin.getDrawable(
                UiSkinNames.Drawable.DIALOG
            )
        )

        skin.add(
            UiSkinNames.WindowStyle.DEFAULT,
            style,
            Window.WindowStyle::class.java
        )
    }

    private fun registerScrollPaneStyles() {
        val style = ScrollPane.ScrollPaneStyle().apply {
            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )
        }

        skin.add(
            UiSkinNames.ScrollPaneStyle.DEFAULT,
            style,
            ScrollPane.ScrollPaneStyle::class.java
        )
    }

    /**
     * Fail during startup with a specific resource name instead
     * of failing later when opening a screen.
     */
    private fun validateSkin() {
        val requiredDrawables = listOf(
            UiSkinNames.Drawable.TITLE_BACKGROUND,
            UiSkinNames.Drawable.PANEL,
            UiSkinNames.Drawable.PANEL_LIGHT,
            UiSkinNames.Drawable.DIALOG,
            UiSkinNames.Drawable.BUTTON_UP,
            UiSkinNames.Drawable.BUTTON_DOWN,
            UiSkinNames.Drawable.BUTTON_DISABLED,
            UiSkinNames.Drawable.SLIDER_BACKGROUND,
            UiSkinNames.Drawable.SLIDER_KNOB,

            UiSkinNames.Icon.PAUSE,
            UiSkinNames.Icon.QUEST,
            UiSkinNames.Icon.INVENTORY,
            UiSkinNames.Icon.SKILL_TREE,
            UiSkinNames.Icon.INTERACT,
            UiSkinNames.Icon.MOVE_UP,
            UiSkinNames.Icon.MOVE_DOWN,
            UiSkinNames.Icon.MOVE_LEFT,
            UiSkinNames.Icon.MOVE_RIGHT,
            UiSkinNames.Effect.STRENGTHEN,
            UiSkinNames.Effect.ARMORED,
            UiSkinNames.Effect.FRAGILE,
            UiSkinNames.Effect.WEAKNESS,
            UiSkinNames.Effect.FLAME,
            UiSkinNames.Effect.STUN
        )


        requiredDrawables.forEach { name ->
            check(skin.has(name, Drawable::class.java)) {
                "UI Skin did not register Drawable '$name'."
            }

            // Also confirm that Skin.getDrawable() can resolve it.
            skin.getDrawable(name)
        }

        check(
            skin.has(
                UiSkinNames.ButtonStyle.DEFAULT,
                TextButton.TextButtonStyle::class.java
            )
        ) {
            "Default TextButton style was not registered."
        }

        check(
            skin.has(
                UiSkinNames.ButtonStyle.DANGER,
                TextButton.TextButtonStyle::class.java
            )
        ) {
            "Danger TextButton style was not registered."
        }

        check(
            skin.has(
                UiSkinNames.LabelStyle.DEFAULT,
                Label.LabelStyle::class.java
            )
        ) {
            "Default Label style was not registered."
        }

        check(
            skin.has(
                UiSkinNames.LabelStyle.TITLE,
                Label.LabelStyle::class.java
            )
        ) {
            "Title Label style was not registered."
        }
    }

    override fun dispose() {
        /*
         * Skin owns its font and style objects.
         * NinePatchLoader owns the textures it generated by
         * cropping the .9.png source images.
         *
         * AssetManager owns title_background and slider_knob.
         */
        skin.dispose()
        ninePatchLoader.dispose()
    }

    companion object {
        private const val DEFAULT_FONT = "default-font"
    }

    private fun registerTextureDrawable(
        skinName: String,
        assetPath: String
    ) {
        val drawable: Drawable = TextureRegionDrawable(
            TextureRegion(
                assets.texture(assetPath)
            )
        )

        skin.add(
            skinName,
            drawable,
            Drawable::class.java
        )
    }
}
