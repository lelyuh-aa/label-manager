package com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting

/**
 * What [CreateListingViewModel] is opened for. One value, because injected view model parameters
 * are matched by type, and two ids of the same type would be mixed up.
 *
 * @property artistId id of the artist
 * @property listingId id of the listing whose price changes; null to list the artist
 */
public data class CreateListingArgs(
    val artistId: String,
    val listingId: String?,
)
