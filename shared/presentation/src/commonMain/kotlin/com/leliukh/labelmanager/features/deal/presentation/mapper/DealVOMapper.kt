package com.leliukh.labelmanager.features.deal.presentation.mapper

import com.leliukh.labelmanager.features.deal.domain.models.Purchase
import com.leliukh.labelmanager.features.deal.presentation.models.DealDoneVO
import com.leliukh.labelmanager.features.label.presentation.mapper.initials

/** What the deal-done moment shows after this purchase. */
internal fun Purchase.toDealDone(): DealDoneVO = DealDoneVO(
    artistId = artist.id,
    fullName = "${artist.firstName} ${artist.lastName}",
    initials = artist.initials,
    genre = artist.genre,
    countryCode = artist.countryCode,
    age = artist.age,
    labelName = deal.to.name,
    price = deal.price,
    valueBefore = deal.valueBefore,
    valueAfter = deal.valueAfter,
    budget = budget,
)
