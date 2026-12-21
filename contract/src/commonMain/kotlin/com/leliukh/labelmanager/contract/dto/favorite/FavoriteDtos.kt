package com.leliukh.labelmanager.contract.dto.favorite

import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * An artist in the caller's favorites, as returned by
 * [com.leliukh.labelmanager.contract.routes.ApiRoutes.FAVORITES], newest first.
 *
 * A favorite follows the artist, not a listing: it stays when the artist is sold between other
 * labels, and [ArtistDto.listing] tells whether the artist is on the market right now.
 *
 * @property artist the artist, with the open listing if any
 * @property label the label that owns the artist now
 * @property addedAt moment the artist was added to the favorites
 */
@Serializable
public data class FavoriteDto(
    val artist: ArtistDto,
    val label: LabelSummaryDto,
    val addedAt: Instant,
)
