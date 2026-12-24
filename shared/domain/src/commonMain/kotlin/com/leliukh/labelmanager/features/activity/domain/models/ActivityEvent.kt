package com.leliukh.labelmanager.features.activity.domain.models

import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.label.domain.models.Genre
import kotlin.time.Instant

/** What happened, from the point of view of the user's label. */
public enum class ActivityType {
    ArtistBought,
    ArtistSold,
    ArtistListed,
    ArtistUnlisted,
    ArtistRepriced,
    FavoriteListed,
    FavoriteSold,
    FavoriteUnlisted,
    FavoriteRepriced,
    ;

    /** Whether it is about another label's artist in the user's favorites. */
    public val isAboutFavorite: Boolean
        get() = when (this) {
            FavoriteListed, FavoriteSold, FavoriteUnlisted, FavoriteRepriced -> true

            ArtistBought, ArtistSold, ArtistListed, ArtistUnlisted, ArtistRepriced -> false
        }
}

/**
 * Something that happened to the user's label or to one of its favorites.
 *
 * @property id unique event id
 * @property type what happened
 * @property occurredAt moment it happened
 * @property artistId id of the artist involved
 * @property artistName the artist's name at that moment
 * @property genre the artist's genre
 * @property counterparty the other label: the other side of the user's deal, the label that bought
 *   a favorite, or the label that listed, withdrew or repriced one; null for the user's own
 *   listings
 * @property amount the deal price or the asking price; the new asking price of a price change
 * @property previousAmount the asking price before a price change; null for other events
 * @property valueBefore market value before a deal
 * @property valueAfter market value after a deal
 * @property isRead whether the event was marked read
 */
public data class ActivityEvent(
    val id: String,
    val type: ActivityType,
    val occurredAt: Instant,
    val artistId: String,
    val artistName: String,
    val genre: Genre,
    val counterparty: LabelSummary?,
    val amount: Long?,
    val previousAmount: Long?,
    val valueBefore: Long?,
    val valueAfter: Long?,
    val isRead: Boolean,
)
