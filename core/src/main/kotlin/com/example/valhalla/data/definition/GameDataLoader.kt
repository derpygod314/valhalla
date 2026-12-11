package com.example.valhalla.data.definition

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.utils.Json
import com.example.valhalla.assets.AssetPaths
import kotlin.random.Random

class GameDataLoader {

    private val json = Json().apply {
        setIgnoreUnknownFields(false)
        setUsePrototypes(false)
    }

    fun loadAll(): GameData {
        val data = GameData()

        data.maps = load(
            AssetPaths.Data.MAPS,
            MapCatalog::class.java
        )
        data.fixedMaps = load(
            AssetPaths.Data.FIXED_MAPS,
            FixedMapCatalog::class.java
        )
        val theme = Random.nextInt(3)
        when (theme) {
            2 -> {
                data.rooms = load(
                    AssetPaths.Data.ROOM_H,
                    RoomCatalog::class.java
                )
            }

            3 -> {
                data.rooms = load(
                    AssetPaths.Data.ROOM_R,
                    RoomCatalog::class.java
                )
            }

            else -> {
                data.rooms = load(
                    AssetPaths.Data.ROOM_D,
                    RoomCatalog::class.java
                )
            }

        }

        data.entities = load(
            AssetPaths.Data.ENTITIES,
            EntityCatalog::class.java
        )

        data.items = load(
            AssetPaths.Data.ITEMS,
            ItemCatalog::class.java
        )

        data.weapons = load(
            AssetPaths.Data.WEAPONS,
            WeaponCatalog::class.java
        )

        data.effects = load(
            AssetPaths.Data.EFFECTS,
            EffectCatalog::class.java
        )

        data.rewards = load(
            AssetPaths.Data.REWARDS,
            RewardCatalog::class.java
        )

        data.quests = load(
            AssetPaths.Data.QUESTS,
            QuestCatalog::class.java
        )

        data.skills = load(
            AssetPaths.Data.SKILLS,
            SkillCatalog::class.java
        )
        data.expanded =
            ExpandedContentLoader().load()
        data.enemyRepository =
            EnemyDefinitionRepository(
                data.expanded
            )
        GameDataValidator.validate(data)

        return data
    }

    private fun <T> load(
        path: String,
        type: Class<T>
    ): T {
        val file = Gdx.files.internal(path)

        if (!file.exists()) {
            throw GameDataLoadException(
                path,
                "File does not exist."
            )
        }

        return try {
            json.fromJson(type, file)
                ?: throw GameDataLoadException(
                    path,
                    "Parser returned no data."
                )
        } catch (exception: GameDataLoadException) {
            throw exception
        } catch (exception: Exception) {
            throw GameDataLoadException(
                path = path,
                reason = exception.message
                    ?: exception.javaClass.simpleName,
                cause = exception
            )
        }
    }
}

class GameDataLoadException(
    val path: String,
    val reason: String,
    cause: Throwable? = null
) : RuntimeException(
    "Failed to load '$path': $reason",
    cause
)
