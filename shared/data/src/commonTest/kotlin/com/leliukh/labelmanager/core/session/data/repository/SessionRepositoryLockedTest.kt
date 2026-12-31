package com.leliukh.labelmanager.core.session.data.repository

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.IOException
import com.leliukh.labelmanager.core.session.data.storage.FakeSecureItem
import com.leliukh.labelmanager.core.session.data.storage.SecureSessionStorage
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** The session on a device that was not unlocked yet since its restart. */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionRepositoryLockedTest {

    private val item = FakeSecureItem()

    @Test
    fun `the session arrives after the first unlock`() = runTest {
        repository().save(testSession())
        item.isLocked = true
        val current = async { repository().current() }

        advanceTimeBy(10.seconds)
        assertFalse(current.isCompleted)
        item.isLocked = false

        assertEquals(testSession(), current.await())
    }

    @Test
    fun `many readers share one attempt per second`() = runTest {
        repository().save(testSession())
        item.isLocked = true
        val repository = repository()
        val readsBefore = item.readCount
        val readers = List(4) { async { repository.session.first() } }

        advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(11, item.readCount - readsBefore)
        item.isLocked = false

        assertTrue(readers.awaitAll().all { it == testSession() })
        assertEquals(12, item.readCount - readsBefore)
    }

    @Test
    fun `a reader that gives up does not stop the others`() = runTest {
        repository().save(testSession())
        item.isLocked = true
        val repository = repository()
        val impatient = async { withTimeoutOrNull(3.seconds) { repository.current() } }
        val patient = async { repository.current() }

        assertNull(impatient.await())
        item.isLocked = false

        assertEquals(testSession(), patient.await())
    }

    @Test
    fun `another failure is reported at once`() = runTest {
        item.isFailing = true

        assertFailsWith<IOException> { repository().current() }

        assertEquals(0, testScheduler.currentTime)
    }

    private fun TestScope.repository() = SessionRepositoryImpl(
        DataStoreFactory.create(storage = SecureSessionStorage(item), scope = backgroundScope),
    )
}
