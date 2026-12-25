package com.leliukh.labelmanager.features.favorites.presentation.viewmodel

import androidx.paging.testing.asSnapshot
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.deal.domain.repository.testPurchase
import com.leliukh.labelmanager.features.deal.presentation.mapper.toDealDone
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.favorites.domain.repository.testAddedAt
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteItemVO
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import com.leliukh.labelmanager.features.label.domain.repository.testArtistListing
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    private val sessions = FakeSessionRepository(testSession())
    private val favorites = FakeFavoritesRepository()
    private val lagos = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG")
    private val listing = testArtistListing("listing-1", 900_000, testAddedAt)
    private val viewModel by lazy {
        val favoritesInteractor = favoritesInteractor(sessions, favorites)
        FavoritesViewModel(favoritesInteractor = favoritesInteractor)
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `favorites are listed in a section for sale and one for the rest`() = runTest {
        favorites.favoriteList = listOf(
            Favorite(testArtist(id = "a1", listing = listing), lagos, testAddedAt),
            Favorite(testArtist(id = "a2"), lagos, testAddedAt),
        )

        val items = viewModel.items.asSnapshot()

        assertEquals(
            listOf("section-true", "a1", "section-false", "a2"),
            items.map { it.key },
        )
    }

    @Test
    fun `turning a star off removes the favorite`() = runTest {
        favorites.favoriteList = listOf(Favorite(testArtist(id = "a2"), lagos, testAddedAt))

        viewModel.handleUiAction(FavoritesViewAction.FavoriteRemoved("a2"))

        assertEquals(listOf("remove a2", "sync"), favorites.calls)
    }

    @Test
    fun `coming on screen and pulling down fetch the server's list`() = runTest {
        viewModel.handleUiAction(FavoritesViewAction.Shown)
        viewModel.handleUiAction(FavoritesViewAction.Refresh)

        assertEquals(2, favorites.calls.count { it == "refresh" })
        assertEquals(false, viewModel.viewState.value.isRefreshing)
    }

    @Test
    fun `buy opens the sheet and a done deal closes it for the deal-done moment`() = runTest {
        favorites.favoriteList = listOf(
            Favorite(testArtist(id = "a1", listing = listing), lagos, testAddedAt),
        )
        val row = viewModel.items.asSnapshot().filterIsInstance<FavoriteItemVO.OnMarket>().single()

        viewModel.handleUiAction(FavoritesViewAction.BuyClicked(row.listing))
        assertEquals("listing-1", viewModel.viewState.value.buyOffer?.listingId)

        viewModel.handleUiAction(FavoritesViewAction.DealDone(testPurchase().toDealDone()))

        assertTrue(viewModel.uiEventsFlow.first() is FavoritesViewEvent.OpenDealDone)
        assertNull(viewModel.viewState.value.buyOffer)
    }

    @Test
    fun `a favorite sold to someone else fetches the server's list`() = runTest {
        viewModel.handleUiAction(FavoritesViewAction.ListingChanged)

        assertEquals(1, favorites.calls.count { it == "refresh" })
    }
}
