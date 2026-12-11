package com.example.valhalla.data.definition

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.Json
import com.example.valhalla.assets.AssetPaths

class ExpandedContentLoader {

    private val json = Json().apply {
        setIgnoreUnknownFields(false)
        setUsePrototypes(false)
    }

    fun load(): ExpandedContentDefinition {
        val manifest = loadJson(
            AssetPaths.Data.CONTENT_MANIFEST,
            ContentManifestDefinition::class.java
        )

        val result =
            ExpandedContentDefinition()

        result.manifest = manifest

        result.terrains = loadJson(
            manifest.terrainCatalog,
            TerrainCatalogDefinition::class.java
        )

        result.specialEnemies = loadJson(
            manifest.specialEnemyCatalog,
            SpecialEnemyCatalogDefinition::class.java
        )

        result.prologue = loadJson(
            manifest.prologueScript,
            EncounterScriptDefinition::class.java
        )

        result.ending = loadJson(
            manifest.endingScript,
            EncounterScriptDefinition::class.java
        )

        manifest.biomes.forEach { biome ->
            val id =
                biome.id.lowercase()

            result.roomCatalogs[id] =
                loadJson(
                    biome.roomCatalog,
                    RoomCatalog::class.java
                )

            result.enemyCatalogs[id] =
                loadJson(
                    biome.enemyCatalog,
                    BiomeEnemyCatalogDefinition::class.java
                )
        }

        ExpandedContentValidator.validate(
            result
        )

        return result
    }

    private fun <T> loadJson(
        path: String,
        type: Class<T>
    ): T {
        require(path.isNotBlank()) {
            "Expanded content path cannot be blank."
        }

        val file =
            Gdx.files.internal(path)

        if (!file.exists()) {
            throw ExpandedContentException(
                path,
                "File does not exist."
            )
        }

        return try {
            json.fromJson(type, file)
                ?: throw ExpandedContentException(
                    path,
                    "Parser returned no data."
                )
        } catch (
            error: ExpandedContentException
        ) {
            throw error
        } catch (error: Throwable) {
            throw ExpandedContentException(
                path = path,
                reason =
                    error.message
                        ?: error.javaClass.simpleName,
                cause = error
            )
        }
    }
}

class ExpandedContentException(
    val path: String,
    val reason: String,
    cause: Throwable? = null
) : RuntimeException(
    "Expanded content error in '$path': $reason",
    cause
)

class ExpandedContentValidationException(
    val errors: List<String>
) : RuntimeException(
    errors.joinToString(
        separator = "\n",
        prefix =
            "Expanded content validation failed:\n"
    )
)
