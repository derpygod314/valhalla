package com.example.valhalla.android.database

import com.example.valhalla.data.SaveRecord
import com.example.valhalla.data.SaveRepository

class RoomSaveRepository(
    private val dao: SaveSlotDao
) : SaveRepository {

    override fun getAll(): List<SaveRecord> {
        return dao.getAll().map { entity ->
            entity.toSaveRecord()
        }
    }

    override fun get(slotId: Int): SaveRecord? {
        return dao.getById(slotId)?.toSaveRecord()
    }

    override fun upsert(record: SaveRecord) {
        require(record.slotId in 1..3) {
            "Save slot ID must be between 1 and 3."
        }

        dao.upsert(record.toEntity())
    }

    override fun delete(slotId: Int) {
        require(slotId in 1..3) {
            "Save slot ID must be between 1 and 3."
        }

        dao.deleteById(slotId)
    }

    private fun SaveSlotEntity.toSaveRecord(): SaveRecord {
        return SaveRecord(
            slotId = slotId,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            displayName = displayName,
            locationName = locationName,
            floorReached = floorReached,
            playTimeSeconds = playTimeSeconds,
            stateJson = stateJson
        )
    }

    private fun SaveRecord.toEntity(): SaveSlotEntity {
        return SaveSlotEntity(
            slotId = slotId,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            displayName = displayName,
            locationName = locationName,
            floorReached = floorReached,
            playTimeSeconds = playTimeSeconds,
            stateJson = stateJson
        )
    }
}
