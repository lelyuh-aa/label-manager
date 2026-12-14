package com.leliukh.labelmanager.features.market.domain.interactor

import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import com.leliukh.labelmanager.features.market.domain.repository.FakeMarketRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MarketInteractorTest {

    private val market = FakeMarketRepository()
    private val labels = FakeLabelRepository()
    private val interactor = MarketInteractor(
        sessionRepository = FakeSessionRepository(testSession()),
        marketRepository = market,
        labelRepository = labels,
        activityInteractor = activityInteractor(labels),
    )

    @Test
    fun `a new listing and a withdrawal refresh the cached roster`() = runTest {
        interactor.createListing("artist-1", 1_500_000)
        interactor.withdrawListing("listing-1")

        assertEquals(2, labels.refreshes)
    }

    @Test
    fun `a price change returns the new price and refreshes the cached roster`() = runTest {
        val listing = interactor.changePrice("listing-1", 1_300_000)

        assertEquals(listOf("listing-1" to 1_300_000L), market.priceChanges)
        assertEquals(1_300_000L, (listing as ApiResult.Success).data.askingPrice)
        assertEquals(1, labels.refreshes)
    }

    @Test
    fun `a refused price change leaves the cache alone`() = runTest {
        market.changePriceResult = ApiResult.Failure(
            ApiError.Server(ErrorCodeDto.PRICE_CHANGE_TOO_SOON, "Too soon", 409),
        )

        interactor.changePrice("listing-1", 1_300_000)

        assertEquals(0, labels.refreshes)
    }
}
