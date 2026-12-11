package com.example.valhalla.data

class QuestProgressState {
    var questId: String = ""
    var state: String = QuestStates.LOCKED
    var progressStartValue: Int = 0
}

class DialogFlagState {
    var flagId: String = ""
    var value: String = ""
}

object QuestStates {
    const val LOCKED = "LOCKED"
    const val ONGOING = "ONGOING"
    const val FULFILLED = "FULFILLED"
    const val COMPLETED = "COMPLETED"

    val ALL = setOf(
        LOCKED,
        ONGOING,
        FULFILLED,
        COMPLETED
    )
}
