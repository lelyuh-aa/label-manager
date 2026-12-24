package com.leliukh.labelmanager.features.rating.domain.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.rating.domain.models.Ratings

/**
 * The ratings of all labels, read from the server.
 */
public interface RatingRepository {

    /** Loads every rating with the signed-in user's own places. */
    public suspend fun getRatings(): ApiResult<Ratings>
}
