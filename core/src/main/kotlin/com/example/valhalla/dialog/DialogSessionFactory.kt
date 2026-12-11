package com.example.valhalla.dialog

class DialogSessionFactory(
    private val repository:
    DialogRepository
) {

    fun create(
        ownerId: String,
        host: DialogRuntimeHost,
        listener: DialogSessionListener,
        conversationId: String? = null
    ): DialogSession {
        val file =
            repository.requireFile(ownerId)

        val conversation =
            if (
                conversationId.isNullOrBlank()
            ) {
                val evaluator =
                    DialogConditionEvaluator(host)

                val entry =
                    DialogEntrySelector.select(
                        file,
                        evaluator
                    )

                repository.requireConversation(
                    file,
                    entry.conversationId
                )
            } else {
                repository.requireConversation(
                    file,
                    conversationId
                )
            }

        return DialogSession(
            file = file,
            conversation = conversation,
            host = host,
            listener = listener
        )
    }
}
