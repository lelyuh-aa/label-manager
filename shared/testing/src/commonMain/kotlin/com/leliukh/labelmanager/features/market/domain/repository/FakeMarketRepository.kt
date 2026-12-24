package com.leliukh.labelmanager.features.market.domain.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.testing.asPagingSourceFactory
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.market.domain.models.Listing
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import com.leliukh.labelmanager.features.label.domain.repository.unchangedPrice
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * [MarketRepository] with preset answers that remembers what it was asked.
 */
public class FakeMarketRepository : MarketRepository {

    /** Listings every filter returns. */
    public var listings: List<Listing> = listOf(testListing())

    public var createResult: ApiResult<Unit> = ApiResult.Success(Unit)
    public var withdrawResult: ApiResult<Unit> = ApiResult.Success(Unit)

    /** Answer to every [changePrice]; null answers with [testListing] at the new price. */
    public var changePriceResult: ApiResult<Listing>? = null

    /** Listing ids and prices passed to [changePrice]. */
    public val priceChanges: MutableList<Pair<String, Long>> = mutableListOf()

    /** Filters passed to [countListings]. */
    public val counted: MutableList<ListingFilter> = mutableListOf()

    /** Artist ids and prices passed to [createListing]. */
    public val created: MutableList<Pair<String, Long>> = mutableListOf()

    // A real Pager rather than PagingData.from: static data never settles once cached.
    override fun listings(filter: ListingFilter, myLabelId: String?): Flow<PagingData<Listing>> =
        Pager(PagingConfig(pageSize = 20)) { listings.asPagingSourceFactory().invoke() }.flow

    override suspend fun countListings(filter: ListingFilter): ApiResult<Int> {
        counted += filter
        return ApiResult.Success(listings.size)
    }

    override suspend fun createListing(artistId: String, askingPrice: Long): ApiResult<Unit> {
        created += artistId to askingPrice
        return createResult
    }

    override suspend fun changePrice(
        listingId: String,
        askingPrice: Long,
        myLabelId: String?,
    ): ApiResult<Listing> {
        priceChanges += listingId to askingPrice
        return changePriceResult ?: ApiResult.Success(testListing(listingId, askingPrice))
    }

    override suspend fun withdrawListing(listingId: String): ApiResult<Unit> = withdrawResult
}

/** Moment of listing of [testListing]. */
public val testListedAt: Instant = Instant.parse("2026-10-25T11:48:00Z")

/**
 * @param id listing id
 * @param askingPrice price a buyer pays
 */
public fun testListing(id: String = "listing-1", askingPrice: Long = 1_450_000): Listing = Listing(
    id = id,
    artist = testArtist(id = "artist-9", firstName = "Chidi", lastName = "Okafor"),
    seller = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG"),
    askingPrice = askingPrice,
    listedAt = testListedAt,
    priceChanges = unchangedPrice(askingPrice, testListedAt),
    isMine = false,
    isFavorite = false,
)
