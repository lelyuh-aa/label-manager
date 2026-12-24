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
 * @property flag flag emoji of the artist's nationality
 * @property countryName localised nationality
 * @property age age in full years
 * @property sellerName name of the selling label
 * @property askingPrice price a buyer pays
 * @property listedAt moment of listing
 * @property priceHistory how the price moved since listing; null while it was never changed
 * @property isMine whether the user is the seller
 * @property isFavorite whether the artist is in the user's favorites
 */
data class MarketListingVO(
    val listingId: String,
    val artistId: String,
    val fullName: String,
    val initials: String,
    val genre: Genre,
    val flag: String,
    val countryName: String,
    val age: Int,
    val sellerName: String,
    val askingPrice: Long,
    val listedAt: Instant,
    val priceHistory: PriceHistoryVO?,
    val isMine: Boolean,
    val isFavorite: Boolean,
)

/** An active filter shown as a removable chip under the search field. */
sealed interface FilterChipVO {

    /**
     * @property minPrice lowest price, if set
     * @property maxPrice highest price, if set
     */
    data class Price(val minPrice: Long?, val maxPrice: Long?) : FilterChipVO

    /** @property genre the genre */
    data class GenreChip(val genre: Genre) : FilterChipVO

    /**
     * @property countryName localised country
     * @property flag its flag emoji
     */
    data class ArtistCountry(val countryName: String, val flag: String) : FilterChipVO

    /**
     * @property countryName localised country
     * @property flag its flag emoji
     */
    data class LabelCountry(val countryName: String, val flag: String) : FilterChipVO

    /** Only artists in the user's favorites. */
    data object FavoritesOnly : FilterChipVO
}
