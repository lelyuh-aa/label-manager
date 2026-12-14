package com.leliukh.labelmanager.features.deal.data.api

import com.leliukh.labelmanager.contract.dto.market.ListingDto
import com.leliukh.labelmanager.contract.dto.market.PurchaseRequestDto
import com.leliukh.labelmanager.contract.dto.market.PurchaseResultDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.core.network.data.apiRequest
import com.leliukh.labelmanager.core.network.domain.ApiResult
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The deal endpoints of the API: a listing as a buyer sees it, and buying it.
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
    suspend fun listing(listingId: String): ApiResult<ListingDto> =
        apiRequest { client.get(ApiRoutes.listing(listingId)) }

    /**
     * @param listingId id of another label's listing
     * @param expectedPrice the asking price the buyer agreed to
     */
    suspend fun purchase(listingId: String, expectedPrice: Long): ApiResult<PurchaseResultDto> =
        apiRequest {
            client.post(ApiRoutes.listingPurchase(listingId)) {
                setBody(PurchaseRequestDto(expectedPrice))
            }
        }
}
