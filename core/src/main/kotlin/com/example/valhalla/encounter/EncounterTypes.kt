package com.example.valhalla.encounter

object EncounterTriggerTypes {
    const val MAP_ENTERED =
        "MAP_ENTERED"

    const val DIALOG_FINISHED =
        "DIALOG_FINISHED"

    const val BATTLE_STARTED =
        "BATTLE_STARTED"

    const val PLAYER_ABILITY_USED =
        "PLAYER_ABILITY_USED"

    const val ENEMY_ABILITY_USED =
        "ENEMY_ABILITY_USED"

    const val ENEMY_HEALTH_AT_OR_BELOW =
        "ENEMY_HEALTH_AT_OR_BELOW"

    const val ENEMY_DEFEATED =
        "ENEMY_DEFEATED"

    const val BATTLE_WON =
        "BATTLE_WON"

    const val PLAYER_DEFEATED =
        "PLAYER_DEFEATED"

    const val INVENTORY_CLOSED =
        "INVENTORY_CLOSED"

    const val WEAPONS_MERGED =
        "WEAPONS_MERGED"

    val ALL = setOf(
        MAP_ENTERED,
        DIALOG_FINISHED,
        BATTLE_STARTED,
        PLAYER_ABILITY_USED,
        ENEMY_ABILITY_USED,
        ENEMY_HEALTH_AT_OR_BELOW,
        ENEMY_DEFEATED,
        BATTLE_WON,
        PLAYER_DEFEATED,
        INVENTORY_CLOSED,
        WEAPONS_MERGED
    )
}

object EncounterActionTypes {
    const val SHOW_DIALOG =
        "SHOW_DIALOG"

    const val GIVE_WEAPON =
        "GIVE_WEAPON"

    const val SPAWN_SPECIAL_ENEMY =
        "SPAWN_SPECIAL_ENEMY"

    const val SPAWN_SPECIAL_NPC =
        "SPAWN_SPECIAL_NPC"

    const val START_SCRIPTED_BATTLE =
        "START_SCRIPTED_BATTLE"

    const val FORCE_ENEMY_ABILITY =
        "FORCE_ENEMY_ABILITY"

    const val FORCE_ENEMY_MOVE =
        "FORCE_ENEMY_MOVE"

    const val SET_ENEMY_HEALTH =
        "SET_ENEMY_HEALTH"

    const val SET_ENEMY_AI_PROFILE =
        "SET_ENEMY_AI_PROFILE"

    const val LOCK_PLAYER_ACTIONS =
        "LOCK_PLAYER_ACTIONS"

    const val UNLOCK_PLAYER_ACTIONS =
        "UNLOCK_PLAYER_ACTIONS"

    const val GIVE_FIXED_WEAPON_DROP =
        "GIVE_FIXED_WEAPON_DROP"

    const val OPEN_MERGE_TUTORIAL =
        "OPEN_MERGE_TUTORIAL"

    const val TRANSITION_TO_HALL =
        "TRANSITION_TO_HALL"

    const val SET_FLAG =
        "SET_FLAG"

    const val AUTOSAVE =
        "AUTOSAVE"

    val ALL = setOf(
        SHOW_DIALOG,
        GIVE_WEAPON,
        SPAWN_SPECIAL_ENEMY,
        SPAWN_SPECIAL_NPC,
        START_SCRIPTED_BATTLE,
        FORCE_ENEMY_ABILITY,
        FORCE_ENEMY_MOVE,
        SET_ENEMY_HEALTH,
        SET_ENEMY_AI_PROFILE,
        LOCK_PLAYER_ACTIONS,
        UNLOCK_PLAYER_ACTIONS,
        GIVE_FIXED_WEAPON_DROP,
        OPEN_MERGE_TUTORIAL,
        TRANSITION_TO_HALL,
        SET_FLAG,
        AUTOSAVE
    )
}
