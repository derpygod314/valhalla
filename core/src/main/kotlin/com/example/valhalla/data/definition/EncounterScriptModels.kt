package com.example.valhalla.data.definition

class EncounterScriptDefinition {
    var schemaVersion: Int = 1
    var id: String = ""
    var mapId: String = ""

    var steps:
        MutableList<EncounterStepDefinition> =
        mutableListOf()
}

class EncounterStepDefinition {
    var id: String = ""

    /*
     * MAP_ENTERED
     * PLAYER_AT_POSITION
     * BATTLE_STARTED
     * PLAYER_ABILITY_USED
     * ENEMY_ABILITY_USED
     * ENEMY_HEALTH_AT_OR_BELOW
     * ENEMY_DEFEATED
     * BATTLE_WON
     * PLAYER_DEFEATED
     * INVENTORY_CLOSED
     * WEAPONS_MERGED
     * DIALOG_FINISHED
     */
    var trigger: String = ""

    var triggerId: String = ""
    var triggerAmount: Int = 0

    var conditions:
        MutableList<ScriptConditionDefinition> =
        mutableListOf()

    var actions:
        MutableList<ScriptActionDefinition> =
        mutableListOf()

    var nextStepId: String = ""
}

class ScriptConditionDefinition {
    var type: String = ""
    var id: String = ""
    var operator: String = "EQUALS"
    var value: String = ""
}

class ScriptActionDefinition {
    /*
     * SHOW_DIALOG
     * GIVE_WEAPON
     * SPAWN_SPECIAL_ENEMY
     * START_BATTLE
     * FORCE_ENEMY_ABILITY
     * FORCE_ENEMY_MOVE
     * LOCK_PLAYER_ACTIONS
     * UNLOCK_PLAYER_ACTIONS
     * GIVE_REWARD
     * OPEN_INVENTORY_TAB
     * TRANSITION_TO_HALL
     * TRANSITION_TO_ENDING
     * SET_FLAG
     */
    var type: String = ""

    var id: String = ""
    var amount: Int = 0
    var value: String = ""

    var x: Int = -1
    var y: Int = -1
}
