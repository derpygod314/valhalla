package com.example.valhalla.dialog

data class RuntimeDialogLine(
    val speakerId: String,
    val speakerName: String,
    val text: String,
    val skippable: Boolean
)

data class RuntimeDialogChoice(
    val definition:
    DialogChoiceOptionDefinition,
    val displayText: String,
    val available: Boolean,
    val hidden: Boolean
)
