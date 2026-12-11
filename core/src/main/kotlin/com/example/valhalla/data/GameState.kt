package com.example.valhalla.data

const val LOCATION_ENDING = "Ending"

class GameState {
    var prologueStepId: String = ""
    var completedPrologueActionIds:
        MutableList<String> =
        mutableListOf()
    var mapSeed: Long = 0L
    var terrainNegationRingActive: Boolean = false
    var playerGridX: Int = -1
    var playerGridY: Int = -1

    var playerFacing: String = "UP"

    var equippedWeaponType: String = "sword"
    var equippedWeaponLevel: Int = 1
    var schemaVersion: Int = CURRENT_SCHEMA_VERSION
    var storyEndingUnlocked: Boolean = false
    var odinChallengeUnlocked: Boolean = false
    var endingOdinDefeated: Boolean = false

    var floorRestartUnlocked: Boolean = false

    var floorRestartUsedThisRun: Boolean = false
    var currentBiome: String = ""
    var currentSlotId: Int = 0

    var location: String = LOCATION_PROLOGUE
    var currentFloor: Int = 0
    var highestFloorReached: Int = 0

    var soulPoints: Int = 0

    var playTimeSeconds: Long = 0L
    var lastSavedEpochMs: Long = 0L

    var prologueCompleted: Boolean = false

    var playerHealth: Int = 100
    var playerMaxHealth: Int = 100

    var playerStamina: Int = 5
    var playerMaxStamina: Int = 5
    var savedDuringBattle: Boolean = false
    var savedBattleRound: Int = 0

    var runActive: Boolean = false

    var runFloorsCleared: Int = 0
    var runHighestFloorReached: Int = 0

    var runNormalEnemiesDefeated: Int = 0
    var runEliteEnemiesDefeated: Int = 0
    var runBossesDefeated: Int = 0

    var runChestsOpened: Int = 0

    var runTotalDamageDealt: Long = 0L
    var runTotalDamageReceived: Long = 0L

    var runTimeSeconds: Long = 0L

    var runItems: MutableList<ItemStackState> = mutableListOf()

    var runWeapons: MutableList<WeaponState> = mutableListOf()

    var questItems: MutableList<ItemStackState> = mutableListOf()
    var potionCapacity: Int = 3

    var runRunes: MutableList<String> = mutableListOf()

    var equippedWeaponInstanceId: String = ""
    var quests:
        MutableList<QuestProgressState> =
        mutableListOf()

    var dialogFlags: MutableList<DialogFlagState> = mutableListOf()
    var skills: MutableList<SkillProgressState> = mutableListOf()
    var currentFloorSnapshot: FloorSnapshotState? = null
    var currentBattleSnapshot: BattleSnapshotState? = null

    var lifetimeEnemiesDefeated: Int = 0
    var lifetimeFloorsCleared: Int = 0
    var lifetimeChestsOpened: Int = 0
    var selectedRunPerkId: String = ""
    var selectedRunPerkTier: Int = 0
    var prologueTutorialMovesUsed: Int = 0

    companion object {
        const val CURRENT_SCHEMA_VERSION = 13
        const val LOCATION_ENDING =
            "Ending"


        const val LOCATION_PROLOGUE = "Prologue"
        const val LOCATION_HALL = "Hall"
        const val LOCATION_DUNGEON = "Dungeon"

        fun newGame(slotId: Int): GameState {
            return GameState().apply {
                prologueStepId = ""
                completedPrologueActionIds =
                    mutableListOf()
                currentSlotId = slotId
                location = LOCATION_PROLOGUE
                currentFloor = 0
                highestFloorReached = 0
                soulPoints = 0
                prologueCompleted = false

                playerHealth = 100
                playerMaxHealth = 100
                terrainNegationRingActive = false
                playerStamina = 5
                playerMaxStamina = 5

                mapSeed = System.nanoTime()

                playerGridX = -1
                playerGridY = -1
                playerFacing = "UP"

                equippedWeaponType = "sword"
                equippedWeaponLevel = 1
                savedDuringBattle = false
                savedBattleRound = 0
                runActive = false

                runFloorsCleared = 0
                runHighestFloorReached = 0

                runNormalEnemiesDefeated = 0
                runEliteEnemiesDefeated = 0
                runBossesDefeated = 0

                runChestsOpened = 0

                runTotalDamageDealt = 0L
                runTotalDamageReceived = 0L

                runTimeSeconds = 0L

                runItems = mutableListOf()
                runWeapons = mutableListOf()
                questItems = mutableListOf()
                potionCapacity = 3
                runRunes = mutableListOf()
                equippedWeaponInstanceId = ""
                quests = mutableListOf()
                dialogFlags = mutableListOf()
                skills = mutableListOf()

                currentFloorSnapshot = null
                currentBattleSnapshot = null
                lifetimeEnemiesDefeated = 0
                lifetimeFloorsCleared = 0
                lifetimeChestsOpened = 0

                selectedRunPerkId = ""
                selectedRunPerkTier = 0
                currentBiome = ""
                storyEndingUnlocked = false
                odinChallengeUnlocked = false
                endingOdinDefeated = false

                floorRestartUnlocked = false
                floorRestartUsedThisRun = false
                prologueTutorialMovesUsed = 0
            }
        }

    }

}
