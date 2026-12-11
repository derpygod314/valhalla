package com.example.valhalla.ui

import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.example.valhalla.battle.BattleController

object EnemyDetailsDialog {

    fun show(
        stage: Stage,
        skin: Skin,
        controller: BattleController
    ) {
        val content = Table().apply {
            pad(1f)
            top()
        }

        controller.activeEnemies().forEach { enemy ->
            val effects = if (enemy.effects.isEmpty()) {
                "None"
            } else {
                enemy.effects.values.joinToString {
                    "${it.type.name.lowercase()} x${it.amount}"
                }
            }

            val moves =
                enemy.abilities.joinToString(
                    separator = "\n\n"
                ) { ability ->

                    buildString {
                        append("• ")
                        append(ability.name)

                        append("\n  Type: ")
                        append(
                            ability.type
                                .lowercase()
                                .replaceFirstChar {
                                    it.uppercase()
                                }
                        )
                        val effectText =
                            (
                                ability.effects +
                                    ability.selfEffects
                                )
                                .joinToString { effect ->
                                    "${effect.effectId} x${effect.amount}"
                                }

                        if (effectText.isNotBlank()) {
                            append("\n  Effects: ")
                            append(effectText)
                        }
                        if (ability.movementBeforeAttack > 0) {
                            append("\n  Moves before: ")
                            append(
                                ability.movementBeforeAttack
                            )
                        }

                        if (ability.movementAfterAttack > 0) {
                            append("\n  Moves after: ")
                            append(
                                ability.movementAfterAttack
                            )
                        }

                        if (ability.knockbackTiles > 0) {
                            append("\n  Knockback: ")
                            append(ability.knockbackTiles)
                        }

                        append("\n  Damage: ")

                        if (ability.damage <= 0) {
                            append("-")
                        } else {
                            append(
                                controller
                                    .scaledEnemyAbilityDamage(
                                        enemy,
                                        ability
                                    )
                            )
                        }

                        append("\n  Stamina: ")
                        append(ability.staminaCost)

                        if (
                            ability.type.equals(
                                "RANGED",
                                ignoreCase = true
                            )
                        ) {
                            append("\n  Target Radius: ")
                            append(ability.rangeRadius)
                        }

                        if (
                            ability.rangePattern.isNotEmpty()
                        ) {
                            append("\n  Range:\n")

                            ability.rangePattern
                                .forEach { row ->
                                    append("    ")
                                    append(row)
                                    append("\n")
                                }
                        } else {
                            append("\n  Range: Self")
                        }
                    }.trimEnd()
                }

            val text = buildString {
                append(enemy.name)
                append("\nFloor Scaling: ")
                append(enemy.scalingPercent)
                append("%")
                append("\nHealth: ")
                append(enemy.health)
                append(" / ")
                append(enemy.maxHealth)
                append("\nStamina: ")
                append(enemy.stamina)
                append(" / ")
                append(enemy.maxStamina)
                append("\nEffects: ")
                append(effects)
                append("\nMoves:\n")
                append(moves)
                append("\nDrop Rank: ")

                append(
                    when (enemy.worldEntity.tier.name) {
                        "NORMAL" -> 1
                        "ELITE" -> 2
                        else -> 3
                    }
                )
            }

            content.add(Label(text, skin))
                .width(650f)
                .left()
                .padBottom(24f)

            content.row()
        }

        val scroll = ScrollPane(
            content,
            skin
        ).apply {
            setFadeScrollBars(false)
        }

        Dialog(
            "Enemy Details",
            skin
        ).apply {
            contentTable.add(scroll)
                .width(720f)
                .height(430f)

            button("Close")

            isModal = true
            isMovable = false

            show(stage)
        }
    }
}
