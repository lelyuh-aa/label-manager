package com.leliukh.labelmanager.features.rating.domain.models

import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import kotlin.time.Instant

/**
 * Every rating of the labels on the platform, user-owned and rival ones alike.
 *
 * The server calculates them about once an hour, so they may not include the latest deals.
 * Trading profit and activity cover the 7 days before [calculatedAt].
 *
 * @property calculatedAt moment the ratings were calculated
 * @property labelCount number of rated labels, the same in every rating
 * @property overall the other three combined, 0 to 100 points
 * @property netWorth budget plus the market values of the roster, in whole US dollars
 * @property tradingProfit net worth gained or lost in deals, in whole US dollars
 * @property activity number of purchases and sales
 */
public data class Ratings(
    val calculatedAt: Instant,
    val labelCount: Int,
    val overall: Rating,
    val netWorth: Rating,
    val tradingProfit: Rating,
    val activity: Rating,
) {

    /**
     * Whether a deal of the user's label counted this week. Without one its places in trading
     * profit and activity mean nothing. Only activity can tell: a profit of 0 may come from real
     * deals.
     */
    val hasOwnDeals: Boolean
        get() = (activity.own?.value ?: 0) > 0
}

/**
 * One rating.
 *
 * @property top the labels in the first 10 positions, best first; more than 10 when some share a
 *   position, empty when no label has a counted deal
 * @property own the user's label, also when it is in [top]; null while signed out
 */
public data class Rating(
    val top: List<RatingEntry>,
    val own: RatingEntry?,
)

/**
 * A label's place in a rating.
 *
 * @property position place starting at 1; labels with equal values share it
 * @property label the label
 * @property value what the label is rated by; [Ratings] tells the unit of each rating
 * @property positionChange places gained in the last 7 days, negative when the label fell; null
 *   for a label younger than that
 * @property isMine whether it is the signed-in user's label
 */
public data class RatingEntry(
    val position: Int,
    val label: LabelSummary,
    val value: Long,
    val positionChange: Int?,
    val isMine: Boolean,
)
