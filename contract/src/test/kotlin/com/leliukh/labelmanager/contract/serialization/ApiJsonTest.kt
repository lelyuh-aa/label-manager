package com.leliukh.labelmanager.contract.serialization

import com.leliukh.labelmanager.contract.dto.activity.ActivityTypeDto
import com.leliukh.labelmanager.contract.dto.auth.AuthResponseDto
import com.leliukh.labelmanager.contract.dto.auth.UserDto
import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.artist.GenreDto
import com.leliukh.labelmanager.contract.dto.favorite.FavoriteDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import com.leliukh.labelmanager.contract.dto.market.ListingDto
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
