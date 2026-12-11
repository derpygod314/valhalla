package com.example.valhalla.android.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface SaveSlotDao {

    @Query("SELECT * FROM save_slots ORDER BY slotId ASC")
    fun getAll(): List<SaveSlotEntity>

    @Query(
        "SELECT * FROM save_slots " +
            "WHERE slotId = :slotId LIMIT 1"
    )
    fun getById(slotId: Int): SaveSlotEntity?

    @Upsert
    fun upsert(entity: SaveSlotEntity)

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    fun deleteById(slotId: Int)

    @Query("DELETE FROM save_slots")
    fun deleteAll()
}
