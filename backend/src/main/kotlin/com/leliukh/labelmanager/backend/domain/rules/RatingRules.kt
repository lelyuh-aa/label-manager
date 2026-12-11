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
data class RatedLabel(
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
 * When a label sells an artist within [MIN_HOLDING] of buying them, neither deal counts for its
 * trading profit and activity. The other side of each deal is not affected.
 */
object RatingRules {

    val PERIOD: Duration = 7.days
    val MIN_HOLDING: Duration = 30.days

    /** How far back [rate] needs the deals: two periods, and the purchases behind their sales. */
    val DEAL_HISTORY: Duration = PERIOD * 2 + MIN_HOLDING

    const val TOP_POSITIONS: Int = 10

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
        return current.flatMap { (type, places) ->
            places.map { (labelId, place) ->
                LabelRating(
                    type = type,
                    labelId = labelId,
                    position = place.position,
                    value = place.value,
                    positionChange =
                        earlier.getValue(type)[labelId]?.let { it.position - place.position },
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
        val shortHoldings = shortHoldingsIn(past)
        val countedSides =
            past
                .filter { it.signedAt > at - PERIOD }
                .flatMap(::sidesOf)
                .filter { it !in shortHoldings }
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
            .toSortedMap(reverseOrder())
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

    /** Both deals of every artist a label sold within [MIN_HOLDING] of buying them, on its side. */
    private fun shortHoldingsIn(deals: List<Deal>): Set<DealSide> =
        deals
            .groupBy { it.artistId }
            .values
            .flatMap { artistDeals ->
                artistDeals
                    .sortedBy { it.signedAt }
                    .zipWithNext()
                    .filter { (purchase, sale) ->
                        purchase.toLabelId == sale.fromLabelId &&
                            sale.signedAt - purchase.signedAt < MIN_HOLDING
                    }
                    .flatMap { (purchase, sale) -> listOf(buyerSide(purchase), sellerSide(sale)) }
            }
            .toSet()

    private fun sidesOf(deal: Deal): List<DealSide> = listOf(sellerSide(deal), buyerSide(deal))

    private fun sellerSide(deal: Deal) =
        DealSide(deal.id, deal.fromLabelId, profit = deal.price - deal.valueBefore)

    private fun buyerSide(deal: Deal) =
        DealSide(deal.id, deal.toLabelId, profit = deal.valueAfter - deal.price)

    private fun Map<String, List<DealSide>>.profitOf(labelId: String): Long =
        this[labelId].orEmpty().sumOf { it.profit }

    /** A deal as one of its two labels sees it; [profit] is the change of that label's net worth. */
    private data class DealSide(val dealId: String, val labelId: String, val profit: Long)

    private class Place(val position: Int, val value: Long, val beatenLabels: Int)
}
