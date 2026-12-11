package com.example.valhalla.battle.ui

import com.example.valhalla.data.definition.WeaponAbilityDefinition

interface AbilityAimListener {

    fun onAbilityAimStarted(
        ability: WeaponAbilityDefinition,
        stageX: Float,
        stageY: Float
    )

    fun onAbilityAimDragged(
        ability: WeaponAbilityDefinition,
        stageX: Float,
        stageY: Float
    )

    fun onAbilityAimReleased(
        ability: WeaponAbilityDefinition,
        stageX: Float,
        stageY: Float
    )

    fun onAbilityAimCancelled(
        ability: WeaponAbilityDefinition
    )
}
