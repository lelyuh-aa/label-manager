package com.leliukh.labelmanager.features.favorites.presentation.models

import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.market.presentation.models.MarketListingVO

/** A line of the Favorites list: a section header or a favorite. */
public sealed interface FavoriteItemVO {

    /** Stable key of the line in the list. */
    public val key: String

    /** @property isOnMarket whether the section lists favorites that are for sale */
    public data class Section(val isOnMarket: Boolean) : FavoriteItemVO {
        override val key: String = "section-$isOnMarket"
    }

    /** @property listing the favorite as a market listing, with price and Buy */
    public data class OnMarket(val listing: MarketListingVO) : FavoriteItemVO {
        override val key: String = listing.artistId
    }

    /** @property artist the favorite, not for sale */
    public data class OffMarket(val artist: FavoriteArtistVO) : FavoriteItemVO {
        override val key: String = artist.artistId
    }
}

/**
 * A favorite that is not for sale.
 *
 * @property artistId id of the artist
 * @property fullName first and last name
 * @property initials letters for the avatar
 * @property genre playing genre
 * @property countryCode the artist's nationality
 * @property age age in full years
 * @property labelName name of the label that owns the artist
 * @property labelCountryCode that label's country
 * @property marketValue market value in whole US dollars
 */
public data class FavoriteArtistVO(
    val artistId: String,
    val fullName: String,
    val initials: String,
    val genre: Genre,
    val countryCode: String,
    val age: Int,
    val labelName: String,
    val labelCountryCode: String,
    val marketValue: Long,
)
