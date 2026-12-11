package com.example.valhalla.data.definition

import com.example.valhalla.world.RoomRotation

object GameDataValidator {

    fun validate(data: GameData) {
        val errors = mutableListOf<String>()

        validateUniqueIds(
            "map",
            data.maps.maps.map { it.id },
            errors
        )

        validateUniqueIds(
            "room",
            data.rooms.rooms.map { it.id },
            errors
        )

        validateUniqueIds(
            "entity",
            data.entities.entities.map { it.id },
            errors
        )

        validateUniqueIds(
            "item",
            data.items.items.map { it.id },
            errors
        )

        validateUniqueIds(
            "weapon",
            data.weapons.weapons.map { it.id },
            errors
        )

        validateUniqueIds(
            "effect",
            data.effects.effects.map { it.id },
            errors
        )

        validateUniqueIds(
            "quest",
            data.quests.quests.map { it.id },
            errors
        )
        validateUniqueIds(
            "fixed map",
            data.fixedMaps.maps.map { it.id },
            errors
        )

        validateMaps(data, errors)
        validateRooms(data, errors)
        validateEntities(data, errors)
        validateWeapons(data, errors)
        validateRewards(data, errors)
        validateQuestReferences(data, errors)
        validateSkills(data, errors)
        if (errors.isNotEmpty()) {
            throw GameDataValidationException(errors)
        }
        validateFixedMaps(data, errors)
    }

    private fun validateFixedMaps(
        data: GameData,
        errors: MutableList<String>
    ) {
        val validSymbols = setOf(
            'w',
            'f',
            'q',
            'z',
            's',
            'n',
            'e',
            'l',
            'b',
            'c',
            'g',
            'p',
            't',
            'u',
            'j'
        )

        for (map in data.fixedMaps.maps) {
            if (map.id.isBlank()) {
                errors += "A fixed map has an empty ID."
            }

            if (map.rows.isEmpty()) {
                errors += "Fixed map '${map.id}' has no rows."
                continue
            }

            val width = map.rows.first().length

            map.rows.forEachIndexed { rowIndex, row ->
                if (row.length != width) {
                    errors +=
                        "Fixed map '${map.id}' row $rowIndex has " +
                            "width ${row.length}; expected $width."
                }

                row.forEach { symbol ->
                    if (symbol !in validSymbols) {
                        errors +=
                            "Fixed map '${map.id}' contains unknown " +
                                "symbol '$symbol'."
                    }
                }
            }

            val spawnCount = map.rows.sumOf { row ->
                row.count { it == 's' }
            }

            if (spawnCount != 1) {
                errors +=
                    "Fixed map '${map.id}' must contain exactly " +
                        "one spawn tile."
            }
        }
    }

    private fun validateMaps(
        data: GameData,
        errors: MutableList<String>
    ) {
        val validSymbols = setOf(
            '_',
            'S',
            'I',
            'L',
            'P',
            '3',
            '4',
            'R'
        )

        for (map in data.maps.maps) {
            if (map.id.isBlank()) {
                errors += "A map has an empty ID."
            }

            if (map.layout.isEmpty()) {
                errors += "Map '${map.id}' has no layout."
                continue
            }

            val width = map.layout.first().length

            for ((rowIndex, row) in map.layout.withIndex()) {
                if (row.length != width) {
                    errors +=
                        "Map '${map.id}' row $rowIndex has " +
                            "width ${row.length}; expected $width."
                }

                row.forEach { symbol ->
                    if (symbol !in validSymbols) {
                        errors +=
                            "Map '${map.id}' contains unknown " +
                                "symbol '$symbol'."
                    }
                }
            }

            if (map.layout.sumOf { row ->
                    row.count { it == 'S' }
                } != 1
            ) {
                errors +=
                    "Map '${map.id}' must contain exactly one S."
            }

            if (map.layout.sumOf { row ->
                    row.count { it == 'P' }
                } != 1
            ) {
                errors +=
                    "Map '${map.id}' must contain exactly one P."
            }
        }
    }

    private fun validateRooms(
        data: GameData,
        errors: MutableList<String>
    ) {
        val validTiles = setOf(
            'q',
            'z',
            'm',
            'w',
            'f',
            'c',
            'g',
            's',
            'e',
            'l',
            'b',
            'x',
            'n',
            'p'
        )

        for (room in data.rooms.rooms) {
            if (room.tiles.isEmpty()) {
                errors += "Room '${room.id}' has no tiles."
                continue
            }

            val width = room.tiles.first().length

            for ((rowIndex, row) in room.tiles.withIndex()) {
                if (row.length != width) {
                    errors +=
                        "Room '${room.id}' row $rowIndex has " +
                            "width ${row.length}; expected $width."
                }

                row.forEach { symbol ->
                    if (symbol !in validTiles) {
                        errors +=
                            "Room '${room.id}' contains unknown " +
                                "tile '$symbol'."
                    }
                }
            }

            val exits = RoomRotation.findExits(
                room.tiles
            )

            val expectedExitCount = when {
                room.type.equals("STARTING", true) -> 1
                room.type.equals("PORTAL", true) -> 1
                room.type.equals("REWARD", true) -> 1

                room.exitShape.equals("I", true) -> 2
                room.exitShape.equals("L", true) -> 2
                room.exitShape.equals("THREE", true) -> 3
                room.exitShape.equals("FOUR", true) -> 4

                else -> null
            }

            if (
                expectedExitCount != null &&
                exits.size != expectedExitCount
            ) {
                errors +=
                    "Room '${room.id}' declares shape " +
                        "'${room.exitShape}' but contains " +
                        "${exits.size} boundary exits; expected " +
                        "$expectedExitCount."
            }
        }
    }

    private fun validateEntities(
        data: GameData,
        errors: MutableList<String>
    ) {
        val validTiers = setOf(
            "NORMAL",
            "ELITE",
            "BOSS"
        )

        val validAbilityTypes = setOf(
            "MELEE",
            "RANGED",
            "ENHANCEMENT"
        )

        val effectIds = data.effects.effects
            .map { it.id.lowercase() }
            .toSet()

        for (entity in data.entities.entities) {
            if (entity.maxHealth <= 0) {
                errors +=
                    "Entity '${entity.id}' must have positive health."
            }

            if (entity.maxStamina < 0) {
                errors +=
                    "Entity '${entity.id}' cannot have negative stamina."
            }

            if (entity.rewardRank !in 1..4) {
                errors +=
                    "Entity '${entity.id}' has invalid reward rank " +
                        "${entity.rewardRank}."
            }

            if (entity.tier.uppercase() !in validTiers) {
                errors +=
                    "Entity '${entity.id}' has invalid tier " +
                        "'${entity.tier}'."
            }

            if (entity.alertRange < 0) {
                errors +=
                    "Entity '${entity.id}' cannot have a negative " +
                        "alert range."
            }

            entity.abilities.forEach { ability ->
                if (ability.id.isBlank()) {
                    errors +=
                        "Entity '${entity.id}' has an ability " +
                            "with an empty ID."
                }

                if (
                    ability.type.uppercase() !in
                    validAbilityTypes
                ) {
                    errors +=
                        "Enemy ability '${ability.id}' has invalid " +
                            "type '${ability.type}'."
                }

                if (ability.damage < 0) {
                    errors +=
                        "Enemy ability '${ability.id}' has " +
                            "negative damage."
                }

                if (ability.staminaCost < 0) {
                    errors +=
                        "Enemy ability '${ability.id}' has a " +
                            "negative stamina cost."
                }

                if (
                    ability.effectAmount < 0
                ) {
                    errors +=
                        "Enemy ability '${ability.id}' has a " +
                            "negative effect amount."
                }

                if (
                    ability.effectId.isNotBlank() &&
                    ability.effectId.lowercase() !in effectIds
                ) {
                    errors +=
                        "Enemy ability '${ability.id}' references " +
                            "unknown effect '${ability.effectId}'."
                }
                if (ability.movementBeforeAttack < 0) {
                    errors +=
                        "Enemy ability '${ability.id}' has negative " +
                            "movementBeforeAttack."
                }

                if (ability.knockbackTiles < 0) {
                    errors +=
                        "Enemy ability '${ability.id}' has negative " +
                            "knockbackTiles."
                }
                if (
                    !ability.type.equals(
                        "ENHANCEMENT",
                        ignoreCase = true
                    ) &&
                    ability.rangePattern.isEmpty()
                ) {
                    errors +=
                        "Enemy ability '${ability.id}' requires " +
                            "a range pattern."
                }
            }
        }
    }

    private fun validateWeapons(
        data: GameData,
        errors: MutableList<String>
    ) {
        for (weapon in data.weapons.weapons) {
            if (weapon.maxLevel != 15) {
                errors +=
                    "Weapon '${weapon.id}' must currently have " +
                        "a maximum level of 15."
            }

            if (weapon.abilities.size != 4) {
                errors +=
                    "Weapon '${weapon.id}' must have four abilities."
            }

            weapon.abilities.forEach { ability ->
                if (ability.staminaCost < 0) {
                    errors +=
                        "Ability '${ability.id}' has negative " +
                            "stamina cost."
                }

                if (ability.cooldownRounds < 0) {
                    errors +=
                        "Ability '${ability.id}' has negative cooldown."
                }
            }
        }
    }

    private fun validateRewards(
        data: GameData,
        errors: MutableList<String>
    ) {
        val ranks = data.rewards.ranks.map { it.rank }.toSet()

        for (requiredRank in 1..4) {
            if (requiredRank !in ranks) {
                errors +=
                    "Reward rank $requiredRank is missing."
            }
        }
    }

    private fun validateQuestReferences(
        data: GameData,
        errors: MutableList<String>
    ) {
        val questIds = data.quests.quests
            .map { it.id }
            .toSet()

        for (quest in data.quests.quests) {
            val prerequisite = quest.prerequisiteQuestId

            if (
                prerequisite.isNotBlank() &&
                prerequisite !in questIds
            ) {
                errors +=
                    "Quest '${quest.id}' references missing " +
                        "quest '$prerequisite'."
            }
        }
    }

    private fun validateUniqueIds(
        type: String,
        ids: List<String>,
        errors: MutableList<String>
    ) {
        ids.filter { it.isBlank() }
            .forEach {
                errors += "A $type has an empty ID."
            }

        ids.filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .keys
            .forEach { duplicate ->
                errors += "Duplicate $type ID: '$duplicate'."
            }
    }

    private fun validateSkills(
        data: GameData,
        errors: MutableList<String>
    ) {
        val allSkills =
            data.skills.tabs.flatMap {
                it.skills
            }

        validateUniqueIds(
            "skill",
            allSkills.map { it.id },
            errors
        )

        val skillIds =
            allSkills.map {
                it.id
            }.toSet()

        data.skills.tabs.forEach { tab ->
            if (tab.id.isBlank()) {
                errors +=
                    "A skill tab has a blank ID."
            }

            tab.skills.forEach { skill ->
                if (skill.costs.isEmpty()) {
                    errors +=
                        "Skill '${skill.id}' has no costs."
                }

                if (
                    skill.costs.size !=
                    skill.values.size
                ) {
                    errors +=
                        "Skill '${skill.id}' has different cost " +
                            "and value array lengths."
                }

                if (
                    skill.costs.any {
                        it < 0
                    }
                ) {
                    errors +=
                        "Skill '${skill.id}' has a negative cost."
                }

                if (
                    skill.prerequisiteSkillId
                        .isNotBlank() &&
                    skill.prerequisiteSkillId !in
                    skillIds
                ) {
                    errors +=
                        "Skill '${skill.id}' references missing " +
                            "prerequisite " +
                            "'${skill.prerequisiteSkillId}'."
                }
            }
        }
    }
}

class GameDataValidationException(
    val validationErrors: List<String>
) : RuntimeException(
    validationErrors.joinToString(
        separator = "\n",
        prefix = "Game data validation failed:\n"
    )
)
