package com.example.valhalla.dialog

class DialogCatalogDefinition {
    var schemaVersion: Int = 1

    var files: MutableList<String> =
        mutableListOf()
}

class DialogFileDefinition {
    var schemaVersion: Int = 1

    var ownerId: String = ""
    var displayName: String = ""

    var entryPoints:
        MutableList<DialogEntryPointDefinition> =
        mutableListOf()

    var conversations:
        MutableList<ConversationDefinition> =
        mutableListOf()
}

class DialogEntryPointDefinition {
    var id: String = ""
    var conversationId: String = ""
    var priority: Int = 0

    var conditions:
        MutableList<DialogConditionDefinition> =
        mutableListOf()
}

class ConversationDefinition {
    var id: String = ""

    var startActions:
        MutableList<DialogActionDefinition> =
        mutableListOf()

    var openingLines:
        MutableList<DialogLineDefinition> =
        mutableListOf()

    var checkpointActions:
        MutableList<DialogActionDefinition> =
        mutableListOf()

    var choice: DialogChoicePromptDefinition? = null
    var closingLines:
        MutableList<DialogLineDefinition> =
        mutableListOf()

    var endActions:
        MutableList<DialogActionDefinition> =
        mutableListOf()
}

class DialogLineDefinition {

    var speakerId: String = ""


    var speakerName: String = ""

    var text: String = ""

    var skippable: Boolean = true
}

class DialogChoicePromptDefinition {
    var prompt: String = ""

    var options:
        MutableList<DialogChoiceOptionDefinition> =
        mutableListOf()
}

class DialogChoiceOptionDefinition {
    var id: String = ""
    var text: String = ""

    var disabledText: String = ""

    var hideWhenUnavailable: Boolean = false

    var conditions:
        MutableList<DialogConditionDefinition> =
        mutableListOf()


    var actions:
        MutableList<DialogActionDefinition> =
        mutableListOf()


    var lines:
        MutableList<DialogLineDefinition> =
        mutableListOf()
}

class DialogConditionDefinition {
    var type: String = "ALWAYS"
    var id: String = ""
    var operator: String = "EQUALS"
    var value: String = ""
}

class DialogActionDefinition {
    var type: String = ""
    var id: String = ""
    var amount: Int = 0
    var value: String = ""
}

data class DialogLogEntry(
    val speakerName: String,
    val text: String,
    val isChoice: Boolean = false
)

enum class DialogPhase {
    START,
    OPENING,
    CHOICE,
    BRANCH,
    CLOSING,
    FINISHED
}
