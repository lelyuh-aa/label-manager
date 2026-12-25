package com.leliukh.labelmanager.features.favorites.presentation.models

/**
 * Why a favorite change was undone, as the banner says it.
 *
 * @property reason what went wrong
 * @property artistName the artist's full name
 */
public data class FavoriteRejectionVO(
    val reason: FavoriteRejectionReason,
    val artistName: String,
)

/** What went wrong with a favorite change the server refused. */
public enum class FavoriteRejectionReason {

    /** The artist became the user's own, and the user's own artists cannot be favorites. */
    OwnArtist,

    /** The artist no longer exists. */
    Gone,

    /** Adding failed for another reason. */
    NotAdded,

    /** Removing failed. */
    NotRemoved,
}
