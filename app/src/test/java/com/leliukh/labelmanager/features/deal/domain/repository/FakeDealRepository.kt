package com.leliukh.labelmanager.features.deal.domain.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.artist.domain.repository.testDeal
import com.leliukh.labelmanager.features.deal.domain.models.Purchase
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import kotlinx.coroutines.CompletableDeferred

/**
 * [DealRepository] with a preset answer that remembers what it was asked.
 */
class FakeDealRepository : DealRepository {

    var purchaseResult: ApiResult<Purchase> = ApiResult.Success(testPurchase())

    /** When set, [purchase] waits for it, so a test can act while a purchase is in flight. */
    var purchaseGate: CompletableDeferred<Unit>? = null

    /** Listing ids passed to [purchase]. */
    val purchased = mutableListOf<String>()

    override suspend fun purchase(listingId: String): ApiResult<Purchase> {
        purchased += listingId
        purchaseGate?.await()
        return purchaseResult
    }
}

/** Chidi Okafor bought for $1.45M, value $1.18M → $1.6166M. */
fun testPurchase() = Purchase(
    deal = testDeal().copy(
        price = 1_450_000,
        valueBefore = 1_180_000,
        valueAfter = 1_350_000,
    ),
    artist = testArtist(
        id = "artist-9",
        firstName = "Chidi",
        lastName = "Okafor",
        marketValue = 1_350_000,
    ),
    budget = 2_032_150,
)
