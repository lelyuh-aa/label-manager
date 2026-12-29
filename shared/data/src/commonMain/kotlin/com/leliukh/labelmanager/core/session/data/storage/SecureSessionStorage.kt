package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.InterProcessCoordinator
import androidx.datastore.core.ReadScope
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import com.leliukh.labelmanager.core.session.data.models.SessionFileNO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * A DataStore [Storage] that keeps the session file as JSON in one [SecureItem], for a platform
 * whose secure storage holds small items rather than encrypted files: the Keychain on iOS.
 *
 * With it the session repository works on the same `DataStore<SessionFileNO>` on every platform.
 * An empty item reads as signed out. Content that is not a session file throws
 * [CorruptionException], which the store's corruption handler replaces with an empty session.
 *
 * @param item where the session is kept
 */
internal class SecureSessionStorage(private val item: SecureItem) : Storage<SessionFileNO> {

    override fun createConnection(): StorageConnection<SessionFileNO> = Connection(item)

    /**
     * Reads and writes the item. Writes take turns, and a read while a write runs reports that it
     * did not get the lock, as DataStore's file storages do.
     */
    private class Connection(private val item: SecureItem) : StorageConnection<SessionFileNO> {

        private val transactionMutex = Mutex()

        override val coordinator: InterProcessCoordinator = SingleProcessCoordinator()

        override suspend fun <R> readScope(
            block: suspend ReadScope<SessionFileNO>.(locked: Boolean) -> R,
        ): R {
            val isLocked = transactionMutex.tryLock()
            try {
                return Scope(item).block(isLocked)
            } finally {
                if (isLocked) transactionMutex.unlock()
            }
        }

        override suspend fun writeScope(block: suspend WriteScope<SessionFileNO>.() -> Unit) {
            transactionMutex.withLock { Scope(item).block() }
        }

        override fun close() = Unit
    }

    private class Scope(private val item: SecureItem) : WriteScope<SessionFileNO> {

        override suspend fun readData(): SessionFileNO {
            val text = item.read()?.decodeToString()
            if (text.isNullOrEmpty()) return SessionFileNO()
            return try {
                json.decodeFromString(SessionFileNO.serializer(), text)
            } catch (error: SerializationException) {
                throw CorruptionException("Unreadable session", error)
            }
        }

        override suspend fun writeData(value: SessionFileNO) {
            item.write(json.encodeToString(SessionFileNO.serializer(), value).encodeToByteArray())
        }

        override fun close() = Unit
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
