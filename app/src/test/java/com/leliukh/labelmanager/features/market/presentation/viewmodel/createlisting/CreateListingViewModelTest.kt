package com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting

import androidx.lifecycle.SavedStateHandle
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.market.domain.repository.FakeMarketRepository
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.models.CachedLabel
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import com.leliukh.labelmanager.features.label.domain.repository.testLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant
import com.leliukh.labelmanager.features.label.domain.repository.testArtistListing

@OptIn(ExperimentalCoroutinesApi::class)
class CreateListingViewModelTest {

    private val sessions = FakeSessionRepository(testSession())
    private val market = FakeMarketRepository()
    private val labels = FakeLabelRepository().apply {
        val artists = listOf(
            testArtist(id = "p1", marketValue = 1_380_000),
            testArtist(
                id = "p2",
                listing = testArtistListing("l1", 1_600_000, Instant.parse("2026-10-25T10:00:00Z")),
            ),
        )
        cache.value = mapOf("label-1" to CachedLabel(testLabel(artists), now))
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
    fun `the price starts at the market value with markups offered`() {
        val state = viewModel("p1").viewState.value

        assertEquals(1_380_000L, state.price)
        assertEquals(
            listOf(1_380_000L, 1_518_000L, 1_725_000L, 2_070_000L),
            state.quickPrices.map { it.price },
        )
    }

    @Test
    fun `typed text keeps only the digits`() {
        val viewModel = viewModel("p1")

        viewModel.handleUiAction(CreateListingViewAction.PriceTyped("$1,9a00,000"))

        assertEquals(1_900_000L, viewModel.viewState.value.price)
        assertEquals(520_000L, viewModel.viewState.value.difference)
    }

    @Test
    fun `a zero price cannot be listed`() {
        val viewModel = viewModel("p1")

        viewModel.handleUiAction(CreateListingViewAction.PriceTyped("0"))

        assertFalse(viewModel.viewState.value.isPriceValid)
    }

    @Test
    fun `listing sends the price and closes the flow`() = runTest {
        val viewModel = viewModel("p1")
        viewModel.handleUiAction(CreateListingViewAction.QuickPriceChosen(1_725_000))

        viewModel.handleUiAction(CreateListingViewAction.Submit)

        assertEquals(listOf("p1" to 1_725_000L), market.created)
        assertEquals(CreateListingViewEvent.Close(isSaved = true), viewModel.uiEventsFlow.first())
    }

    @Test
    fun `an artist already for sale closes the screen`() = runTest {
        val viewModel = viewModel("p2")

        assertEquals(CreateListingViewEvent.Close(isSaved = false), viewModel.uiEventsFlow.first())
    }

    @Test
    fun `changing the price starts at the asking price, which cannot be saved again`() {
        val state = viewModel("p2", listingId = "l1").viewState.value

        assertTrue(state.isChangingPrice)
        assertEquals(1_600_000L, state.price)
        assertTrue(state.isPriceValid)
        assertFalse(state.canSubmit)
    }

    @Test
    fun `a new price is sent for the listing and closes the screen`() = runTest {
        val viewModel = viewModel("p2", listingId = "l1")
        viewModel.handleUiAction(CreateListingViewAction.PriceTyped("1450000"))

        viewModel.handleUiAction(CreateListingViewAction.Submit)

        assertEquals(listOf("l1" to 1_450_000L), market.priceChanges)
        assertTrue(market.created.isEmpty())
        assertEquals(CreateListingViewEvent.Close(isSaved = true), viewModel.uiEventsFlow.first())
    }

    @Test
    fun `the same price is not sent`() {
        val viewModel = viewModel("p2", listingId = "l1")

        viewModel.handleUiAction(CreateListingViewAction.Submit)

        assertTrue(market.priceChanges.isEmpty())
    }

    @Test
    fun `a change too soon after the last one explains it and keeps the screen`() {
        market.changePriceResult = failure(ErrorCodeDto.PRICE_CHANGE_TOO_SOON)
        val viewModel = viewModel("p2", listingId = "l1")
        viewModel.handleUiAction(CreateListingViewAction.PriceTyped("1450000"))

        viewModel.handleUiAction(CreateListingViewAction.Submit)

        val state = viewModel.viewState.value
        assertEquals(R.string.change_price_too_soon, state.errorRes)
        assertFalse(state.isSubmitting)
    }

    @Test
    fun `a listing sold meanwhile is explained`() {
        market.changePriceResult = failure(ErrorCodeDto.LISTING_NOT_AVAILABLE)
        val viewModel = viewModel("p2", listingId = "l1")
        viewModel.handleUiAction(CreateListingViewAction.PriceTyped("1450000"))

        viewModel.handleUiAction(CreateListingViewAction.Submit)

        assertEquals(R.string.change_price_gone, viewModel.viewState.value.errorRes)
    }

    @Test
    fun `another listing than the artist's open one closes the screen`() = runTest {
        val viewModel = viewModel("p2", listingId = "l-old")

        assertEquals(CreateListingViewEvent.Close(isSaved = false), viewModel.uiEventsFlow.first())
    }

    @Test
    fun `an artist not for sale has no price to change`() = runTest {
        val viewModel = viewModel("p1", listingId = "l1")

        assertEquals(CreateListingViewEvent.Close(isSaved = false), viewModel.uiEventsFlow.first())
    }

    private fun failure(code: ErrorCodeDto) =
        ApiResult.Failure(ApiError.Server(code, code.name, 409))

    private fun viewModel(artistId: String, listingId: String? = null) = CreateListingViewModel(
        artistId = artistId,
        listingId = listingId,
        marketInteractor = MarketInteractor(sessions, market, labels, activityInteractor(labels)),
        labelInteractor = LabelInteractor(sessions, labels),
        savedStateHandle = SavedStateHandle(),
    )
}
