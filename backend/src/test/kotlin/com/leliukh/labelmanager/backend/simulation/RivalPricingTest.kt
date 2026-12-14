package com.leliukh.labelmanager.backend.simulation

import com.leliukh.labelmanager.backend.domain.models.Artist
import com.leliukh.labelmanager.backend.domain.models.Genre
import com.leliukh.labelmanager.backend.domain.models.Listing
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RivalPricingTest {

    private val now = Instant.parse("2026-10-25T12:00:00Z")

    @Test
    fun `a price unchanged for a day is cut by 5 to 10 percent in steps of 5,000`() {
        val prices =
            (0 until SEEDS).map { seed ->
                newPrice(listing(1_000_000, age = 1.days), value = 800_000, seed = seed)
            }

        assertTrue(prices.all { it != null && it in 900_000L..950_000L })
        assertTrue(prices.all { it!! % RivalPricing.PRICE_STEP == 0L })
        assertTrue(prices.toSet().size > 1)
    }

    @Test
    fun `a cut stops at 90 percent of the market value`() {
        val nearFloor = listing(1_000_000, age = 2.days)

        val cut = newPrice(nearFloor, value = 1_080_000)
        val atFloor = newPrice(listing(975_000, age = 2.days), value = 1_080_000)

        assertEquals(975_000L, cut)
        assertNull(atFloor)
    }

    @Test
    fun `nothing is cut before a day on the market or a day after the last change`() {
        val young = listing(1_000_000, age = 1.days - 1.seconds)
        val recentlyCut = listing(950_000, age = 2.days, changedAgo = 1.days - 1.seconds)
        val dueAgain = listing(950_000, age = 2.days, changedAgo = 1.days)

        assertNull(newPrice(young, value = 800_000))
        assertNull(newPrice(recentlyCut, value = 800_000))
        assertTrue(newPrice(dueAgain, value = 800_000)!! < 950_000)
    }

    @Test
    fun `an underpriced listing rises after 3 hours to at least the market value`() {
        val prices =
            (0 until SEEDS).map { seed ->
                newPrice(listing(950_000, age = 3.hours), value = 1_000_000, seed = seed)
            }

        assertTrue(prices.all { it != null && it in 1_000_000L..1_045_000L })
        assertTrue(prices.all { it!! % RivalPricing.PRICE_STEP == 0L })
        assertTrue(prices.any { it!! > 1_000_000L })
    }

    @Test
    fun `a far underpriced listing rises straight to the market value`() {
        assertEquals(1_000_000L, newPrice(listing(700_000, age = 5.hours), value = 1_000_000))
    }

    @Test
    fun `only a young, never changed, underpriced listing rises`() {
        assertNull(newPrice(listing(950_000, age = 3.hours - 1.minutes), value = 1_000_000))
        assertNull(newPrice(listing(1_000_000, age = 5.hours), value = 1_000_000))
        assertNull(
            newPrice(listing(950_000, age = 5.hours, changedAgo = 2.hours), value = 1_000_000)
        )
    }

    @Test
    fun `an underpriced listing a day old is cut, not raised`() {
        val price = newPrice(listing(950_000, age = 1.days), value = 1_000_000)

        assertEquals(900_000L, price)
    }

    @Test
    fun `nothing changes before the cooldown ends`() {
        val locked = listing(1_000_000, age = 2.days).copy(priceChangeableAt = now + 1.seconds)

        assertNull(newPrice(locked, value = 800_000))
    }

    private fun newPrice(listing: Listing, value: Long, seed: Int = 1): Long? =
        RivalPricing.newPrice(listing, artist(value), now, Random(seed))

    private fun listing(price: Long, age: Duration, changedAgo: Duration? = null): Listing {
        val listedAt = now - age
        return Listing(
            id = "listing-1",
            artistId = "artist-1",
            sellerLabelId = "rival-1",
            askingPrice = price,
            listedAt = listedAt,
            initialPrice = if (changedAgo == null) price else price + 50_000,
            priceChangeCount = if (changedAgo == null) 0 else 1,
            priceChangedAt = changedAgo?.let { now - it },
            priceChangeableAt = changedAgo?.let { now - it + 10.minutes } ?: listedAt,
        )
    }

    private fun artist(value: Long) =
        Artist(
            id = "artist-1",
            labelId = "rival-1",
            firstName = "Lukas",
            lastName = "Brenner",
            countryCode = "DE",
            genre = Genre.POP,
            birthDate = LocalDate(2000, 1, 1),
            marketValue = value,
            hits = 2,
        )

    private companion object {
        const val SEEDS = 50
    }
}
