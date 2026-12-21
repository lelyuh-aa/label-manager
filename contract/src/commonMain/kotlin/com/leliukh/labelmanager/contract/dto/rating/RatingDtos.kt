package com.leliukh.labelmanager.contract.dto.rating

import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * Response of [com.leliukh.labelmanager.contract.routes.ApiRoutes.RATINGS]: every rating of the
 * labels on the platform, user-owned and rival ones alike.
 *
 * The ratings are calculated on a schedule, not per request, so they may be older than the latest
 * deal; [calculatedAt] tells how old.
 *
 * Trading profit and activity cover the 7 days before [calculatedAt]. When an artist returns to a
 * label that sold them less than 30 days ago, neither that sale nor the return counts for any label.
 *
 * @property calculatedAt moment the ratings were calculated
 * @property labelCount number of rated labels, the same in every rating
 * @property overall the other three ratings combined; the value is 0 to 100 points
 * @property netWorth budget plus the market values of the roster, in whole US dollars
 * @property tradingProfit net worth gained or lost in deals, in whole US dollars; can be negative
 * @property activity number of purchases and sales
 */
@Serializable
public data class RatingsDto(
    val calculatedAt: Instant,
    val labelCount: Int,
    val overall: RatingDto,
    val netWorth: RatingDto,
    val tradingProfit: RatingDto,
    val activity: RatingDto,
)

/**
 * One rating: its best labels and the caller's own.
 *
 * @property top every label in the first 10 positions, best first and by name within a shared
 * position; more than 10 labels when some share one. Trading profit and activity leave out labels
 * without a counted deal, so their top can be shorter or empty
 * @property own the caller's label, also when it is in [top]; null for a caller who is not signed
 * in
 */
@Serializable
public data class RatingDto(
    val top: List<RatingEntryDto>,
    val own: RatingEntryDto? = null,
)

/**
 * A label's place in a rating.
 *
 * @property position place starting at 1; labels with equal values share it
 * @property label the label
 * @property value what the label is rated by; [RatingsDto] tells the unit of each rating
 * @property positionChange places gained in the last 7 days, negative when the label fell; null
 * for a label younger than that
 */
@Serializable
public data class RatingEntryDto(
    val position: Int,
    val label: LabelSummaryDto,
    val value: Long,
    val positionChange: Int? = null,
)
