package com.leliukh.labelmanager.features.market.presentation.mapper

import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.market.domain.models.Listing
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import com.leliukh.labelmanager.features.market.presentation.models.FilterChipVO
import com.leliukh.labelmanager.features.market.presentation.models.MarketListingVO
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.mapper.initials
import com.leliukh.labelmanager.features.label.presentation.mapper.toVO

internal fun Listing.toVO(): MarketListingVO = MarketListingVO(
    listingId = id,
    artistId = artist.id,
    fullName = "${artist.firstName} ${artist.lastName}",
    initials = artist.initials,
    genre = artist.genre,
    countryCode = artist.countryCode,
    age = artist.age,
    sellerName = seller.name,
    askingPrice = askingPrice,
    listedAt = listedAt,
    priceHistory = priceChanges.toVO(askingPrice),
    isMine = isMine,
    isFavorite = isFavorite,
)

/** This listing as the buy sheet shows it. */
internal fun MarketListingVO.toBuyOffer(): BuyOfferVO = BuyOfferVO(
    listingId = listingId,
    fullName = fullName,
    initials = initials,
    genre = genre,
    countryCode = countryCode,
    age = age,
    sellerName = sellerName,
    askingPrice = askingPrice,
    priceHistory = priceHistory,
)

/** The active filters as chips, in the order of the filter sheet. The search text is not one. */
internal fun ListingFilter.toChips(): List<FilterChipVO> = buildList {
    if (minPrice != null || maxPrice != null) add(FilterChipVO.Price(minPrice, maxPrice))
    Genre.entries.filter { it in genres }.forEach { add(FilterChipVO.GenreChip(it)) }
    artistCountry?.let { add(FilterChipVO.ArtistCountry(it)) }
    labelCountry?.let { add(FilterChipVO.LabelCountry(it)) }
    if (favoritesOnly) add(FilterChipVO.FavoritesOnly)
}

/**
 * @param chip a chip of this filter
 * @return the filter without what the chip stands for
 */
internal fun ListingFilter.without(chip: FilterChipVO): ListingFilter = when (chip) {
    is FilterChipVO.Price -> copy(minPrice = null, maxPrice = null)

    is FilterChipVO.GenreChip -> copy(genres = genres - chip.genre)

    is FilterChipVO.ArtistCountry -> copy(artistCountry = null)

    is FilterChipVO.LabelCountry -> copy(labelCountry = null)

    FilterChipVO.FavoritesOnly -> copy(favoritesOnly = false)
}

/** The filters that narrow the list, without the search text and the sort order. */
internal fun ListingFilter.withoutSearch(): ListingFilter = copy(text = "", sort = ListingFilter().sort)
