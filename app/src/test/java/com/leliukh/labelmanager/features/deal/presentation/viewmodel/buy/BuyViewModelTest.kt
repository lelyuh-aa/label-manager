package com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy

import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.deal.domain.interactor.DealInteractor
import com.leliukh.labelmanager.features.deal.domain.repository.FakeDealRepository
import com.leliukh.labelmanager.features.deal.domain.repository.testPurchase
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.models.CachedLabel
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import com.leliukh.labelmanager.features.label.domain.repository.testLabel
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class BuyViewModelTest {

    private val cachedAt = Instant.parse("2026-10-25T12:00:00Z")
    private val sessions = FakeSessionRepository(testSession())
    private val deals = FakeDealRepository()
    private val labels = FakeLabelRepository().apply {
        cache.value = mapOf("label-1" to CachedLabel(testLabel(), cachedAt))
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
    fun `a confirmed purchase leads to the deal-done moment`() = runTest {
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        val event = viewModel.uiEventsFlow.first() as BuyViewEvent.DealDone
        assertEquals(1_350_000L, event.route.valueAfter)
        assertEquals(listOf("listing-1"), deals.purchased)
    }

    @Test
    fun `a listing sold to someone else explains it and tells the screen underneath`() = runTest {
        deals.purchaseResult = ApiResult.Failure(
            ApiError.Server(ErrorCodeDto.LISTING_NOT_AVAILABLE, "Sold", 409),
        )
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertEquals(BuyViewEvent.ListingGone, viewModel.uiEventsFlow.first())
        assertEquals(R.string.market_buy_gone, viewModel.viewState.value.errorRes)
        assertFalse(viewModel.viewState.value.isBuying)
    }

    @Test
    fun `any other failure keeps the sheet open with the error and can be retried`() = runTest {
        deals.purchaseResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()

        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)
        assertEquals(R.string.common_error_network, viewModel.viewState.value.errorRes)

        deals.purchaseResult = ApiResult.Success(testPurchase())
        viewModel.handleUiAction(BuyViewAction.ConfirmPurchase)

        assertTrue(viewModel.uiEventsFlow.first() is BuyViewEvent.DealDone)
        assertNull(viewModel.viewState.value.errorRes)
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
        assertEquals(listOf("listing-1"), deals.purchased)
    }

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
        flag = "🇳🇬",
        age = 26,
        sellerName = "Lagos Sound",
        askingPrice = askingPrice,
    )
}
