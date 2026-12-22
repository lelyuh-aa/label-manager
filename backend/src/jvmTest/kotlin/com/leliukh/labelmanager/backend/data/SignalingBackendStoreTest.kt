package com.leliukh.labelmanager.backend.data

import com.leliukh.labelmanager.backend.data.memory.InMemoryBackendStore
import com.leliukh.labelmanager.backend.domain.models.ActivityEvent
import com.leliukh.labelmanager.backend.domain.models.ActivityType
import com.leliukh.labelmanager.backend.domain.models.Genre
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignalingBackendStoreTest {

    private val store = SignalingBackendStore(InMemoryBackendStore(snapshotFile = null))

    @Test
    fun `one transaction sends one signal with every label that got an event`() = runTest {
        val signals = collectSignals()

        store.write {
            saveActivity(event("e1", "label-1"))
            saveActivity(event("e2", "label-1"))
            saveActivity(event("e3", "label-2"))
        }

        assertEquals(listOf(setOf("label-1", "label-2")), signals)
    }

    @Test
    fun `the events can be read when the signal arrives`() = runTest {
        val seen = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            store.newActivity.collect { labelIds ->
                seen += store.read { activityOfLabel(labelIds.single()) }.map { it.id }
            }
        }

        store.write { saveActivity(event("e1", "label-1")) }

        assertEquals(listOf("e1"), seen)
    }

    @Test
    fun `nothing is sent for other changes or a rolled back transaction`() = runTest {
        store.write { saveActivity(event("e1", "label-1")) }
        val signals = collectSignals()

        store.write { markActivityRead("label-1") }
        runCatching {
            store.write {
                saveActivity(event("e2", "label-1"))
                error("rejected")
            }
        }

        assertTrue(signals.isEmpty())
    }

    private fun TestScope.collectSignals(): List<Set<String>> {
        val signals = mutableListOf<Set<String>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            store.newActivity.collect { signals += it }
        }
        return signals
    }

    private fun event(id: String, labelId: String) =
        ActivityEvent(
            id = id,
            labelId = labelId,
            type = ActivityType.FAVORITE_LISTED,
            occurredAt = Instant.parse("2026-10-25T10:00:00Z"),
            artistId = "artist-1",
            artistFirstName = "Jonas",
            artistLastName = "Vermeulen",
            artistGenre = Genre.POP,
        )
}
