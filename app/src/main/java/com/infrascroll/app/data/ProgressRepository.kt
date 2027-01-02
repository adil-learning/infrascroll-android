package com.infrascroll.app.data

import android.content.Context
import com.infrascroll.app.model.UserProgress
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The single owner of saved progress. Changes run one at a time, so none can be lost. */
class ProgressRepository(
    private val store: ProgressStore,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val mutex = Mutex()
    private var cached: UserProgress? = null

    suspend fun load(): UserProgress = withContext(dispatcher) {
        mutex.withLock { loadLocked() }
    }

    /** NonCancellable lets a save finish even if the screen closes meanwhile. */
    suspend fun update(change: (UserProgress) -> UserProgress): UserProgress =
        withContext(NonCancellable + dispatcher) {
            mutex.withLock {
                val updated = change(loadLocked())
                store.write(updated)
                cached = updated
                updated
            }
        }

    private fun loadLocked(): UserProgress = cached ?: store.read().also { cached = it }

    companion object {
        @Volatile
        private var instance: ProgressRepository? = null

        /** The screens and the reminder must share one instance. */
        fun get(context: Context): ProgressRepository = instance ?: synchronized(this) {
            instance ?: ProgressRepository(
                ProgressStore(File(context.applicationContext.filesDir, "progress.json"))
            ).also { instance = it }
        }
    }
}
