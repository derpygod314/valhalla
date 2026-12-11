package com.example.valhalla.battle

import kotlin.math.ceil
import kotlin.math.max

object BattleEffectService {

    fun addEffect(
        effects: MutableMap<
            BattleEffectType,
            ActiveBattleEffect
            >,
        type: BattleEffectType,
        amount: Int
    ) {
        if (amount <= 0) {
            return
        }

        val existing = effects[type]

        if (existing == null) {
            effects[type] = ActiveBattleEffect(
                type = type,
                amount = amount
            )
        } else {
            existing.amount += amount
        }
    }

    fun consumeOne(
        effects: MutableMap<
            BattleEffectType,
            ActiveBattleEffect
            >,
        type: BattleEffectType
    ): Boolean {
        val effect = effects[type] ?: return false

        if (effect.amount <= 0) {
            effects.remove(type)
            return false
        }

        effect.amount--

        if (effect.amount <= 0) {
            effects.remove(type)
        }

        return true
    }

    fun reduceRoundEffect(
        effects: MutableMap<
            BattleEffectType,
            ActiveBattleEffect
            >,
        type: BattleEffectType
    ) {
        consumeOne(effects, type)
    }

    fun flameDamage(
        maxHealth: Int,
        percentage: Int = 10
    ): Int {
        return max(
            1,
            ceil(
                maxHealth * percentage / 100.0
            ).toInt()
        )
    }

    fun clearBattleEffects(
        effects: MutableMap<
            BattleEffectType,
            ActiveBattleEffect
            >
    ) {
        effects.clear()
    }
}
