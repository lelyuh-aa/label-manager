package com.leliukh.labelmanager.features.activity.data.storage

import android.content.Context
import androidx.core.content.edit
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AlertRepositoryImplTest {

    private val preferences = RuntimeEnvironment.getApplication()
        .getSharedPreferences("alerts-test", Context.MODE_PRIVATE)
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
        preferences.edit { putLong("lastAlertedAtMillis", reachedAt.toEpochMilliseconds()) }

        assertEquals(AlertCheckpoint(reachedAt, emptySet()), repository.checkpoint("label-1"))
    }
}
