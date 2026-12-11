package com.leliukh.labelmanager.features.rating.domain.models

import com.leliukh.labelmanager.features.rating.domain.repository.testRating
import com.leliukh.labelmanager.features.rating.domain.repository.testRatings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingsTest {

    @Test
    fun `deals without profit still count as own deals`() {
        val ratings = testRatings(ownDeals = 2)
            .copy(tradingProfit = testRating(best = 3_400_000, own = 0))

        assertTrue(ratings.hasOwnDeals)
    }

    @Test
    fun `an idle label and a signed-out user have no own deals`() {
        assertFalse(testRatings(ownDeals = 0).hasOwnDeals)
        assertFalse(testRatings(ownDeals = null).hasOwnDeals)
    }
}
