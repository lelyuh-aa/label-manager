package com.leliukh.labelmanager.features.activity.domain.interactor

import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.activity.domain.repository.FakeActivityRepository
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ActivityInteractorTest {

    private val activity = FakeActivityRepository()
    private val labels = FakeLabelRepository()
    private val interactor = ActivityInteractor(activity, labels)

    @Test
    fun `reading back to a moment loads as many pages as it takes and no more`() = runTest {
        val newest = Instant.parse("2026-10-26T10:00:00Z")
        activity.events = List(170) { testEvent("e$it", at = (newest - it.minutes).toString()) }

        val events = (interactor.eventsSince(newest - 60.minutes) as ApiResult.Success).data

        assertEquals(List(61) { "e$it" }, events.map { it.id })
        assertEquals(listOf(null, "50"), activity.cursors)
        assertEquals(170, interactor.unreadCount.value)
    }

    @Test
    fun `a page that fails fails the whole reading`() = runTest {
        activity.events = List(60) { testEvent("e$it") }
        activity.failingPage = 1

        val result = interactor.eventsSince(Instant.parse("2026-10-26T09:00:00Z"))

        assertTrue(result is ApiResult.Failure)
    }

    @Test
    fun `more unread events refresh the roster and mark all read clears the badge`() = runTest {
        activity.events = listOf(testEvent("e1"), testEvent("e2"))

        interactor.check()
        assertEquals(2, interactor.unreadCount.value)
        assertEquals(1, labels.refreshes)

        interactor.markAllRead()
        assertEquals(0, interactor.unreadCount.value)
    }

    @Test
    fun `an event is marked read once, and unread again when the server was not told`() = runTest {
        activity.events = listOf(testEvent("e1"), testEvent("e2"))
        interactor.check()

        interactor.markRead("e1")
        interactor.markRead("e1")
        assertEquals(1, interactor.unreadCount.value)
        assertEquals(setOf("e1"), interactor.readIds.value)

        activity.markReadFailure = ApiResult.Failure(ApiError.Network)
        interactor.markRead("e2")
        assertEquals(1, interactor.unreadCount.value)
        assertEquals(setOf("e1"), interactor.readIds.value)
    }
}
