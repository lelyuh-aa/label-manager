package com.leliukh.labelmanager.features.deal.domain.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.deal.domain.models.ListingPrice
import com.leliukh.labelmanager.features.deal.domain.models.Purchase

/**
 * Deals the user makes with other labels.
 */
public interface DealRepository {

    /**
     * @param listingId another label's listing
     * @return its asking price now
     */
    public suspend fun listingPrice(listingId: String): ApiResult<ListingPrice>

    /**
     * Buys another label's artist for the asking price. Fails with `PRICE_CHANGED` when the
     * seller changed the price after the buyer saw [expectedPrice].
     *
     * @param listingId the listing
     * @param expectedPrice the asking price the buyer agreed to
     */
    public suspend fun purchase(listingId: String, expectedPrice: Long): ApiResult<Purchase>
}
