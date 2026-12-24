package com.leliukh.labelmanager.features.deal.data.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.domain.map
import com.leliukh.labelmanager.features.deal.data.api.DealApi
import com.leliukh.labelmanager.features.deal.data.models.toDomain
import com.leliukh.labelmanager.features.deal.data.models.toListingPrice
import com.leliukh.labelmanager.features.deal.domain.models.ListingPrice
import com.leliukh.labelmanager.features.deal.domain.models.Purchase
import com.leliukh.labelmanager.features.deal.domain.repository.DealRepository

/**
 * [DealRepository] over the API.
 *
 * @param api the deal endpoints
 */
internal class DealRepositoryImpl(
    private val api: DealApi,
) : DealRepository {

    override suspend fun listingPrice(listingId: String): ApiResult<ListingPrice> =
        api.listing(listingId).map { it.toListingPrice() }

    override suspend fun purchase(listingId: String, expectedPrice: Long): ApiResult<Purchase> =
        api.purchase(listingId, expectedPrice).map { it.toDomain() }
}
