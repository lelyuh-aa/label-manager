package com.leliukh.labelmanager.features.favorites.domain.models

import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.label.domain.models.Artist
import kotlin.time.Instant

/**
 * Another label's artist on the user's shortlist for future purchases.
 *
 * @property artist the artist as last seen, with the open listing if any
 * @property label the label that owns the artist
 * @property addedAt when the artist was added
 */
public data class Favorite(
    val artist: Artist,
    val label: LabelSummary,
    val addedAt: Instant,
)

/**
 * A change the server refused, so it was undone on the device.
 *
 * @property artistId the artist
 * @property artistName the artist's full name, for the message
 * @property wasAdding whether the refused change was an add; false for a removal
 * @property code the server's reason
 */
public data class FavoriteRejection(
    val artistId: String,
    val artistName: String,
    val wasAdding: Boolean,
    val code: ErrorCodeDto,
)

/**
 * Outcome of sending the changes made on the device.
 *
 * @property isComplete whether every change reached the server; false when the network failed
 *   and the rest waits for a retry
 * @property sentCount how many changes the server accepted
 * @property rejections changes the server refused, already undone on the device
 */
public data class FavoritesSyncResult(
    val isComplete: Boolean,
    val sentCount: Int,
    val rejections: List<FavoriteRejection>,
)
