package com.leliukh.labelmanager.features.label.presentation.models

/**
 * How the asking price of a listing moved since the artist was listed. Only listings whose
 * price was changed at least once have one.
 *
 * @property initialPrice asking price at the moment of listing, in whole US dollars
 * @property percent difference between the asking price and [initialPrice] in whole percent;
 * null when the price is back at [initialPrice]
 * @property isIncrease whether the asking price is above [initialPrice]
 * @property changeCount how many times the seller changed the price
 */
public data class PriceHistoryVO(
    val initialPrice: Long,
    val percent: Int?,
    val isIncrease: Boolean,
    val changeCount: Int,
)
