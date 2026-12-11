package com.example.valhalla.data.definition

object EnemyDefinitionAdapter {

    fun fromExpanded(
        source: ExpandedEnemyDefinition
    ): EntityDefinition {
        return EntityDefinition().apply {
            id = source.id
            name = source.name

            tier = source.tier.uppercase()
            biome = source.biome.lowercase()

            maxHealth = source.maxHealth
            maxStamina = source.maxStamina

            alertRange = source.alertRange
            rewardRank = source.rewardRank

            sprite = source.sprite
            eliteSprite = source.eliteSprite

            abilitiesPerTurn =
                source.abilitiesPerTurn
                    .coerceAtLeast(1)

            abilitiesMustBeDistinct =
                source.abilitiesMustBeDistinct

            abilities = source.abilities.map {
                    ability ->

                EnemyAbilityDefinition().apply {
                    id = ability.id
                    name = ability.name

                    type =
                        ability.type.uppercase()

                    damage = ability.damage
                    staminaCost =
                        ability.staminaCost

                    rangeRadius =
                        ability.rangeRadius

                    movementBeforeAttack =
                        ability.movementBeforeAttack

                    movementAfterAttack =
                        ability.movementAfterAttack

                    teleportToTarget =
                        ability.teleportToTarget

                    knockbackTiles =
                        ability.knockbackTiles

                    repeatCount =
                        ability.repeatCount
                            .coerceAtLeast(1)

                    effects =
                        ability.effects
                            .map(::copyEffect)
                            .toMutableList()

                    selfEffects =
                        ability.selfEffects
                            .map(::copyEffect)
                            .toMutableList()

                    allyEffects =
                        ability.allyEffects
                            .map(::copyEffect)
                            .toMutableList()

                    healing =
                        ability.healing
                            .map(::copyHealing)
                            .toMutableList()

                    clearOwnDebuffs =
                        ability.clearOwnDebuffs

                    summons =
                        ability.summons
                            .map(::copySummon)
                            .toMutableList()

                    visualEffect =
                        ability.visualEffect

                    rangePattern =
                        ability.rangePattern
                            .toMutableList()
                }
            }.toMutableList()

            healthTriggers =
                source.healthTriggers
                    .map(::copyTrigger)
                    .toMutableList()
        }
    }

    /**
     * Elite variants have twice the Health and twice the direct
     * ability damage of their Normal source.
     */
    fun createElite(
        source: EntityDefinition
    ): EntityDefinition {
        require(
            source.tier.equals(
                "NORMAL",
                ignoreCase = true
            )
        ) {
            "Only Normal enemies can produce Elite variants."
        }

        return EntityDefinition().apply {
            id = "${source.id}_elite"
            name = "Elite ${source.name}"

            tier = "ELITE"
            biome = source.biome

            maxHealth =
                source.maxHealth * 2

            maxStamina =
                source.maxStamina

            alertRange =
                source.alertRange

            rewardRank = 2

            sprite =
                source.eliteSprite
                    .takeIf {
                        it.isNotBlank()
                    }
                    ?: source.sprite

            eliteSprite = ""

            abilitiesPerTurn =
                source.abilitiesPerTurn

            abilitiesMustBeDistinct =
                source.abilitiesMustBeDistinct

            abilities =
                source.abilities.map {
                        ability ->

                    copyAbility(
                        ability,
                        damageMultiplier = 2
                    )
                }.toMutableList()

            healthTriggers =
                source.healthTriggers
                    .map(::copyTrigger)
                    .toMutableList()
        }
    }

    private fun copyAbility(
        source: EnemyAbilityDefinition,
        damageMultiplier: Int = 1
    ): EnemyAbilityDefinition {
        return EnemyAbilityDefinition().apply {
            id = source.id
            name = source.name
            type = source.type

            damage =
                source.damage *
                    damageMultiplier

            staminaCost =
                source.staminaCost

            rangeRadius =
                source.rangeRadius

            movementBeforeAttack =
                source.movementBeforeAttack

            movementAfterAttack =
                source.movementAfterAttack

            teleportToTarget =
                source.teleportToTarget

            knockbackTiles =
                source.knockbackTiles

            repeatCount =
                source.repeatCount

            effectId =
                source.effectId

            effectAmount =
                source.effectAmount

            effects =
                source.effects
                    .map(::copyEffect)
                    .toMutableList()

            selfEffects =
                source.selfEffects
                    .map(::copyEffect)
                    .toMutableList()

            allyEffects =
                source.allyEffects
                    .map(::copyEffect)
                    .toMutableList()

            healing =
                source.healing
                    .map(::copyHealing)
                    .toMutableList()

            clearOwnDebuffs =
                source.clearOwnDebuffs

            summons =
                source.summons
                    .map(::copySummon)
                    .toMutableList()

            visualEffect =
                source.visualEffect

            rangePattern =
                source.rangePattern
                    .toMutableList()
        }
    }

    private fun copyEffect(
        source: AbilityEffectDefinition
    ): AbilityEffectDefinition {
        return AbilityEffectDefinition().apply {
            effectId = source.effectId
            amount = source.amount
            target = source.target
        }
    }

    private fun copyHealing(
        source: AbilityHealingDefinition
    ): AbilityHealingDefinition {
        return AbilityHealingDefinition().apply {
            amount = source.amount
            target = source.target
        }
    }

    private fun copySummon(
        source: SummonDefinition
    ): SummonDefinition {
        return SummonDefinition().apply {
            enemyId = source.enemyId
            amount = source.amount
            placement = source.placement
            maximumActive =
                source.maximumActive
        }
    }

    private fun copyTrigger(
        source: EnemyHealthTriggerDefinition
    ): EnemyHealthTriggerDefinition {
        return EnemyHealthTriggerDefinition().apply {
            healthAtOrBelow =
                source.healthAtOrBelow

            triggerOnce =
                source.triggerOnce

            summons =
                source.summons
                    .map(::copySummon)
                    .toMutableList()
        }
    }
}
