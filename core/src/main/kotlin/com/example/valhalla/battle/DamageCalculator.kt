package com.example.valhalla.battle

import kotlin.math.ceil
import kotlin.math.max

data class DamageContext(
    val baseDamage: Int,
    val abilityPercent: Int = 100,
    val abilityEnhancementPercent: Int = 100,
    val attackerEffects: MutableMap<BattleEffectType, ActiveBattleEffect>,
    val defenderEffects: MutableMap<BattleEffectType, ActiveBattleEffect>,
    val attackerHasMadnessRune: Boolean = false,
    val defenderHasMadnessRune: Boolean = false,
    val globalDamagePercent: Int = 100,
    val perkDamagePercent: Int = 100
)

object DamageCalculator {

    fun calculate(context: DamageContext): Int {
        var damage = max(0, context.baseDamage)

        damage = multiplyRoundedUp(
            damage,
            context.abilityPercent
        )
        damage = multiplyRoundedUp(
            damage,
            context.abilityEnhancementPercent
        )
        if (
            BattleEffectService.consumeOne(
                context.attackerEffects,
                BattleEffectType.STRENGTHEN
            )
        ) {
            damage = multiplyRoundedUp(
                damage,
                200
            )
        }

        if (
            BattleEffectService.consumeOne(
                context.attackerEffects,
                BattleEffectType.WEAKNESS
            )
        ) {
            damage = multiplyRoundedUp(
                damage,
                50
            )
        }

        if (
            BattleEffectService.consumeOne(
                context.defenderEffects,
                BattleEffectType.ARMORED
            )
        ) {
            damage = multiplyRoundedUp(
                damage,
                50
            )
        }

        if (
            BattleEffectService.consumeOne(
                context.defenderEffects,
                BattleEffectType.FRAGILE
            )
        ) {
            damage = multiplyRoundedUp(
                damage,
                200
            )
        }

        if (context.attackerHasMadnessRune) {
            damage = multiplyRoundedUp(
                damage,
                125
            )
        }

        if (context.defenderHasMadnessRune) {
            damage = multiplyRoundedUp(
                damage,
                125
            )
        }

        damage = multiplyRoundedUp(
            damage,
            context.globalDamagePercent
        )
        damage = multiplyRoundedUp(
            damage,
            context.perkDamagePercent
        )
        return max(0, damage)
    }

    fun multiplyRoundedUp(
        value: Int,
        percent: Int
    ): Int {
        return ceil(
            value * percent / 100.0
        ).toInt()
    }
}
