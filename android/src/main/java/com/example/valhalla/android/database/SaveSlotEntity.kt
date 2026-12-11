package com.example.valhalla.android.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey
    val slotId: Int,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val displayName: String,
    val locationName: String,
    val floorReached: Int,
    val playTimeSeconds: Long,
    val stateJson: String
)
