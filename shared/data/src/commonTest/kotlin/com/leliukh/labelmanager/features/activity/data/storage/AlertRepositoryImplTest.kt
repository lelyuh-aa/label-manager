package com.leliukh.labelmanager.features.activity.data.storage

import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.leliukh.labelmanager.core.preferences.data.FakePreferencesDataStore
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class AlertRepositoryImplTest {

    private val preferences = FakePreferencesDataStore()
    private val repository = AlertRepositoryImpl(preferences)
    private val reachedAt = Instant.parse("2026-10-26T10:00:00Z")

    @Test
    fun `a checkpoint belongs to one account and is forgotten on clear`() = runTest {
        val checkpoint = AlertCheckpoint(reachedAt, setOf("e1", "e2"))
        assertNull(repository.checkpoint("label-1"))

        repository.save("label-1", checkpoint)
        assertEquals(checkpoint, repository.checkpoint("label-1"))
        assertNull(repository.checkpoint("label-2"))

        repository.clear()
        assertNull(repository.checkpoint("label-1"))
    }

    @Test
    fun `the starting point of an empty feed is kept`() = runTest {
        val checkpoint = AlertCheckpoint(AlertCheckpoint.NOTHING_SEEN, emptySet())

        repository.save("label-1", checkpoint)

        assertEquals(checkpoint, repository.checkpoint("label-1"))
    }

    @Test
    fun `the time stored by a version before favorite alerts is still used`() = runTest {
        val stored = preferencesOf(
            longPreferencesKey("lastAlertedAtMillis") to reachedAt.toEpochMilliseconds(),
        )

        val checkpoint = AlertRepositoryImpl(FakePreferencesDataStore(stored)).checkpoint("label-1")

        assertEquals(AlertCheckpoint(reachedAt, emptySet()), checkpoint)
    }

    @Test
    fun `an unreadable file counts as no checkpoint`() = runTest {
        repository.save("label-1", AlertCheckpoint(reachedAt, emptySet()))
        preferences.isReadFailing = true

        assertNull(repository.checkpoint("label-1"))
    }

    @Test
    fun `a checkpoint that cannot be written is skipped without failing`() = runTest {
        preferences.isWriteFailing = true

        repository.save("label-1", AlertCheckpoint(reachedAt, emptySet()))

        preferences.isWriteFailing = false
        assertNull(repository.checkpoint("label-1"))
    }
}
