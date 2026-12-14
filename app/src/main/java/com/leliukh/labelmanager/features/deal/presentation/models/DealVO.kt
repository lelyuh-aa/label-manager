package com.leliukh.labelmanager.features.deal.presentation.models

import com.leliukh.labelmanager.features.label.domain.models.Genre

/**
 * Another label's listed artist the user is about to buy: what the buy sheet shows before the
 * user confirms. Each screen that offers Buy maps its own model to it.
 *
 * @property listingId id of the listing
 * @property fullName the artist's first and last name
 * @property initials letters for the avatar
 * @property genre playing genre
 * @property flag flag emoji of the artist's nationality
 * @property age age in full years
 * @property sellerName name of the selling label
 * @property askingPrice price the user pays
 */
data class BuyOfferVO(
    val listingId: String,
    val fullName: String,
    val initials: String,
    val genre: Genre,
    val flag: String,
    val age: Int,
    val sellerName: String,
    val askingPrice: Long,
)
