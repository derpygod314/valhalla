package com.example.valhalla.dialog

object DialogConditionTypes {

    const val ALWAYS =
        "ALWAYS"

    const val QUEST_STATE =
        "QUEST_STATE"

    const val SOUL_POINTS =
        "SOUL_POINTS"

    const val CURRENT_FLOOR =
        "CURRENT_FLOOR"

    const val HIGHEST_FLOOR =
        "HIGHEST_FLOOR"

    const val RUN_ACTIVE =
        "RUN_ACTIVE"

    const val LOCATION =
        "LOCATION"

    const val HAS_ITEM =
        "HAS_ITEM"

    const val HAS_QUEST_ITEM =
        "HAS_QUEST_ITEM"

    const val HAS_RUNE =
        "HAS_RUNE"

    const val EQUIPPED_WEAPON_TYPE =
        "EQUIPPED_WEAPON_TYPE"

    const val EQUIPPED_WEAPON_BELOW_LEVEL =
        "EQUIPPED_WEAPON_BELOW_LEVEL"

    const val PROLOGUE_COMPLETED =
        "PROLOGUE_COMPLETED"

    /*
     * Reads a persistent dialog/story flag.
     */
    const val FLAG =
        "FLAG"

    /*
     * True when Saehrimnir can either restore Health or provide
     * at least one Potion.
     */
    const val SAEHRIMNIR_CAN_HELP =
        "SAEHRIMNIR_CAN_HELP"

    val ALL = setOf(
        ALWAYS,
        QUEST_STATE,
        SOUL_POINTS,
        CURRENT_FLOOR,
        HIGHEST_FLOOR,
        RUN_ACTIVE,
        LOCATION,
        HAS_ITEM,
        HAS_QUEST_ITEM,
        HAS_RUNE,
        EQUIPPED_WEAPON_TYPE,
        EQUIPPED_WEAPON_BELOW_LEVEL,
        PROLOGUE_COMPLETED,
        FLAG,
        SAEHRIMNIR_CAN_HELP
    )
}

object DialogOperators {

    const val EQUALS =
        "EQUALS"

    const val NOT_EQUALS =
        "NOT_EQUALS"

    const val GREATER_THAN =
        "GREATER_THAN"

    const val GREATER_OR_EQUAL =
        "GREATER_OR_EQUAL"

    const val LESS_THAN =
        "LESS_THAN"

    const val LESS_OR_EQUAL =
        "LESS_OR_EQUAL"

    const val CONTAINS =
        "CONTAINS"

    const val NOT_CONTAINS =
        "NOT_CONTAINS"

    val ALL = setOf(
        EQUALS,
        NOT_EQUALS,
        GREATER_THAN,
        GREATER_OR_EQUAL,
        LESS_THAN,
        LESS_OR_EQUAL,
        CONTAINS,
        NOT_CONTAINS
    )
}

object DialogActionTypes {

    const val GRANT_QUEST =
        "GRANT_QUEST"

    const val FULFILL_QUEST =
        "FULFILL_QUEST"

    const val COMPLETE_QUEST =
        "COMPLETE_QUEST"

    const val ADD_SOUL_POINTS =
        "ADD_SOUL_POINTS"

    const val SPEND_SOUL_POINTS =
        "SPEND_SOUL_POINTS"

    const val ADD_ITEM =
        "ADD_ITEM"

    const val REMOVE_ITEM =
        "REMOVE_ITEM"

    const val ADD_QUEST_ITEM =
        "ADD_QUEST_ITEM"

    const val REMOVE_QUEST_ITEM =
        "REMOVE_QUEST_ITEM"

    const val ADD_RANDOM_WEAPON =
        "ADD_RANDOM_WEAPON"

    const val ADD_RANDOM_POTION =
        "ADD_RANDOM_POTION"

    const val ADD_RANDOM_RUNE =
        "ADD_RANDOM_RUNE"

    const val UPGRADE_EQUIPPED_WEAPON =
        "UPGRADE_EQUIPPED_WEAPON"

    const val UPGRADE_EQUIPPED_WEAPON_RANDOM =
        "UPGRADE_EQUIPPED_WEAPON_RANDOM"

    const val OPEN_MERCHANT_SHOP =
        "OPEN_MERCHANT_SHOP"

    const val SET_FLAG =
        "SET_FLAG"

    const val CLEAR_FLAG =
        "CLEAR_FLAG"

    const val AUTOSAVE =
        "AUTOSAVE"

    const val END_DIALOG =
        "END_DIALOG"

    /*
     * Dungeon NPC actions.
     */
    const val GRANT_PIXIE_SOUL_POINT =
        "GRANT_PIXIE_SOUL_POINT"

    const val OPEN_WEAPON_DESTROYER =
        "OPEN_WEAPON_DESTROYER"

    const val DEACTIVATE_DIALOG_NPC =
        "DEACTIVATE_DIALOG_NPC"

    const val GRANT_TERRAIN_RING =
        "GRANT_TERRAIN_RING"

    const val SAEHRIMNIR_FEAST =
        "SAEHRIMNIR_FEAST"

    /*
     * Story-ending action.
     */
    const val START_ODIN_CHALLENGE =
        "START_ODIN_CHALLENGE"

    val ALL = setOf(
        GRANT_QUEST,
        FULFILL_QUEST,
        COMPLETE_QUEST,
        ADD_SOUL_POINTS,
        SPEND_SOUL_POINTS,
        ADD_ITEM,
        REMOVE_ITEM,
        ADD_QUEST_ITEM,
        REMOVE_QUEST_ITEM,
        ADD_RANDOM_WEAPON,
        ADD_RANDOM_POTION,
        ADD_RANDOM_RUNE,
        UPGRADE_EQUIPPED_WEAPON,
        UPGRADE_EQUIPPED_WEAPON_RANDOM,
        OPEN_MERCHANT_SHOP,
        SET_FLAG,
        CLEAR_FLAG,
        AUTOSAVE,
        END_DIALOG,
        GRANT_PIXIE_SOUL_POINT,
        OPEN_WEAPON_DESTROYER,
        DEACTIVATE_DIALOG_NPC,
        GRANT_TERRAIN_RING,
        SAEHRIMNIR_FEAST,
        START_ODIN_CHALLENGE
    )
}
