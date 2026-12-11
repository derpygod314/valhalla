package com.example.valhalla.inventory

import com.example.valhalla.battle.RuneIds

data class RuneDescription(
    val name: String,
    val positive: String,
    val negative: String
)

object RuneDescriptions {

    fun get(runeId: String): RuneDescription {
        return when (runeId.lowercase()) {
            RuneIds.MADNESS ->
                RuneDescription(
                    name = "Rune of Madness",
                    positive =
                        "All damage dealt is increased by 25%.",
                    negative =
                        "All damage received is increased by 25%."
                )

            RuneIds.PURITY ->
                RuneDescription(
                    name = "Rune of Purity",
                    positive =
                        "The player cannot receive Effects.",
                    negative =
                        "The player cannot inflict Effects."
                )

            RuneIds.RUTHLESSNESS ->
                RuneDescription(
                    name = "Rune of Ruthlessness",
                    positive =
                        "The player gains one extra turn each round.",
                    negative =
                        "A random unlocked ability is locked each turn."
                )

            RuneIds.SLOTH ->
                RuneDescription(
                    name = "Rune of Sloth",
                    positive =
                        "Enemies damaged by the player lose Stamina " +
                            "equal to half the damage.",
                    negative =
                        "The player loses Stamina equal to half the " +
                            "damage received."
                )

            RuneIds.THORNS ->
                RuneDescription(
                    name = "Rune of Thorns",
                    positive =
                        "When the player takes damage, the attacker " +  "takes half that damage.",
                    negative =
                        "When the player deals damage, the damaged enemy " +   "reflects half that damage to the player."
                )

            else ->
                RuneDescription(
                    name = InventoryFormatting.itemName(
                        runeId
                    ),
                    positive = "Unknown positive effect.",
                    negative = "Unknown negative effect."
                )
        }
    }
}
