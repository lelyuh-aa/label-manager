package com.leliukh.labelmanager.features.market.presentation.viewmodel.market

import androidx.lifecycle.SavedStateHandle
import androidx.paging.testing.asSnapshot
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.core.settings.domain.repository.FakeSettingsRepository
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.deal.domain.repository.testPurchase
import com.leliukh.labelmanager.features.deal.presentation.mapper.toDealDone
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.models.CachedLabel
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import com.leliukh.labelmanager.features.label.domain.repository.testLabel
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import com.leliukh.labelmanager.features.market.domain.repository.FakeMarketRepository
import com.leliukh.labelmanager.features.market.domain.repository.testListing
import com.leliukh.labelmanager.features.market.presentation.mapper.toBuyOffer
import com.leliukh.labelmanager.features.market.presentation.mapper.toVO
import com.leliukh.labelmanager.features.market.presentation.models.FilterChipVO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class MarketViewModelTest {

    private val sessions = FakeSessionRepository(testSession())
    private val market = FakeMarketRepository()
    private val labels = FakeLabelRepository().apply {
        cache.value = mapOf("label-1" to CachedLabel(testLabel(), now))
    }
    private val favorites = FakeFavoritesRepository()
    private val viewModel by lazy {
        val favoritesInteractor = favoritesInteractor(sessions, favorites)
        MarketViewModel(
            marketInteractor = MarketInteractor(
                sessions,
                market,
                labels,
                activityInteractor(labels),
            ),
            labelInteractor = LabelInteractor(sessions, labels),
            settingsRepository = FakeSettingsRepository(),
            savedStateHandle = SavedStateHandle(),
            favoritesInteractor = favoritesInteractor,
        )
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
    fun `the search and filters are counted once typing settles`() = runTest {
        viewModel.handleUiAction(MarketViewAction.QueryChanged("O"))
        viewModel.handleUiAction(MarketViewAction.QueryChanged("Oka"))
        advanceUntilIdle()

        assertEquals(listOf("Oka"), market.counted.map { it.text })
        assertEquals(1, viewModel.viewState.value.totalCount)
    }

    @Test
    fun `an applied draft shows as chips and a chip removes its filter`() = runTest {
        viewModel.handleUiAction(MarketViewAction.OpenFilters)
        viewModel.handleUiAction(
            MarketViewAction.DraftChanged(
                ListingFilter(maxPrice = 2_000_000, genres = setOf(Genre.Electronic)),
            ),
        )
        viewModel.handleUiAction(MarketViewAction.ApplyDraft)

        val chips = viewModel.viewState.value.chips
        assertEquals(2, chips.size)
        assertNull(viewModel.viewState.value.draft)

        viewModel.handleUiAction(MarketViewAction.ChipRemoved(chips.first()))
        assertEquals(
            listOf<FilterChipVO>(FilterChipVO.GenreChip(Genre.Electronic)),
            viewModel.viewState.value.chips,
        )
    }

    @Test
    fun `buy opens the sheet with the listing`() {
        viewModel.handleUiAction(MarketViewAction.BuyClicked(testListing().toVO()))

        assertEquals(testListing().toVO().toBuyOffer(), viewModel.viewState.value.buyOffer)
    }

    @Test
    fun `a done deal closes the sheet then refreshes the list and opens the deal-done moment`() =
        runTest {
            viewModel.handleUiAction(MarketViewAction.BuyClicked(testListing().toVO()))

            viewModel.handleUiAction(MarketViewAction.DealDone(testPurchase().toDealDone()))

            val events = viewModel.uiEventsFlow.take(2).toList()
            assertEquals(MarketViewEvent.ListingsChanged, events[0])
            assertEquals(1_350_000L, (events[1] as MarketViewEvent.OpenDealDone).deal.valueAfter)
            assertNull(viewModel.viewState.value.buyOffer)
        }

    @Test
    fun `a listing sold to someone else refreshes the list and keeps the sheet`() = runTest {
        viewModel.handleUiAction(MarketViewAction.BuyClicked(testListing().toVO()))

        viewModel.handleUiAction(MarketViewAction.ListingChanged)

        assertEquals(MarketViewEvent.ListingsChanged, viewModel.uiEventsFlow.first())
        assertEquals("listing-1", viewModel.viewState.value.buyOffer?.listingId)
    }

    @Test
    fun `selling instead closes the sheet`() = runTest {
        viewModel.handleUiAction(MarketViewAction.BuyClicked(testListing().toVO()))

        viewModel.handleUiAction(MarketViewAction.SellClicked)

        assertEquals(MarketViewEvent.OpenSellArtist, viewModel.uiEventsFlow.first())
        assertNull(viewModel.viewState.value.buyOffer)
    }

    @Test
    fun `a star tap stores the favorite and the row follows without a reload`() = runTest {
        val row = viewModel.listings.asSnapshot().single()
        assertFalse(row.isFavorite)

        viewModel.handleUiAction(MarketViewAction.FavoriteToggled(row, isFavorite = true))

        assertEquals(listOf("set ${row.artistId} true", "sync"), favorites.calls)
        assertTrue(viewModel.listings.asSnapshot().single().isFavorite)
    }

    @Test
    fun `a star tap on a row of the previous search is still stored`() = runTest {
        val row = viewModel.listings.asSnapshot().single()
        market.listings = emptyList()
        viewModel.handleUiAction(MarketViewAction.QueryChanged("Nobody"))
        advanceUntilIdle()
        assertTrue(viewModel.listings.asSnapshot().isEmpty())

        viewModel.handleUiAction(MarketViewAction.FavoriteToggled(row, isFavorite = true))

        assertEquals(listOf("set ${row.artistId} true", "sync"), favorites.calls)
    }

    @Test
    fun `the favorites count follows the device`() = runTest {
        favorites.states.value = mapOf("a1" to true, "a2" to true, "a3" to false)

        assertEquals(2, viewModel.viewState.value.favoritesCount)
    }

    @Test
    fun `favorites only is a filter chip like the others`() = runTest {
        viewModel.handleUiAction(MarketViewAction.OpenFilters)
        viewModel.handleUiAction(MarketViewAction.DraftChanged(ListingFilter(favoritesOnly = true)))
        viewModel.handleUiAction(MarketViewAction.ApplyDraft)

        assertEquals(listOf<FilterChipVO>(FilterChipVO.FavoritesOnly), viewModel.viewState.value.chips)

        viewModel.handleUiAction(MarketViewAction.ChipRemoved(FilterChipVO.FavoritesOnly))

        assertFalse(viewModel.viewState.value.filter.favoritesOnly)
    }
}
