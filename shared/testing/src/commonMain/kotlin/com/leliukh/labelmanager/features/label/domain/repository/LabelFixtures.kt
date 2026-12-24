package com.leliukh.labelmanager.features.label.domain.repository

import com.leliukh.labelmanager.features.label.domain.models.Artist
import com.leliukh.labelmanager.features.label.domain.models.ArtistListing
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import com.leliukh.labelmanager.features.label.domain.models.Label
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * A new label of `label-1` with four artists of every genre.
 *
 * @param artists the roster
 */
public fun testLabel(artists: List<Artist> = testRoster()): Label = Label(
    id = "label-1",
    name = "Rhein Valley Records",
    countryCode = "DE",
    budget = 3_000_000,
    value = artists.sumOf { it.marketValue },
    artists = artists,
)

/** 16 artists, four of every genre, all worth $1M. */
public fun testRoster(): List<Artist> = Genre.entries.flatMap { genre ->
    List(4) { index -> testArtist(id = "$genre-$index", genre = genre) }
}

/**
 * @param id artist id
 * @param firstName first name
 * @param lastName last name
 * @param genre playing genre
 * @param marketValue market value
 * @param listing open listing
 */
public fun testArtist(
    id: String = "artist-1",
    firstName: String = "First",
    lastName: String = "Last",
    genre: Genre = Genre.Rock,
    marketValue: Long = 1_000_000,
    listing: ArtistListing? = null,
): Artist = Artist(
    id = id,
    firstName = firstName,
    lastName = lastName,
    countryCode = "DE",
    genre = genre,
    birthDate = LocalDate(2000, 1, 1),
    age = 26,
    marketValue = marketValue,
    hits = 0,
    listing = listing,
)

/**
 * A listing whose price never changed.
 *
 * @param askingPrice the asking price, also the initial one
 * @param listedAt moment of listing, from which the price may change
 */
public fun unchangedPrice(askingPrice: Long, listedAt: Instant): PriceChanges = PriceChanges(
    initialPrice = askingPrice,
    count = 0,
    lastChangedAt = null,
    changeableAt = listedAt,
)

/**
 * An open listing whose price never changed.
 *
 * @param id listing id
 * @param askingPrice the asking price, also the initial one
 * @param listedAt moment of listing
 */
public fun testArtistListing(id: String, askingPrice: Long, listedAt: Instant): ArtistListing = ArtistListing(
    id = id,
    askingPrice = askingPrice,
    listedAt = listedAt,
    priceChanges = unchangedPrice(askingPrice, listedAt),
)
