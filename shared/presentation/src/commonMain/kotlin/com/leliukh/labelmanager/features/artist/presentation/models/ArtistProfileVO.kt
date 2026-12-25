package com.leliukh.labelmanager.features.artist.presentation.models

import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Everything the artist profile shows.
 *
 * @property artistId id of the artist
 * @property firstName first name
 * @property lastName last name
 * @property initials letters for the avatar
 * @property genre playing genre
 * @property countryCode the nationality
 * @property age age in full years
 * @property birthDate date of birth
 * @property hits career hits
 * @property marketValue market value in whole US dollars
 * @property valueRisePercent growth since the last deal in whole percent; null without growth
 * @property labelName name of the owning label
 * @property labelCountryCode the owning label's country
 * @property isMine whether the artist belongs to the user's label
 * @property isFavorite whether the artist is in the user's favorites
 * @property listing the open listing, if the artist is for sale
 * @property history deals, newest first, ending with the founding roster entry
 */
public data class ArtistProfileVO(
    val artistId: String,
    val firstName: String,
    val lastName: String,
    val initials: String,
    val genre: Genre,
    val countryCode: String,
    val age: Int,
    val birthDate: LocalDate,
    val hits: Int,
    val marketValue: Long,
    val valueRisePercent: Int?,
    val labelName: String,
    val labelCountryCode: String,
    val isMine: Boolean,
    val isFavorite: Boolean,
    val listing: ListingVO?,
    val history: List<HistoryEntryVO>,
)

/**
 * @property listingId id of the listing
 * @property askingPrice price a buyer pays
 * @property listedAt moment of listing
 * @property priceHistory how the price moved since listing; null while it was never changed
 * @property priceChangeableAt earliest moment the seller may change the price again
 * @property priceVsValue how the price compares with the market value
 */
public data class ListingVO(
    val listingId: String,
    val askingPrice: Long,
    val listedAt: Instant,
    val priceHistory: PriceHistoryVO?,
    val priceChangeableAt: Instant,
    val priceVsValue: PriceComparisonVO,
)

/**
 * An asking price compared with the market value.
 *
 * @property percent the difference in whole percent; 0 when they are equal
 * @property isAbove whether the price is above the value
 * @property isEqual whether the price equals the value
 */
public data class PriceComparisonVO(
    val percent: Int,
    val isAbove: Boolean,
    val isEqual: Boolean,
)

/** A line of the deal history. */
public sealed interface HistoryEntryVO {

    /**
     * A completed deal.
     *
     * @property signedAt moment of the deal
     * @property fromName selling label
     * @property fromCountryCode country of the selling label
     * @property toName buying label
     * @property toCountryCode country of the buying label
     * @property price price paid
     * @property valueBefore market value before
     * @property valueAfter market value after
     * @property risePercent growth from the deal in whole percent
     */
    public data class Move(
        val signedAt: Instant,
        val fromName: String,
        val fromCountryCode: String,
        val toName: String,
        val toCountryCode: String,
        val price: Long,
        val valueBefore: Long,
        val valueAfter: Long,
        val risePercent: Int,
    ) : HistoryEntryVO

    /**
     * The artist's first label, from the generated roster of a new account.
     *
     * @property labelName the first label
     * @property labelCountryCode its country
     * @property value the starting market value
     */
    public data class Founding(
        val labelName: String,
        val labelCountryCode: String,
        val value: Long,
    ) : HistoryEntryVO
}
