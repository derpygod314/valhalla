package com.example.valhalla.skill

enum class SkillPurchaseResult {
    SUCCESS,
    SKILL_NOT_FOUND,
    TAB_LOCKED,
    MAX_LEVEL,
    PREREQUISITE_NOT_MET,
    INSUFFICIENT_SOUL_POINTS,
    CANNOT_PURCHASE_DURING_BATTLE,
    INVALID_DEFINITION
}

data class SkillPurchasePreview(
    val skillId: String,
    val currentLevel: Int,
    val nextLevel: Int,
    val nextValue: Int,
    val cost: Int,
    val prerequisiteMet: Boolean,
    val tabUnlocked: Boolean
)
