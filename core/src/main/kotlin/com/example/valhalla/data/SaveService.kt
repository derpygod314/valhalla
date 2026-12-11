package com.example.valhalla.data

import com.badlogic.gdx.Gdx
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class SaveService(
    private val repository: SaveRepository
) {

    private val executor: ExecutorService =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "save-database-thread").apply {
                isDaemon = true
            }
        }

    fun getAll(
        onSuccess: (List<SaveRecord>) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        executor.execute {
            runCatching {
                repository.getAll()
            }.onSuccess { result ->
                postToRenderThread {
                    onSuccess(result)
                }
            }.onFailure { error ->
                postToRenderThread {
                    onFailure(error)
                }
            }
        }
    }

    fun get(
        slotId: Int,
        onSuccess: (SaveRecord?) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        executor.execute {
            runCatching {
                repository.get(slotId)
            }.onSuccess { result ->
                postToRenderThread {
                    onSuccess(result)
                }
            }.onFailure { error ->
                postToRenderThread {
                    onFailure(error)
                }
            }
        }
    }

    fun upsert(
        record: SaveRecord,
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        executor.execute {
            runCatching {
                repository.upsert(record)
            }.onSuccess {
                postToRenderThread(onSuccess)
            }.onFailure { error ->
                postToRenderThread {
                    onFailure(error)
                }
            }
        }
    }

    fun delete(
        slotId: Int,
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        executor.execute {
            runCatching {
                repository.delete(slotId)
            }.onSuccess {
                postToRenderThread(onSuccess)
            }.onFailure { error ->
                postToRenderThread {
                    onFailure(error)
                }
            }
        }
    }

    fun dispose() {
        executor.shutdown()
    }

    private fun postToRenderThread(action: () -> Unit) {
        Gdx.app.postRunnable(action)
    }
}
