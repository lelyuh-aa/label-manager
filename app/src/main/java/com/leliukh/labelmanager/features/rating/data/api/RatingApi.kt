package com.leliukh.labelmanager.features.rating.data.api

import com.leliukh.labelmanager.contract.dto.rating.RatingsDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.core.network.data.apiRequest
import com.leliukh.labelmanager.core.network.domain.ApiResult
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The `ratings` endpoint of the API.
 *
 * @param client the shared API client
 */
@Singleton
class RatingApi @Inject constructor(
    private val client: HttpClient,
) {

    /** Loads every rating, with the caller's own places when signed in. */
    suspend fun getRatings(): ApiResult<RatingsDto> = apiRequest { client.get(ApiRoutes.RATINGS) }
}
