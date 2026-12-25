package com.leliukh.labelmanager.features.rating.presentation.models

/** The ratings the user can switch between, in the order of their chips. */
public enum class RatingTab {
    Overall,
    NetWorth,
    TradingProfit,
    Activity,
}

/**
 * One rating as the screen shows it.
 *
 * @property podium the best labels, at most three and best first; they may share a position
 * @property list the other labels of the top, best first
 * @property ownBelow the user's label when it is neither on the podium nor in the list
 */
public data class RatingVO(
    val podium: List<RatingEntryVO>,
    val list: List<RatingEntryVO>,
    val ownBelow: RatingEntryVO?,
) {

    /** Whether no label is in the rating, i.e. nobody has made a deal this week. */
    val isEmpty: Boolean
        get() = podium.isEmpty()
}

/**
 * A label on the podium or in a row.
 *
 * @property labelId id of the label
 * @property position place starting at 1; labels with equal values share it
 * @property name label name
 * @property countryCode the label's country
 * @property value points, whole US dollars or deals, depending on the [RatingTab]
 * @property positionChange places gained in 7 days, negative when the label fell; null for a new
 *   label
 * @property isMine whether it is the user's label
 * @property isMasked whether the value is hidden because it would reveal the hidden budget
 * @property isIdle whether to say that the label made no deals instead of showing its place
 */
public data class RatingEntryVO(
    val labelId: String,
    val position: Int,
    val name: String,
    val countryCode: String,
    val value: Long,
    val positionChange: Int?,
    val isMine: Boolean,
    val isMasked: Boolean,
    val isIdle: Boolean,
)
