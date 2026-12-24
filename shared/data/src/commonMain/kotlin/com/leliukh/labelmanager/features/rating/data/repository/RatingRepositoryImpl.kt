package com.leliukh.labelmanager.features.rating.data.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.domain.map
import com.leliukh.labelmanager.features.rating.data.api.RatingApi
import com.leliukh.labelmanager.features.rating.data.models.toDomain
import com.leliukh.labelmanager.features.rating.domain.models.Ratings
import com.leliukh.labelmanager.features.rating.domain.repository.RatingRepository

/**
 * [RatingRepository] over the API.
 *
 * @param api the ratings endpoint
 */
internal class RatingRepositoryImpl(
    private val api: RatingApi,
) : RatingRepository {

    override suspend fun getRatings(): ApiResult<Ratings> = api.getRatings().map { it.toDomain() }
}
