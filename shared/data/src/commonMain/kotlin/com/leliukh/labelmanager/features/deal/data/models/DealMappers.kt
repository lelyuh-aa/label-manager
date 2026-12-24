package com.leliukh.labelmanager.features.deal.data.models

import com.leliukh.labelmanager.contract.dto.market.ListingDto
import com.leliukh.labelmanager.contract.dto.market.PurchaseResultDto
import com.leliukh.labelmanager.features.artist.data.models.toDomain
import com.leliukh.labelmanager.features.deal.domain.models.ListingPrice
import com.leliukh.labelmanager.features.deal.domain.models.Purchase
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import com.leliukh.labelmanager.features.label.data.models.toDomain

internal fun PurchaseResultDto.toDomain(): Purchase = Purchase(
    deal = deal.toDomain(),
    artist = artist.toDomain(),
    budget = budget,
)

internal fun ListingDto.toListingPrice(): ListingPrice = ListingPrice(
    listingId = id,
    askingPrice = askingPrice,
    priceChanges = PriceChanges(
        initialPrice = initialPrice,
        count = priceChangeCount,
        lastChangedAt = priceChangedAt,
        changeableAt = priceChangeableAt,
    ),
)
