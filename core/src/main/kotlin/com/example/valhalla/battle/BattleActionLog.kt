package com.example.valhalla.battle

class BattleActionLog(
    private val maximumEntries: Int = 80
) {

    private val entries =
        mutableListOf<String>()

    fun add(message: String) {
        if (message.isBlank()) {
            return
        }

        entries += message

        while (
            entries.size > maximumEntries
        ) {
            entries.removeAt(0)
        }
    }

    fun entries(): List<String> {
        return entries.toList()
    }

    fun clear() {
        entries.clear()
    }
}
