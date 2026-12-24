package com.leliukh.labelmanager.features.favorites.data.db.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.leliukh.labelmanager.features.label.domain.models.Genre

/** Where a favorite stands between the device and the server. */
public enum class SyncState {
    /** The server has it. */
    SYNCED,

    /** Added on the device; the server does not know yet. */
    PENDING_ADD,

    /** Removed on the device; the server still has it. Hidden from the screens. */
    PENDING_REMOVE,
}

/**
 * A favorite of the signed-in user with everything the Favorites screen shows, so it works
 * offline.
 *
 * @property artistId id of the artist; one row per artist
 * @property firstName artist's first name
 * @property lastName artist's last name
 * @property countryCode artist's ISO 3166-1 alpha-2 nationality
 * @property genre artist's genre, stored by name
 * @property birthDateEpochDays artist's date of birth as days since 1970-01-01
 * @property age artist's age in full years when last loaded
 * @property marketValue artist's market value in whole US dollars
 * @property hits artist's career hits
 * @property listingId id of the open listing; null when the artist is not for sale
 * @property askingPrice asking price of the open listing
 * @property listedAtMillis when the artist was listed, in epoch milliseconds
 * @property initialPrice asking price at the moment of listing
 * @property priceChangeCount how many times the seller changed the price
 * @property priceChangedAtMillis when the price last changed, in epoch milliseconds; null while it
 *   is the initial one
 * @property priceChangeableAtMillis earliest moment the seller may change the price again, in
 *   epoch milliseconds
 * @property labelId id of the label that owns the artist
 * @property labelName name of that label
 * @property labelCountryCode country of that label
 * @property addedAtMillis when the artist was added, in epoch milliseconds
 * @property syncState where the row stands with the server
 */
@Entity(tableName = "favorites", indices = [Index("syncState"), Index("addedAtMillis")])
public data class FavoriteEntity(
    @PrimaryKey val artistId: String,
    val firstName: String,
    val lastName: String,
    val countryCode: String,
    val genre: Genre,
    val birthDateEpochDays: Int,
    val age: Int,
    val marketValue: Long,
    val hits: Int,
    val listingId: String?,
    val askingPrice: Long?,
    val listedAtMillis: Long?,
    val initialPrice: Long?,
    val priceChangeCount: Int?,
    val priceChangedAtMillis: Long?,
    val priceChangeableAtMillis: Long?,
    val labelId: String,
    val labelName: String,
    val labelCountryCode: String,
    val addedAtMillis: Long,
    val syncState: SyncState,
)

/**
 * The state of one favorite, without the artist data.
 *
 * @property artistId id of the artist
 * @property syncState where the row stands with the server
 */
public data class FavoriteState(
    val artistId: String,
    val syncState: SyncState,
)
