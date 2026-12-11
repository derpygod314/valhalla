package com.example.valhalla.battle

import com.example.valhalla.data.definition.EnemyAbilityDefinition
import com.example.valhalla.world.Direction
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.WorldEntity

enum class BattleEffectType {
    STRENGTHEN,
    ARMORED,
    FRAGILE,
    WEAKNESS,
    FLAME,
    STUN;


    companion object {
        fun fromId(id: String): BattleEffectType? {
            return entries.firstOrNull {
                it.name.equals(
                    id,
                    ignoreCase = true
                )
            }
        }
    }
}

data class ActiveBattleEffect(
    val type: BattleEffectType,
    var amount: Int
)

enum class BattlePhase {
    NOT_IN_BATTLE,
    PLAYER_TURN,
    ENEMY_TURNS,
    ROUND_END,
    VICTORY,
    DEFEAT
}

enum class BattleResult {
    VICTORY,
    PLAYER_DEFEATED,
    PROLOGUE_DEFEAT
}

data class BattlePlayer(
    var position: GridPoint,
    var facing: Direction,
    var health: Int,
    var maxHealth: Int,
    var stamina: Int,
    var maxStamina: Int,
    val effects: MutableMap<
        BattleEffectType,
        ActiveBattleEffect
        > = mutableMapOf(),
    var movedThisTurn: Boolean = false
) {
    val isDefeated: Boolean
        get() = health <= 0

    val isStunned: Boolean
        get() = effects[
            BattleEffectType.STUN
        ]?.amount?.let { it > 0 } == true
}

data class BattleEnemy(
    val scalingPercent: Int,
    val worldEntity: WorldEntity,
    val name: String,
    val abilities: List<EnemyAbilityDefinition>,
    var health: Int,
    val maxHealth: Int,
    var stamina: Int,
    val maxStamina: Int,
    val effects: MutableMap<BattleEffectType, ActiveBattleEffect> = mutableMapOf(),
    var joinedBattle: Boolean = false,
    var pendingJoin: Boolean = false,
    val abilitiesPerTurn: Int = 1,
    val abilitiesMustBeDistinct: Boolean = false,
    val triggeredHealthThresholds:
    MutableSet<Int> = mutableSetOf()
) {

    var position: GridPoint
        get() = worldEntity.position
        set(value) {
            worldEntity.position = value
        }

    var facing: Direction
        get() = worldEntity.facing
        set(value) {
            worldEntity.facing = value
        }

    val isDefeated: Boolean
        get() = health <= 0 || !worldEntity.active

    val isStunned: Boolean
        get() = effects[
            BattleEffectType.STUN
        ]?.amount?.let { it > 0 } == true
}


data class BattleStatistics(
    var normalEnemiesDefeated: Int = 0,
    var eliteEnemiesDefeated: Int = 0,
    var bossesDefeated: Int = 0,
    var totalDamageDealt: Long = 0L,
    var totalDamageReceived: Long = 0L
)

enum class AbilityUseResult {
    SUCCESS,
    NOT_PLAYER_TURN,
    LOCKED,
    INSUFFICIENT_STAMINA,
    ON_COOLDOWN,
    INVALID_STATE,
    INVALID_TARGET,
    STUNNED
}

data class ForcedMovementResult(
    val originalPosition: GridPoint,
    val finalPosition: GridPoint,
    val tilesMoved: Int,
    val lackedStamina: Boolean,
    val collided: Boolean
) {
    val bonusConditions: Int
        get() {
            var result = 0

            if (lackedStamina) {
                result++
            }

            if (collided) {
                result++
            }

            return result
        }

    val damagePercent: Int
        get() = 100 + bonusConditions * 50
}

enum class PotionUseResult {
    SUCCESS,
    NOT_IN_BATTLE,
    NOT_OWNED,
    INVALID_TARGET,
    PURITY_PREVENTED
}
