package com.example.valhalla.data.definition

class ContentManifestDefinition {
    var schemaVersion: Int = 1

    var terrainCatalog: String = ""
    var specialEnemyCatalog: String = ""
    var prologueScript: String = ""
    var endingScript: String = ""

    var biomes:
        MutableList<BiomeFileDefinition> =
        mutableListOf()
}

class BiomeFileDefinition {
    var id: String = ""

    var roomCatalog: String = ""
    var enemyCatalog: String = ""

    var floorTerrainId: String = ""
    var wallTerrainId: String = ""
}

class TerrainCatalogDefinition {
    var terrains:
        MutableList<TerrainDefinition> =
        mutableListOf()
}

class TerrainDefinition {
    var id: String = ""
    var type: String = "FLOOR"
    var texture: String = ""

    var movementStaminaCost: Int = 1

    /*
     * Applied whenever an entity enters the tile.
     */
    var enterEffects:
        MutableList<AbilityEffectDefinition> =
        mutableListOf()

    /*
     * Applied when an entity ends its turn on this tile.
     */
    var endTurnEffects:
        MutableList<AbilityEffectDefinition> =
        mutableListOf()
}

class BiomeEnemyCatalogDefinition {
    var biome: String = ""

    /*
     * Three NORMAL entries and one BOSS entry are expected.
     * Elite variants are generated from the NORMAL definitions.
     */
    var enemies:
        MutableList<ExpandedEnemyDefinition> =
        mutableListOf()
}

class SpecialEnemyCatalogDefinition {
    var enemies:
        MutableList<ExpandedEnemyDefinition> =
        mutableListOf()
}

class ExpandedEnemyDefinition {
    var id: String = ""
    var name: String = ""

    /*
     * NORMAL, BOSS, or SPECIAL.
     *
     * ELITE definitions are derived from NORMAL definitions.
     */
    var tier: String = "NORMAL"

    /*
     * Blank for SPECIAL enemies.
     */
    var biome: String = ""

    var maxHealth: Int = 1
    var maxStamina: Int = 0

    var alertRange: Int = 2
    var rewardRank: Int = 0

    /*
     * Enemy sprites are static in the revised design.
     */
    var sprite: String = ""

    /*
     * Optional differently colored Elite sprite.
     */
    var eliteSprite: String = ""

    /*
     * Odin can use three distinct abilities each turn.
     * Ordinary enemies use one.
     */
    var abilitiesPerTurn: Int = 1
    var abilitiesMustBeDistinct: Boolean = false

    var abilities:
        MutableList<ExpandedEnemyAbilityDefinition> =
        mutableListOf()

    var healthTriggers:
        MutableList<EnemyHealthTriggerDefinition> =
        mutableListOf()
}

class ExpandedEnemyAbilityDefinition {
    var id: String = ""
    var name: String = ""

    /*
     * MELEE, RANGED, or ENHANCEMENT.
     */
    var type: String = "MELEE"

    var damage: Int = 0
    var staminaCost: Int = 0

    var rangeRadius: Int = 0

    var movementBeforeAttack: Int = 0
    var movementAfterAttack: Int = 0

    var teleportToTarget: Boolean = false
    var knockbackTiles: Int = 0

    var repeatCount: Int = 1

    /*
     * For example, Huginn heals itself and Odin.
     */
    var healing:
        MutableList<AbilityHealingDefinition> =
        mutableListOf()

    /*
     * Supports several effects from one ability.
     */
    var effects:
        MutableList<AbilityEffectDefinition> =
        mutableListOf()

    var selfEffects:
        MutableList<AbilityEffectDefinition> =
        mutableListOf()

    var allyEffects:
        MutableList<AbilityEffectDefinition> =
        mutableListOf()

    var clearOwnDebuffs: Boolean = false

    var summons:
        MutableList<SummonDefinition> =
        mutableListOf()

    var rangePattern:
        MutableList<String> =
        mutableListOf()

    /*
     * Optional projectile/effect identifier.
     *
     * STAFF_NORMAL uses staff_normal_attack.png.
     * NONE means no visual effect.
     */
    var visualEffect: String = "NONE"
}

class AbilityEffectDefinition {
    var effectId: String = ""
    var amount: Int = 0

    /*
     * TARGET, SELF, PLAYER, ALL_AFFECTED_ENEMIES, or ALL_ALLIES.
     */
    var target: String = "TARGET"
}

class AbilityHealingDefinition {
    var amount: Int = 0

    /*
     * SELF, SUMMONER, ODIN, or ALL_ALLIES.
     */
    var target: String = "SELF"
}

class SummonDefinition {
    var enemyId: String = ""
    var amount: Int = 1

    /*
     * FACING_TILE, BEHIND, ADJACENT, or NEXT_TO_SUMMONER.
     */
    var placement: String = "FACING_TILE"

    /*
     * Zero means no per-summoner limit.
     */
    var maximumActive: Int = 0
}

class EnemyHealthTriggerDefinition {
    /*
     * Trigger once when Health becomes equal to or below this
     * absolute amount.
     */
    var healthAtOrBelow: Int = 0

    var summons:
        MutableList<SummonDefinition> =
        mutableListOf()

    var triggerOnce: Boolean = true
}

class ExpandedContentDefinition {
    lateinit var manifest:
        ContentManifestDefinition

    lateinit var terrains:
        TerrainCatalogDefinition

    lateinit var specialEnemies:
        SpecialEnemyCatalogDefinition

    lateinit var prologue:
        EncounterScriptDefinition

    lateinit var ending:
        EncounterScriptDefinition

    var roomCatalogs:
        MutableMap<
            String,
            RoomCatalog
            > = mutableMapOf()

    var enemyCatalogs:
        MutableMap<
            String,
            BiomeEnemyCatalogDefinition
            > = mutableMapOf()
}
