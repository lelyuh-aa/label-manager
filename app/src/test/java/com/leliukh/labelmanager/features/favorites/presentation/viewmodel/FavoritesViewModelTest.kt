package com.leliukh.labelmanager.features.favorites.presentation.viewmodel

import androidx.paging.testing.asSnapshot
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.favorites.domain.repository.testAddedAt
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteItemVO
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.models.ArtistListing
import com.leliukh.labelmanager.features.label.domain.models.CachedLabel
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import com.leliukh.labelmanager.features.label.domain.repository.testLabel
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.market.domain.repository.FakeMarketRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    private val sessions = FakeSessionRepository(testSession())
    private val labels = FakeLabelRepository().apply {
        cache.value = mapOf("label-1" to CachedLabel(testLabel(), testAddedAt))
    }
    private val favorites = FakeFavoritesRepository()
    private val lagos = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG")
    private val listing = ArtistListing(id = "listing-1", askingPrice = 900_000, listedAt = testAddedAt)
    private val viewModel by lazy {
        val favoritesInteractor = favoritesInteractor(sessions, favorites)
        FavoritesViewModel(
            favoritesInteractor = favoritesInteractor,
            marketInteractor = MarketInteractor(
                sessions,
                FakeMarketRepository(),
                labels,
                activityInteractor(labels),
                favoritesInteractor,
            ),
            labelInteractor = LabelInteractor(sessions, labels),
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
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
        viewModel.items.asSnapshot()

        viewModel.handleUiAction(FavoritesViewAction.FavoriteRemoved("a2"))

        assertEquals(listOf("set a2 false", "sync"), favorites.calls)
    }

    @Test
    fun `coming on screen and pulling down fetch the server's list`() = runTest {
        viewModel.handleUiAction(FavoritesViewAction.Shown)
        viewModel.handleUiAction(FavoritesViewAction.Refresh)

        assertEquals(2, favorites.calls.count { it == "refresh" })
        assertEquals(false, viewModel.viewState.value.isRefreshing)
    }

    @Test
    fun `buying a favorite opens the deal-done moment`() = runTest {
        favorites.favoriteList = listOf(
            Favorite(testArtist(id = "a1", listing = listing), lagos, testAddedAt),
        )
        val row = viewModel.items.asSnapshot().filterIsInstance<FavoriteItemVO.OnMarket>().single()

        viewModel.handleUiAction(FavoritesViewAction.BuyClicked(row.listing))
        assertTrue(viewModel.viewState.value.buyConfirm!!.canAfford)

        viewModel.handleUiAction(FavoritesViewAction.ConfirmPurchase)

        assertTrue(viewModel.uiEventsFlow.first() is FavoritesViewEvent.OpenDealDone)
        assertNull(viewModel.viewState.value.buyConfirm)
    }
}
