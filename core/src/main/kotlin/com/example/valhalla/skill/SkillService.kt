package com.example.valhalla.skill

import com.example.valhalla.data.GameState
import com.example.valhalla.data.QuestStates
import com.example.valhalla.data.SkillProgressState
import com.example.valhalla.data.definition.SkillCatalog
import com.example.valhalla.data.definition.SkillDefinition
import com.example.valhalla.data.definition.SkillTabDefinition
import com.example.valhalla.quest.QuestService

object SkillService {

    const val BASE_PLAYER_HEALTH = 100
    const val BASE_PLAYER_STAMINA = 5

    fun repair(
        state: GameState,
        catalog: SkillCatalog
    ) {
        val definitions =
            allSkills(catalog).associateBy {
                it.id.lowercase()
            }

        val repaired =
            linkedMapOf<String, Int>()

        state.skills.forEach { progress ->
            val id =
                progress.skillId
                    .trim()
                    .lowercase()

            val definition =
                definitions[id]

            if (
                id.isNotBlank() &&
                definition != null
            ) {
                val maximum =
                    maxLevel(definition)

                repaired[id] = maxOf(
                    repaired[id] ?: 0,
                    progress.level.coerceIn(
                        0,
                        maximum
                    )
                )
            }
        }

        state.skills.clear()

        repaired.forEach { (skillId, level) ->

            if (level > 0) {
                state.skills +=
                    SkillProgressState().apply {
                        this.skillId = skillId
                        this.level = level
                    }
            }
        }
    }

    fun level(
        state: GameState,
        skillId: String
    ): Int {
        return state.skills.firstOrNull {
            it.skillId.equals(
                skillId,
                ignoreCase = true
            )
        }?.level ?: 0
    }

    fun maxLevel(
        skill: SkillDefinition
    ): Int {
        return minOf(
            skill.costs.size,
            skill.values.size
        )
    }

    fun currentValue(
        state: GameState,
        skill: SkillDefinition
    ): Int {
        val currentLevel =
            level(state, skill.id)

        if (currentLevel <= 0) {
            return 0
        }

        return skill.values
            .getOrNull(currentLevel - 1)
            ?: 0
    }

    fun value(
        state: GameState,
        catalog: SkillCatalog,
        skillId: String
    ): Int {
        val skill =
            findSkill(catalog, skillId)
                ?: return 0

        return currentValue(
            state,
            skill
        )
    }

    fun findSkill(
        catalog: SkillCatalog,
        skillId: String
    ): SkillDefinition? {
        return catalog.tabs
            .asSequence()
            .flatMap {
                it.skills.asSequence()
            }
            .firstOrNull {
                it.id.equals(
                    skillId,
                    ignoreCase = true
                )
            }
    }

    fun findTabForSkill(
        catalog: SkillCatalog,
        skillId: String
    ): SkillTabDefinition? {
        return catalog.tabs.firstOrNull { tab ->

            tab.skills.any {
                it.id.equals(
                    skillId,
                    ignoreCase = true
                )
            }
        }
    }

    fun isTabUnlocked(
        state: GameState,
        tab: SkillTabDefinition
    ): Boolean {
        if (tab.unlockQuestId.isBlank()) {
            return true
        }

        return QuestService.stateOf(
            state,
            tab.unlockQuestId
        ) == QuestStates.COMPLETED
    }

    fun prerequisiteLevelRequired(
        state: GameState,
        skill: SkillDefinition
    ): Int {
        if (
            skill.prerequisiteSkillId.isBlank()
        ) {
            return 0
        }

        return if (
            skill.requiresMatchingPrerequisiteLevel
        ) {
            /*
             * Buying this skill's next level N requires the
             * prerequisite at level N.
             */
            level(state, skill.id) + 1
        } else {
            skill.prerequisiteLevel
                .coerceAtLeast(1)
        }
    }

    fun isPrerequisiteMet(
        state: GameState,
        skill: SkillDefinition
    ): Boolean {
        if (
            skill.prerequisiteSkillId.isBlank()
        ) {
            return true
        }

        val required =
            prerequisiteLevelRequired(
                state,
                skill
            )

        return level(
            state,
            skill.prerequisiteSkillId
        ) >= required
    }

    fun previewPurchase(
        state: GameState,
        catalog: SkillCatalog,
        skillId: String
    ): SkillPurchasePreview? {
        val skill =
            findSkill(catalog, skillId)
                ?: return null

        val tab =
            findTabForSkill(
                catalog,
                skillId
            ) ?: return null

        val currentLevel =
            level(state, skill.id)

        val nextLevel =
            currentLevel + 1

        if (
            nextLevel > maxLevel(skill)
        ) {
            return null
        }

        return SkillPurchasePreview(
            skillId = skill.id,
            currentLevel = currentLevel,
            nextLevel = nextLevel,
            nextValue =
                skill.values[nextLevel - 1],
            cost =
                skill.costs[nextLevel - 1],
            prerequisiteMet =
                isPrerequisiteMet(
                    state,
                    skill
                ),
            tabUnlocked =
                isTabUnlocked(
                    state,
                    tab
                )
        )
    }

    fun purchase(
        state: GameState,
        catalog: SkillCatalog,
        skillId: String,
        inBattle: Boolean
    ): SkillPurchaseResult {
        if (inBattle) {
            return SkillPurchaseResult
                .CANNOT_PURCHASE_DURING_BATTLE
        }

        val skill =
            findSkill(catalog, skillId)
                ?: return SkillPurchaseResult
                    .SKILL_NOT_FOUND

        val tab =
            findTabForSkill(
                catalog,
                skillId
            ) ?: return SkillPurchaseResult
                .SKILL_NOT_FOUND

        if (!isTabUnlocked(state, tab)) {
            return SkillPurchaseResult.TAB_LOCKED
        }

        val maximum =
            maxLevel(skill)

        if (
            maximum <= 0 ||
            skill.costs.size !=
            skill.values.size
        ) {
            return SkillPurchaseResult
                .INVALID_DEFINITION
        }

        val currentLevel =
            level(state, skill.id)

        if (currentLevel >= maximum) {
            return SkillPurchaseResult.MAX_LEVEL
        }

        if (
            !isPrerequisiteMet(
                state,
                skill
            )
        ) {
            return SkillPurchaseResult
                .PREREQUISITE_NOT_MET
        }

        val cost =
            skill.costs[currentLevel]

        if (state.soulPoints < cost) {
            return SkillPurchaseResult
                .INSUFFICIENT_SOUL_POINTS
        }

        state.soulPoints -= cost

        setLevel(
            state = state,
            skillId = skill.id,
            newLevel = currentLevel + 1
        )

        return SkillPurchaseResult.SUCCESS
    }

    fun weaponMasteryBonus(
        state: GameState,
        catalog: SkillCatalog,
        weaponType: String
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId =
                "${weaponType.lowercase()}_mastery"
        )
    }

    fun abilityDamageBonusPercent(
        state: GameState,
        catalog: SkillCatalog,
        abilityId: String
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId =
                "${abilityId.lowercase()}_enhance"
        )
    }

    fun strongBodyBonus(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state,
            catalog,
            "strong_body"
        )
    }

    fun durabilityBonus(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state,
            catalog,
            "durability_training"
        )
    }

    fun muscleTrainingPercent(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state,
            catalog,
            "muscle_training"
        )
    }

    fun surtrFlamePercent(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        val value = value(
            state,
            catalog,
            "surtrs_blessing"
        )

        return if (value > 0) {
            value
        } else {
            10
        }
    }

    fun playerFlamePercent(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        val value = value(
            state,
            catalog,
            "flame_immunity"
        )

        return if (value > 0) {
            value
        } else {
            10
        }
    }

    fun calculatedPlayerMaxHealth(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return BASE_PLAYER_HEALTH +
            strongBodyBonus(
                state,
                catalog
            )
    }

    fun calculatedPlayerMaxStamina(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return BASE_PLAYER_STAMINA +
            durabilityBonus(
                state,
                catalog
            )
    }

    fun applyStartingStats(
        state: GameState,
        catalog: SkillCatalog,
        restoreFully: Boolean = true
    ) {
        state.playerMaxHealth =
            calculatedPlayerMaxHealth(
                state,
                catalog
            )

        state.playerMaxStamina =
            calculatedPlayerMaxStamina(
                state,
                catalog
            )

        if (restoreFully) {
            state.playerHealth =
                state.playerMaxHealth

            state.playerStamina =
                state.playerMaxStamina
        } else {
            state.playerHealth =
                state.playerHealth.coerceIn(
                    0,
                    state.playerMaxHealth
                )

            state.playerStamina =
                state.playerStamina.coerceIn(
                    0,
                    state.playerMaxStamina
                )
        }
    }

    private fun setLevel(
        state: GameState,
        skillId: String,
        newLevel: Int
    ) {
        val existing =
            state.skills.firstOrNull {
                it.skillId.equals(
                    skillId,
                    ignoreCase = true
                )
            }

        if (existing != null) {
            existing.level =
                newLevel.coerceAtLeast(0)
        } else {
            state.skills +=
                SkillProgressState().apply {
                    this.skillId =
                        skillId.lowercase()

                    level =
                        newLevel.coerceAtLeast(0)
                }
        }
    }

    private fun allSkills(
        catalog: SkillCatalog
    ): List<SkillDefinition> {
        return catalog.tabs.flatMap {
            it.skills
        }
    }

    fun bowChargeMultiplierPercent(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        val bonus = value(
            state = state,
            catalog = catalog,
            skillId = "bow_charge_enhance"
        )

        return 200 + bonus
    }

    fun isUnlocked(
        state: GameState,
        skillId: String
    ): Boolean {
        return level(
            state,
            skillId
        ) > 0
    }

    fun percentageRollSucceeds(
        percentage: Int,
        randomValue: Int
    ): Boolean {
        if (percentage <= 0) {
            return false
        }

        if (percentage >= 100) {
            return true
        }

        return randomValue in 0 until percentage
    }

    fun fearlessBladeLevel(
        state: GameState
    ): Int {
        return level(
            state,
            "fearless_blade"
        ).coerceIn(0, 4)
    }

    fun swordAbilityIndex(
        abilityId: String
    ): Int? {
        return when (
            abilityId.lowercase()
        ) {
            "sword_normal" -> 1
            "sword_heavy" -> 2
            "sword_dash" -> 3
            "sword_confrontation" -> 4
            else -> null
        }
    }

    fun swordSkillKnockback(
        state: GameState,
        abilityId: String
    ): Int {
        val abilityIndex =
            swordAbilityIndex(abilityId)
                ?: return 0

        return if (
            fearlessBladeLevel(state) >=
            abilityIndex
        ) {
            1
        } else {
            0
        }
    }

    fun piercingStrikeLevel(
        state: GameState
    ): Int {
        return level(
            state,
            "piercing_strike"
        ).coerceIn(0, 3)
    }

    fun piercingStrikeFragile(
        state: GameState
    ): Int {
        return piercingStrikeLevel(state)
    }

    fun piercingStrikeExecuteThreshold(
        state: GameState
    ): Int? {
        return when (
            piercingStrikeLevel(state)
        ) {
            1 -> 30
            2 -> 25
            3 -> 20
            else -> null
        }
    }

    fun alwaysReadyUnlocked(
        state: GameState
    ): Boolean {
        return isUnlocked(
            state,
            "always_ready"
        )
    }

    fun agileArrowsStamina(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "agile_arrows"
        ).coerceAtLeast(0)
    }

    fun manaDrainPercent(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "mana_drain"
        ).coerceIn(0, 100)
    }

    fun enduranceReductionPercent(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "endurance_training"
        ).coerceIn(0, 100)
    }

    fun incomingDamageMultiplier(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return (
            100 -
                enduranceReductionPercent(
                    state,
                    catalog
                )
            ).coerceAtLeast(0)
    }

    fun rewardRankUpgradeChance(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId =
                "reward_for_the_valiant"
        ).coerceIn(0, 100)
    }

    fun crushingBlowChance(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "crushing_blow"
        ).coerceIn(0, 100)
    }

    fun planAheadAmount(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "plan_ahead"
        ).coerceAtLeast(0)
    }

    fun lastStandLevel(
        state: GameState
    ): Int {
        return level(
            state,
            "last_stand"
        ).coerceIn(0, 3)
    }

    fun lastStandDamageBonus(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "last_stand"
        ).coerceIn(0, 100)
    }

    fun momentumStrengthenAmount(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "momentum"
        ).coerceAtLeast(0)
    }

    fun loomingPresenceWeakness(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "looming_presence"
        ).coerceAtLeast(0)
    }

    fun stickySituationUnlocked(
        state: GameState
    ): Boolean {
        return isUnlocked(
            state,
            "sticky_situation"
        )
    }

    fun envenomWeaponBonus(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "envenom_weapon"
        ).coerceAtLeast(0)
    }

    fun runicArmorBonus(
        state: GameState,
        catalog: SkillCatalog
    ): Int {
        return value(
            state = state,
            catalog = catalog,
            skillId = "runic_armor"
        ).coerceAtLeast(0)
    }

}
