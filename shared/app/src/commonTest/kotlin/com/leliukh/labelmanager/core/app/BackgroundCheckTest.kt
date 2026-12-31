package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import com.leliukh.labelmanager.features.favorites.domain.repository.incompleteSync
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundCheckTest {

    private val fixture = InteractorsFixture()
    private val results = mutableListOf<Boolean>()
    private val failures = mutableListOf<String?>()

    @Test
    fun `waiting favorites are sent before new events are announced`() = runTest {
        signInWithNewSale()
        var callsBeforeAnnouncing = emptyList<String>()
        fixture.notifier.onNotify = { callsBeforeAnnouncing = fixture.favorites.calls.toList() }

        start()

        assertEquals(listOf("sync"), callsBeforeAnnouncing)
        assertEquals(listOf("e1"), fixture.notifier.announced)
        assertEquals(1, fixture.notifier.unreadCount)
        assertEquals(listOf(true), results)
    }

    @Test
    fun `signed out there is nothing to do`() = runTest {
        start()

        assertTrue(fixture.favorites.calls.isEmpty())
        assertTrue(fixture.activity.cursors.isEmpty())
        assertEquals(listOf(true), results)
    }

    @Test
    fun `events are announced although the favorites could not be sent`() = runTest {
        signInWithNewSale()
        fixture.favorites.syncResult = incompleteSync

        start()

        assertEquals(listOf("e1"), fixture.notifier.announced)
        assertEquals(listOf(false), results)
    }

    @Test
    fun `a feed that cannot be read makes the check incomplete`() = runTest {
        signInWithNewSale()
        fixture.activity.failingPage = 0

        start()

        assertEquals(listOf("sync"), fixture.favorites.calls)
        assertEquals(listOf(false), results)
    }

    @Test
    fun `an unexpected exception is reported and does not end the app`() = runTest {
        signInWithNewSale()
        fixture.notifier.onNotify = { error("bug") }

        start()

        assertEquals(listOf<String?>("bug"), failures)
        assertEquals(listOf(false), results)
    }

    @Test
    fun `a stopped check is finished at once and announces the events next time`() = runTest {
        signInWithNewSale()
        fixture.notifier.onNotify = { awaitCancellation() }
        val running = start()
        assertTrue(results.isEmpty())

        running.stop()
        runCurrent()
        assertEquals(listOf(false), results)
        assertTrue(failures.isEmpty())

        fixture.notifier.onNotify = {}
        start()
        assertEquals(listOf("e1"), fixture.notifier.announced)
        assertEquals(listOf(false, true), results)
    }

    @Test
    fun `stopping a finished check changes nothing`() = runTest {
        start().stop()
        runCurrent()

        assertEquals(listOf(true), results)
    }

    private suspend fun signInWithNewSale() {
        val session = testSession()
        fixture.sessions.save(session)
        fixture.alerts.checkpoints[session.labelId] = AlertCheckpoint(AlertCheckpoint.NOTHING_SEEN, recentIds = emptySet())
        fixture.activity.events = listOf(testEvent("e1"))
    }

    private fun TestScope.start(): RunningCheck {
        val check = BackgroundCheck(
            fixture.sessions,
            fixture.favoritesInteractor,
            fixture.alertsInteractor,
            backgroundScope,
        )
        return check.start(onFailure = { failures += it.message }, onFinished = { results += it })
            .also { runCurrent() }
    }
}
