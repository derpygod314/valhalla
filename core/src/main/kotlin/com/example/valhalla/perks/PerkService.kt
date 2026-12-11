package com.example.valhalla.perk

import com.example.valhalla.data.GameState
import com.example.valhalla.data.QuestStates
import com.example.valhalla.quest.QuestService
import kotlin.math.ceil

object PerkService {
    const val MAGNI_MODI_BLESSING =
        "magni_modi_blessing"

    const val TYR_BLESSING =
        "tyr_blessing"

    const val ULLR_BLESSING =
        "ullr_blessing"

    const val NJOROR_BLESSING =
        "njoror_blessing"

    val ALL_PERKS = setOf(
        TYR_BLESSING,
        ULLR_BLESSING,
        NJOROR_BLESSING,
        MAGNI_MODI_BLESSING
    )
    private val magniModiQuests = listOf(
        "magni_quest_1",
        "magni_quest_2",
        "magni_quest_3"
    )

    private val tyrQuests = listOf(
        "tyr_quest_1",
        "tyr_quest_2",
        "tyr_quest_3"
    )

    private val ullrQuests = listOf(
        "ullr_quest_1",
        "ullr_quest_2",
        "ullr_quest_3"
    )

    private val njororQuests = listOf(
        "njoror_quest_1",
        "njoror_quest_2",
        "njoror_quest_3"
    )

    fun armoredAfterDamageAmount(
        state: GameState
    ): Int {
        if (
            !state.runActive ||
            state.selectedRunPerkId !=
            MAGNI_MODI_BLESSING
        ) {
            return 0
        }

        return state.selectedRunPerkTier
            .coerceIn(0, 3)
    }

    fun unlockedTier(
        state: GameState,
        perkId: String
    ): Int {
        val quests = when (
            perkId.lowercase()
        ) {
            TYR_BLESSING ->
                tyrQuests

            ULLR_BLESSING ->
                ullrQuests

            NJOROR_BLESSING ->
                njororQuests

            MAGNI_MODI_BLESSING ->
                magniModiQuests

            else -> return 0
        }

        return quests.count { questId ->
            QuestService.stateOf(
                state,
                questId
            ) == QuestStates.COMPLETED
        }.coerceIn(0, 3)
    }

    fun selectForRun(
        state: GameState,
        perkId: String?
    ): Boolean {
        if (state.runActive) {
            return false
        }

        if (perkId.isNullOrBlank()) {
            state.selectedRunPerkId = ""
            state.selectedRunPerkTier = 0
            return true
        }

        val normalized =
            perkId.lowercase()

        if (normalized !in ALL_PERKS) {
            return false
        }

        val tier =
            unlockedTier(state, normalized)

        if (tier <= 0) {
            return false
        }

        state.selectedRunPerkId =
            normalized

        state.selectedRunPerkTier =
            tier

        return true
    }

    fun activeBonusPercent(
        state: GameState,
        perkId: String
    ): Int {
        if (
            !state.runActive ||
            !state.selectedRunPerkId.equals(
                perkId,
                ignoreCase = true
            )
        ) {
            return 0
        }

        return state.selectedRunPerkTier
            .coerceIn(0, 3) * 10
    }

    fun meleeDamageMultiplier(
        state: GameState
    ): Int {
        return 100 +
            activeBonusPercent(
                state,
                TYR_BLESSING
            )
    }

    fun rangedDamageMultiplier(
        state: GameState
    ): Int {
        return 100 +
            activeBonusPercent(
                state,
                ULLR_BLESSING
            )
    }

    fun soulPointMultiplier(
        state: GameState
    ): Int {
        return 100 +
            activeBonusPercent(
                state,
                NJOROR_BLESSING
            )
    }

    fun applySoulPointBonus(
        state: GameState,
        baseReward: Int
    ): Int {
        if (baseReward <= 0) {
            return 0
        }

        return ceil(
            baseReward *
                soulPointMultiplier(state) /
                100.0
        ).toInt()
    }

    fun recordEnemyDefeat(
        state: GameState
    ) {
        state.lifetimeEnemiesDefeated++

        updateQuestFulfillment(state)
    }

    fun recordFloorCleared(
        state: GameState
    ) {
        state.lifetimeFloorsCleared++

        updateQuestFulfillment(state)
    }

    fun recordChestOpened(
        state: GameState
    ) {
        state.lifetimeChestsOpened++

        updateQuestFulfillment(state)
    }

    fun updateQuestFulfillment(
        state: GameState
    ) {
        updateQuestChain(
            state = state,
            questIds = tyrQuests,
            thresholds = listOf(
                15,
                30,
                60
            ),
            currentValue =
                state.lifetimeEnemiesDefeated
        )

        updateQuestChain(
            state = state,
            questIds = ullrQuests,
            thresholds = listOf(
                3,
                6,
                9
            ),
            currentValue =
                state.lifetimeFloorsCleared
        )

        updateQuestChain(
            state = state,
            questIds = njororQuests,
            thresholds = listOf(
                10,
                20,
                30
            ),
            currentValue =
                state.lifetimeChestsOpened
        )
    }

    private fun updateQuestChain(
        state: GameState,
        questIds: List<String>,
        thresholds: List<Int>,
        currentValue: Int
    ) {
        questIds.forEachIndexed { index, questId ->

            if (
                QuestService.stateOf(
                    state,
                    questId
                ) != QuestStates.ONGOING
            ) {
                return@forEachIndexed
            }

            val baseline =
                QuestService.progressStartValue(
                    state,
                    questId
                )

            val stageProgress =
                (
                    currentValue - baseline
                    ).coerceAtLeast(0)

            if (
                stageProgress >=
                thresholds[index]
            ) {
                QuestService.fulfill(
                    state,
                    questId
                )
            }
        }
    }

    fun progressForQuest(
        state: GameState,
        questId: String
    ): Pair<Int, Int>? {
        val requirement =
            requirementForQuest(questId)

        if (requirement <= 0) {
            return null
        }

        val current =
            currentCounterForQuest(
                state,
                questId
            )

        val baseline =
            QuestService.progressStartValue(
                state,
                questId
            )

        val progress =
            (
                current - baseline
                ).coerceIn(
                    0,
                    requirement
                )

        return progress to requirement
    }

    fun displayName(
        perkId: String
    ): String {
        return when (perkId.lowercase()) {
            TYR_BLESSING ->
                "Tyr's Blessing"

            ULLR_BLESSING ->
                "Ullr's Blessing"

            NJOROR_BLESSING ->
                "Njoror's Blessing"

            MAGNI_MODI_BLESSING ->
                "Magni and Modi's Blessing"

            else -> "No Blessing"
        }
    }

    fun description(
        perkId: String,
        tier: Int
    ): String {
        val percent =
            tier.coerceIn(0, 3) * 10

        return when (perkId.lowercase()) {
            TYR_BLESSING ->
                "Deal $percent% more melee damage."

            ULLR_BLESSING ->
                "Deal $percent% more ranged damage."

            NJOROR_BLESSING ->
                "Gain $percent% more Soul Points " +
                    "at the end of a run."

            MAGNI_MODI_BLESSING ->
                "Gain Armored x${tier.coerceIn(0, 3)} " +
                    "after dealing damage to an enemy."

            else ->
                "Begin the run without a blessing."
        }
    }

    fun unlockedPerks(
        state: GameState
    ): List<String> {
        return ALL_PERKS
            .filter {
                unlockedTier(
                    state,
                    it
                ) > 0
            }
            .sorted()
    }

    fun currentCounterForQuest(
        state: GameState,
        questId: String
    ): Int {
        return when {
            questId.startsWith(
                "tyr_quest_"
            ) ->
                state.lifetimeEnemiesDefeated

            questId.startsWith(
                "ullr_quest_"
            ) ->
                state.lifetimeFloorsCleared

            questId.startsWith(
                "njoror_quest_"
            ) ->
                state.lifetimeChestsOpened

            else -> 0
        }
    }

    fun requirementForQuest(
        questId: String
    ): Int {
        return when (questId.lowercase()) {
            "tyr_quest_1" -> 15
            "tyr_quest_2" -> 30
            "tyr_quest_3" -> 60

            "ullr_quest_1" -> 3
            "ullr_quest_2" -> 6
            "ullr_quest_3" -> 9

            "njoror_quest_1" -> 10
            "njoror_quest_2" -> 20
            "njoror_quest_3" -> 30

            else -> 0
        }
    }

    fun beginQuestTracking(
        state: GameState,
        questId: String
    ) {
        val requirement =
            requirementForQuest(questId)

        if (requirement <= 0) {
            return
        }

        QuestService.setProgressStartValue(
            state = state,
            questId = questId,
            value =
                currentCounterForQuest(
                    state,
                    questId
                )
        )

        updateQuestFulfillment(state)
    }
}
