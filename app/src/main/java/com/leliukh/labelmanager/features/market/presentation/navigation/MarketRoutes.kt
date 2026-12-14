package com.leliukh.labelmanager.features.market.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Pick one of the user's artists to put on the market. */
@Serializable
data object SelectArtistRoute : NavKey

/**
 * Set the asking price and list one of the user's artists.
 *
 * @property artistId id of the artist
 */
@Serializable
data class CreateListingRoute(val artistId: String) : NavKey
