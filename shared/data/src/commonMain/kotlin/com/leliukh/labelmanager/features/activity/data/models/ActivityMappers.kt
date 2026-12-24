package com.leliukh.labelmanager.features.activity.data.models

import com.leliukh.labelmanager.contract.dto.activity.ActivityEventDto
import com.leliukh.labelmanager.contract.dto.activity.ActivityTypeDto
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.artist.data.models.toDomain
import com.leliukh.labelmanager.features.label.data.models.toDomain

/**
 * @return the events this version of the app knows, in the same order; events of a newer kind are
 *   left out
 */
internal fun List<ActivityEventDto>.toDomain(): List<ActivityEvent> = mapNotNull { event ->
    event.type.toDomain()?.let(event::toDomain)
}

private fun ActivityEventDto.toDomain(type: ActivityType): ActivityEvent = ActivityEvent(
    id = id,
    type = type,
    occurredAt = occurredAt,
    artistId = artist.id,
    artistName = "${artist.firstName} ${artist.lastName}",
    genre = artist.genre.toDomain(),
    counterparty = counterparty?.toDomain(),
    amount = amount,
    previousAmount = previousAmount,
    valueBefore = valueBefore,
    valueAfter = valueAfter,
    isRead = isRead,
)

private fun ActivityTypeDto.toDomain(): ActivityType? = when (this) {
    ActivityTypeDto.ARTIST_BOUGHT -> ActivityType.ArtistBought

    ActivityTypeDto.ARTIST_SOLD -> ActivityType.ArtistSold

    ActivityTypeDto.ARTIST_LISTED -> ActivityType.ArtistListed

    ActivityTypeDto.ARTIST_UNLISTED -> ActivityType.ArtistUnlisted

    ActivityTypeDto.ARTIST_REPRICED -> ActivityType.ArtistRepriced

    ActivityTypeDto.FAVORITE_LISTED -> ActivityType.FavoriteListed

    ActivityTypeDto.FAVORITE_SOLD -> ActivityType.FavoriteSold

    ActivityTypeDto.FAVORITE_UNLISTED -> ActivityType.FavoriteUnlisted

    ActivityTypeDto.FAVORITE_REPRICED -> ActivityType.FavoriteRepriced

    ActivityTypeDto.UNKNOWN -> null
}
