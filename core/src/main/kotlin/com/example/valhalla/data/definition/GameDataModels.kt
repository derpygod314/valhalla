package com.example.valhalla.data.definition

class MapCatalog {
    var maps: MutableList<MapDefinition> = mutableListOf()
}

class MapDefinition {
    var id: String = ""
    var name: String = ""
    var layout: MutableList<String> = mutableListOf()
}

class RoomCatalog {
    var rooms: MutableList<RoomDefinition> = mutableListOf()
}

class RoomDefinition {
    var id: String = ""
    var type: String = ""
    var exitShape: String = ""
    var rotationAllowed: Boolean = true
    var tiles: MutableList<String> = mutableListOf()
}

class EntityCatalog {
    var entities: MutableList<EntityDefinition> = mutableListOf()
}

class EntityDefinition {
    var id: String = ""
    var name: String = ""

    var tier: String = ""
    var biome: String = ""

    var maxHealth: Int = 1
    var maxStamina: Int = 1

    var alertRange: Int = 2
    var rewardRank: Int = 0

    /*
     * Enemy animation is no longer required. A single static
     * sprite is used.
     */
    var sprite: String = ""

    /*
     * Optional differently colored Elite sprite.
     */
    var eliteSprite: String = ""

    var abilitiesPerTurn: Int = 1
    var abilitiesMustBeDistinct: Boolean = false

    var abilities:
        MutableList<EnemyAbilityDefinition> =
        mutableListOf()

    var healthTriggers:
        MutableList<EnemyHealthTriggerDefinition> =
        mutableListOf()
}

class EnemyAbilityDefinition {
    var id: String = ""
    var name: String = ""

    /*
     * MELEE, RANGED, or ENHANCEMENT.
     */
    var type: String = ""

    var damage: Int = 0
    var staminaCost: Int = 0

    var rangeRadius: Int = 0

    var movementBeforeAttack: Int = 0
    var movementAfterAttack: Int = 0

    var teleportToTarget: Boolean = false
    var knockbackTiles: Int = 0
    var repeatCount: Int = 1

    /*
     * Legacy single-effect fields remain temporarily for old
     * entity JSON and old save compatibility.
     */
    var effectId: String = ""
    var effectAmount: Int = 0

    /*
     * New multi-effect fields.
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

    var healing:
        MutableList<AbilityHealingDefinition> =
        mutableListOf()

    var clearOwnDebuffs: Boolean = false

    var summons:
        MutableList<SummonDefinition> =
        mutableListOf()

    var visualEffect: String = "NONE"

    var rangePattern:
        MutableList<String> =
        mutableListOf()
}

class ItemCatalog {
    var items: MutableList<ItemDefinition> = mutableListOf()
}

class ItemDefinition {
    var id: String = ""
    var name: String = ""
    var category: String = ""
    var description: String = ""
    var target: String = ""
    var effectId: String = ""
    var minAmount: Int = 0
    var maxAmount: Int = 0
    var usableInBattle: Boolean = false
}

class WeaponCatalog {
    var weapons: MutableList<WeaponDefinition> = mutableListOf()
}

class WeaponDefinition {
    var id: String = ""
    var name: String = ""
    var baseDamage: Int = 0
    var damagePerLevel: Int = 0
    var level15BaseDamage: Int = 0
    var maxLevel: Int = 15

    var repeatAtLevels: MutableList<Int> = mutableListOf()
    var abilities: MutableList<WeaponAbilityDefinition> =
        mutableListOf()
}

class WeaponAbilityDefinition {
    var id: String = ""
    var name: String = ""
    var unlockLevel: Int = 1
    var damagePercent: Int = 0
    var staminaCost: Int = 0
    var cooldownRounds: Int = 0

    var rangeType: String = ""
    var rangeRadius: Int = 0
    var rangePattern: MutableList<String> = mutableListOf()

    var requiredState: String = ""
    var grantsState: String = ""

    var movementBeforeAttack: Int = 0
    var movementAfterAttack: Int = 0
    var repeatCount: Int = 1

    var effectId: String = ""
    var knockbackTiles: Int = 0
}

class EffectCatalog {
    var effects: MutableList<EffectDefinition> = mutableListOf()
}

class EffectDefinition {
    var id: String = ""
    var name: String = ""
    var type: String = ""
    var description: String = ""
    var icon: String = ""
    var stackable: Boolean = true
}

class RewardCatalog {
    var ranks: MutableList<RewardRankDefinition> =
        mutableListOf()
}

class RewardRankDefinition {
    var rank: Int = 1
    var choices: MutableList<RewardChoiceDefinition> =
        mutableListOf()
}

class RewardChoiceDefinition {
    var weight: Int = 1
    var rewards: MutableList<RewardEntryDefinition> =
        mutableListOf()
}

class RewardEntryDefinition {
    var type: String = ""
    var id: String = ""
    var amount: Int = 1
    var randomWeaponLevel: Int = 0
}

class QuestCatalog {
    var quests: MutableList<QuestDefinition> = mutableListOf()
}

class QuestDefinition {
    var id: String = ""
    var name: String = ""
    var description: String = ""
    var questGiver: String = ""
    var prerequisiteQuestId: String = ""

    var requirementType: String = ""
    var requirementAmount: Int = 0

    var rewardSoulPoints: Int = 0
}

class SkillCatalog {
    var tabs: MutableList<SkillTabDefinition> = mutableListOf()
}

class SkillTabDefinition {
    var id: String = ""
    var name: String = ""
    var unlockQuestId: String = ""
    var skills: MutableList<SkillDefinition> = mutableListOf()
}

class SkillDefinition {
    var id: String = ""
    var name: String = ""
    var description: String = ""


    var prerequisiteSkillId: String = ""

    var prerequisiteLevel: Int = 0

    var requiresMatchingPrerequisiteLevel: Boolean = false

    var costs: MutableList<Int> =
        mutableListOf()

    var values: MutableList<Int> =
        mutableListOf()
}

class GameData {
    lateinit var enemyRepository:
        EnemyDefinitionRepository
    lateinit var maps: MapCatalog
    lateinit var rooms: RoomCatalog
    lateinit var entities: EntityCatalog
    lateinit var items: ItemCatalog
    lateinit var weapons: WeaponCatalog
    lateinit var effects: EffectCatalog
    lateinit var rewards: RewardCatalog
    lateinit var quests: QuestCatalog
    lateinit var skills: SkillCatalog
    lateinit var fixedMaps: FixedMapCatalog
    lateinit var expanded:
        ExpandedContentDefinition
}

class FixedMapCatalog {
    var maps: MutableList<FixedMapDefinition> = mutableListOf()
}

class FixedMapDefinition {
    var id: String = ""
    var name: String = ""
    var terrainSet: String = "STONE"
    var rows: MutableList<String> = mutableListOf()
}
