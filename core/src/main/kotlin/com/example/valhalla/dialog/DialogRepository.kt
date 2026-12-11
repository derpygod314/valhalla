package com.example.valhalla.dialog

class DialogRepository(
    files: List<DialogFileDefinition>
) {

    private val filesByOwner =
        files.associateBy {
            it.ownerId.lowercase()
        }

    fun fileForOwner(
        ownerId: String
    ): DialogFileDefinition? {
        return filesByOwner[
            ownerId.lowercase()
        ]
    }

    fun requireFile(
        ownerId: String
    ): DialogFileDefinition {
        return fileForOwner(ownerId)
            ?: error(
                "No dialog file is registered for owner " +
                    "'$ownerId'."
            )
    }

    fun conversation(
        file: DialogFileDefinition,
        conversationId: String
    ): ConversationDefinition? {
        return file.conversations
            .firstOrNull {
                it.id == conversationId
            }
    }

    fun requireConversation(
        file: DialogFileDefinition,
        conversationId: String
    ): ConversationDefinition {
        return conversation(
            file,
            conversationId
        ) ?: error(
            "Dialog owner '${file.ownerId}' has no " +
                "conversation '$conversationId'."
        )
    }

}
