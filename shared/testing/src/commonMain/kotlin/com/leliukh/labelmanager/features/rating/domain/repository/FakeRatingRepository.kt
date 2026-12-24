package com.leliukh.labelmanager.features.rating.domain.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.rating.domain.models.Rating
import com.leliukh.labelmanager.features.rating.domain.models.RatingEntry
import com.leliukh.labelmanager.features.rating.domain.models.Ratings
import kotlin.time.Instant

/**
 * [RatingRepository] with a preset answer that counts its loads.
 *
 * @param ratings answer to every [getRatings]
 */
public class FakeRatingRepository(
    public var ratings: ApiResult<Ratings> = ApiResult.Success(testRatings()),
) : RatingRepository {

    public var loads: Int = 0
        private set

    override suspend fun getRatings(): ApiResult<Ratings> {
        loads++
        return ratings
    }
}

/**
 * Ratings of 25 labels, all led by Lagos Sound with the user's label in place 14.
 *
 * @param ownDeals deals of the user's label this week; null while signed out
 */
public fun testRatings(ownDeals: Long? = 3): Ratings = Ratings(
    calculatedAt = Instant.parse("2026-10-26T10:00:00Z"),
    labelCount = 25,
    overall = testRating(best = 96, own = ownDeals?.let { 44 }),
    netWorth = testRating(best = 48_200_000, own = ownDeals?.let { 21_500_000 }),
    tradingProfit = testRating(best = 3_400_000, own = ownDeals?.let { 250_000 * it }),
    activity = testRating(best = 12, own = ownDeals),
)

/**
 * @param best value of the leader
 * @param own value of the user's label; null while signed out
 */
public fun testRating(best: Long, own: Long?): Rating = Rating(
    top = listOf(
        RatingEntry(
            position = 1,
            label = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG"),
            value = best,
            positionChange = 2,
            isMine = false,
        ),
    ),
    own = own?.let {
        RatingEntry(
            position = 14,
            label = LabelSummary(id = "label-1", name = "Rhein Valley Records", countryCode = "DE"),
            value = it,
            positionChange = -1,
            isMine = true,
        )
    },
)
