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
    fun `an artist who returns within 30 days counts for neither label`() {
        val deals = chain("a", "b", "a", gap = 30.days - 1.hours)

        val ratings = RatingRules.rate(labels("a", "b"), deals, now)

        assertEquals(mapOf("a" to 0L, "b" to 0L), ratings.activity())
        assertEquals(mapOf("a" to 0L, "b" to 0L), ratings.profits())
    }

    @Test
    fun `an artist who returns after 30 days counts`() {
        val deals = chain("a", "b", "a", gap = 30.days)

        assertEquals(
            mapOf("a" to 1L, "b" to 1L),
            RatingRules.rate(labels("a", "b"), deals, now).activity(),
        )
    }

    @Test
    fun `a quick resale to another label counts for everyone`() {
        val deals = chain("a", "b", "c", gap = 1.hours)

        assertEquals(
            mapOf("a" to 1L, "b" to 2L, "c" to 1L),
            RatingRules.rate(labels("a", "b", "c"), deals, now).activity(),
        )
    }

    @Test
    fun `a return through a third label ignores the first sale and the return only`() {
        val deals = chain("a", "b", "c", "a", gap = 1.hours)

        assertEquals(
            mapOf("a" to 0L, "b" to 1L, "c" to 1L),
            RatingRules.rate(labels("a", "b", "c"), deals, now).activity(),
        )
    }

    @Test
    fun `passing an artist back and forth earns nothing`() {
        val deals = chain("a", "b", "a", "b", "a", "b", "a", gap = 1.hours)

        val ratings = RatingRules.rate(labels("a", "b"), deals, now)

        assertEquals(mapOf("a" to 0L, "b" to 0L), ratings.activity())
        assertEquals(mapOf("a" to 0L, "b" to 0L), ratings.profits())
    }

    @Test
    fun `a sale counts until the artist returns too early`() {
        val sale = chain("a", "b", "a", gap = 1.days).first()

        assertEquals(
            mapOf("a" to 1L, "b" to 1L),
            RatingRules.rate(labels("a", "b"), listOf(sale), now).activity(),
        )
    }

    @Test
    fun `labels without a counted deal are no top candidates of profit and activity`() {
        val deals = listOf(deal("a", "b", age = 1.days, price = 10, valueBefore = 10, valueAfter = 11))

        val ratings = RatingRules.rate(labels("a", "b", "idle"), deals, now)

        assertEquals(0L, ratings.profits().getValue("a"))
        listOf(RatingType.TRADING_PROFIT, RatingType.ACTIVITY).forEach { type ->
            assertEquals(setOf("a", "b"), ratings.topCandidates(type))
        }
        listOf(RatingType.OVERALL, RatingType.NET_WORTH).forEach { type ->
            assertEquals(setOf("a", "b", "idle"), ratings.topCandidates(type))
        }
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

    /** One artist moving from label to label, one deal per [gap]; the last one was an hour ago. */
    private fun chain(vararg labelIds: String, gap: Duration): List<Deal> =
        labelIds.toList().zipWithNext().mapIndexed { index, (from, to) ->
            deal(
                from,
                to,
                age = gap * (labelIds.size - 2 - index) + 1.hours,
                price = 1_300,
                valueBefore = 1_000,
                valueAfter = 1_500,
                artistId = "passed-on",
                id = "deal-$index",
            )
        }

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
        id: String = "$artistId-$from-$to",
    ) =
        Deal(
            id = id,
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

    private fun List<LabelRating>.topCandidates(type: RatingType): Set<String> =
        of(type).values.filter { it.isTopCandidate }.map { it.labelId }.toSet()

    private fun LabelRating.placeAndChange(): Pair<Int, Int?> = position to positionChange
}
