package com.leliukh.labelmanager.features.deal.domain.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.artist.domain.repository.testDeal
import com.leliukh.labelmanager.features.deal.domain.models.ListingPrice
import com.leliukh.labelmanager.features.deal.domain.models.Purchase
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import com.leliukh.labelmanager.features.label.domain.repository.unchangedPrice
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred

/**
 * [DealRepository] with a preset answer that remembers what it was asked.
 */
public class FakeDealRepository : DealRepository {

    public var purchaseResult: ApiResult<Purchase> = ApiResult.Success(testPurchase())

    /** When set, [purchase] waits for it, so a test can act while a purchase is in flight. */
    public var purchaseGate: CompletableDeferred<Unit>? = null

    /** Answers to [listingPrice], one per call; the last one repeats. */
    public var listingPrices: List<ApiResult<ListingPrice>> =
        listOf(ApiResult.Success(testListingPrice(askingPrice = 1_600_000)))

    /** When set, [listingPrice] waits for it, so a test can act while the reload is in flight. */
    public var listingPriceGate: CompletableDeferred<Unit>? = null

    /** Listing ids and expected prices passed to [purchase]. */
    public val purchased: MutableList<Pair<String, Long>> = mutableListOf()

    /** Listing ids passed to [listingPrice]. */
    public val reloaded: MutableList<String> = mutableListOf()

    override suspend fun listingPrice(listingId: String): ApiResult<ListingPrice> {
        reloaded += listingId
        listingPriceGate?.await()
        return listingPrices[minOf(reloaded.size, listingPrices.size) - 1]
    }

    override suspend fun purchase(listingId: String, expectedPrice: Long): ApiResult<Purchase> {
        purchased += listingId to expectedPrice
        purchaseGate?.await()
        return purchaseResult
    }
}

/** Chidi Okafor bought for $1.45M, value $1.18M → $1.6166M. */
public fun testPurchase(): Purchase = Purchase(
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

/**
 * `listing-1` as the market has it after one price change.
 *
 * @param askingPrice the price now
 */
public fun testListingPrice(askingPrice: Long): ListingPrice = ListingPrice(
    listingId = "listing-1",
    askingPrice = askingPrice,
    priceChanges = unchangedPrice(1_450_000, Instant.parse("2026-10-25T11:48:00Z")).copy(
        count = 1,
        lastChangedAt = Instant.parse("2026-10-25T12:30:00Z"),
    ),
)
