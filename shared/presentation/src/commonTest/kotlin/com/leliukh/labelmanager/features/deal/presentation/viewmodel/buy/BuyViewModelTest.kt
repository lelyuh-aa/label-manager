package com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy

import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.presentation.RequestError
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.deal.domain.interactor.DealInteractor
import com.leliukh.labelmanager.features.deal.domain.repository.FakeDealRepository
import com.leliukh.labelmanager.features.deal.domain.repository.testListingPrice
import com.leliukh.labelmanager.features.deal.domain.repository.testPurchase
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.models.CachedLabel
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import com.leliukh.labelmanager.features.label.domain.repository.testLabel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class BuyViewModelTest {

    private val cachedAt = Instant.parse("2026-10-25T12:00:00Z")
    private val sessions = FakeSessionRepository(testSession())
    private val deals = FakeDealRepository()
    private val labels = FakeLabelRepository().apply {
        cache.value = mapOf("label-1" to CachedLabel(testLabel(), cachedAt))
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
    fun `the offer is shown against the cached budget`() {
        val state = viewModel().viewState.value

        assertEquals("listing-1", state.offer.listingId)
        assertEquals(3_000_000L, state.budget)
        assertEquals(3_000_000L - 1_450_000L, state.budgetAfter)
        assertTrue(state.canAfford)
    }

    @Test
    fun `without a cached label the budget is unknown and nothing can be bought`() = runTest {
        labels.cache.value = emptyMap()
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertNull(viewModel.viewState.value.budget)
        assertFalse(viewModel.viewState.value.canAfford)
        assertTrue(deals.purchased.isEmpty())
    }

    @Test
    fun `an offer over the budget says by how much and cannot be bought`() = runTest {
        val viewModel = viewModel(offer(askingPrice = 9_000_000))

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertEquals(3_000_000L - 9_000_000L, viewModel.viewState.value.budgetAfter)
        assertTrue(deals.purchased.isEmpty())
    }

    @Test
    fun `a confirmed purchase is sent with the price the user saw`() = runTest {
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        val event = viewModel.uiEventsFlow.first() as BuyViewEvent.DealDone
        assertEquals(1_350_000L, event.deal.valueAfter)
        assertEquals(listOf("listing-1" to 1_450_000L), deals.purchased)
    }

    @Test
    fun `a listing sold to someone else explains it and tells the screen underneath`() = runTest {
        deals.purchaseResult = ApiResult.Failure(
            ApiError.Server(ErrorCodeDto.LISTING_NOT_AVAILABLE, "Sold", 409),
        )
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertEquals(BuyViewEvent.ListingChanged, viewModel.uiEventsFlow.first())
        assertEquals(BuyError.ListingGone, viewModel.viewState.value.error)
        assertFalse(viewModel.viewState.value.isBuying)
    }

    @Test
    fun `any other failure keeps the sheet open with the error and can be retried`() = runTest {
        deals.purchaseResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        assertEquals(BuyError.Request(RequestError.Network), viewModel.viewState.value.error)

        deals.purchaseResult = ApiResult.Success(testPurchase())
        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertTrue(viewModel.uiEventsFlow.first() is BuyViewEvent.DealDone)
        assertNull(viewModel.viewState.value.error)
        assertEquals(2, deals.purchased.size)
    }

    @Test
    fun `a second confirm while buying does not buy twice`() = runTest {
        val gate = CompletableDeferred<Unit>()
        deals.purchaseGate = gate
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        assertTrue(viewModel.viewState.value.isBuying)
        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        gate.complete(Unit)

        assertTrue(viewModel.uiEventsFlow.first() is BuyViewEvent.DealDone)
        assertEquals(listOf("listing-1" to 1_450_000L), deals.purchased)
    }

    @Test
    fun `a changed price is loaded again and shown next to the old one`() = runTest {
        deals.purchaseResult = priceChanged()
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertEquals(BuyViewEvent.ListingChanged, viewModel.uiEventsFlow.first())
        val state = viewModel.viewState.value
        assertEquals(1_600_000L, state.offer.askingPrice)
        assertEquals(1_450_000L, state.previousPrice)
        assertEquals(3_000_000L - 1_600_000L, state.budgetAfter)
        assertEquals(10, state.offer.priceHistory?.percent)
        assertEquals(1, state.offer.priceHistory?.changeCount)
        assertFalse(state.isBuying)
        assertNull(state.error)
        assertEquals(listOf("listing-1"), deals.reloaded)
    }

    @Test
    fun `confirming again buys for the new price`() = runTest {
        deals.purchaseResult = priceChanged()
        val viewModel = viewModel()
        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        viewModel.uiEventsFlow.first()
        deals.purchaseResult = ApiResult.Success(testPurchase())

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertTrue(viewModel.uiEventsFlow.first() is BuyViewEvent.DealDone)
        assertEquals(
            listOf("listing-1" to 1_450_000L, "listing-1" to 1_600_000L),
            deals.purchased,
        )
    }

    @Test
    fun `a price that changes again shows the change from the last price the user saw`() =
        runTest {
            deals.purchaseResult = priceChanged()
            deals.listingPrices = listOf(
                ApiResult.Success(testListingPrice(askingPrice = 1_600_000)),
                ApiResult.Success(testListingPrice(askingPrice = 1_700_000)),
            )
            val viewModel = viewModel()

            viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
            viewModel.uiEventsFlow.first()
            viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
            viewModel.uiEventsFlow.first()

            assertEquals(1_700_000L, viewModel.viewState.value.offer.askingPrice)
            assertEquals(1_600_000L, viewModel.viewState.value.previousPrice)
            assertEquals(
                listOf("listing-1" to 1_450_000L, "listing-1" to 1_600_000L),
                deals.purchased,
            )
        }

    @Test
    fun `a new price over the budget cannot be bought`() = runTest {
        deals.purchaseResult = priceChanged()
        deals.listingPrices = listOf(ApiResult.Success(testListingPrice(askingPrice = 3_200_000)))
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertFalse(viewModel.viewState.value.canAfford)
        assertEquals(-200_000L, viewModel.viewState.value.budgetAfter)
        assertEquals(1, deals.purchased.size)
    }

    @Test
    fun `a price changed back to the one the user saw shows no change`() = runTest {
        deals.purchaseResult = priceChanged()
        deals.listingPrices = listOf(ApiResult.Success(testListingPrice(askingPrice = 1_450_000)))
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertNull(viewModel.viewState.value.previousPrice)
        assertFalse(viewModel.viewState.value.isBuying)
    }

    @Test
    fun `a failed reload keeps the old price and explains the failure`() = runTest {
        deals.purchaseResult = priceChanged()
        deals.listingPrices = listOf(ApiResult.Failure(ApiError.Network))
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        val state = viewModel.viewState.value
        assertEquals(1_450_000L, state.offer.askingPrice)
        assertNull(state.previousPrice)
        assertEquals(BuyError.Request(RequestError.Network), state.error)
        assertFalse(state.isBuying)
    }

    @Test
    fun `a listing gone by the reload is reported as sold`() = runTest {
        deals.purchaseResult = priceChanged()
        deals.listingPrices = listOf(
            ApiResult.Failure(ApiError.Server(ErrorCodeDto.NOT_FOUND, "No listing", 404)),
        )
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertEquals(BuyViewEvent.ListingChanged, viewModel.uiEventsFlow.first())
        assertEquals(BuyError.ListingGone, viewModel.viewState.value.error)
    }

    @Test
    fun `a second confirm while the price reloads does not buy`() = runTest {
        val gate = CompletableDeferred<Unit>()
        deals.purchaseResult = priceChanged()
        deals.listingPriceGate = gate
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        assertEquals(1, deals.reloaded.size)
        assertTrue(viewModel.viewState.value.isBuying)
        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        gate.complete(Unit)
        viewModel.uiEventsFlow.first()

        assertEquals(1, deals.purchased.size)
        assertEquals(1, deals.reloaded.size)
    }

    private fun priceChanged() = ApiResult.Failure(
        ApiError.Server(ErrorCodeDto.PRICE_CHANGED, "Price changed", 409),
    )

    private fun viewModel(offer: BuyOfferVO = offer()) = BuyViewModel(
        offer = offer,
        dealInteractor = DealInteractor(
            dealRepository = deals,
            labelRepository = labels,
            activityInteractor = activityInteractor(labels),
            favoritesInteractor = favoritesInteractor(sessions, FakeFavoritesRepository()),
        ),
        labelInteractor = LabelInteractor(sessions, labels),
    )

    private fun offer(askingPrice: Long = 1_450_000) = BuyOfferVO(
        listingId = "listing-1",
        fullName = "Chidi Okafor",
        initials = "CO",
        genre = Genre.Rock,
        countryCode = "NG",
        age = 26,
        sellerName = "Lagos Sound",
        askingPrice = askingPrice,
        priceHistory = null,
    )
}
