package com.leliukh.labelmanager.features.deal.data.api

import com.leliukh.labelmanager.contract.dto.market.PurchaseResultDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.core.network.data.apiRequest
import com.leliukh.labelmanager.core.network.domain.ApiResult
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The deal endpoints of the API: buying a listing.
 *
 * @param client the shared API client
 */
@Singleton
class DealApi @Inject constructor(
    private val client: HttpClient,
) {

    /**
     * @param listingId id of another label's listing
     */
    suspend fun purchase(listingId: String): ApiResult<PurchaseResultDto> = apiRequest {
        client.post(ApiRoutes.LISTING_PURCHASE.replace("{${ApiRoutes.LISTING_ID}}", listingId))
    }
}
