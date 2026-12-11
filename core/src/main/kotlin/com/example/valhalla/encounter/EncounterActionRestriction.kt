package com.example.valhalla.encounter

data class EncounterActionRestriction(
    var active: Boolean = false,
    var movementAllowed: Boolean = true,
    var endTurnAllowed: Boolean = true,
    var requireAllActiveEnemies: Boolean = false,

    /*
     * Negative means no movement limit.
     */
    var maximumSuccessfulMoves: Int = -1,
    var successfulMovesUsed: Int = 0,

    /*
     * During movement tutorials, movement must reduce the
     * distance to this runtime enemy.
     */
    var movementTargetRuntimeId: String = "",

    /*
     * Movement cannot consume Stamina reserved for the required
     * ability.
     */
    var reservedStamina: Int = 0,

    var allowedAbilityIds:
    MutableSet<String> =
        mutableSetOf()
) {
    fun clear() {
        active = false
        movementAllowed = true
        endTurnAllowed = true
        requireAllActiveEnemies = false

        maximumSuccessfulMoves = -1
        successfulMovesUsed = 0
        movementTargetRuntimeId = ""
        reservedStamina = 0

        allowedAbilityIds.clear()
    }

    fun allowsAbility(
        abilityId: String
    ): Boolean {
        return !active ||
            abilityId.lowercase() in
            allowedAbilityIds
    }

    fun canAttemptMovement(): Boolean {
        if (!active) {
            return true
        }

        if (!movementAllowed) {
            return false
        }

        return maximumSuccessfulMoves < 0 ||
            successfulMovesUsed <
            maximumSuccessfulMoves
    }

    fun recordSuccessfulMovement() {
        if (active) {
            successfulMovesUsed++
        }
    }
}
