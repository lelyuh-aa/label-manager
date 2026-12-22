package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.domain.models.Label
import com.leliukh.labelmanager.backend.domain.models.RatingType
import com.leliukh.labelmanager.backend.testing.ServicesFixture
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingsServiceTest {

    private val fixture = ServicesFixture()

    @Test
    fun `net worth is the budget plus the roster value`() = runTest {
        val labelId = fixture.register("owner").user.labelId
        val label = fixture.labels.label(labelId)

        val ratings = fixture.ratings.ratings(labelId)

        val own = ratings.ratings.getValue(RatingType.NET_WORTH).own
        assertEquals(label.label.budget + label.value, own?.rating?.value)
        assertEquals(label.label, own?.label)
        assertEquals(1, ratings.labelCount)
    }

    @Test
    fun `a deal shows up once the ratings are an hour old`() = runTest {
        val seller = fixture.register("seller").user.labelId
        val buyer = fixture.register("buyer").user.labelId
        val calculatedAt = fixture.clock.now
        assertEquals(0L, activityOf(seller))
        fixture.clock.advanceBy(1.minutes)
        val artistId = fixture.anyArtistOf(seller)
        val listing = fixture.market.createListing(seller, artistId, 1_000_000)
        fixture.market.purchase(buyer, listing.listing.id)

        fixture.clock.advanceBy(58.minutes)
        assertEquals(0L, activityOf(seller))
        assertEquals(calculatedAt, fixture.ratings.ratings(seller).calculatedAt)

        fixture.clock.advanceBy(1.minutes)
        assertEquals(1L, activityOf(seller))
        assertEquals(1L, activityOf(buyer))
        assertEquals(fixture.clock.now, fixture.ratings.ratings(seller).calculatedAt)
    }

    @Test
    fun `refresh calculates only when the ratings are due`() = runTest {
        fixture.register("owner")
        fixture.ratings.refresh()
        val calculatedAt = fixture.clock.now

        fixture.clock.advanceBy(59.minutes)
        fixture.ratings.refresh()
        assertEquals(calculatedAt, fixture.store.read { ratingsCalculatedAt() })

        fixture.clock.advanceBy(1.minutes)
        fixture.ratings.refresh()
        assertEquals(fixture.clock.now, fixture.store.read { ratingsCalculatedAt() })
    }

    @Test
    fun `a new user finds their label at once`() = runTest {
        val first = fixture.register("first").user.labelId
        fixture.ratings.ratings(first)
        fixture.clock.advanceBy(1.minutes)
        val second = fixture.register("second").user.labelId

        val ratings = fixture.ratings.ratings(second)

        assertEquals(2, ratings.labelCount)
        assertTrue(ratings.ratings.values.all { it.own?.label?.id == second })
        assertTrue(ratings.ratings.values.all { it.own?.rating?.positionChange == null })
    }

    @Test
    fun `a guest gets the top without an own label`() = runTest {
        fixture.register("owner")

        val ratings = fixture.ratings.ratings(callerLabelId = null)

        assertEquals(RatingType.entries.toSet(), ratings.ratings.keys)
        assertEquals(1, ratings.ratings.getValue(RatingType.OVERALL).top.size)
        assertTrue(ratings.ratings.values.all { it.own == null })
    }

    @Test
    fun `an idle label is not in the top of activity but keeps its own place`() = runTest {
        val idle = fixture.register("idle").user.labelId
        val seller = fixture.register("seller").user.labelId
        val buyer = fixture.register("buyer").user.labelId
        val artistId = fixture.anyArtistOf(seller)
        val listing = fixture.market.createListing(seller, artistId, 1_000_000)
        fixture.market.purchase(buyer, listing.listing.id)

        val activity = fixture.ratings.ratings(idle).ratings.getValue(RatingType.ACTIVITY)

        assertEquals(setOf(seller, buyer), activity.top.map { it.label.id }.toSet())
        assertEquals(3, activity.own?.rating?.position)
    }

    @Test
    fun `labels sharing the last position are all in the top, ordered by name`() = runTest {
        saveLabels(*(1..9).map { "Leader $it" to 1_000L - it }.toTypedArray())
        saveLabels("vinyl" to 500, "Amber" to 500, "Nova" to 500, "Last" to 1)

        val top = netWorthTop()

        assertEquals(
            (1..9).map { it to "Leader $it" } + listOf(10 to "Amber", 10 to "Nova", 10 to "vinyl"),
            top,
        )
    }

    @Test
    fun `a renamed label moves within its shared position without a new calculation`() = runTest {
        saveLabels("Amber" to 500, "Nova" to 500)
        assertEquals(listOf(1 to "Amber", 1 to "Nova"), netWorthTop())

        fixture.labels.update("Amber", name = "Zenith", countryCode = null)

        assertEquals(listOf(1 to "Nova", 1 to "Zenith"), netWorthTop())
    }

    @Test
    fun `the ratings are calculated before any label exists`() = runTest {
        val ratings = fixture.ratings.ratings(callerLabelId = null)

        assertEquals(0, ratings.labelCount)
        assertTrue(ratings.ratings.getValue(RatingType.OVERALL).top.isEmpty())
        assertNull(ratings.ratings.getValue(RatingType.OVERALL).own)
    }

    private suspend fun activityOf(labelId: String): Long? =
        fixture.ratings.ratings(labelId).ratings.getValue(RatingType.ACTIVITY).own?.rating?.value

    private suspend fun netWorthTop(): List<Pair<Int, String>> =
        fixture.ratings.ratings(callerLabelId = null).ratings.getValue(RatingType.NET_WORTH).top.map {
            it.rating.position to it.label.name
        }

    /** Saves rival labels without artists; the name is also the id, the number is the budget. */
    private suspend fun saveLabels(vararg labels: Pair<String, Long>) {
        fixture.store.write {
            labels.forEach { (name, budget) -> saveLabel(Label(name, name, "DE", budget, null)) }
        }
    }
}
