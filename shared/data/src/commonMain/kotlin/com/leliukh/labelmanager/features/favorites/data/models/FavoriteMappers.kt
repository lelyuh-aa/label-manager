package com.leliukh.labelmanager.features.favorites.data.models

import com.leliukh.labelmanager.contract.dto.favorite.FavoriteDto
import com.leliukh.labelmanager.features.artist.data.models.toDomain
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.data.db.entity.FavoriteEntity
import com.leliukh.labelmanager.features.favorites.data.db.entity.SyncState
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.label.data.models.toDomain
import com.leliukh.labelmanager.features.label.domain.models.Artist
import com.leliukh.labelmanager.features.label.domain.models.ArtistListing
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

internal fun FavoriteDto.toDomain(): Favorite = Favorite(
    artist = artist.toDomain(),
    label = label.toDomain(),
    addedAt = addedAt,
)

/**
 * @param syncState where the row stands with the server
 */
internal fun Favorite.toEntity(syncState: SyncState): FavoriteEntity = FavoriteEntity(
    artistId = artist.id,
    firstName = artist.firstName,
    lastName = artist.lastName,
    countryCode = artist.countryCode,
    genre = artist.genre,
    birthDateEpochDays = artist.birthDate.toEpochDays().toInt(),
    age = artist.age,
    marketValue = artist.marketValue,
    hits = artist.hits,
    listingId = artist.listing?.id,
    askingPrice = artist.listing?.askingPrice,
    listedAtMillis = artist.listing?.listedAt?.toEpochMilliseconds(),
    initialPrice = artist.listing?.priceChanges?.initialPrice,
    priceChangeCount = artist.listing?.priceChanges?.count,
    priceChangedAtMillis = artist.listing?.priceChanges?.lastChangedAt?.toEpochMilliseconds(),
    priceChangeableAtMillis = artist.listing?.priceChanges?.changeableAt?.toEpochMilliseconds(),
    labelId = label.id,
    labelName = label.name,
    labelCountryCode = label.countryCode,
    addedAtMillis = addedAt.toEpochMilliseconds(),
    syncState = syncState,
)

internal fun FavoriteEntity.toDomain(): Favorite = Favorite(
    artist = Artist(
        id = artistId,
        firstName = firstName,
        lastName = lastName,
        countryCode = countryCode,
        genre = genre,
        birthDate = LocalDate.fromEpochDays(birthDateEpochDays),
        age = age,
        marketValue = marketValue,
        hits = hits,
        listing = toListing(),
    ),
    label = LabelSummary(id = labelId, name = labelName, countryCode = labelCountryCode),
    addedAt = Instant.fromEpochMilliseconds(addedAtMillis),
)

/** Full name of the artist, for messages. */
internal val FavoriteEntity.artistName: String
    get() = "$firstName $lastName"

private fun FavoriteEntity.toListing(): ArtistListing? {
    val id = listingId ?: return null
    val price = askingPrice ?: return null
    val listedAt = listedAtMillis ?: return null
    val firstPrice = initialPrice ?: return null
    val changeCount = priceChangeCount ?: return null
    val changeableAt = priceChangeableAtMillis ?: return null
    return ArtistListing(
        id = id,
        askingPrice = price,
        listedAt = Instant.fromEpochMilliseconds(listedAt),
        priceChanges = PriceChanges(
            initialPrice = firstPrice,
            count = changeCount,
            lastChangedAt = priceChangedAtMillis?.let(Instant::fromEpochMilliseconds),
            changeableAt = Instant.fromEpochMilliseconds(changeableAt),
        ),
    )
}
