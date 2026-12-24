package com.leliukh.labelmanager.features.market.domain.repository

import androidx.paging.PagingData
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.market.domain.models.Listing
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import kotlinx.coroutines.flow.Flow

/**
 * The market: browsing and selling. Buying is a deal, see `DealRepository`.
 */
public interface MarketRepository {

    /**
     * @param filter which listings to show
     * @param myLabelId id of the signed-in user's label, to mark own listings
     * @return the listings page by page
     */
    public fun listings(filter: ListingFilter, myLabelId: String?): Flow<PagingData<Listing>>

    /**
     * @param filter which listings to count
     * @return how many listings match, across all pages
     */
    public suspend fun countListings(filter: ListingFilter): ApiResult<Int>

    /**
     * Puts one of the user's artists on the market.
     *
     * @param artistId the artist
     * @param askingPrice price a buyer will pay
     */
    public suspend fun createListing(artistId: String, askingPrice: Long): ApiResult<Unit>

    /**
     * Changes the asking price of one of the user's listings. The listing keeps its moment of
     * listing.
     *
     * @param listingId the listing
     * @param askingPrice the new price a buyer will pay
     * @param myLabelId id of the signed-in user's label, to mark the listing as own
     * @return the listing with the new price and its price history
     */
    public suspend fun changePrice(
        listingId: String,
        askingPrice: Long,
        myLabelId: String?,
    ): ApiResult<Listing>

    /**
     * Takes one of the user's artists off the market.
     *
     * @param listingId the listing
     */
    public suspend fun withdrawListing(listingId: String): ApiResult<Unit>
}
