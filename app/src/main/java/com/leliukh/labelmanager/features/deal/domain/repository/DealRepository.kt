package com.leliukh.labelmanager.features.deal.domain.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.deal.domain.models.Purchase

/**
 * Deals the user makes with other labels.
 */
interface DealRepository {

    /**
     * Buys another label's artist for the asking price.
     *
     * @param listingId the listing
     */
    suspend fun purchase(listingId: String): ApiResult<Purchase>
}
