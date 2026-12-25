package com.leliukh.labelmanager.features.rating.presentation.models

/**
 * The user's place in the overall rating, as the Roster tab shows it.
 *
 * @property position place starting at 1
 * @property labelCount number of rated labels
 * @property positionChange places gained in 7 days, negative when the label fell; null for a new
 *   label
 * @property best the rating the label does best in; null when it made no deals this week
 */
public data class RatingCardVO(
    val position: Int,
    val labelCount: Int,
    val positionChange: Int?,
    val best: BestRatingVO?,
)

/**
 * The rating a label does best in.
 *
 * @property tab the rating
 * @property position the label's place in it
 */
public data class BestRatingVO(
    val tab: RatingTab,
    val position: Int,
)
