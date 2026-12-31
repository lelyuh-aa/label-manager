package com.leliukh.labelmanager.features.activity.domain.interactor

import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.core.settings.domain.repository.FakeSettingsRepository
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.domain.repository.FakeActivityRepository
import com.leliukh.labelmanager.features.activity.domain.repository.FakeAlertNotifier
import com.leliukh.labelmanager.features.activity.domain.repository.FakeAlertRepository
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.failedRefresh
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class AlertsInteractorTest {

    private val sessions = FakeSessionRepository(testSession())
    private val settings = FakeSettingsRepository()
    private val activity = FakeActivityRepository()
    private val favorites = FakeFavoritesRepository()
    private val alerts = FakeAlertRepository()
    private val signals = MutableSharedFlow<Unit>()
    private val notifier = FakeAlertNotifier()
    private val announced = notifier.announced
    private val activityInteractor = ActivityInteractor(activity, FakeLabelRepository())
    private val interactor = AlertsInteractor(
        sessionRepository = sessions,
        settingsRepository = settings,
        activityInteractor = activityInteractor,
        favoritesInteractor = favoritesInteractor(sessions, favorites),
        alertRepository = alerts,
        signals = { signals },
        notifier = notifier,
    )

    @Test
    fun `the first check stays quiet about what is already in the feed`() = runTest {
        happens(testEvent("e1"), testEvent("e2", ActivityType.FavoriteListed))

        interactor.announceNew()
        interactor.announceNew()

        assertTrue(announced.isEmpty())
    }

    @Test
    fun `the first event ever is announced`() = runTest {
        interactor.announceNew()

        happens(testEvent("e1", ActivityType.FavoriteListed))
        interactor.announceNew()

        assertEquals(listOf("e1"), announced)
    }

    @Test
    fun `sales and every favorite event are announced once and oldest first`() = runTest {
        interactor.announceNew()

        happens(
            testEvent("sold", ActivityType.ArtistSold, at = "2026-10-26T10:01:00Z"),
            testEvent("own-1", ActivityType.ArtistListed, at = "2026-10-26T10:02:00Z"),
            testEvent("own-2", ActivityType.ArtistBought, at = "2026-10-26T10:03:00Z"),
            testEvent("f-listed", ActivityType.FavoriteListed, at = "2026-10-26T10:04:00Z"),
            testEvent("f-sold", ActivityType.FavoriteSold, at = "2026-10-26T10:05:00Z"),
            testEvent("f-unlisted", ActivityType.FavoriteUnlisted, at = "2026-10-26T10:06:00Z"),
            testEvent("own-3", ActivityType.ArtistRepriced, at = "2026-10-26T10:07:00Z"),
            testEvent("f-repriced", ActivityType.FavoriteRepriced, at = "2026-10-26T10:08:00Z"),
        )
        interactor.announceNew()
        interactor.announceNew()

        assertEquals(
            listOf("sold", "f-listed", "f-sold", "f-unlisted", "f-repriced"),
            announced,
        )
    }

    @Test
    fun `nothing is lost in a batch of several pages`() = runTest {
        interactor.announceNew()
        val start = Instant.parse("2026-10-26T10:00:00Z")
        val batch = Array(130) {
            testEvent("e$it", ActivityType.FavoriteListed, at = (start + it.seconds).toString())
        }

        happens(*batch)
        interactor.announceNew()

        assertEquals(List(130) { "e$it" }, announced)
    }

    @Test
    fun `an interrupted reading announces nothing and the next check everything`() = runTest {
        interactor.announceNew()
        happens(*Array(60) { testEvent("e$it", ActivityType.FavoriteListed) })

        activity.failingPage = 1
        assertTrue(interactor.announceNew() is ApiResult.Failure)
        assertTrue(announced.isEmpty())

        activity.failingPage = null
        interactor.announceNew()
        assertEquals(60, announced.toSet().size)
        assertEquals(60, announced.size)
    }

    @Test
    fun `an event that reaches the feed late with the same or an earlier time is announced`() =
        runTest {
            interactor.announceNew()
            happens(testEvent("e1", ActivityType.FavoriteListed, at = "2026-10-26T10:00:30Z"))
            interactor.announceNew()

            activity.events += listOf(
                testEvent("same", ActivityType.FavoriteListed, at = "2026-10-26T10:00:30Z"),
                testEvent("late", ActivityType.FavoriteListed, at = "2026-10-26T10:00:10Z"),
            )
            interactor.announceNew()

            assertEquals(listOf("e1", "late", "same"), announced)
        }

    @Test
    fun `turning sale alerts off keeps favorite alerts and drops the sales for good`() = runTest {
        interactor.announceNew()
        settings.setSaleAlertsEnabled(false)

        happens(
            testEvent("sold", ActivityType.ArtistSold, at = "2026-10-26T10:01:00Z"),
            testEvent("f-listed", ActivityType.FavoriteListed, at = "2026-10-26T10:02:00Z"),
        )
        interactor.announceNew()
        settings.setSaleAlertsEnabled(true)
        interactor.announceNew()

        assertEquals(listOf("f-listed"), announced)
    }

    @Test
    fun `turning favorite alerts off keeps sale alerts and drops the favorites for good`() =
        runTest {
            interactor.announceNew()
            settings.setFavoriteAlertsEnabled(false)

            happens(
                testEvent("f-listed", ActivityType.FavoriteListed, at = "2026-10-26T10:01:00Z"),
                testEvent("sold", ActivityType.ArtistSold, at = "2026-10-26T10:02:00Z"),
            )
            interactor.announceNew()
            settings.setFavoriteAlertsEnabled(true)
            interactor.announceNew()

            assertEquals(listOf("sold"), announced)
        }

    @Test
    fun `events read in the app are not announced`() = runTest {
        interactor.announceNew()

        happens(testEvent("e1", ActivityType.FavoriteListed, isRead = true))
        interactor.announceNew()

        assertTrue(announced.isEmpty())
    }

    @Test
    fun `favorites are reloaded for news about them only and a failure does not stop it`() =
        runTest {
            interactor.announceNew()
            happens(testEvent("sold", ActivityType.ArtistSold, at = "2026-10-26T10:01:00Z"))
            interactor.announceNew()
            assertTrue(favorites.calls.isEmpty())

            favorites.refreshResult = failedRefresh
            happens(testEvent("f1", ActivityType.FavoriteListed, at = "2026-10-26T10:02:00Z"))
            interactor.announceNew()

            assertEquals(listOf("sync", "refresh"), favorites.calls)
            assertEquals(listOf("sold", "f1"), announced)
        }

    @Test
    fun `an artist whose star was removed on the device is not announced`() = runTest {
        interactor.announceNew()
        favorites.states.value = mapOf("artist-e1" to false, "artist-e2" to true)

        happens(
            testEvent("e1", ActivityType.FavoriteListed),
            testEvent("e2", ActivityType.FavoriteListed),
        )
        interactor.announceNew()

        assertEquals(listOf("e2"), announced)
    }

    @Test
    fun `nothing is read while signed out`() = runTest {
        sessions.clear()

        assertTrue(interactor.announceNew() is ApiResult.Success)

        assertTrue(activity.cursors.isEmpty())
    }

    @Test
    fun `signing in sets the starting point or a little later when offline and signing out forgets it`() =
        runTest {
            activity.failingPage = 0
            happens(testEvent("e1", ActivityType.FavoriteListed))
            val job = launch { interactor.followSession() }
            runCurrent()
            assertTrue(alerts.checkpoints.isEmpty())

            activity.failingPage = null
            advanceTimeBy(31.seconds)
            assertEquals(setOf("label-1"), alerts.checkpoints.keys)
            assertTrue(announced.isEmpty())

            sessions.clear()
            runCurrent()
            assertTrue(alerts.checkpoints.isEmpty())
            job.cancel()
        }

    @Test
    fun `a signal announces new events at once and offline as soon as the feed is back`() =
        runTest {
            interactor.announceNew()
            val job = launch { interactor.followSignals() }
            runCurrent()

            happens(testEvent("e1", ActivityType.FavoriteListed, at = "2026-10-26T10:01:00Z"))
            signals.emit(Unit)
            runCurrent()
            assertEquals(listOf("e1"), announced)

            activity.failingPage = 0
            happens(testEvent("e2", ActivityType.FavoriteSold, at = "2026-10-26T10:02:00Z"))
            signals.emit(Unit)
            runCurrent()
            assertEquals(listOf("e1"), announced)

            activity.failingPage = null
            advanceTimeBy(31.seconds)
            assertEquals(listOf("e1", "e2"), announced)
            job.cancel()
        }

    @Test
    fun `reading an event takes back its announcement and reading all takes back the rest`() = runTest {
        announceThreeFavorites()
        val job = launch { interactor.followReads() }
        runCurrent()

        activityInteractor.markRead("e2")
        runCurrent()
        assertEquals(setOf("e1", "e3"), notifier.shown)

        activityInteractor.markAllRead()
        runCurrent()
        assertTrue(notifier.shown.isEmpty())
        job.cancel()
    }

    @Test
    fun `an announcement stays when the server was not told that the event was read`() = runTest {
        announceThreeFavorites()
        val job = launch { interactor.followReads() }
        runCurrent()
        activity.markReadFailure = ApiResult.Failure(ApiError.Network)

        activityInteractor.markRead("e2")
        runCurrent()

        assertEquals(setOf("e1", "e2", "e3"), notifier.shown)
        job.cancel()
    }

    @Test
    fun `opening an event that was read before keeps the announcements of others`() = runTest {
        interactor.announceNew()
        happens(testEvent("old", isRead = true), testEvent("new", ActivityType.FavoriteListed))
        interactor.announceNew()
        val job = launch { interactor.followReads() }
        runCurrent()

        activityInteractor.markRead("old")
        runCurrent()

        assertEquals(setOf("new"), notifier.shown)
        job.cancel()
    }

    @Test
    fun `the number on the icon is left alone until it is known and follows the unread events`() = runTest {
        notifier.unreadCount = 5
        happens(testEvent("e1"), testEvent("e2"))
        val job = launch { interactor.followUnreadCount() }
        runCurrent()
        assertEquals(5, notifier.unreadCount)

        activityInteractor.check()
        runCurrent()
        assertEquals(2, notifier.unreadCount)

        activityInteractor.markAllRead()
        runCurrent()
        assertEquals(0, notifier.unreadCount)
        job.cancel()
    }

    @Test
    fun `a check has set the number on the icon when it returns`() = runTest {
        announceThreeFavorites()

        assertEquals(3, notifier.unreadCount)
    }

    @Test
    fun `signing out removes the announcements and the number`() = runTest {
        announceThreeFavorites()
        val jobs = listOf(launch { interactor.followSession() }, launch { interactor.followUnreadCount() })
        runCurrent()

        sessions.clear()
        runCurrent()

        assertTrue(notifier.shown.isEmpty())
        assertEquals(0, notifier.unreadCount)
        assertEquals(0, activityInteractor.unreadCount.value)

        notifier.unreadCount = null
        sessions.save(testSession())
        activity.failingPage = 0
        runCurrent()
        assertEquals(null, notifier.unreadCount)
        jobs.forEach { it.cancel() }
    }

    private suspend fun announceThreeFavorites() {
        interactor.announceNew()
        happens(*Array(3) { testEvent("e${it + 1}", ActivityType.FavoriteListed) })
        interactor.announceNew()
    }

    /** Adds events to the top of the feed, given oldest first. */
    private fun happens(vararg events: ActivityEvent) {
        activity.events = events.reversed() + activity.events
    }
}
