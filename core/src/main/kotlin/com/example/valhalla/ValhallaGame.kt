package com.example.valhalla

import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Screen
import com.badlogic.gdx.utils.Json
import com.badlogic.gdx.utils.SerializationException
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.assets.GameAssets
import com.example.valhalla.audio.AudioService
import com.example.valhalla.data.GameState
import com.example.valhalla.data.SaveRecord
import com.example.valhalla.data.SaveRepository
import com.example.valhalla.data.SaveService
import com.example.valhalla.data.SettingsRepository
import com.example.valhalla.data.definition.GameData
import com.example.valhalla.data.definition.GameDataLoader
import com.example.valhalla.inventory.WeaponService
import com.example.valhalla.screen.GameplayScreen
import com.example.valhalla.screen.LoadingScreen
import com.example.valhalla.screen.TitleScreen
import com.example.valhalla.ui.UiFactory
import com.example.valhalla.dialog.DialogLoader
import com.example.valhalla.dialog.DialogRepository
import com.example.valhalla.data.SaveStateParticipant
import java.nio.charset.StandardCharsets

class ValhallaGame(
    saveRepository: SaveRepository
) : Game() {
    private var expandedEnemyAssetsQueued =
        false
    private var saveGeneration: Long = 0L
    val saveService =
        SaveService(saveRepository)

    val assets =
        GameAssets()

    lateinit var settings: SettingsRepository
        private set

    lateinit var uiFactory: UiFactory
        private set

    lateinit var data: GameData
        private set

    lateinit var audio: AudioService
        private set

    var currentState: GameState? = null
        private set

    private val json = Json().apply {
        setIgnoreUnknownFields(true)
        setUsePrototypes(false)
    }

    private var bootstrapFinished = false
    lateinit var dialogs: DialogRepository
        private set

    override fun create() {
        settings = SettingsRepository()

        setScreen(
            LoadingScreen(this)
        )
    }

    fun finishBootstrap() {
        if (bootstrapFinished) {
            return
        }

        try {
            if (!::uiFactory.isInitialized) {
                uiFactory = UiFactory(assets)
            }

            if (!::data.isInitialized) {
                data = GameDataLoader().loadAll()
            }
            if (!expandedEnemyAssetsQueued) {
                assets.queueExpandedEnemyTextures(
                    data.enemyRepository.all()
                )

                expandedEnemyAssetsQueued = true

                assets.finishAdditionalLoading()
            }
            if (!::dialogs.isInitialized) {
                dialogs = DialogLoader().load()
            }

            if (!::audio.isInitialized) {
                audio = AudioService(
                    assets = assets,
                    settings = settings
                )
            }

            bootstrapFinished = true

            showTitle()
        } catch (error: Throwable) {
            bootstrapFinished = false

            Gdx.app.error(
                "Bootstrap",
                "Valhalla startup failed.",
                error
            )

            throw error
        }
    }

    fun showTitle() {
        check(::uiFactory.isInitialized) {
            "UiFactory must be initialized before showing TitleScreen."
        }

        check(::data.isInitialized) {
            "GameData must be initialized before showing TitleScreen."
        }

        check(::dialogs.isInitialized) {
            "DialogRepository must be initialized before showing TitleScreen."
        }

        check(::audio.isInitialized) {
            "AudioService must be initialized before showing TitleScreen."
        }

        audio.playBgm(
            AssetPaths.Audio.Bgm.TITLE
        )

        switchScreen(
            TitleScreen(this)
        )
    }

    fun startNewGame(
        slotId: Int
    ) {
        require(slotId in 1..3) {
            "Save slot must be between 1 and 3."
        }

        val state =
            GameState.newGame(slotId)

        WeaponService.replaceInventoryWithWeapon(
            state = state,
            type = "sword",
            level = 3
        )

        val now =
            System.currentTimeMillis()

        state.lastSavedEpochMs = now


        currentState = state

        val record = createRecord(
            state = state,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )

        saveService.upsert(
            record = record,
            onSuccess = {
                openGameplayScreen(state)
            },
            onFailure = { error ->
                if (currentState === state) {
                    currentState = null
                }

                Gdx.app.error(
                    "Valhalla",
                    "Could not create save slot $slotId.",
                    error
                )
            }
        )
    }

    fun loadGame(
        record: SaveRecord
    ): Result<GameState> {
        return runCatching {
            Gdx.app.log(
                "SaveLoad",
                "Deserializing slot ${record.slotId}."
            )

            require(record.slotId in 1..3) {
                "Invalid save slot ID: ${record.slotId}"
            }

            require(record.stateJson.isNotBlank()) {
                "Save slot ${record.slotId} contains no game data."
            }

            val state = json.fromJson(
                GameState::class.java,
                record.stateJson
            ) ?: throw SerializationException(
                "Save data was empty."
            )

            state.currentSlotId =
                record.slotId

            state.playTimeSeconds =
                maxOf(
                    state.playTimeSeconds,
                    record.playTimeSeconds
                )
            currentState = state
            Gdx.app.log(
                "SaveLoad",
                buildString {
                    append("Slot ")
                    append(record.slotId)
                    append(" loaded. Location=")
                    append(state.location)
                    append(", battle=")
                    append(state.savedDuringBattle)
                    append(", weapon=")
                    append(state.equippedWeaponType)
                    append(", weaponId=")
                    append(state.equippedWeaponInstanceId)
                }
            )

            state
        }.onFailure { error ->
            currentState = null

            Gdx.app.error(
                "SaveLoad",
                "Failed to load slot ${record.slotId}.",
                error
            )
        }
    }

    fun enterLoadedGame() {
        val state = currentState
            ?: throw IllegalStateException(
                "Cannot enter the loaded game because no " +
                    "GameState is active."
            )

        openGameplayScreen(state)

        /*
         * Persist migrations and repaired defaults. Failure here
         * does not prevent the player from entering the game.
         */
        saveCurrentGame(
            onSuccess = {
                Gdx.app.log(
                    "SaveLoad",
                    "Migrated save was persisted."
                )
            },
            onFailure = { error ->
                Gdx.app.error(
                    "SaveLoad",
                    "The game opened, but the migrated save could not be persisted.",
                    error
                )
            }
        )
    }

    fun saveCurrentGame(
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val generation =
            ++saveGeneration
        val state = currentState

        if (state == null) {
            onFailure(
                IllegalStateException(
                    "No active game to save."
                )
            )
            return
        }

        val now =
            System.currentTimeMillis()

        state.lastSavedEpochMs = now

        saveService.get(
            slotId = state.currentSlotId,
            onSuccess = { existing ->
                val record = createRecord(
                    state = state,
                    createdAtEpochMs =
                        existing?.createdAtEpochMs
                            ?: now,
                    updatedAtEpochMs = now
                )

                saveService.upsert(
                    record = record,
                    onSuccess = {
                        Gdx.app.log(
                            "Save",
                            "Completed save generation $generation."
                        )

                        onSuccess()
                    },
                    onFailure = { error ->
                        Gdx.app.error(
                            "Save",
                            "Save generation $generation failed.",
                            error
                        )

                        onFailure(error)
                    }
                )
            },
            onFailure = onFailure
        )
    }

    fun clearLoadedGame() {
        Gdx.app.log(
            "Valhalla",
            "Clearing active game state."
        )

        currentState = null
    }

    fun switchScreen(
        newScreen: Screen
    ) {
        setScreen(newScreen)
    }

    private fun openGameplayScreen(
        state: GameState
    ) {
        currentState = state

        Gdx.app.log(
            "GameplayStartup",
            "Opening slot ${state.currentSlotId}; " +
                "location=${state.location}; " +
                "schema=${state.schemaVersion}"
        )

        try {
            val gameplayScreen = GameplayScreen(
                game = this,
                initialState = state
            )

            switchScreen(gameplayScreen)

            Gdx.app.log(
                "GameplayStartup",
                "GameplayScreen opened successfully."
            )
        } catch (error: Throwable) {
            Gdx.app.error(
                "GameplayStartup",
                buildThrowableReport(error),
                error
            )

            /*
             * Do not clear the state or return to Title while
             * diagnosing this error.
             */
            throw error
        }
    }

    private fun buildThrowableReport(
        error: Throwable
    ): String {
        val result = StringBuilder(
            "GameplayScreen creation failed."
        )

        var current: Throwable? = error
        var depth = 0

        while (
            current != null &&
            depth < 12
        ) {
            result.append("\n")
            result.append(depth)
            result.append(": ")
            result.append(
                current.javaClass.name
            )
            result.append(": ")
            result.append(
                current.message
                    ?: "(no message)"
            )

            current = current.cause
            depth++
        }

        return result.toString()
    }

    private fun createRecord(
        state: GameState,
        createdAtEpochMs: Long,
        updatedAtEpochMs: Long
    ): SaveRecord {
        val stateJson =
            json.toJson(state)

        val sizeBytes =
            stateJson.toByteArray(
                StandardCharsets.UTF_8
            ).size

        Gdx.app.log(
            "SaveSize",
            "Slot ${state.currentSlotId}: " +
                "$sizeBytes bytes."
        )

        if (sizeBytes > SAVE_SIZE_WARNING_BYTES) {
            Gdx.app.error(
                "SaveSize",
                "Save slot ${state.currentSlotId} is large: " +
                    "$sizeBytes bytes."
            )
        }

        return SaveRecord(
            slotId = state.currentSlotId,
            createdAtEpochMs =
                createdAtEpochMs,
            updatedAtEpochMs =
                updatedAtEpochMs,
            displayName =
                "Save Slot ${state.currentSlotId}",
            locationName =
                state.location,
            floorReached =
                state.highestFloorReached,
            playTimeSeconds =
                state.playTimeSeconds,
            stateJson =
                stateJson
        )
    }


    override fun pause() {
        super.pause()

        if (::audio.isInitialized) {
            audio.pauseBgm()
        }

        val state = currentState ?: return

        runCatching {
            (screen as? SaveStateParticipant)
                ?.prepareStateForSave()
        }.onFailure { error ->
            Gdx.app.error(
                "LifecycleSave",
                "Could not prepare runtime state before pause.",
                error
            )
        }

        saveCurrentGame(
            onSuccess = {
                Gdx.app.log(
                    "LifecycleSave",
                    "Game saved while entering the background. " +
                        "Slot=${state.currentSlotId}"
                )
            },
            onFailure = { error ->
                Gdx.app.error(
                    "LifecycleSave",
                    "Background save failed.",
                    error
                )
            }
        )
    }

    override fun resume() {
        super.resume()

        if (::audio.isInitialized) {
            audio.resumeBgm()
        }
    }

    override fun dispose() {
        screen?.dispose()

        saveService.dispose()

        if (::audio.isInitialized) {
            audio.stopBgm()
        }

        if (::uiFactory.isInitialized) {
            uiFactory.dispose()
        }

        assets.dispose()
    }

    fun requireDialogs(): DialogRepository {
        check(::dialogs.isInitialized) {
            "DialogRepository has not been initialized."
        }

        return dialogs
    }

    private fun normalizeBiome(
        biome: String
    ): String {
        return when (biome.lowercase()) {
            "default" -> "default"
            "rainy" -> "rainy"
            "hot" -> "hot"
            else -> ""
        }
    }

    private fun biomeFromSeed(
        seed: Long
    ): String {
        val biomes = listOf(
            "default",
            "rainy",
            "hot"
        )

        val index =
            ((seed xor (seed ushr 32)) and
                Long.MAX_VALUE)
                .rem(biomes.size.toLong())
                .toInt()

        return biomes[index]
    }

    companion object {
        private const val SAVE_SIZE_WARNING_BYTES =
            1_000_000
    }

}
