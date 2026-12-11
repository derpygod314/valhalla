package com.example.valhalla.data

data class SaveRecord(
    val slotId: Int,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val displayName: String,
    val locationName: String,
    val floorReached: Int,
    val playTimeSeconds: Long,
    val stateJson: String
)

interface SaveRepository {
    fun getAll(): List<SaveRecord>

    fun get(slotId: Int): SaveRecord?

    fun upsert(record: SaveRecord)

    fun delete(slotId: Int)
}
