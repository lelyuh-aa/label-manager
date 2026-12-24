package com.leliukh.labelmanager.features.label.data.repository

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.artist.GenreDto
import com.leliukh.labelmanager.contract.dto.artist.ListingSummaryDto
import com.leliukh.labelmanager.contract.dto.label.LabelDto
import com.leliukh.labelmanager.contract.serialization.ApiJson
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import com.leliukh.labelmanager.core.network.data.createApiClient
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.features.label.data.api.LabelApi
import com.leliukh.labelmanager.features.label.data.db.LabelDatabase
import com.leliukh.labelmanager.features.label.domain.models.ArtistListing
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LabelRepositoryImplTest {

    private val database = Room
        .inMemoryDatabaseBuilder<LabelDatabase>(RuntimeEnvironment.getApplication())
        .setDriver(BundledSQLiteDriver())
        .build()
    private var served = label(artists = listOf(artist("p1"), artist("p2")))
    private val now = Instant.parse("2026-10-26T12:00:00Z")
    private val repository = LabelRepositoryImpl(
        api = LabelApi(
            createApiClient(
                engine = MockEngine {
                    respond(
                        content = ApiJson.encodeToString(LabelDto.serializer(), served),
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                },
                endpoint = ApiEndpoint("http://label.test/"),
                sessionRepository = FakeSessionRepository(),
                logger = null,
            ),
        ),
        dao = database.labelDao(),
        clock = object : Clock {
            override fun now(): Instant = now
        },
    )

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a refresh caches the label with its roster and the sync time`() = runTest {
        repository.refreshLabel()

        val cached = repository.observeLabel("label-1").first()
        assertEquals(listOf("p1", "p2"), cached?.label?.artists?.map { it.id })
        assertEquals(LocalDate(2001, 5, 17), cached?.label?.artists?.first()?.birthDate)
        assertEquals(now, cached?.syncedAt)
    }

    @Test
    fun `a listed artist keeps the listing's price history in the cache`() = runTest {
        val listedAt = Instant.parse("2026-10-25T10:00:00Z")
        val changedAt = Instant.parse("2026-10-25T14:00:00Z")
        served = label(
            artists = listOf(
                artist("p1").copy(
                    listing = ListingSummaryDto(
                        id = "l1",
                        askingPrice = 1_500_000,
                        listedAt = listedAt,
                        initialPrice = 1_600_000,
                        priceChangeCount = 2,
                        priceChangedAt = changedAt,
                        priceChangeableAt = changedAt + 10.minutes,
                    ),
                ),
            ),
        )

        repository.refreshLabel()

        val listing = repository.observeLabel("label-1").first()?.label?.artists?.single()?.listing
        assertEquals(
            ArtistListing(
                id = "l1",
                askingPrice = 1_500_000,
                listedAt = listedAt,
                priceChanges = PriceChanges(
                    initialPrice = 1_600_000,
                    count = 2,
                    lastChangedAt = changedAt,
                    changeableAt = changedAt + 10.minutes,
                ),
            ),
            listing,
        )
    }

    @Test
    fun `an artist who left the label disappears from the cache`() = runTest {
        repository.refreshLabel()
        served = label(artists = listOf(artist("p2")))

        repository.refreshLabel()

        val artists = repository.observeLabel("label-1").first()?.label?.artists
        assertEquals(listOf("p2"), artists?.map { it.id })
    }

    @Test
    fun `clearing the cache forgets the label`() = runTest {
        repository.refreshLabel()

        repository.clearCache()

        assertNull(repository.observeLabel("label-1").first())
    }

    private fun label(artists: List<ArtistDto>) = LabelDto(
        id = "label-1",
        name = "Rhein Valley Records",
        countryCode = "DE",
        budget = 3_000_000,
        value = artists.sumOf { it.marketValue },
        artists = artists,
    )

    private fun artist(id: String) = ArtistDto(
        id = id,
        labelId = "label-1",
        firstName = "Lukas",
        lastName = "Brenner",
        countryCode = "DE",
        genre = GenreDto.POP,
        birthDate = LocalDate(2001, 5, 17),
        age = 25,
        marketValue = 1_000_000,
        hits = 0,
    )
}
