package com.leliukh.labelmanager.features.favorites.domain.interactor

import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.domain.models.FavoritesSyncResult
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesSyncScheduler
import com.leliukh.labelmanager.features.favorites.domain.repository.incompleteSync
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class FavoritesInteractorTest {

    private val sessions = FakeSessionRepository(testSession())
    private val repository = FakeFavoritesRepository()
    private val scheduler = FakeFavoritesSyncScheduler()
    private val interactor = FavoritesInteractor(sessions, repository, scheduler)
    private val otherLabel = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG")

    @Test
    fun `a tap is stored and sent at once and the list reloaded after an accepted change`() = runTest {
        repository.syncResult = FavoritesSyncResult(true, sentCount = 1, rejections = emptyList())

        interactor.setFavorite(testArtist(id = "artist-9"), otherLabel, isFavorite = true)

        assertEquals(listOf("set artist-9 true", "sync", "refresh"), repository.calls)
        assertEquals(0, scheduler.scheduled)
    }

    @Test
    fun `a tap that cannot be sent is left to the background job`() = runTest {
        repository.syncResult = incompleteSync

        interactor.setFavorite(testArtist(id = "artist-9"), otherLabel, isFavorite = false)

        assertEquals(listOf("set artist-9 false", "sync"), repository.calls)
        assertEquals(1, scheduler.scheduled)
    }

    @Test
    fun `a favorite kept on the device is removed by its id and sent at once`() = runTest {
        repository.states.value = mapOf("artist-9" to true)

        interactor.removeFavorite("artist-9")

        assertEquals(listOf("remove artist-9", "sync"), repository.calls)
        assertEquals(false, repository.states.value["artist-9"])
    }

    @Test
    fun `removing an artist the device does not keep sends nothing`() = runTest {
        interactor.removeFavorite("artist-9")

        assertEquals(listOf("remove artist-9"), repository.calls)
    }

    @Test
    fun `the user's own artists are ignored`() = runTest {
        val ownLabel = otherLabel.copy(id = testSession().labelId)

        interactor.setFavorite(testArtist(), ownLabel, isFavorite = true)

        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `the flag follows changes on the device and falls back to the server`() = runTest {
        assertTrue(interactor.isFavorite("artist-9", serverValue = true).first())

        repository.states.value = mapOf("artist-9" to false)

        assertFalse(interactor.isFavorite("artist-9", serverValue = true).first())
    }

    @Test
    fun `a refresh sends waiting changes first and keeps a failed send for later`() = runTest {
        repository.syncResult = incompleteSync

        interactor.refresh()

        assertEquals(listOf("sync", "refresh"), repository.calls)
        assertEquals(1, scheduler.scheduled)
    }

    @Test
    fun `a new session loads the favorites and signing out forgets them`() = runTest {
        val job = launch { interactor.followSession() }
        runCurrent()

        sessions.clear()
        runCurrent()

        assertEquals(listOf("sync", "refresh", "clear"), repository.calls)
        assertEquals(1, scheduler.cancelled)
        job.cancel()
    }
}
