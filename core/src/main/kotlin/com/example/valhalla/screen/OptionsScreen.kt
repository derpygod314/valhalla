package com.example.valhalla.screen

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Slider
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.ValhallaGame
import com.example.valhalla.ui.UiSkinNames
import kotlin.math.roundToInt

class OptionsScreen(
    game: ValhallaGame,
    private val onBack: () -> Unit
) : BaseScreen(game) {

    init {
        val skin = game.uiFactory.skin
        val settings = game.settings

        val root = Table().apply {
            setFillParent(true)

            background = skin.getDrawable(
                UiSkinNames.Drawable.PANEL
            )

            pad(50f)
        }

        val title = Label(
            "OPTIONS",
            skin,
            UiSkinNames.LabelStyle.TITLE
        ).apply {
            setFontScale(1.8f)
        }

        /*
         * Value labels.
         */
        val masterValue = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        )

        val bgmValue = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        )

        val sfxValue = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        )

        val dialogOpacityValue = Label(
            "",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        )

        val masterSlider = createSlider(settings.masterVolume)

        val bgmSlider = createSlider(settings.bgmVolume)

        val sfxSlider = createSlider(settings.sfxVolume)

        val dialogOpacitySlider = createSlider(settings.dialogOpacity)

        fun updateLabels() {
            masterValue.setText(percent(masterSlider.value))

            bgmValue.setText(percent(bgmSlider.value))

            sfxValue.setText(percent(sfxSlider.value))

            dialogOpacityValue.setText(percent(dialogOpacitySlider.value))
        }

        val sliderListener = object : ChangeListener() {
            override fun changed(
                event: ChangeEvent?,
                actor: Actor?
            ) {
                settings.masterVolume = masterSlider.value

                settings.bgmVolume = bgmSlider.value

                settings.sfxVolume = sfxSlider.value

                settings.dialogOpacity = dialogOpacitySlider.value

                game.audio.refreshVolumes()

                updateLabels()
            }
        }

        masterSlider.addListener(
            sliderListener
        )

        bgmSlider.addListener(
            sliderListener
        )

        sfxSlider.addListener(
            sliderListener
        )

        dialogOpacitySlider.addListener(
            sliderListener
        )

        updateLabels()

        root.add(title)
            .colspan(3)
            .padBottom(45f)

        root.row()

        addOptionRow(
            table = root,
            name = "Master Volume",
            slider = masterSlider,
            valueLabel = masterValue
        )

        addOptionRow(
            table = root,
            name = "BGM Volume",
            slider = bgmSlider,
            valueLabel = bgmValue
        )

        addOptionRow(
            table = root,
            name = "SFX Volume",
            slider = sfxSlider,
            valueLabel = sfxValue
        )

        addOptionRow(
            table = root,
            name = "Dialog Opacity",
            slider = dialogOpacitySlider,
            valueLabel = dialogOpacityValue
        )

        val explanation = Label(
            "Master Volume controls all audio. " +
                "Dialog Opacity: 0% is transparent; " +
                "100% is fully opaque.",
            skin,
            UiSkinNames.LabelStyle.DEFAULT
        ).apply {
            setWrap(true)
        }

        root.add(explanation)
            .colspan(3)
            .width(900f)
            .padTop(25f)
            .padBottom(35f)

        root.row()

        val backButton = TextButton(
            "Back",
            skin,
            UiSkinNames.ButtonStyle.DEFAULT
        )

        root.add(backButton)
            .colspan(3)
            .width(300f)
            .height(70f)

        backButton.addListener(
            object : ChangeListener() {
                override fun changed(
                    event: ChangeEvent?,
                    actor: Actor?
                ) {
                    onBack()
                }
            }
        )

        stage.addActor(root)
    }

    private fun createSlider(
        initialValue: Float
    ): Slider {
        return Slider(
            0f,
            1f,
            0.01f,
            false,
            game.uiFactory.skin,
            UiSkinNames.SliderStyle.DEFAULT_HORIZONTAL
        ).apply {
            value =
                initialValue.coerceIn(0f, 1f)
        }
    }

    private fun addOptionRow(
        table: Table,
        name: String,
        slider: Slider,
        valueLabel: Label
    ) {
        val skin = game.uiFactory.skin

        table.add(
            Label(
                name,
                skin,
                UiSkinNames.LabelStyle.DEFAULT
            )
        ).width(300f)
            .left()
            .pad(15f)

        table.add(slider)
            .width(500f)
            .height(55f)
            .pad(15f)

        table.add(valueLabel)
            .width(100f)
            .pad(15f)

        table.row()
    }

    private fun percent(
        value: Float
    ): String {
        return "${(value * 100f).roundToInt()}%"
    }
}
