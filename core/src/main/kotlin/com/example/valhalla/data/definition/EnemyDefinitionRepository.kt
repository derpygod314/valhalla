package com.example.valhalla.data.definition

class EnemyDefinitionRepository(
    content: ExpandedContentDefinition
) {

    private val definitions =
        linkedMapOf<String, EntityDefinition>()

    private val normalIdsByBiome =
        mutableMapOf<
            String,
            MutableList<String>
            >()

    private val bossIdByBiome =
        mutableMapOf<String, String>()

    init {
        content.enemyCatalogs.forEach { (biomeId, catalog) ->

            val normalizedBiome =
                biomeId.lowercase()

            catalog.enemies.forEach { expanded ->

                val definition =
                    EnemyDefinitionAdapter
                        .fromExpanded(expanded)

                register(definition)

                when (
                    definition.tier.uppercase()
                ) {
                    "NORMAL" -> {
                        normalIdsByBiome
                            .getOrPut(
                                normalizedBiome
                            ) {
                                mutableListOf()
                            }
                            .add(definition.id)

                        register(
                            EnemyDefinitionAdapter
                                .createElite(
                                    definition
                                )
                        )
                    }

                    "BOSS" -> {
                        bossIdByBiome[
                            normalizedBiome
                        ] = definition.id
                    }
                }
            }
        }

        content.specialEnemies.enemies
            .forEach { expanded ->
                register(
                    EnemyDefinitionAdapter
                        .fromExpanded(
                            expanded
                        )
                )
            }
    }

    fun get(
        enemyId: String
    ): EntityDefinition? {
        return definitions[
            enemyId.lowercase()
        ]
    }

    fun require(
        enemyId: String
    ): EntityDefinition {
        return get(enemyId)
            ?: error(
                "No enemy definition exists for '$enemyId'."
            )
    }

    fun normalIds(
        biome: String
    ): List<String> {
        return normalIdsByBiome[
            biome.lowercase()
        ]?.toList()
            ?: emptyList()
    }

    fun eliteIds(
        biome: String
    ): List<String> {
        return normalIds(biome).map {
            "${it}_elite"
        }
    }

    fun bossId(
        biome: String
    ): String? {
        return bossIdByBiome[
            biome.lowercase()
        ]
    }

    fun all():
        List<EntityDefinition> {

        return definitions.values.toList()
    }

    private fun register(
        definition: EntityDefinition
    ) {
        val id =
            definition.id.lowercase()

        require(id.isNotBlank()) {
            "Enemy definition ID cannot be blank."
        }

        require(id !in definitions) {
            "Duplicate runtime enemy ID '$id'."
        }

        definition.id = id
        definitions[id] = definition
    }
}
