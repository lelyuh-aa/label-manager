package com.leliukh.labelmanager.features.rating.data.models

import com.leliukh.labelmanager.contract.dto.rating.RatingDto
import com.leliukh.labelmanager.contract.dto.rating.RatingEntryDto
import com.leliukh.labelmanager.contract.dto.rating.RatingsDto
import com.leliukh.labelmanager.features.artist.data.models.toDomain
import com.leliukh.labelmanager.features.rating.domain.models.Rating
import com.leliukh.labelmanager.features.rating.domain.models.RatingEntry
import com.leliukh.labelmanager.features.rating.domain.models.Ratings

internal fun RatingsDto.toDomain(): Ratings = Ratings(
    calculatedAt = calculatedAt,
    labelCount = labelCount,
    overall = overall.toDomain(),
    netWorth = netWorth.toDomain(),
    tradingProfit = tradingProfit.toDomain(),
    activity = activity.toDomain(),
)

internal fun RatingDto.toDomain(): Rating = Rating(
    top = top.map { it.toDomain(myLabelId = own?.label?.id) },
    own = own?.let { it.toDomain(myLabelId = it.label.id) },
)

/**
 * @param myLabelId id of the signed-in user's label, to tell it from others
 */
internal fun RatingEntryDto.toDomain(myLabelId: String?): RatingEntry = RatingEntry(
    position = position,
    label = label.toDomain(),
    value = value,
    positionChange = positionChange,
    isMine = label.id == myLabelId,
)
