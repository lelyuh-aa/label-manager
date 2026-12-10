package com.leliukh.labelmanager.features.favorites.data.api

import com.leliukh.labelmanager.contract.dto.common.PageDto
import com.leliukh.labelmanager.contract.dto.favorite.FavoriteDto
import com.leliukh.labelmanager.contract.routes.ApiQuery
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.core.network.data.apiRequest
import com.leliukh.labelmanager.core.network.domain.ApiResult
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The `favorites` endpoints of the API. Adding and removing are idempotent, so a retry after a
 * lost response is safe.
 *
 * @param client the shared API client
 */
@Singleton
class FavoritesApi @Inject constructor(
    private val client: HttpClient,
) {

    /**
     * @param cursor cursor of the page; null for the newest one
     * @param limit page size
     */
    suspend fun getFavorites(cursor: String?, limit: Int): ApiResult<PageDto<FavoriteDto>> =
        apiRequest {
            client.get(ApiRoutes.FAVORITES) {
                parameter(ApiQuery.CURSOR, cursor)
                parameter(ApiQuery.LIMIT, limit)
            }
        }

    /** @param artistId another label's artist */
    suspend fun add(artistId: String): ApiResult<Unit> =
        apiRequest { client.put(ApiRoutes.favorite(artistId)) }

    /** @param artistId any artist */
    suspend fun remove(artistId: String): ApiResult<Unit> =
        apiRequest { client.delete(ApiRoutes.favorite(artistId)) }
}
