package com.leliukh.labelmanager.features.favorites.data.repository

import androidx.paging.testing.asSnapshot
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.artist.GenreDto
import com.leliukh.labelmanager.contract.dto.common.PageDto
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.contract.dto.error.ErrorDto
import com.leliukh.labelmanager.contract.dto.favorite.FavoriteDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import com.leliukh.labelmanager.contract.serialization.ApiJson
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import com.leliukh.labelmanager.core.network.data.createApiClient
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.data.api.FavoritesApi
import com.leliukh.labelmanager.features.favorites.data.db.FavoritesDatabase
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.Duration.Companion.minutes
import com.leliukh.labelmanager.features.label.domain.repository.testArtistListing

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FavoritesRepositoryImplTest {

    private val database = Room
        .inMemoryDatabaseBuilder<FavoritesDatabase>(RuntimeEnvironment.getApplication())
        .setDriver(BundledSQLiteDriver())
        .build()
    private val sent = mutableListOf<String>()
    private var server: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = {
        respond("", HttpStatusCode.NoContent)
    }
    private val now = Instant.parse("2026-10-26T12:00:00Z")
    private val repository = FavoritesRepositoryImpl(
        api = FavoritesApi(
            createApiClient(
                engine = MockEngine { request ->
                    sent += "${request.method.value} ${request.url.encodedPath}"
                    server(request)
                },
                endpoint = ApiEndpoint("http://label.test/"),
                sessionRepository = FakeSessionRepository(),
                logger = null,
            ),
        ),
        dao = database.favoritesDao(),
        clock = object : Clock {
            override fun now(): Instant = now
        },
    )
    private val lagos = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG")

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `a change shows at once and is sent with the next sync`() = runTest {
        repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = true)

        assertEquals(mapOf("a1" to true), repository.favoriteStates().first())
        assertEquals(1, repository.count().first())
        assertEquals(listOf("a1"), repository.favorites().asSnapshot().map { it.artist.id })

        val result = repository.syncPending()

        assertTrue(result.isComplete)
        assertEquals(1, result.sentCount)
        assertEquals(listOf("PUT /api/v1/favorites/a1"), sent)
        assertTrue(database.favoritesDao().pending().isEmpty())
    }

    @Test
    fun `favorites for sale come first`() = runTest {
        val listing = testArtistListing("listing-1", 900_000, now)
        repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = true)
        repository.setFavorite(testArtist(id = "a2", listing = listing), lagos, isFavorite = true)

        val shown = repository.favorites().asSnapshot()

        assertEquals(listOf("a2", "a1"), shown.map { it.artist.id })
        assertEquals(listing, shown.first().artist.listing)
    }

    @Test
    fun `a favorite keeps its listing's price history`() = runTest {
        val listing = testArtistListing("listing-1", 900_000, now).let {
            it.copy(
                priceChanges = it.priceChanges.copy(
                    initialPrice = 1_000_000,
                    count = 1,
                    lastChangedAt = now,
                    changeableAt = now + 10.minutes,
                ),
            )
        }
        repository.setFavorite(testArtist(id = "a1", listing = listing), lagos, isFavorite = true)

        assertEquals(listing, repository.favorites().asSnapshot().single().artist.listing)
    }

    @Test
    fun `a network failure keeps the change waiting`() = runTest {
        server = { throw IOException("offline") }
        repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = true)

        val result = repository.syncPending()

        assertFalse(result.isComplete)
        assertEquals(1, database.favoritesDao().pending().size)
        assertEquals(mapOf("a1" to true), repository.favoriteStates().first())
    }

    @Test
    fun `a refused add is undone and reported`() = runTest {
        server = { error(HttpStatusCode.Conflict, ErrorCodeDto.CANNOT_FAVORITE_OWN_ARTIST) }
        val artist = testArtist(id = "a1", firstName = "Chidi", lastName = "Okafor")
        repository.setFavorite(artist, lagos, isFavorite = true)

        val result = repository.syncPending()

        val rejection =
            FavoriteRejection("a1", "Chidi Okafor", wasAdding = true, ErrorCodeDto.CANNOT_FAVORITE_OWN_ARTIST)
        assertTrue(result.isComplete)
        assertEquals(listOf(rejection), result.rejections)
        assertEquals(listOf(rejection), repository.rejections.value)
        assertEquals(mapOf("a1" to false), repository.favoriteStates().first())
        assertEquals(0, repository.count().first())

        repository.acknowledgeRejections()

        assertTrue(repository.rejections.value.isEmpty())
    }

    @Test
    fun `a tap during a request is sent after it and wins`() = runTest {
        repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = true)
        var tapped = false
        server = {
            if (!tapped) {
                tapped = true
                repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = false)
            }
            respond("", HttpStatusCode.NoContent)
        }

        repository.syncPending()

        assertEquals(listOf("PUT /api/v1/favorites/a1", "DELETE /api/v1/favorites/a1"), sent)
        assertEquals(mapOf("a1" to false), repository.favoriteStates().first())
        assertEquals(0, repository.count().first())
    }

    @Test
    fun `removing a favorite the device has not loaded yet still reaches the server`() = runTest {
        repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = false)

        assertEquals(mapOf("a1" to false), repository.favoriteStates().first())

        repository.syncPending()

        assertEquals(listOf("DELETE /api/v1/favorites/a1"), sent)
        assertEquals(mapOf("a1" to false), repository.favoriteStates().first())
    }

    @Test
    fun `removing a stored favorite by its id is sent with the next sync`() = runTest {
        repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = true)
        repository.syncPending()
        sent.clear()

        assertTrue(repository.removeFavorite("a1"))

        assertEquals(mapOf("a1" to false), repository.favoriteStates().first())
        repository.syncPending()
        assertEquals(listOf("DELETE /api/v1/favorites/a1"), sent)
    }

    @Test
    fun `removing by id an artist the device does not keep records nothing`() = runTest {
        assertFalse(repository.removeFavorite("a1"))

        assertTrue(database.favoritesDao().pending().isEmpty())
    }

    @Test
    fun `a refresh loads every page and keeps changes still waiting`() = runTest {
        server = { request ->
            val second = request.url.parameters["cursor"] == "page-2"
            val page =
                if (second) {
                    PageDto(listOf(favorite("s2", "2026-10-24T10:00:00Z")), nextCursor = null, totalCount = 2)
                } else {
                    PageDto(listOf(favorite("s1", "2026-10-25T10:00:00Z")), nextCursor = "page-2", totalCount = 2)
                }
            respond(
                content = ApiJson.encodeToString(PageDto.serializer(FavoriteDto.serializer()), page),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        repository.setFavorite(testArtist(id = "local"), lagos, isFavorite = true)
        repository.setFavorite(testArtist(id = "s2"), lagos, isFavorite = false)

        assertEquals(ApiResult.Success(Unit), repository.refresh())

        val shown = repository.favorites().asSnapshot()
        assertEquals(listOf("local", "s1"), shown.map { it.artist.id })
        assertEquals("Garonne Records", shown[1].label.name)
        assertEquals(Instant.parse("2026-10-25T10:00:00Z"), shown[1].addedAt)
        assertEquals(mapOf("local" to true, "s1" to true, "s2" to false), repository.favoriteStates().first())
    }

    @Test
    fun `forgetting and clearing remove favorites without a request`() = runTest {
        repository.setFavorite(testArtist(id = "a1"), lagos, isFavorite = true)
        repository.setFavorite(testArtist(id = "a2"), lagos, isFavorite = true)

        repository.forget("a1")

        assertEquals(mapOf("a1" to false, "a2" to true), repository.favoriteStates().first())

        repository.clear()

        assertTrue(repository.favoriteStates().first().isEmpty())
        assertTrue(sent.isEmpty())
    }

    private fun MockRequestHandleScope.error(status: HttpStatusCode, code: ErrorCodeDto) =
        respondError(
            status = status,
            content = ApiJson.encodeToString(ErrorDto.serializer(), ErrorDto(code, "refused")),
            headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )

    private fun favorite(artistId: String, addedAt: String) = FavoriteDto(
        artist = ArtistDto(
            id = artistId,
            labelId = "label-3",
            firstName = "Théo",
            lastName = "Marchand",
            countryCode = "FR",
            genre = GenreDto.ROCK,
            birthDate = LocalDate(2000, 2, 1),
            age = 26,
            marketValue = 1_200_000,
            hits = 2,
        ),
        label = LabelSummaryDto(id = "label-3", name = "Garonne Records", countryCode = "FR"),
        addedAt = Instant.parse(addedAt),
    )
}
