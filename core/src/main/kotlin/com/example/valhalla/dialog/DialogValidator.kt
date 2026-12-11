package com.example.valhalla.dialog

object DialogValidator {

    fun validate(
        catalog: DialogCatalogDefinition,
        files: List<DialogFileDefinition>
    ) {
        val errors =
            mutableListOf<String>()

        validateCatalog(
            catalog,
            errors
        )

        validateUniqueOwnerIds(
            files,
            errors
        )

        files.forEachIndexed {
                index, file ->

            val sourcePath =
                catalog.files.getOrNull(index)
                    ?: file.ownerId

            validateFile(
                sourcePath,
                file,
                errors
            )
        }

        if (errors.isNotEmpty()) {
            throw DialogValidationException(
                errors
            )
        }
    }

    private fun validateCatalog(
        catalog: DialogCatalogDefinition,
        errors: MutableList<String>
    ) {
        if (catalog.files.isEmpty()) {
            errors +=
                "Dialog catalog contains no files."
        }

        catalog.files
            .filter { it.isBlank() }
            .forEach {
                errors +=
                    "Dialog catalog contains a blank path."
            }

        catalog.files
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .keys
            .forEach { duplicate ->
                errors +=
                    "Dialog catalog contains duplicate path " +
                        "'$duplicate'."
            }
    }

    private fun validateUniqueOwnerIds(
        files: List<DialogFileDefinition>,
        errors: MutableList<String>
    ) {
        files.map {
            it.ownerId.lowercase()
        }.filter {
            it.isNotBlank()
        }.groupingBy {
            it
        }.eachCount()
            .filterValues { it > 1 }
            .keys
            .forEach { duplicate ->
                errors +=
                    "Duplicate dialog owner ID " +
                        "'$duplicate'."
            }
    }

    private fun validateFile(
        path: String,
        file: DialogFileDefinition,
        errors: MutableList<String>
    ) {
        fun error(message: String) {
            errors += "$path: $message"
        }

        if (file.schemaVersion != 1) {
            error(
                "Unsupported schema version " +
                    "${file.schemaVersion}."
            )
        }

        if (file.ownerId.isBlank()) {
            error("ownerId cannot be blank.")
        }

        if (file.displayName.isBlank()) {
            error("displayName cannot be blank.")
        }

        if (file.entryPoints.isEmpty()) {
            error(
                "At least one entry point is required."
            )
        }

        if (file.conversations.isEmpty()) {
            error(
                "At least one conversation is required."
            )
        }

        validateUniqueIds(
            source = path,
            type = "entry point",
            ids = file.entryPoints.map {
                it.id
            },
            errors = errors
        )

        validateUniqueIds(
            source = path,
            type = "conversation",
            ids = file.conversations.map {
                it.id
            },
            errors = errors
        )

        val conversationIds =
            file.conversations
                .map { it.id }
                .toSet()

        file.entryPoints.forEach {
                entry ->

            if (entry.id.isBlank()) {
                error(
                    "An entry point has a blank ID."
                )
            }

            if (
                entry.conversationId !in
                conversationIds
            ) {
                error(
                    "Entry point '${entry.id}' references " +
                        "missing conversation " +
                        "'${entry.conversationId}'."
                )
            }

            validateConditions(
                source = "$path entry '${entry.id}'",
                conditions =
                    entry.conditions,
                errors = errors
            )
        }

        if (
            file.entryPoints.none {
                it.conditions.isEmpty()
            }
        ) {
            error(
                "No unconditional fallback entry point exists."
            )
        }

        file.conversations.forEach {
                conversation ->

            validateConversation(
                path = path,
                conversation =
                    conversation,
                errors = errors
            )
        }
    }

    private fun validateConversation(
        path: String,
        conversation:
        ConversationDefinition,
        errors: MutableList<String>
    ) {
        val source =
            "$path conversation '${conversation.id}'"

        if (conversation.id.isBlank()) {
            errors +=
                "$path: A conversation has a blank ID."
        }

        validateActions(
            "$source startActions",
            conversation.startActions,
            errors
        )

        validateLines(
            "$source openingLines",
            conversation.openingLines,
            errors
        )

        validateActions(
            "$source checkpointActions",
            conversation.checkpointActions,
            errors
        )

        validateLines(
            "$source closingLines",
            conversation.closingLines,
            errors
        )

        validateActions(
            "$source endActions",
            conversation.endActions,
            errors
        )

        val choice = conversation.choice

        if (choice != null) {
            if (choice.prompt.isBlank()) {
                errors +=
                    "$source: choice prompt cannot be blank."
            }

            if (choice.options.isEmpty()) {
                errors +=
                    "$source: choice requires at least one option."
            }

            validateUniqueIds(
                source = source,
                type = "choice option",
                ids = choice.options.map {
                    it.id
                },
                errors = errors
            )

            choice.options.forEach {
                    option ->

                val optionSource =
                    "$source choice '${option.id}'"

                if (option.text.isBlank()) {
                    errors +=
                        "$optionSource: text cannot be blank."
                }

                validateConditions(
                    optionSource,
                    option.conditions,
                    errors
                )

                validateActions(
                    "$optionSource actions",
                    option.actions,
                    errors
                )

                validateLines(
                    "$optionSource lines",
                    option.lines,
                    errors
                )

                if (
                    option.lines.isEmpty() &&
                    option.actions.isEmpty()
                ) {
                    GdxDialogWarnings.warn(
                        "$optionSource has no lines or actions."
                    )
                }
            }
        }

        val hasVisibleContent =
            conversation.openingLines
                .isNotEmpty() ||
                conversation.closingLines
                    .isNotEmpty() ||
                choice != null

        val hasActions =
            conversation.startActions
                .isNotEmpty() ||
                conversation.checkpointActions
                    .isNotEmpty() ||
                conversation.endActions
                    .isNotEmpty()

        if (
            !hasVisibleContent &&
            !hasActions
        ) {
            errors +=
                "$source: conversation is empty."
        }
    }

    private fun validateLines(
        source: String,
        lines: List<DialogLineDefinition>,
        errors: MutableList<String>
    ) {
        lines.forEachIndexed {
                index, line ->

            if (line.text.isBlank()) {
                errors +=
                    "$source line $index has blank text."
            }

            if (line.text.length > 500) {
                GdxDialogWarnings.warn(
                    "$source line $index is longer than " +
                        "500 characters."
                )
            }
        }
    }

    private fun validateConditions(
        source: String,
        conditions:
        List<DialogConditionDefinition>,
        errors: MutableList<String>
    ) {
        conditions.forEachIndexed {
                index, condition ->

            val type =
                condition.type.uppercase()

            val operator =
                condition.operator.uppercase()

            if (
                type !in
                DialogConditionTypes.ALL
            ) {
                errors +=
                    "$source condition $index has " +
                        "unsupported type '${condition.type}'."
            }

            if (
                operator !in
                DialogOperators.ALL
            ) {
                errors +=
                    "$source condition $index has " +
                        "unsupported operator " +
                        "'${condition.operator}'."
            }
        }
    }

    private fun validateActions(
        source: String,
        actions:
        List<DialogActionDefinition>,
        errors: MutableList<String>
    ) {
        actions.forEachIndexed {
                index, action ->

            if (
                action.type.uppercase() !in
                DialogActionTypes.ALL
            ) {
                errors +=
                    "$source action $index has " +
                        "unsupported type '${action.type}'."
            }
        }
    }

    private fun validateUniqueIds(
        source: String,
        type: String,
        ids: List<String>,
        errors: MutableList<String>
    ) {
        ids.filter {
            it.isBlank()
        }.forEach {
            errors +=
                "$source: A $type has a blank ID."
        }

        ids.filter {
            it.isNotBlank()
        }.groupingBy {
            it
        }.eachCount()
            .filterValues {
                it > 1
            }
            .keys
            .forEach { duplicate ->
                errors +=
                    "$source: Duplicate $type ID " +
                        "'$duplicate'."
            }
    }
}
