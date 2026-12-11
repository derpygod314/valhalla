package com.example.valhalla.inventory

import com.example.valhalla.data.GameState
import com.example.valhalla.data.WeaponState

object WeaponService {

    const val MAX_WEAPON_LEVEL = 15

    val validWeaponTypes: Set<String> = setOf(
        "sword",
        "lance",
        "bow",
        "staff"
    )

    fun devourWeapon(
        state: GameState,
        instanceId: String,
        inBattle: Boolean
    ): WeaponDevourOutcome {
        if (inBattle) {
            return WeaponDevourOutcome(
                result =
                    WeaponDevourResult
                        .CANNOT_USE_DURING_BATTLE
            )
        }

        val weapon = findWeapon(
            state = state,
            instanceId = instanceId
        ) ?: return WeaponDevourOutcome(
            result =
                WeaponDevourResult.WEAPON_NOT_FOUND
        )

        /*
         * The player must have an equipped weapon at all times
         * during a run.
         */
        if (state.runWeapons.size <= 1) {
            return WeaponDevourOutcome(
                result =
                    WeaponDevourResult
                        .CANNOT_DEVOUR_LAST_WEAPON
            )
        }

        val wasEquipped =
            weapon.instanceId ==
                state.equippedWeaponInstanceId

        val gainedSoulPoints =
            weapon.level.coerceIn(
                1,
                MAX_WEAPON_LEVEL
            )

        val displayName =
            InventoryFormatting.weaponName(
                weapon
            )

        state.runWeapons.remove(weapon)
        state.soulPoints += gainedSoulPoints

        if (wasEquipped) {
            val replacement =
                state.runWeapons.first()

            setEquippedWeapon(
                state = state,
                weapon = replacement
            )
        } else {
            repairEquipment(state)
        }

        return WeaponDevourOutcome(
            result =
                WeaponDevourResult.SUCCESS,
            soulPointsGained =
                gainedSoulPoints,
            devouredWeaponName =
                displayName
        )
    }

    fun createWeapon(
        type: String,
        level: Int
    ): WeaponState {
        val normalizedType =
            normalizeType(type)

        require(
            normalizedType in validWeaponTypes
        ) {
            "Unknown weapon type: '$type'."
        }

        return WeaponState().apply {
            instanceId =
                WeaponIdGenerator.create()

            this.type =
                normalizedType

            this.level =
                level.coerceIn(
                    1,
                    MAX_WEAPON_LEVEL
                )
        }
    }

    /**
     * Adds a weapon to temporary run inventory.
     *
     * Returns null when the weapon type is invalid.
     */
    fun addWeapon(
        state: GameState,
        type: String,
        level: Int
    ): WeaponState? {
        val normalizedType =
            normalizeType(type)

        if (
            normalizedType !in
            validWeaponTypes
        ) {
            return null
        }

        val weapon = createWeapon(
            type = normalizedType,
            level = level
        )

        state.runWeapons += weapon

        return weapon
    }

    fun findWeapon(
        state: GameState,
        instanceId: String
    ): WeaponState? {
        if (instanceId.isBlank()) {
            return null
        }

        return state.runWeapons.firstOrNull {
            it.instanceId == instanceId
        }
    }

    /**
     * Finds the equipped weapon.
     *
     * The instance ID is authoritative. Type and level are used
     * only as migration fallbacks for old saves.
     */
    fun equippedWeapon(
        state: GameState
    ): WeaponState? {
        val byInstanceId = findWeapon(
            state = state,
            instanceId =
                state.equippedWeaponInstanceId
        )

        if (byInstanceId != null) {
            return byInstanceId
        }

        val byLegacySummary =
            state.runWeapons.firstOrNull {
                it.type.equals(
                    state.equippedWeaponType,
                    ignoreCase = true
                ) &&
                    it.level ==
                    state.equippedWeaponLevel
            }

        if (byLegacySummary != null) {
            return byLegacySummary
        }

        return state.runWeapons.firstOrNull {
            it.type.equals(
                state.equippedWeaponType,
                ignoreCase = true
            )
        }
    }

    /**
     * Equips a weapon outside battle.
     */
    fun equip(
        state: GameState,
        instanceId: String,
        inBattle: Boolean
    ): InventoryOperationResult {
        if (inBattle) {
            return InventoryOperationResult
                .CANNOT_CHANGE_DURING_BATTLE
        }

        val weapon = findWeapon(
            state = state,
            instanceId = instanceId
        ) ?: return InventoryOperationResult.NOT_FOUND

        setEquippedWeapon(
            state = state,
            weapon = weapon
        )

        return InventoryOperationResult.SUCCESS
    }

    fun previewMerge(
        state: GameState,
        firstInstanceId: String,
        secondInstanceId: String
    ): Result<WeaponMergePreview> {
        return runCatching {
            require(
                firstInstanceId.isNotBlank() &&
                    secondInstanceId.isNotBlank()
            ) {
                "Both merge slots require a weapon."
            }

            require(
                firstInstanceId !=
                    secondInstanceId
            ) {
                "The same weapon cannot occupy both merge slots."
            }

            val first = requireNotNull(
                findWeapon(
                    state = state,
                    instanceId =
                        firstInstanceId
                )
            ) {
                "The first merge weapon no longer exists."
            }

            val second = requireNotNull(
                findWeapon(
                    state = state,
                    instanceId =
                        secondInstanceId
                )
            ) {
                "The second merge weapon no longer exists."
            }

            require(
                first.type.equals(
                    second.type,
                    ignoreCase = true
                )
            ) {
                "Only weapons of the same type can be merged."
            }

            val uncappedLevel =
                first.level + second.level

            val resultLevel =
                uncappedLevel.coerceAtMost(
                    MAX_WEAPON_LEVEL
                )

            WeaponMergePreview(
                firstWeapon = first,
                secondWeapon = second,
                resultType =
                    normalizeType(first.type),
                uncappedLevel =
                    uncappedLevel,
                resultLevel =
                    resultLevel,
                wastedLevels =
                    (
                        uncappedLevel -
                            resultLevel
                        ).coerceAtLeast(0)
            )
        }
    }

    /**
     * Consumes two weapons and creates one combined weapon.
     *
     * If either input was equipped, the output becomes equipped.
     */
    fun merge(
        state: GameState,
        firstInstanceId: String,
        secondInstanceId: String,
        inBattle: Boolean
    ): Pair<
        InventoryOperationResult,
        WeaponState?
        > {
        if (inBattle) {
            return Pair(
                InventoryOperationResult
                    .CANNOT_CHANGE_DURING_BATTLE,
                null
            )
        }

        if (
            firstInstanceId.isBlank() ||
            secondInstanceId.isBlank()
        ) {
            return Pair(
                InventoryOperationResult.NOT_FOUND,
                null
            )
        }

        if (
            firstInstanceId ==
            secondInstanceId
        ) {
            return Pair(
                InventoryOperationResult
                    .SAME_WEAPON_SELECTED,
                null
            )
        }

        val first = findWeapon(
            state = state,
            instanceId =
                firstInstanceId
        ) ?: return Pair(
            InventoryOperationResult.NOT_FOUND,
            null
        )

        val second = findWeapon(
            state = state,
            instanceId =
                secondInstanceId
        ) ?: return Pair(
            InventoryOperationResult.NOT_FOUND,
            null
        )

        if (
            !first.type.equals(
                second.type,
                ignoreCase = true
            )
        ) {
            return Pair(
                InventoryOperationResult
                    .DIFFERENT_WEAPON_TYPES,
                null
            )
        }

        val equippedId =
            state.equippedWeaponInstanceId

        val equippedInput =
            first.instanceId == equippedId ||
                second.instanceId == equippedId

        val resultWeapon = createWeapon(
            type = first.type,
            level =
                first.level + second.level
        )

        state.runWeapons.remove(first)
        state.runWeapons.remove(second)
        state.runWeapons += resultWeapon

        when {
            equippedInput -> {
                setEquippedWeapon(
                    state = state,
                    weapon = resultWeapon
                )
            }

            state.runWeapons.size == 1 -> {
                /*
                 * Defensive fallback: a run must never be left
                 * without an equipped weapon.
                 */
                setEquippedWeapon(
                    state = state,
                    weapon = resultWeapon
                )
            }

            else -> {
                repairEquipment(state)
            }
        }

        return Pair(
            InventoryOperationResult.SUCCESS,
            resultWeapon
        )
    }

    /**
     * Upgrades the currently equipped weapon.
     *
     * Extra levels above 15 are discarded.
     */
    fun upgradeEquippedWeapon(
        state: GameState,
        levels: Int
    ): InventoryOperationResult {
        if (levels <= 0) {
            return InventoryOperationResult
                .INVALID_AMOUNT
        }

        val weapon =
            equippedWeapon(state)
                ?: return InventoryOperationResult
                    .NO_EQUIPPED_WEAPON

        if (
            weapon.level >=
            MAX_WEAPON_LEVEL
        ) {
            return InventoryOperationResult
                .ALREADY_MAX_LEVEL
        }

        weapon.level = (
            weapon.level + levels
            ).coerceAtMost(
                MAX_WEAPON_LEVEL
            )

        setEquippedWeapon(
            state = state,
            weapon = weapon
        )

        return InventoryOperationResult.SUCCESS
    }

    fun replaceInventoryWithStartingWeapon(
        state: GameState,
        type: String
    ): WeaponState {
        return replaceInventoryWithWeapon(
            state = state,
            type = type,
            level = 1
        )
    }

    fun repairEquipment(
        state: GameState
    ) {
        val usedIds = mutableSetOf<String>()

        state.runWeapons.removeAll { weapon ->
            normalizeType(weapon.type) !in
                validWeaponTypes
        }
        state.runWeapons.forEach { weapon ->
            weapon.type = normalizeType(weapon.type)

            weapon.level = weapon.level.coerceIn(1, MAX_WEAPON_LEVEL)

            val currentId = weapon.instanceId.trim()

            if (currentId.isBlank() || currentId in usedIds) {
                weapon.instanceId = createUniqueId(usedIds)
            }
            usedIds += weapon.instanceId
        }

        val byId = findWeapon(state, state.equippedWeaponInstanceId)
        if (byId != null) {
            setEquippedWeapon(state, byId)
            return
        }

        val byLegacySummary =
            state.runWeapons.firstOrNull { weapon ->

                weapon.type.equals(
                    state.equippedWeaponType,
                    ignoreCase = true
                ) && weapon.level == state.equippedWeaponLevel
            }

        if (byLegacySummary != null) {
            setEquippedWeapon(
                state = state,
                weapon =
                    byLegacySummary
            )

            return
        }

        /*
         * Then try matching only the old equipped type.
         */
        val byLegacyType =
            state.runWeapons.firstOrNull { weapon ->

                weapon.type.equals(
                    state.equippedWeaponType,
                    ignoreCase = true
                )
            }

        if (byLegacyType != null) {
            setEquippedWeapon(
                state = state,
                weapon = byLegacyType
            )

            return
        }

        /*
         * Last fallback: equip the first actual weapon.
         */
        val firstWeapon =
            state.runWeapons.firstOrNull()

        if (firstWeapon != null) {
            setEquippedWeapon(
                state = state,
                weapon = firstWeapon
            )
        } else {
            state.equippedWeaponInstanceId = ""
        }
    }

    private fun setEquippedWeapon(
        state: GameState,
        weapon: WeaponState
    ) {
        state.equippedWeaponInstanceId =
            weapon.instanceId

        state.equippedWeaponType =
            normalizeType(weapon.type)

        state.equippedWeaponLevel =
            weapon.level.coerceIn(
                1,
                MAX_WEAPON_LEVEL
            )
    }

    private fun normalizeType(
        type: String
    ): String {
        return type
            .trim()
            .lowercase()
    }

    private fun createUniqueId(
        usedIds: Set<String>
    ): String {
        var id: String

        do {
            id = WeaponIdGenerator.create()
        } while (id in usedIds)

        return id
    }

    fun replaceInventoryWithWeapon(
        state: GameState,
        type: String,
        level: Int
    ): WeaponState {
        val normalizedType =
            type.trim().lowercase()

        require(
            normalizedType in validWeaponTypes
        ) {
            "Unknown weapon type '$type'."
        }

        state.runWeapons.clear()

        val weapon = createWeapon(
            type = normalizedType,
            level = level.coerceIn(
                1,
                MAX_WEAPON_LEVEL
            )
        )

        state.runWeapons += weapon

        setEquippedWeapon(
            state = state,
            weapon = weapon
        )

        return weapon
    }
}
