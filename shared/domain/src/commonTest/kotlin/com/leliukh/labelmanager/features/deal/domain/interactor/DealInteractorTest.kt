package com.leliukh.labelmanager.features.deal.domain.interactor

import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.deal.domain.repository.FakeDealRepository
import com.leliukh.labelmanager.features.deal.domain.repository.testPurchase
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DealInteractorTest {

    private val deals = FakeDealRepository()
    private val labels = FakeLabelRepository()
    private val favorites = FakeFavoritesRepository()
    private val interactor = DealInteractor(
        dealRepository = deals,
        labelRepository = labels,
        activityInteractor = activityInteractor(labels),
        favoritesInteractor = favoritesInteractor(repository = favorites),
    )

    @Test
    fun `a purchase refreshes the cached roster`() = runTest {
        interactor.purchase("listing-1", expectedPrice = 1_450_000)

        assertEquals(1, labels.refreshes)
    }

    @Test
    fun `a bought artist leaves the favorites`() = runTest {
        interactor.purchase("listing-1", expectedPrice = 1_450_000)

        assertEquals(listOf("forget ${testPurchase().artist.id}"), favorites.calls)
    }

    @Test
    fun `a failed purchase leaves the cache and the favorites alone`() = runTest {
        deals.purchaseResult = ApiResult.Failure(ApiError.Network)

        interactor.purchase("listing-1", expectedPrice = 1_450_000)

        assertEquals(0, labels.refreshes)
        assertTrue(favorites.calls.isEmpty())
    }
}
