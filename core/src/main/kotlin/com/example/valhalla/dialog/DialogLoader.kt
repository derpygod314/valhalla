package com.example.valhalla.dialog

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.Json
import com.example.valhalla.assets.AssetPaths

class DialogLoader {

    private val json = Json().apply {
        setIgnoreUnknownFields(false)
        setUsePrototypes(false)
    }

    fun load(): DialogRepository {
        val catalog =
            loadJson(
                path =
                    AssetPaths.Data.DIALOG_CATALOG,
                type =
                    DialogCatalogDefinition::class.java
            )

        if (catalog.schemaVersion != 1) {
            throw DialogDataException(
                AssetPaths.Data.DIALOG_CATALOG,
                "Unsupported catalog schema version " +
                    "${catalog.schemaVersion}."
            )
        }

        val files = catalog.files.map {
                path ->

            loadJson(
                path = path,
                type =
                    DialogFileDefinition::class.java
            )
        }

        DialogValidator.validate(
            catalog = catalog,
            files = files
        )

        return DialogRepository(files)
    }

    private fun <T> loadJson(
        path: String,
        type: Class<T>
    ): T {
        val file =
            Gdx.files.internal(path)

        if (!file.exists()) {
            throw DialogDataException(
                path,
                "File does not exist."
            )
        }

        return try {
            json.fromJson(type, file)
                ?: throw DialogDataException(
                    path,
                    "Parser returned no data."
                )
        } catch (
            error: DialogDataException
        ) {
            throw error
        } catch (error: Throwable) {
            throw DialogDataException(
                path = path,
                reason =
                    error.message
                        ?: error.javaClass.simpleName,
                cause = error
            )
        }
    }
}

class DialogDataException(
    val path: String,
    val reason: String,
    cause: Throwable? = null
) : RuntimeException(
    "Dialog data error in '$path': $reason",
    cause
)

class DialogValidationException(
    val validationErrors: List<String>
) : RuntimeException(
    validationErrors.joinToString(
        separator = "\n",
        prefix =
            "Dialog validation failed:\n"
    )
)
