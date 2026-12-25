package com.leliukh.labelmanager.features.artist.presentation.mapper

import com.leliukh.labelmanager.core.math.presentation.percentChange
import com.leliukh.labelmanager.features.artist.domain.models.ArtistDetails
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.artist.presentation.models.HistoryEntryVO
import com.leliukh.labelmanager.features.artist.presentation.models.ListingVO
import com.leliukh.labelmanager.features.artist.presentation.models.ArtistProfileVO
import com.leliukh.labelmanager.features.artist.presentation.models.PriceComparisonVO
import com.leliukh.labelmanager.features.label.domain.models.STARTING_MARKET_VALUE
import com.leliukh.labelmanager.features.label.presentation.mapper.initials
import com.leliukh.labelmanager.features.label.presentation.mapper.toVO

internal fun ArtistDetails.toProfileVO(): ArtistProfileVO {
    val lastDeal = deals.firstOrNull()
    val firstLabel = deals.lastOrNull()?.from ?: label
    return ArtistProfileVO(
        artistId = artist.id,
        firstName = artist.firstName,
        lastName = artist.lastName,
        initials = artist.initials,
        genre = artist.genre,
        countryCode = artist.countryCode,
        age = artist.age,
        birthDate = artist.birthDate,
        hits = artist.hits,
        marketValue = artist.marketValue,
        valueRisePercent = lastDeal
            ?.takeIf { artist.marketValue > it.valueBefore }
            ?.let { percentChange(it.valueBefore, artist.marketValue) },
        labelName = label.name,
        labelCountryCode = label.countryCode,
        isMine = isMine,
        isFavorite = isFavorite,
        listing = artist.listing?.let { listing ->
            ListingVO(
                listingId = listing.id,
                askingPrice = listing.askingPrice,
                listedAt = listing.listedAt,
                priceHistory = listing.priceChanges.toVO(listing.askingPrice),
                priceChangeableAt = listing.priceChanges.changeableAt,
                priceVsValue = PriceComparisonVO(
                    percent = percentChange(artist.marketValue, listing.askingPrice),
                    isAbove = listing.askingPrice > artist.marketValue,
                    isEqual = listing.askingPrice == artist.marketValue,
                ),
            )
        },
        history = deals.map { deal ->
            HistoryEntryVO.Move(
                signedAt = deal.signedAt,
                fromName = deal.from.name,
                fromCountryCode = deal.from.countryCode,
                toName = deal.to.name,
                toCountryCode = deal.to.countryCode,
                price = deal.price,
                valueBefore = deal.valueBefore,
                valueAfter = deal.valueAfter,
                risePercent = percentChange(deal.valueBefore, deal.valueAfter),
            )
        } + HistoryEntryVO.Founding(
            labelName = firstLabel.name,
            labelCountryCode = firstLabel.countryCode,
            value = STARTING_MARKET_VALUE,
        ),
    )
}

/** The listed artist as the buy sheet shows it; null when the artist is not on the market. */
internal fun ArtistProfileVO.toBuyOffer(): BuyOfferVO? = listing?.let {
    BuyOfferVO(
        listingId = it.listingId,
        fullName = "$firstName $lastName",
        initials = initials,
        genre = genre,
        countryCode = countryCode,
        age = age,
        sellerName = labelName,
        askingPrice = it.askingPrice,
        priceHistory = it.priceHistory,
    )
}
