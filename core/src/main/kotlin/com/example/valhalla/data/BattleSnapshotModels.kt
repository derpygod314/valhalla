package com.example.valhalla.data

class BattleSnapshotState {
    var schemaVersion: Int = 1

    var location: String = ""
    var floor: Int = 0
    var mapSeed: Long = 0L
    var worldId: String = ""
    var summonSequence: Int = 0
    var phase: String = "PLAYER_TURN"
    var roundNumber: Int = 1

    var player:
        BattlePlayerSnapshotState =
        BattlePlayerSnapshotState()

    var enemies:
        MutableList<BattleEnemySnapshotState> =
        mutableListOf()

    /*
     * Runtime IDs in exact turn order.
     */
    var battleOrderRuntimeIds:
        MutableList<String> =
        mutableListOf()

    /*
     * Runtime IDs queued to join next round.
     */
    var pendingEnemyRuntimeIds:
        MutableList<String> =
        mutableListOf()

    /*
     * abilityId -> available round number
     */
    var abilityAvailableRounds:
        MutableList<AbilityCooldownSnapshotState> =
        mutableListOf()

    var playerStates:
        MutableList<String> =
        mutableListOf()

    var acceleratedRoundPending: Boolean = false
    var playerOnlyRoundActive: Boolean = false
    var extraPlayerTurnsRemaining: Int = 0

    var ruthlessnessLockedAbilityId: String = ""

    var statistics:
        BattleStatisticsSnapshotState =
        BattleStatisticsSnapshotState()

    /*
     * GameplayScreen-owned battle reward state.
     */
    var pendingDrops:
        MutableList<PendingDropSnapshotState> =
        mutableListOf()

    /*
     * Staged Sword Confrontation/Lance repetitions.
     */
    var reaimAbilityId: String = ""
    var reaimExecutionsRemaining: Int = 0
}

class BattlePlayerSnapshotState {
    var x: Int = 0
    var y: Int = 0

    var facing: String = "UP"

    var health: Int = 100
    var maxHealth: Int = 100

    var stamina: Int = 5
    var maxStamina: Int = 5

    var movedThisTurn: Boolean = false

    var effects:
        MutableList<BattleEffectSnapshotState> =
        mutableListOf()
}

class BattleEnemySnapshotState {
    var runtimeId: String = ""

    var x: Int = 0
    var y: Int = 0

    var facing: String = "UP"
    var triggeredHealthThresholds:
        MutableList<Int> =
        mutableListOf()
    var health: Int = 0
    var maxHealth: Int = 0

    var stamina: Int = 0
    var maxStamina: Int = 0

    var active: Boolean = true
    var joinedBattle: Boolean = false
    var pendingJoin: Boolean = false

    var effects:
        MutableList<BattleEffectSnapshotState> =
        mutableListOf()
}

class BattleEffectSnapshotState {
    var type: String = ""
    var amount: Int = 0
}

class AbilityCooldownSnapshotState {
    var abilityId: String = ""
    var availableRound: Int = 0
}

class BattleStatisticsSnapshotState {
    var normalEnemiesDefeated: Int = 0
    var eliteEnemiesDefeated: Int = 0
    var bossesDefeated: Int = 0

    var totalDamageDealt: Long = 0L
    var totalDamageReceived: Long = 0L
}

class PendingDropSnapshotState {
    var enemyName: String = ""
    var rank: Int = 1
    var wasBoss: Boolean = false
}
