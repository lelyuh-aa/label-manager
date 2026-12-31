package com.leliukh.labelmanager.core.session.data.repository

import androidx.datastore.core.DataStore
import com.leliukh.labelmanager.core.session.data.models.SessionFileNO
import com.leliukh.labelmanager.core.session.data.models.toDomain
import com.leliukh.labelmanager.core.session.data.models.toStored
import com.leliukh.labelmanager.core.session.data.storage.SecureItemLockedException
import com.leliukh.labelmanager.core.session.domain.models.AuthSession
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds

private val UNLOCK_CHECK_INTERVAL = 1.seconds

/**
 * [SessionRepository] backed by the platform's secure DataStore.
 *
 * On a device that was not unlocked yet since its restart the session is not known, which is not the
 * same as signed out. So every reader waits for the first unlock, and with it whatever the app does
 * only once it knows the session.
 *
 * @param dataStore the session file: encrypted with Tink AES-256-GCM on Android, an item of the
 *   Keychain on iOS
 */
internal class SessionRepositoryImpl(
    private val dataStore: DataStore<SessionFileNO>,
) : SessionRepository {

    private val unlockMutex = Mutex()

    private var isUnlocked = false

    override val session: Flow<AuthSession?> = flow {
        awaitFirstUnlock()
        emitAll(dataStore.data)
    }
        .map { file -> file.session?.toDomain() }
        .distinctUntilChanged()

    override suspend fun current(): AuthSession? = session.first()

    override suspend fun save(session: AuthSession) {
        dataStore.updateData { SessionFileNO(session = session.toStored()) }
    }

    override suspend fun clear() {
        dataStore.updateData { SessionFileNO() }
    }

    /**
     * Reads the session until the device no longer refuses it, once per [UNLOCK_CHECK_INTERVAL]
     * however many readers wait: one tries, the others wait for it. Any other failure is thrown.
     */
    private suspend fun awaitFirstUnlock() = unlockMutex.withLock {
        while (!isUnlocked) {
            try {
                dataStore.data.first()
                isUnlocked = true
            } catch (_: SecureItemLockedException) {
                delay(UNLOCK_CHECK_INTERVAL)
            }
        }
    }
}
