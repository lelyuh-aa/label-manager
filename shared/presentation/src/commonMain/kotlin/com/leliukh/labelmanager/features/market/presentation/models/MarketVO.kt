package com.leliukh.labelmanager.features.market.presentation.models

import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO
import kotlin.time.Instant

/**
 * A row of the market list.
 *
 * @property listingId id of the listing
 * @property artistId id of the listed artist
 * @property fullName first and last name
 * @property initials letters for the avatar
 * @property genre playing genre
 * @property countryCode the artist's nationality
 * @property age age in full years
 * @property sellerName name of the selling label
 * @property askingPrice price a buyer pays
 * @property listedAt moment of listing
 * @property priceHistory how the price moved since listing; null while it was never changed
 * @property isMine whether the user is the seller
 * @property isFavorite whether the artist is in the user's favorites
 */
public data class MarketListingVO(
    val listingId: String,
    val artistId: String,
    val fullName: String,
    val initials: String,
    val genre: Genre,
    val countryCode: String,
    val age: Int,
    val sellerName: String,
    val askingPrice: Long,
    val listedAt: Instant,
    val priceHistory: PriceHistoryVO?,
    val isMine: Boolean,
    val isFavorite: Boolean,
)

/** An active filter shown as a removable chip under the search field. */
public sealed interface FilterChipVO {

    /**
     * @property minPrice lowest price, if set
     * @property maxPrice highest price, if set
     */
    public data class Price(val minPrice: Long?, val maxPrice: Long?) : FilterChipVO

    /** @property genre the genre */
    public data class GenreChip(val genre: Genre) : FilterChipVO

    /** @property countryCode the artists' nationality */
    public data class ArtistCountry(val countryCode: String) : FilterChipVO

    /** @property countryCode the selling labels' country */
    public data class LabelCountry(val countryCode: String) : FilterChipVO

    /** Only artists in the user's favorites. */
    public data object FavoritesOnly : FilterChipVO
}
