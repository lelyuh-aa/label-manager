package com.leliukh.labelmanager.features.favorites.presentation.mapper

import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteArtistVO
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteItemVO
import com.leliukh.labelmanager.features.label.presentation.mapper.initials
import com.leliukh.labelmanager.features.market.domain.models.Listing
import com.leliukh.labelmanager.features.market.presentation.mapper.toVO

/** The favorite as a line of the list: with price and Buy while it is for sale. */
fun Favorite.toItem(): FavoriteItemVO {
    val listing = artist.listing
    return if (listing != null) {
        FavoriteItemVO.OnMarket(
            Listing(
                id = listing.id,
                artist = artist,
                seller = label,
                askingPrice = listing.askingPrice,
                listedAt = listing.listedAt,
                priceChanges = listing.priceChanges,
                isMine = false,
                isFavorite = true,
            ).toVO(),
        )
    } else {
        FavoriteItemVO.OffMarket(
            FavoriteArtistVO(
                artistId = artist.id,
                fullName = "${artist.firstName} ${artist.lastName}",
                initials = artist.initials,
                genre = artist.genre,
                flag = countryFlagEmoji(artist.countryCode),
                age = artist.age,
                labelName = label.name,
                labelFlag = countryFlagEmoji(label.countryCode),
                marketValue = artist.marketValue,
            ),
        )
    }
}

/**
 * The section header between two lines of the list, which comes sorted with the favorites for
 * sale first.
 *
 * @return the header to put between [before] and [after], or null when both are in one section
 */
fun sectionBetween(before: FavoriteItemVO?, after: FavoriteItemVO?): FavoriteItemVO.Section? {
    val afterOnMarket = after?.isOnMarket ?: return null
    return if (before?.isOnMarket == afterOnMarket) null else FavoriteItemVO.Section(afterOnMarket)
}

private val FavoriteItemVO.isOnMarket: Boolean?
    get() = when (this) {
        is FavoriteItemVO.OnMarket -> true
        is FavoriteItemVO.OffMarket -> false
        is FavoriteItemVO.Section -> null
    }
