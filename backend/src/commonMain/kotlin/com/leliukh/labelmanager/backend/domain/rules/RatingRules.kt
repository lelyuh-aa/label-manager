package com.leliukh.labelmanager.backend.domain.rules

import com.leliukh.labelmanager.backend.domain.models.Deal
import com.leliukh.labelmanager.backend.domain.models.LabelRating
import com.leliukh.labelmanager.backend.domain.models.RatingType
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * What the ratings need to know about a label.
 *
 * @property labelId id of the label
 * @property netWorth budget plus the market values of the roster
 * @property createdAt moment the owner signed up; null for a rival label, which has always existed
 */
internal data class RatedLabel(
    val labelId: String,
    val netWorth: Long,
    val createdAt: Instant?,
)

/**
 * How labels are rated.
 *
 * - **Net worth**: budget plus roster value.
 * - **Trading profit**: net worth gained in the deals of the last [PERIOD].
 * - **Activity**: number of purchases and sales in the last [PERIOD].
 * - **Overall**: 0 to 100 points. In each of the other ratings a label earns the share of the other
 *   labels it beats; net worth and trading profit weigh 40 % each and activity 20 %.
 *
 * When an artist returns to a label that sold them less than [RETURN_WINDOW] ago, neither that sale
 * nor the return counts for the trading profit and activity of any label, so passing an artist back
 * and forth earns nothing. Any other resale counts, however quick.
 *
 * Labels without a counted deal in the last [PERIOD] share one place in trading profit and activity,
 * possibly the first one. They keep the place but stay out of the top, which would otherwise list
 * every idle label.
 */
internal object RatingRules {

    val PERIOD: Duration = 7.days
    val RETURN_WINDOW: Duration = 30.days

    /** How far back [rate] needs the deals: two periods, and the sales their returns undo. */
    val DEAL_HISTORY: Duration = PERIOD * 2 + RETURN_WINDOW

    const val TOP_POSITIONS: Int = 10

    private val DEAL_RATINGS = setOf(RatingType.TRADING_PROFIT, RatingType.ACTIVITY)

    private val WEIGHTS =
        mapOf(
            RatingType.NET_WORTH to 40L,
            RatingType.TRADING_PROFIT to 40L,
            RatingType.ACTIVITY to 20L,
        )

    /**
     * Rates every label now and as of one [PERIOD] ago; the difference between the two positions is
     * the position change. The past needs no stored history: only deals change a net worth, so the
     * old one is today's without the deals made since.
     *
     * @param labels every label as it is at [at]
     * @param deals every deal of the last [DEAL_HISTORY], in any order
     * @param at the moment of the calculation
     * @return the place of every label in every rating
     */
    fun rate(labels: List<RatedLabel>, deals: List<Deal>, at: Instant): List<LabelRating> {
        val current = placesAt(at, labels, deals)
        val earlier = placesAt(at - PERIOD, labels, deals)
        val activity = current.getValue(RatingType.ACTIVITY)
        return current.flatMap { (type, places) ->
            places.map { (labelId, place) ->
                LabelRating(
                    type = type,
                    labelId = labelId,
                    position = place.position,
                    value = place.value,
                    positionChange =
                        earlier.getValue(type)[labelId]?.let { it.position - place.position },
                    isTopCandidate =
                        type !in DEAL_RATINGS || activity.getValue(labelId).value > 0,
                )
            }
        }
    }

    private fun placesAt(
        at: Instant,
        labels: List<RatedLabel>,
        deals: List<Deal>,
    ): Map<RatingType, Map<String, Place>> {
        val (past, later) = deals.partition { it.signedAt <= at }
        val laterSides = later.flatMap(::sidesOf).groupBy { it.labelId }
        val undoneDeals = undoneDealsIn(past)
        val countedSides =
            past
                .filter { it.signedAt > at - PERIOD && it.id !in undoneDeals }
                .flatMap(::sidesOf)
                .groupBy { it.labelId }
        val existing = labels.filter { it.createdAt == null || it.createdAt <= at }
        val places =
            mapOf(
                RatingType.NET_WORTH to
                    rank(
                        existing.associate { label ->
                            label.labelId to label.netWorth - laterSides.profitOf(label.labelId)
                        }
                    ),
                RatingType.TRADING_PROFIT to
                    rank(existing.associate { it.labelId to countedSides.profitOf(it.labelId) }),
                RatingType.ACTIVITY to
                    rank(
                        existing.associate {
                            it.labelId to countedSides[it.labelId].orEmpty().size.toLong()
                        }
                    ),
            )
        val points = existing.associate { it.labelId to overallPoints(it.labelId, places) }
        return places + (RatingType.OVERALL to rank(points))
    }

    private fun overallPoints(labelId: String, places: Map<RatingType, Map<String, Place>>): Long {
        val others = (places.getValue(RatingType.NET_WORTH).size - 1).coerceAtLeast(1)
        val weighted =
            WEIGHTS.entries.sumOf { (type, weight) ->
                weight * places.getValue(type).getValue(labelId).beatenLabels
            }
        return (weighted + others / 2) / others
    }

    private fun rank(values: Map<String, Long>): Map<String, Place> {
        var better = 0
        return values.entries
            .groupBy({ it.value }, { it.key })
            .entries
            .sortedByDescending { it.key }
            .flatMap { (value, labelIds) ->
                val place =
                    Place(
                        position = better + 1,
                        value = value,
                        beatenLabels = values.size - better - labelIds.size,
                    )
                better += labelIds.size
                labelIds.map { it to place }
            }
            .toMap()
    }

    /**
     * Ids of the deals that brought an artist back to a label within [RETURN_WINDOW] of leaving it,
     * and of the sales they undid. The label's latest sale is enough to find them all: an earlier
     * one was already undone when the artist came back in between.
     */
    private fun undoneDealsIn(deals: List<Deal>): Set<String> =
        deals
            .groupBy { it.artistId }
            .values
            .flatMap { artistDeals ->
                val latestSales = mutableMapOf<String, Deal>()
                artistDeals
                    .sortedBy { it.signedAt }
                    .flatMap { deal ->
                        val sale =
                            latestSales[deal.toLabelId]?.takeIf {
                                deal.signedAt - it.signedAt < RETURN_WINDOW
                            }
                        latestSales[deal.fromLabelId] = deal
                        if (sale == null) emptyList() else listOf(sale.id, deal.id)
                    }
            }
            .toSet()

    private fun sidesOf(deal: Deal): List<DealSide> =
        listOf(
            DealSide(deal.fromLabelId, profit = deal.price - deal.valueBefore),
            DealSide(deal.toLabelId, profit = deal.valueAfter - deal.price),
        )

    private fun Map<String, List<DealSide>>.profitOf(labelId: String): Long =
        this[labelId].orEmpty().sumOf { it.profit }

    /** A deal as one of its two labels sees it; [profit] is the change of that label's net worth. */
    private class DealSide(val labelId: String, val profit: Long)

    private class Place(val position: Int, val value: Long, val beatenLabels: Int)
}
