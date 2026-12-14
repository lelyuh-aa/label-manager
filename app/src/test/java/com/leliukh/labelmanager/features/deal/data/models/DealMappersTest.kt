package com.leliukh.labelmanager.features.deal.data.models

import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.artist.GenreDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import com.leliukh.labelmanager.contract.dto.market.ListingDto
import com.leliukh.labelmanager.features.deal.domain.models.ListingPrice
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DealMappersTest {

    private val listedAt = Instant.parse("2026-10-25T11:48:00Z")
    private val changedAt = Instant.parse("2026-10-25T12:30:00Z")

    @Test
    fun `a reloaded listing brings its price now and its history`() {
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
            askingPrice = 1_600_000,
            listedAt = listedAt,
            initialPrice = 1_450_000,
            priceChangeCount = 1,
            priceChangedAt = changedAt,
            priceChangeableAt = changedAt + 10.minutes,
        )

        assertEquals(
            ListingPrice(
                listingId = "listing-1",
                askingPrice = 1_600_000,
                priceChanges = PriceChanges(
                    initialPrice = 1_450_000,
                    count = 1,
                    lastChangedAt = changedAt,
                    changeableAt = changedAt + 10.minutes,
                ),
            ),
            dto.toListingPrice(),
        )
    }
}
