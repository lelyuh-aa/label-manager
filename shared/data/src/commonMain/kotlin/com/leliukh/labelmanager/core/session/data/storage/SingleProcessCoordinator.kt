package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.InterProcessCoordinator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The [InterProcessCoordinator] of a storage only this process uses: a lock and a version number in
 * memory, and no notifications from other processes, as there are none.
 *
 * DataStore has the same class, but its factory function is restricted to the AndroidX libraries.
 */
internal class SingleProcessCoordinator : InterProcessCoordinator {

    private val mutex = Mutex()

    private val version = MutableStateFlow(0)

    override val updateNotifications: Flow<Unit> = emptyFlow()

    override suspend fun <T> lock(block: suspend () -> T): T = mutex.withLock { block() }

    override suspend fun <T> tryLock(block: suspend (Boolean) -> T): T {
        val isLocked = mutex.tryLock()
        try {
            return block(isLocked)
        } finally {
            if (isLocked) mutex.unlock()
        }
    }

    override suspend fun getVersion(): Int = version.value

    override suspend fun incrementAndGetVersion(): Int = version.updateAndGet { it + 1 }
}
