package com.leliukh.labelmanager.features.activity.data.signal

import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.data.api.LiveActivityConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class LiveActivitySignalsTest {

    private val sessions = FakeSessionRepository(testSession())
    private val isAppOpen = MutableStateFlow(true)
    private val connection = FakeConnection()
    private var signals = 0

    @Test
    fun `it is connected only while the app is open and the user signed in`() = runTest {
        isAppOpen.value = false
        listen()
        assertEquals(0, connection.attempts)

        isAppOpen.value = true
        runCurrent()
        assertEquals(1, connection.open)
        assertEquals(1, signals)

        isAppOpen.value = false
        runCurrent()
        assertEquals(0, connection.open)

        isAppOpen.value = true
        runCurrent()
        assertEquals("reopening the app looks for missed events", 2, signals)

        sessions.clear()
        runCurrent()
        assertEquals(0, connection.open)
        assertEquals(2, connection.attempts)
    }

    @Test
    fun `a refreshed token keeps the connection`() = runTest {
        listen()

        sessions.save(testSession("new-access", "new-refresh"))
        runCurrent()

        assertEquals(1, connection.attempts)
        assertEquals(1, connection.open)
    }

    @Test
    fun `a broken or ended connection is opened again and looks for missed events`() = runTest {
        val endings = listOf(
            { throw IOException("reset") },
            { throw CancellationException("the socket was closed") },
            {},
        )
        connection.endings += endings
        listen()

        advanceTimeBy(10.seconds)

        assertEquals(endings.size + 1, connection.attempts)
        assertEquals(endings.size + 1, signals)
        assertEquals(1, connection.open)
    }

    @Test
    fun `pauses grow while the server is away, and it is found within half a minute`() = runTest {
        connection.isReachable = false
        listen()

        advanceTimeBy(5.minutes)
        assertTrue("${connection.attempts} attempts", connection.attempts in 10..30)
        assertEquals(0, signals)

        connection.isReachable = true
        advanceTimeBy(31.seconds)
        assertEquals(1, signals)
    }

    private fun TestScope.listen() {
        backgroundScope.launch {
            LiveActivitySignals(connection, sessions, isAppOpen).newEvents().collect { signals++ }
        }
        runCurrent()
    }

    /** Sends one message per connection, then ends it as told or keeps it open. */
    private class FakeConnection : LiveActivityConnection {

        val endings = ArrayDeque<() -> Unit>()
        var isReachable = true
        var attempts = 0
        var open = 0

        override suspend fun listen(onNewActivity: suspend () -> Unit) {
            attempts++
            if (!isReachable) throw IOException("unreachable")
            open++
            try {
                onNewActivity()
                val ending = endings.removeFirstOrNull() ?: awaitCancellation()
                ending()
            } finally {
                open--
            }
        }
    }
}
