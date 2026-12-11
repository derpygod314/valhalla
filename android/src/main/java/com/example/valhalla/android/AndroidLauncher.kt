package com.example.valhalla.android

import android.os.Bundle
import androidx.room.Room
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.example.valhalla.ValhallaGame
import com.example.valhalla.android.database.AppDatabase
import com.example.valhalla.android.database.RoomSaveRepository

class AndroidLauncher : AndroidApplication() {

    private lateinit var database: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "valhalla.db"
        ).build()

        val saveRepository = RoomSaveRepository(
            database.saveSlotDao()
        )

        val configuration =
            AndroidApplicationConfiguration().apply {
                useImmersiveMode = true
                useWakelock = true
            }

        initialize(
            ValhallaGame(saveRepository),
            configuration
        )
    }

    override fun onDestroy() {
        if (::database.isInitialized) {
            database.close()
        }

        super.onDestroy()
    }
}
