package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppSubscriptionsTest {

    private val fixture = InteractorsFixture()

    @Test
    fun `nothing runs before start`() = runTest {
        subscriptions()

        runCurrent()

        assertTrue(fixture.favorites.calls.isEmpty())
        assertEquals(0, fixture.signalListeners)
    }

    @Test
    fun `favorites follow the session`() = runTest {
        subscriptions().start()

        runCurrent()

        assertEquals(listOf("clear"), fixture.favorites.calls)
    }

    @Test
    fun `alerts follow the session`() = runTest {
        fixture.alerts.checkpoints["label-1"] = AlertCheckpoint(AlertCheckpoint.NOTHING_SEEN, recentIds = emptySet())

        subscriptions().start()
        runCurrent()

        assertTrue(fixture.alerts.checkpoints.isEmpty())
    }

    @Test
    fun `new events are listened to`() = runTest {
        subscriptions().start()

        runCurrent()

        assertEquals(1, fixture.signalListeners)
    }

    @Test
    fun `announcements and the number on the icon follow what is read`() = runTest {
        fixture.sessions.save(testSession())
        fixture.activity.events = listOf(testEvent("e1"), testEvent("e2"))
        fixture.notifier.shown += listOf("e1", "e2")
        subscriptions().start()
        runCurrent()
        assertEquals(2, fixture.notifier.unreadCount)

        fixture.activityInteractor.markRead("e1")
        runCurrent()

        assertEquals(setOf("e2"), fixture.notifier.shown)
        assertEquals(1, fixture.notifier.unreadCount)
    }

    private fun TestScope.subscriptions(): AppSubscriptions =
        AppSubscriptions(fixture.favoritesInteractor, fixture.alertsInteractor, backgroundScope)
}
