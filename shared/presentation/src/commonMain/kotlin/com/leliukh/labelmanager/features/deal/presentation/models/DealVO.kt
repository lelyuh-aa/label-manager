package com.leliukh.labelmanager.features.deal.presentation.models

import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO

/**
 * Another label's listed artist the user is about to buy: what the buy sheet shows before the
 * user confirms. Each screen that offers Buy maps its own model to it.
 *
 * @property listingId id of the listing
 * @property fullName the artist's first and last name
 * @property initials letters for the avatar
 * @property genre playing genre
 * @property countryCode the artist's nationality
 * @property age age in full years
 * @property sellerName name of the selling label
 * @property askingPrice price the user pays
 * @property priceHistory how the price moved since listing; null while it was never changed
 */
public data class BuyOfferVO(
    val listingId: String,
    val fullName: String,
    val initials: String,
    val genre: Genre,
    val countryCode: String,
    val age: Int,
    val sellerName: String,
    val askingPrice: Long,
    val priceHistory: PriceHistoryVO?,
)
