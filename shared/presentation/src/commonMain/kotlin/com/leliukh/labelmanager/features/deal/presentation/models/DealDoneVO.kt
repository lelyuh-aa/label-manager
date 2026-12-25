package com.leliukh.labelmanager.features.deal.presentation.models

import com.leliukh.labelmanager.features.label.domain.models.Genre
import kotlinx.serialization.Serializable

/**
 * The moment after a purchase: the artist joins the label and the new market value is revealed.
 * It holds everything the moment shows, so the screen needs no loading. Serializable, because a
 * UI may keep it in its navigation state.
 *
 * @property artistId id of the bought artist
 * @property fullName the artist's first and last name
 * @property initials letters for the avatar
 * @property genre playing genre
 * @property countryCode the artist's nationality
 * @property age age in full years
 * @property labelName name of the user's label
 * @property price price paid
 * @property valueBefore market value before the deal
 * @property valueAfter market value after the deal
 * @property budget the user's budget after paying
 */
@Serializable
public data class DealDoneVO(
    val artistId: String,
    val fullName: String,
    val initials: String,
    val genre: Genre,
    val countryCode: String,
    val age: Int,
    val labelName: String,
    val price: Long,
    val valueBefore: Long,
    val valueAfter: Long,
    val budget: Long,
)
