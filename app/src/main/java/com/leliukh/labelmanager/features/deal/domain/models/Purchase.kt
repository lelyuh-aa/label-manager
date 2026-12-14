package com.leliukh.labelmanager.features.deal.domain.models

import com.leliukh.labelmanager.features.artist.domain.models.Deal
import com.leliukh.labelmanager.features.label.domain.models.Artist

/**
 * A completed purchase.
 *
 * @property deal the deal
 * @property artist the bought artist, now in the user's label, with the new market value
 * @property budget the user's budget after paying
 */
data class Purchase(
    val deal: Deal,
    val artist: Artist,
    val budget: Long,
)
