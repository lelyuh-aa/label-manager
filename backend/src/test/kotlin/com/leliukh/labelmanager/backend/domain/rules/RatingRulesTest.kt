package com.leliukh.labelmanager.backend.domain.rules

import com.leliukh.labelmanager.backend.domain.models.Deal
import com.leliukh.labelmanager.backend.domain.models.LabelRating
import com.leliukh.labelmanager.backend.domain.models.RatingType
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingRulesTest {

    private val now = Instant.parse("2026-10-25T12:00:00Z")

    /**
     * | Label  | Now         | Profit this week | A week ago   | Change |
     * |--------|-------------|------------------|--------------|--------|
     * | Comet  | $16.0M (#1) | +$3.0M           | $13.0M (#3)  | 2 up   |
     * | Aurora | $15.0M (#2) | 0                | $15.0M (#1)  | 1 down |
     * | Bronze | $14.0M (#3) | 0                | $14.0M (#2)  | 1 down |
     * | Delta  | $7.0M (#4)  | -$1.5M           | $8.5M (#4)   | same   |
     */
    @Test
    fun `a position change compares with the net worth before the deals of the last week`() {
        val labels =
            listOf(
                label("aurora", 15_000_000),
                label("bronze", 14_000_000),
                label("comet", 16_000_000),
                label("delta", 7_000_000),
            )
        val sale =
            deal(
                from = "comet",
                to = "delta",
                age = 2.days,
                price = 6_000_000,
                valueBefore = 3_000_000,
                valueAfter = 4_500_000,
            )

        val netWorth = RatingRules.rate(labels, listOf(sale), now).of(RatingType.NET_WORTH)

        assertEquals(1 to 2, netWorth.getValue("comet").placeAndChange())
        assertEquals(2 to -1, netWorth.getValue("aurora").placeAndChange())
        assertEquals(3 to -1, netWorth.getValue("bronze").placeAndChange())
        assertEquals(4 to 0, netWorth.getValue("delta").placeAndChange())
    }

    @Test
    fun `profit and activity count both sides of the deals of the last week only`() {
        val deals =
            listOf(
                deal("a", "b", age = 1.days, price = 1_300, valueBefore = 1_000, valueAfter = 1_500),
                deal("c", "a", age = 6.days, price = 900, valueBefore = 1_000, valueAfter = 1_100),
                deal("b", "a", age = 7.days, price = 1, valueBefore = 1_000, valueAfter = 1_500),
            )

        val ratings = RatingRules.rate(labels("a", "b", "c"), deals, now)

        assertEquals(mapOf("a" to 500L, "b" to 200L, "c" to -100L), ratings.profits())
        assertEquals(mapOf("a" to 2L, "b" to 1L, "c" to 1L), ratings.activity())
    }

    @Test
    fun `an artist sold within 30 days of buying them counts for neither deal of that label`() {
        val deals = resale(heldFor = 30.days - 1.hours)

        val ratings = RatingRules.rate(labels("a", "b", "c"), deals, now)

        assertEquals(0L, ratings.profits().getValue("b"))
        assertEquals(mapOf("a" to 0L, "b" to 0L, "c" to 1L), ratings.activity())
    }

    @Test
    fun `an artist sold after 30 days counts`() {
        val ratings = RatingRules.rate(labels("a", "b", "c"), resale(heldFor = 30.days), now)

        assertEquals(500L, ratings.profits().getValue("b"))
        assertEquals(1L, ratings.activity().getValue("b"))
    }

    @Test
    fun `a quick resale keeps the deals of the other labels`() {
        val deals = resale(heldFor = 2.days)

        val activity = RatingRules.rate(labels("a", "b", "c"), deals, now).activity()

        assertEquals(mapOf("a" to 1L, "b" to 0L, "c" to 1L), activity)
    }

    @Test
    fun `a purchase counts until the artist is sold too early`() {
        val purchase = resale(heldFor = 2.days).first()

        assertEquals(
            1L,
            RatingRules.rate(labels("a", "b", "c"), listOf(purchase), now).activity().getValue("b"),
        )
    }

    @Test
    fun `labels with equal values share a position and the next one is skipped`() {
        val labels = listOf(label("a", 30), label("b", 20), label("c", 20), label("d", 10))

        val netWorth = RatingRules.rate(labels, emptyList(), now).of(RatingType.NET_WORTH)

        assertEquals(
            mapOf("a" to 1, "b" to 2, "c" to 2, "d" to 4),
            netWorth.mapValues { it.value.position },
        )
    }

    /** Net worth, profit and activity points: a 40 + 20 + 0, b 20 + 0 + 10, c 0 + 40 + 10. */
    @Test
    fun `overall points are the weighted shares of beaten labels`() {
        val labels = listOf(label("a", 30_000), label("b", 20_000), label("c", 10_000))
        val sale =
            deal("c", "b", age = 1.days, price = 1_500, valueBefore = 1_000, valueAfter = 1_100)

        val overall = RatingRules.rate(labels, listOf(sale), now).of(RatingType.OVERALL)

        assertEquals(
            mapOf("a" to 60L, "b" to 30L, "c" to 50L),
            overall.mapValues { it.value.value },
        )
        assertEquals(
            mapOf("a" to 1, "b" to 3, "c" to 2),
            overall.mapValues { it.value.position },
        )
    }

    @Test
    fun `a label younger than a week has no position change`() {
        val labels =
            listOf(
                label("rival", 10),
                label("old", 20, createdAt = now - 7.days),
                label("new", 30, createdAt = now - 7.days + 1.hours),
            )

        val netWorth = RatingRules.rate(labels, emptyList(), now).of(RatingType.NET_WORTH)

        assertNull(netWorth.getValue("new").positionChange)
        assertEquals(-1, netWorth.getValue("old").positionChange)
        assertEquals(-1, netWorth.getValue("rival").positionChange)
    }

    @Test
    fun `the only label is first without points and no labels give no ratings`() {
        val overall =
            RatingRules.rate(labels("a"), emptyList(), now).of(RatingType.OVERALL).getValue("a")

        assertEquals(1, overall.position)
        assertEquals(0L, overall.value)
        assertTrue(RatingRules.rate(emptyList(), emptyList(), now).isEmpty())
    }

    /** Label b buys an artist from a and sells them to c one day ago; each sale raises the value. */
    private fun resale(heldFor: Duration) =
        listOf(
            deal(
                "a",
                "b",
                age = heldFor + 1.days,
                price = 1_000,
                valueBefore = 1_000,
                valueAfter = 1_100,
                artistId = "resold",
            ),
            deal(
                "b",
                "c",
                age = 1.days,
                price = 1_600,
                valueBefore = 1_100,
                valueAfter = 1_200,
                artistId = "resold",
            ),
        )

    private fun label(id: String, netWorth: Long, createdAt: Instant? = null) =
        RatedLabel(id, netWorth, createdAt)

    private fun labels(vararg ids: String) = ids.map { label(it, netWorth = 10_000) }

    private fun deal(
        from: String,
        to: String,
        age: Duration,
        price: Long,
        valueBefore: Long,
        valueAfter: Long,
        artistId: String = "artist-$from-$to",
    ) =
        Deal(
            id = "$artistId-$from-$to",
            artistId = artistId,
            artistName = "Lukas Brenner",
            fromLabelId = from,
            toLabelId = to,
            price = price,
            valueBefore = valueBefore,
            valueAfter = valueAfter,
            signedAt = now - age,
        )

    private fun List<LabelRating>.of(type: RatingType): Map<String, LabelRating> =
        filter { it.type == type }.associateBy { it.labelId }

    private fun List<LabelRating>.profits(): Map<String, Long> =
        of(RatingType.TRADING_PROFIT).mapValues { it.value.value }

    private fun List<LabelRating>.activity(): Map<String, Long> =
        of(RatingType.ACTIVITY).mapValues { it.value.value }

    private fun LabelRating.placeAndChange(): Pair<Int, Int?> = position to positionChange
}
