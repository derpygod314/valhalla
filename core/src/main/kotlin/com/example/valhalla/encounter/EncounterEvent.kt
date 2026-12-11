package com.example.valhalla.encounter

data class EncounterEvent(
    val type: String,
    val id: String = "",
    val amount: Int = 0
)
