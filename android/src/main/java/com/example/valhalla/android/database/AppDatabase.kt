package com.example.valhalla.android.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SaveSlotEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun saveSlotDao(): SaveSlotDao
}
