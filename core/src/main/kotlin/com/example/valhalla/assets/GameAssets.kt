package com.example.valhalla.assets

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.assets.AssetDescriptor
import com.badlogic.gdx.assets.AssetErrorListener
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.GdxRuntimeException
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.example.valhalla.data.definition.EntityDefinition

class GameAssets : Disposable, AssetErrorListener {

    val manager = AssetManager().apply {
        setErrorListener(this@GameAssets)
    }

    private val validationErrors = mutableListOf<String>()

    private var asynchronousError: Throwable? = null

    private var assetsQueued = false

    val progress: Float
        get() = manager.progress

    fun queueAssets() {
        if (assetsQueued) {
            return
        }

        assetsQueued = true
        validationErrors.clear()

        queueRequiredTexture(AssetPaths.Ui.TITLE_BACKGROUND)

        queueRequiredTexture(AssetPaths.Ui.SLIDER_KNOB)

        validateRequiredFile(AssetPaths.Ui.PANEL)
        validateRequiredFile(AssetPaths.Ui.DIALOG)
        validateRequiredFile(AssetPaths.Ui.BUTTON_NORMAL)
        validateRequiredFile(AssetPaths.Ui.BUTTON_PRESSED)
        validateRequiredFile(AssetPaths.Ui.BUTTON_DISABLED)
        validateRequiredFile(AssetPaths.Ui.SLIDER_TRACK)

        queueRequiredTexture(AssetPaths.Facing.PLAYER)
        queueRequiredTexture(AssetPaths.Facing.ENEMY)

        queueRequiredTexture(AssetPaths.Player.IDLE)
        queueRequiredTexture(AssetPaths.Player.MOVE)
        queueRequiredTexture(AssetPaths.Ui.ICON_ACTIVE_QUEST)
        queueRequiredTexture(AssetPaths.Ui.ICON_COMPLETED_QUEST)

        listOf("sword", "lance", "bow", "staff").forEach { weapon ->
            queueRequiredTexture(AssetPaths.Player.idle(weapon))
            queueRequiredTexture(AssetPaths.Player.move(weapon))
            queueRequiredTexture(AssetPaths.Player.attack(weapon))
        }


        queueRequiredTexture(AssetPaths.Particle.ARROW)
        queueRequiredTexture(AssetPaths.Particle.STAFF_NORMAL_ATTACK)
        queueRequiredTexture(AssetPaths.Particle.FIRESTORM)
        queueRequiredTexture(AssetPaths.Particle.TELEPORT)
        queueRequiredTexture(AssetPaths.Particle.CHARGED_THUNDER)
        queueRequiredTexture(AssetPaths.EffectIcon.STRENGTHEN)
        queueRequiredTexture(AssetPaths.EffectIcon.ARMORED)
        queueRequiredTexture(AssetPaths.EffectIcon.FRAGILE)
        queueRequiredTexture(AssetPaths.EffectIcon.WEAKNESS)
        queueRequiredTexture(AssetPaths.EffectIcon.FLAME)
        queueRequiredTexture(AssetPaths.EffectIcon.STUN)

        if (validationErrors.isNotEmpty()) {
            throw AssetValidationException(
                validationErrors.toList()
            )
        }
        queueRequiredTexture(AssetPaths.Ui.ICON_PAUSE)
        queueRequiredTexture(AssetPaths.Ui.ICON_QUEST)
        queueRequiredTexture(AssetPaths.Ui.ICON_INVENTORY)
        queueRequiredTexture(AssetPaths.Ui.ICON_SKILL_TREE)
        queueRequiredTexture(AssetPaths.Ui.ICON_INTERACT)

        queueRequiredTexture(AssetPaths.Ui.ICON_MOVE_UP)
        queueRequiredTexture(AssetPaths.Ui.ICON_MOVE_DOWN)
        queueRequiredTexture(AssetPaths.Ui.ICON_MOVE_LEFT)
        queueRequiredTexture(AssetPaths.Ui.ICON_MOVE_RIGHT)

        listOf(
            AssetPaths.Terrain.FLOOR_PROLOGUE,
            AssetPaths.Terrain.WALL_PROLOGUE,
            AssetPaths.Terrain.FLOOR_HALL,
            AssetPaths.Terrain.WALL_HALL,
            AssetPaths.Terrain.FLOOR_ENDING,
            AssetPaths.Terrain.WALL_ENDING,
            AssetPaths.Terrain.FLOOR_DEFAULT,
            AssetPaths.Terrain.WALL_DEFAULT,
            AssetPaths.Terrain.FLOOR_RAINY,
            AssetPaths.Terrain.WALL_RAINY,
            AssetPaths.Terrain.FLOOR_HOT,
            AssetPaths.Terrain.WALL_HOT,
            AssetPaths.Terrain.PUDDLE,
            AssetPaths.Terrain.SCORCHED_GROUND,
            AssetPaths.Terrain.SPAWN_MARKER,
            AssetPaths.Terrain.PORTAL_OPEN,
            AssetPaths.Terrain.PORTAL_CLOSED
        ).forEach { path ->
            queueRequiredTexture(path)
        }

        queueRequiredTexture(AssetPaths.Special.NORMAL_CHEST)
        queueRequiredTexture(AssetPaths.Special.GREAT_CHEST)
        queueRequiredTexture(AssetPaths.Special.ODIN)
        queueRequiredTexture(AssetPaths.Special.DWARF)
        queueRequiredTexture(AssetPaths.Special.MERCHANT)

        queueRequiredMusic(AssetPaths.Audio.Bgm.TITLE)
        queueRequiredMusic(AssetPaths.Audio.Bgm.PROLOGUE)
        queueRequiredMusic(AssetPaths.Audio.Bgm.HALL)
        queueRequiredMusic(AssetPaths.Audio.Bgm.DUNGEON)
        queueRequiredMusic(AssetPaths.Audio.Bgm.BATTLE)
        queueRequiredMusic(AssetPaths.Audio.Bgm.BOSS)


        queueRequiredSound(AssetPaths.Audio.Sfx.BUTTON_PRESS)
        queueRequiredSound(AssetPaths.Audio.Sfx.PLAYER_STEP)
        queueRequiredSound(AssetPaths.Audio.Sfx.CHEST_OPEN)
        queueRequiredSound(AssetPaths.Audio.Sfx.PORTAL_OPEN)
        queueRequiredSound(AssetPaths.Audio.Sfx.SAVE)
        queueRequiredSound(AssetPaths.Audio.Sfx.WEAPON_HIT)
        listOf(
            "sword",
            "lance",
            "bow",
            "staff"
        ).forEach { weaponType ->
            queueRequiredTexture(
                AssetPaths.InventoryIcon.weapon(
                    weaponType
                )
            )
        }

        listOf(
            "health_potion",
            "stamina_potion",
            "accelerate_potion",
            "strength_potion",
            "armor_potion",
            "fragile_potion",
            "weakness_potion",
            "flame_potion",
            "stun_potion",
            "mimirs_tear",
            "dwarves_steel"
        ).forEach { itemId ->
            AssetPaths.InventoryIcon.item(itemId)
                ?.let(::queueRequiredTexture)
        }
        queueRequiredTexture(
            AssetPaths.Battle.NO_ABILITY
        )

        listOf(
            "sword",
            "lance",
            "bow",
            "staff"
        ).forEach { weaponType ->
            for (abilityNumber in 1..4) {
                queueRequiredTexture(
                    AssetPaths.Battle.ability(
                        weaponType,
                        abilityNumber
                    )
                )
            }
        }
        queueRequiredTexture(
            AssetPaths.Special.TYR
        )

        queueRequiredTexture(
            AssetPaths.Special.ULLR
        )

        queueRequiredTexture(
            AssetPaths.Special.NJOROR
        )
        queueRequiredTexture(
            AssetPaths.Special.PIXIE
        )

        queueRequiredTexture(
            AssetPaths.Special.WEAPON_DESTROYER_9000
        )
        queueRequiredTexture(
            AssetPaths.Special.MAGNI
        )

        queueRequiredTexture(
            AssetPaths.Special.MODI
        )
        queueRequiredTexture(
            AssetPaths.Special.SAEHRIMNIR
        )
        listOf(
            AssetPaths.RuneIcon.MADNESS,
            AssetPaths.RuneIcon.PURITY,
            AssetPaths.RuneIcon.RUTHLESSNESS,
            AssetPaths.RuneIcon.SLOTH,
            AssetPaths.RuneIcon.THORNS,

            AssetPaths.QuestItemIcon.MAGNIS_AXE,
            AssetPaths.QuestItemIcon.MODIS_HAMMER,
            AssetPaths.QuestItemIcon.GULLFAXI,

            AssetPaths.PerkIcon.TYR_BLESSING,
            AssetPaths.PerkIcon.ULLR_BLESSING,
            AssetPaths.PerkIcon.NJOROR_BLESSING,
            AssetPaths.PerkIcon.MAGNI_MODI_BLESSING,
            AssetPaths.PerkIcon.TERRAIN_NEGATION_RING,
            AssetPaths.PerkIcon.ODINS_FINAL_BLESSING
        ).forEach { path ->
            queueRequiredTexture(path)
        }
    }

    fun update(): Boolean {
        asynchronousError?.let { error ->
            throw error
        }

        val finished = manager.update()

        asynchronousError?.let { error ->
            throw error
        }

        return finished
    }

    fun texture(path: String): Texture {
        check(manager.isLoaded(path, Texture::class.java)) {
            "Texture has not been loaded by AssetManager: $path"
        }

        return manager.get(
            path,
            Texture::class.java
        )
    }

    override fun error(
        asset: AssetDescriptor<*>,
        throwable: Throwable
    ) {
        val wrapped = GdxRuntimeException(
            "AssetManager could not load '${asset.fileName}'.",
            throwable
        )

        asynchronousError = wrapped

        Gdx.app.error(
            "GameAssets",
            "Could not load asset: ${asset.fileName}",
            throwable
        )
    }

    fun queueRequiredTexture(path: String) {
        val file = Gdx.files.internal(path)

        if (!file.exists()) {
            validationErrors += "Missing texture: $path"
            return
        }

        if (file.length() <= 0L) {
            validationErrors += "Texture is empty: $path"
            return
        }

        manager.load(
            path,
            Texture::class.java
        )
    }

    private fun validateRequiredFile(path: String) {
        val file = Gdx.files.internal(path)

        if (!file.exists()) {
            validationErrors += "Missing asset: $path"
            return
        }

        if (file.length() <= 0L) {
            validationErrors += "Asset is empty: $path"
        }
    }

    override fun dispose() {
        manager.dispose()
    }

    private fun queueRequiredMusic(path: String) {
        val file = Gdx.files.internal(path)

        Gdx.app.log(
            "AudioCheck",
            "path=$path, exists=${file.exists()}, " +
                "size=${if (file.exists()) file.length() else -1L}"
        )

        if (!file.exists()) {
            validationErrors += "Missing music: $path"
            return
        }

        if (file.length() <= 0L) {
            validationErrors += "Music file is empty: $path"
            return
        }

        manager.load(path, Music::class.java)
    }

    private fun queueRequiredSound(path: String) {
        val file = Gdx.files.internal(path)

        if (!file.exists()) {
            validationErrors += "Missing sound: $path"
            return
        }

        if (file.length() <= 0L) {
            validationErrors += "Sound file is empty: $path"
            return
        }

        manager.load(path, Sound::class.java)
    }

    fun music(path: String): Music {
        check(manager.isLoaded(path, Music::class.java)) {
            "Music has not been loaded: $path"
        }

        return manager.get(
            path,
            Music::class.java
        )
    }

    fun sound(path: String): Sound {
        check(manager.isLoaded(path, Sound::class.java)) {
            "Sound has not been loaded: $path"
        }

        return manager.get(
            path,
            Sound::class.java
        )
    }

    fun queueExpandedEnemyTextures(
        definitions:
        Collection<EntityDefinition>
    ) {
        definitions
            .flatMap { enemy ->
                listOf(
                    enemy.sprite,
                    enemy.eliteSprite
                )
            }
            .filter {
                it.isNotBlank()
            }
            .distinct()
            .forEach(::queueRequiredTexture)
    }

    fun finishAdditionalLoading() {
        manager.finishLoading()
    }
}

class AssetValidationException(
    val validationErrors: List<String>
) : RuntimeException(
    validationErrors.joinToString(
        separator = "\n",
        prefix = "Asset validation failed:\n"
    )
)
