package com.leliukh.labelmanager.features.rating.presentation.mapper

import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.rating.domain.models.Rating
import com.leliukh.labelmanager.features.rating.domain.models.RatingEntry
import com.leliukh.labelmanager.features.rating.domain.repository.testRatings
import com.leliukh.labelmanager.features.rating.presentation.models.BestRatingVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingCardVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingVOMapperTest {

    @Test
    fun `the first three labels take the podium and the rest the list`() {
        val rating = ratingsWithTop(1, 2, 3, 4, 5).toRatingVO(RatingTab.Overall, false)

        assertEquals(listOf(1, 2, 3), rating.podium.map { it.position })
        assertEquals(listOf(4, 5), rating.list.map { it.position })
    }

    @Test
    fun `labels sharing first place continue in the list with the same position`() {
        val rating = ratingsWithTop(1, 1, 1, 1, 5).toRatingVO(RatingTab.Overall, false)

        assertEquals(listOf(1, 1, 1), rating.podium.map { it.position })
        assertEquals(listOf(1, 5), rating.list.map { it.position })
    }

    @Test
    fun `the own row is below only when the label is outside the top`() {
        val outside = ratingsWithTop(1, 2, 3, 4).toRatingVO(RatingTab.Overall, false)
        val inList = ratingsWithTop(1, 2, 3, 4, own = 4).toRatingVO(RatingTab.Overall, false)
        val onPodium = ratingsWithTop(1, 2, 3, 4, own = 2).toRatingVO(RatingTab.Overall, false)

        assertEquals(14, outside.ownBelow?.position)
        assertNull(inList.ownBelow)
        assertEquals(listOf(true), inList.list.map { it.isMine })
        assertNull(onPodium.ownBelow)
        assertEquals(listOf(false, true, false), onPodium.podium.map { it.isMine })
    }

    @Test
    fun `a hidden budget masks only the own net worth`() {
        val ratings = testRatings()

        val masked = RatingTab.entries.filter { tab ->
            ratings.toRatingVO(tab, isBudgetHidden = true).ownBelow!!.isMasked
        }

        assertEquals(listOf(RatingTab.NetWorth), masked)
        assertFalse(ratings.toRatingVO(RatingTab.NetWorth, true).podium.single().isMasked)
        assertFalse(ratings.toRatingVO(RatingTab.NetWorth, false).ownBelow!!.isMasked)
    }

    @Test
    fun `without own deals only profit and activity say so`() {
        val ratings = testRatings(ownDeals = 0)

        val idle = RatingTab.entries.filter { ratings.toRatingVO(it, false).ownBelow!!.isIdle }

        assertEquals(listOf(RatingTab.TradingProfit, RatingTab.Activity), idle)
    }

    @Test
    fun `a rating nobody is in is empty and has no own row`() {
        val ratings = testRatings(ownDeals = 0)
        val empty = ratings.copy(activity = ratings.activity.copy(top = emptyList()))

        val rating = empty.toRatingVO(RatingTab.Activity, false)

        assertTrue(rating.isEmpty)
        assertNull(rating.ownBelow)
    }

    @Test
    fun `the card shows the overall place and the best other rating`() {
        val ratings = testRatings()
        val own = ratings.activity.own!!.copy(position = 4)

        val card = ratings.copy(activity = ratings.activity.copy(own = own)).toRatingCardVO()

        val best = BestRatingVO(RatingTab.Activity, position = 4)
        assertEquals(RatingCardVO(14, labelCount = 25, positionChange = -1, best = best), card)
    }

    @Test
    fun `the card has no best rating without deals and is missing when signed out`() {
        assertNull(testRatings(ownDeals = 0).toRatingCardVO()!!.best)
        assertNull(testRatings(ownDeals = null).toRatingCardVO())
    }

    /**
     * @param positions positions of the overall top
     * @param own position in it that the user's label takes; null leaves the label in place 14
     */
    private fun ratingsWithTop(vararg positions: Int, own: Int? = null) = testRatings().let {
        val top = positions.mapIndexed { index, position ->
            RatingEntry(
                position = position,
                label = LabelSummary(id = "top-$index", name = "Label $index", countryCode = "FR"),
                value = 100L - position,
                positionChange = 0,
                isMine = position == own,
            )
        }
        it.copy(overall = Rating(top, own = top.find { entry -> entry.isMine } ?: it.overall.own))
    }
}
