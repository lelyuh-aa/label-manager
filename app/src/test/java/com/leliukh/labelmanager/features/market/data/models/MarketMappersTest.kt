package com.leliukh.labelmanager.features.market.data.models

import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.artist.GenreDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import com.leliukh.labelmanager.contract.dto.market.ListingDto
import com.leliukh.labelmanager.contract.routes.ApiQuery
import com.leliukh.labelmanager.contract.serialization.ApiJson
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import com.leliukh.labelmanager.features.market.domain.models.ListingSort
import com.leliukh.labelmanager.features.market.domain.models.SearchScope
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class MarketMappersTest {

    @Test
    fun `an empty filter sends only the sort order`() {
        assertEquals(mapOf(ApiQuery.SORT to "NEWEST"), ListingFilter().toQuery())
    }

    @Test
    fun `every set filter becomes a query parameter`() {
        val filter = ListingFilter(
            text = "  lions ",
            scope = SearchScope.Labels,
            maxPrice = 2_000_000,
            genres = setOf(Genre.Electronic, Genre.Pop),
            artistCountry = "IT",
            sort = ListingSort.PriceAscending,
        )

        assertEquals(
            mapOf(
                ApiQuery.LABEL_NAME to "lions",
                ApiQuery.MAX_PRICE to "2000000",
                ApiQuery.GENRES to "POP,ELECTRONIC",
                ApiQuery.ARTIST_COUNTRY to "IT",
                ApiQuery.SORT to "PRICE_ASCENDING",
            ),
            filter.toQuery(),
        )
    }

    @Test
    fun `favorites only is sent only when on`() {
        assertEquals("true", ListingFilter(favoritesOnly = true).toQuery()[ApiQuery.FAVORITES_ONLY])
        assertEquals(null, ListingFilter(favoritesOnly = false).toQuery()[ApiQuery.FAVORITES_ONLY])
    }

    @Test
    fun `a listing brings its price history`() {
        val listedAt = Instant.parse("2026-10-25T11:48:00Z")
        val changedAt = Instant.parse("2026-10-25T12:30:00Z")
        val dto = ListingDto(
            id = "listing-1",
            artist = ArtistDto(
                id = "artist-9",
                labelId = "label-2",
                firstName = "Chidi",
                lastName = "Okafor",
                countryCode = "NG",
                genre = GenreDto.HIP_HOP,
                birthDate = LocalDate(2002, 3, 1),
                age = 24,
                marketValue = 1_180_000,
                hits = 0,
            ),
            seller = LabelSummaryDto(id = "label-2", name = "Lagos Sound", countryCode = "NG"),
            askingPrice = 1_350_000,
            listedAt = listedAt,
            initialPrice = 1_450_000,
            priceChangeCount = 2,
            priceChangedAt = changedAt,
            priceChangeableAt = changedAt + 10.minutes,
        )

        val listing = dto.toDomain(myLabelId = "label-1")

        assertEquals(
            PriceChanges(
                initialPrice = 1_450_000,
                count = 2,
                lastChangedAt = changedAt,
                changeableAt = changedAt + 10.minutes,
            ),
            listing.priceChanges,
        )
        assertEquals(listedAt, listing.listedAt)
    }

    @Test
    fun `a listing from an older server counts as never repriced`() {
        val listedAt = Instant.parse("2026-10-25T11:48:00Z")
        val json = """
            {"id":"listing-1","askingPrice":1350000,"listedAt":"$listedAt",
             "seller":{"id":"label-2","name":"Lagos Sound","countryCode":"NG"},
             "artist":{"id":"artist-9","labelId":"label-2","firstName":"Chidi",
              "lastName":"Okafor","countryCode":"NG","genre":"HIP_HOP",
              "birthDate":"2002-03-01","age":24,"marketValue":1180000,"hits":0}}
        """.trimIndent()

        val listing = ApiJson.decodeFromString(ListingDto.serializer(), json).toDomain(null)

        assertEquals(PriceChanges(1_350_000, 0, null, listedAt), listing.priceChanges)
    }
}
