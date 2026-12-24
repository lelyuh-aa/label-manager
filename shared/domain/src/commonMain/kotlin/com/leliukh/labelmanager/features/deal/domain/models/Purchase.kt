package com.leliukh.labelmanager.features.deal.domain.models

import com.leliukh.labelmanager.features.artist.domain.models.Deal
import com.leliukh.labelmanager.features.label.domain.models.Artist
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges

/**
 * A completed purchase.
 *
 * @property deal the deal
 * @property artist the bought artist, now in the user's label, with the new market value
 * @property budget the user's budget after paying
 */
public data class Purchase(
    val deal: Deal,
    val artist: Artist,
    val budget: Long,
)

/**
 * Another label's listing as it is on the market now, for a buyer who saw an older price.
 *
 * @property listingId id of the listing
 * @property askingPrice price a buyer pays now, in whole US dollars
 * @property priceChanges how the asking price changed since the listing
 */
public data class ListingPrice(
    val listingId: String,
    val askingPrice: Long,
    val priceChanges: PriceChanges,
)
