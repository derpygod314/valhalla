package com.example.valhalla.data.definition

import com.example.valhalla.encounter.EncounterActionTypes
import com.example.valhalla.encounter.EncounterTriggerTypes

object ExpandedContentValidator {

    private val requiredBiomes =
        setOf(
            "default",
            "rainy",
            "hot"
        )

    private val validTiers =
        setOf(
            "NORMAL",
            "BOSS",
            "SPECIAL"
        )

    private val validAbilityTypes =
        setOf(
            "MELEE",
            "RANGED",
            "ENHANCEMENT"
        )

    private val validTerrainTypes =
        setOf(
            "FLOOR",
            "WALL",
            "PUDDLE",
            "SCORCHED_GROUND"
        )

    fun validate(
        content: ExpandedContentDefinition
    ) {
        val errors =
            mutableListOf<String>()

        validateManifest(
            content,
            errors
        )

        validateTerrains(
            content.terrains,
            errors
        )

        content.enemyCatalogs.forEach { (biome, catalog) ->

            validateBiomeEnemies(
                biome,
                catalog,
                errors
            )
        }

        validateSpecialEnemies(
            content.specialEnemies,
            errors
        )

        validateScript(
            "prologue",
            content.prologue,
            errors
        )

        validateScript(
            "ending",
            content.ending,
            errors
        )

        if (errors.isNotEmpty()) {
            throw ExpandedContentValidationException(
                errors
            )
        }
    }

    private fun validateManifest(
        content: ExpandedContentDefinition,
        errors: MutableList<String>
    ) {
        if (
            content.manifest.schemaVersion != 1
        ) {
            errors +=
                "Unsupported content manifest version."
        }

        val biomeIds =
            content.manifest.biomes
                .map {
                    it.id.lowercase()
                }
                .toSet()

        if (biomeIds != requiredBiomes) {
            errors +=
                "Manifest biomes must be exactly " +
                    requiredBiomes.joinToString()
        }

        requiredBiomes.forEach { biome ->
            if (
                content.roomCatalogs[biome] ==
                null
            ) {
                errors +=
                    "Missing room catalog for '$biome'."
            }

            if (
                content.enemyCatalogs[biome] ==
                null
            ) {
                errors +=
                    "Missing enemy catalog for '$biome'."
            }
        }
    }

    private fun validateTerrains(
        catalog: TerrainCatalogDefinition,
        errors: MutableList<String>
    ) {
        validateUniqueIds(
            "terrain",
            catalog.terrains.map {
                it.id
            },
            errors
        )

        catalog.terrains.forEach { terrain ->
            if (
                terrain.type.uppercase() !in
                validTerrainTypes
            ) {
                errors +=
                    "Terrain '${terrain.id}' has invalid " +
                        "type '${terrain.type}'."
            }

            if (
                terrain.texture.isBlank()
            ) {
                errors +=
                    "Terrain '${terrain.id}' has no texture."
            }

            if (
                terrain.movementStaminaCost <
                0
            ) {
                errors +=
                    "Terrain '${terrain.id}' has negative " +
                        "movement cost."
            }
        }
    }

    private fun validateBiomeEnemies(
        biome: String,
        catalog: BiomeEnemyCatalogDefinition,
        errors: MutableList<String>
    ) {
        if (
            catalog.biome.lowercase() !=
            biome
        ) {
            errors +=
                "Enemy catalog '$biome' declares biome " +
                    "'${catalog.biome}'."
        }

        val normals =
            catalog.enemies.count {
                it.tier.equals(
                    "NORMAL",
                    true
                )
            }

        val bosses =
            catalog.enemies.count {
                it.tier.equals(
                    "BOSS",
                    true
                )
            }

        if (normals != 3) {
            errors +=
                "Biome '$biome' must define exactly " +
                    "3 Normal enemies."
        }

        if (bosses != 1) {
            errors +=
                "Biome '$biome' must define exactly " +
                    "1 Boss."
        }

        validateEnemies(
            source = "biome '$biome'",
            enemies = catalog.enemies,
            errors = errors
        )
    }

    private fun validateSpecialEnemies(
        catalog:
        SpecialEnemyCatalogDefinition,
        errors: MutableList<String>
    ) {
        validateEnemies(
            source = "special enemies",
            enemies = catalog.enemies,
            errors = errors
        )

        catalog.enemies.forEach { enemy ->
            if (
                !enemy.tier.equals(
                    "SPECIAL",
                    true
                )
            ) {
                errors +=
                    "Special enemy '${enemy.id}' must use " +
                        "tier SPECIAL."
            }
        }
    }

    private fun validateEnemies(
        source: String,
        enemies:
        List<ExpandedEnemyDefinition>,
        errors: MutableList<String>
    ) {
        validateUniqueIds(
            "$source enemy",
            enemies.map { it.id },
            errors
        )

        enemies.forEach { enemy ->
            if (
                enemy.tier.uppercase() !in
                validTiers
            ) {
                errors +=
                    "$source enemy '${enemy.id}' has invalid tier."
            }

            if (enemy.maxHealth <= 0) {
                errors +=
                    "$source enemy '${enemy.id}' must have " +
                        "positive Health."
            }

            if (enemy.maxStamina < 0) {
                errors +=
                    "$source enemy '${enemy.id}' has negative " +
                        "Stamina."
            }

            if (enemy.sprite.isBlank()) {
                errors +=
                    "$source enemy '${enemy.id}' has no sprite."
            }

            if (enemy.abilitiesPerTurn <= 0) {
                errors +=
                    "$source enemy '${enemy.id}' must use at " +
                        "least one ability per turn."
            }

            validateUniqueIds(
                "${enemy.id} ability",
                enemy.abilities.map {
                    it.id
                },
                errors
            )

            enemy.abilities.forEach { ability ->

                if (
                    ability.type.uppercase() !in
                    validAbilityTypes
                ) {
                    errors +=
                        "Ability '${ability.id}' has invalid type."
                }

                if (
                    ability.damage < 0 ||
                    ability.staminaCost < 0 ||
                    ability.rangeRadius < 0 ||
                    ability.knockbackTiles < 0 ||
                    ability.repeatCount <= 0
                ) {
                    errors +=
                        "Ability '${ability.id}' has invalid " +
                            "numeric values."
                }
            }
        }
    }

    private fun validateScript(
        source: String,
        script: EncounterScriptDefinition,
        errors: MutableList<String>
    ) {

        if (script.id.isBlank()) {
            errors +=
                "$source script has a blank ID."
        }

        validateUniqueIds(
            "$source step",
            script.steps.map { it.id },
            errors
        )

        val stepIds =
            script.steps.map {
                it.id
            }.toSet()

        script.steps.forEach { step ->
            if (
                step.trigger.uppercase() !in
                EncounterTriggerTypes.ALL
            ) {
                errors +=
                    "$source step '${step.id}' has unsupported " +
                        "trigger '${step.trigger}'."
            }

            step.actions.forEachIndexed { index, action ->

                if (
                    action.type.uppercase() !in
                    EncounterActionTypes.ALL
                ) {
                    errors +=
                        "$source step '${step.id}' action $index " +
                            "has unsupported type '${action.type}'."
                }
            }
            if (
                step.nextStepId.isNotBlank() &&
                step.nextStepId !in stepIds
            ) {
                errors +=
                    "$source step '${step.id}' references " +
                        "missing step '${step.nextStepId}'."
            }
        }
    }

    private fun validateUniqueIds(
        type: String,
        ids: List<String>,
        errors: MutableList<String>
    ) {
        ids.filter {
            it.isBlank()
        }.forEach {
            errors +=
                "A $type has a blank ID."
        }

        ids.filter {
            it.isNotBlank()
        }.groupingBy {
            it
        }.eachCount()
            .filterValues {
                it > 1
            }
            .keys
            .forEach { duplicate ->
                errors +=
                    "Duplicate $type ID '$duplicate'."
            }
    }
}
