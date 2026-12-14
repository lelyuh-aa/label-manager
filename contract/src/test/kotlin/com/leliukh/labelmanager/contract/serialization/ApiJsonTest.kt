package com.leliukh.labelmanager.contract.serialization

import com.leliukh.labelmanager.contract.dto.activity.ActivityTypeDto
import com.leliukh.labelmanager.contract.dto.auth.AuthResponseDto
import com.leliukh.labelmanager.contract.dto.auth.UserDto
import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.artist.GenreDto
import com.leliukh.labelmanager.contract.dto.favorite.FavoriteDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import com.leliukh.labelmanager.contract.dto.market.ListingDto
import com.leliukh.labelmanager.contract.dto.rating.RatingDto
import com.leliukh.labelmanager.contract.dto.rating.RatingEntryDto
import com.leliukh.labelmanager.contract.dto.rating.RatingsDto
import com.leliukh.labelmanager.contract.dto.reference.Countries
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class ApiJsonTest {

    @Test
    fun `instants and dates are written as ISO 8601 strings`() {
        val json = ApiJson.encodeToString(AuthResponseDto.serializer(), authResponse)

        assertTrue(json.contains("\"accessTokenExpiresAt\":\"2026-10-25T12:00:00Z\""))
        assertEquals(authResponse, ApiJson.decodeFromString(AuthResponseDto.serializer(), json))
    }

    @Test
    fun `null fields are omitted and unknown fields are ignored`() {
        val json = ApiJson.encodeToString(ArtistDto.serializer(), artist)

        assertFalse(json.contains("listing"))
        val withExtraField = json.dropLast(1) + ",\"trackNumber\":7}"
        assertNull(ApiJson.decodeFromString(ArtistDto.serializer(), withExtraField).listing)
    }

    @Test
    fun `isFavorite is false when an older server leaves it out`() {
        val listing = ListingDto(
            id = "listing-1",
            artist = artist,
            seller = seller,
            askingPrice = 1_200_000,
            listedAt = Instant.parse("2026-10-25T12:00:00Z"),
        )
        val json = ApiJson.encodeToString(ListingDto.serializer(), listing)
            .replace(",\"isFavorite\":false", "")

        assertFalse(json.contains("isFavorite"))
        assertFalse(ApiJson.decodeFromString(ListingDto.serializer(), json).isFavorite)
    }

    @Test
    fun `a listing of an older server has its asking price as the unchanged initial one`() {
        val json = """{"id":"listing-1","artist":${ApiJson.encodeToString(ArtistDto.serializer(), artist)},""" +
            """"seller":${ApiJson.encodeToString(LabelSummaryDto.serializer(), seller)},""" +
            """"askingPrice":1200000,"listedAt":"2026-10-25T12:00:00Z"}"""

        val listing = ApiJson.decodeFromString(ListingDto.serializer(), json)

        assertEquals(1_200_000L, listing.initialPrice)
        assertEquals(0, listing.priceChangeCount)
        assertNull(listing.priceChangedAt)
        assertEquals(listing.listedAt, listing.priceChangeableAt)
    }

    @Test
    fun `a repriced listing keeps its price history`() {
        val listing = ListingDto(
            id = "listing-1",
            artist = artist,
            seller = seller,
            askingPrice = 1_080_000,
            listedAt = Instant.parse("2026-10-25T12:00:00Z"),
            initialPrice = 1_200_000,
            priceChangeCount = 1,
            priceChangedAt = Instant.parse("2026-10-26T12:00:00Z"),
            priceChangeableAt = Instant.parse("2026-10-26T12:10:00Z"),
        )
        val json = ApiJson.encodeToString(ListingDto.serializer(), listing)

        assertTrue(json.contains("\"initialPrice\":1200000"))
        assertEquals(listing, ApiJson.decodeFromString(ListingDto.serializer(), json))
    }

    @Test
    fun `a favorite keeps its artist, label and time`() {
        val favorite = FavoriteDto(
            artist = artist,
            label = seller,
            addedAt = Instant.parse("2026-10-25T12:30:00Z"),
        )
        val json = ApiJson.encodeToString(FavoriteDto.serializer(), favorite)

        assertTrue(json.contains("\"addedAt\":\"2026-10-25T12:30:00Z\""))
        assertEquals(favorite, ApiJson.decodeFromString(FavoriteDto.serializer(), json))
    }

    @Test
    fun `an activity type of a newer server is read as unknown`() {
        val serializer = ActivityTypeDto.serializer()
        val types = ActivityTypeDto.entries

        assertEquals(
            types,
            types.map { ApiJson.decodeFromString(serializer, ApiJson.encodeToString(serializer, it)) },
        )
        assertEquals(
            ActivityTypeDto.UNKNOWN,
            ApiJson.decodeFromString(serializer, "\"SOMETHING_NEW\""),
        )
    }

    @Test
    fun `ratings keep the top labels, the own label and the position changes`() {
        val json = ApiJson.encodeToString(RatingsDto.serializer(), ratings)

        assertTrue(json.contains("\"calculatedAt\":\"2026-10-25T12:00:00Z\""))
        assertTrue(json.contains("\"positionChange\":-2"))
        assertEquals(ratings, ApiJson.decodeFromString(RatingsDto.serializer(), json))
    }

    @Test
    fun `a rating leaves out the own label of a guest and the change of a new label`() {
        val entry = RatingEntryDto(position = 1, label = seller, value = 0)
        val rating = RatingDto(top = listOf(entry))
        val json = ApiJson.encodeToString(RatingDto.serializer(), rating)

        assertFalse(json.contains("own"))
        assertFalse(json.contains("positionChange"))
        assertEquals(rating, ApiJson.decodeFromString(RatingDto.serializer(), json))
    }

    @Test
    fun `country codes are unique and sorted by name`() {
        val codes = Countries.all.map { it.code }

        assertEquals(codes.size, codes.toSet().size)
        assertEquals(Countries.all.sortedBy { it.name }, Countries.all)
        assertEquals("Germany", Countries.find("DE")?.name)
    }

    private val authResponse = AuthResponseDto(
        accessToken = "access",
        accessTokenExpiresAt = Instant.parse("2026-10-25T12:00:00Z"),
        refreshToken = "refresh",
        user = UserDto(id = "user-1", email = "producer@example.com", labelId = "label-1"),
    )

    private val seller = LabelSummaryDto(id = "label-2", name = "Lagos Sound", countryCode = "NG")

    private val ratings = RatingsDto(
        calculatedAt = Instant.parse("2026-10-25T12:00:00Z"),
        labelCount = 25,
        overall = rating(value = 88, positionChange = 3),
        netWorth = rating(value = 14_240_000, positionChange = -2),
        tradingProfit = rating(value = -350_000, positionChange = 0),
        activity = rating(value = 6, positionChange = null),
    )

    private fun rating(value: Long, positionChange: Int?): RatingDto {
        val entry = RatingEntryDto(
            position = 1,
            label = seller,
            value = value,
            positionChange = positionChange,
        )
        return RatingDto(top = listOf(entry), own = entry)
    }

    private val artist = ArtistDto(
        id = "artist-1",
        labelId = "label-1",
        firstName = "Lukas",
        lastName = "Brenner",
        countryCode = "DE",
        genre = GenreDto.POP,
        birthDate = LocalDate(1999, 3, 14),
        age = 27,
        marketValue = 1_000_000,
        hits = 0,
    )
}
