package com.leliukh.labelmanager.features.market.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Pick one of the user's artists to put on the market. */
@Serializable
internal data object SelectArtistRoute : NavKey

/**
 * Set the asking price: list one of the user's artists, or change the price of their open
 * listing.
 *
 * @property artistId id of the artist
 * @property listingId id of the listing whose price changes; null to list the artist
 */
@Serializable
internal data class CreateListingRoute(val artistId: String, val listingId: String? = null) : NavKey
