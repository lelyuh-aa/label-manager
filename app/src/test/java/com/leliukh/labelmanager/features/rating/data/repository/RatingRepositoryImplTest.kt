package com.leliukh.labelmanager.features.rating.data.repository

import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import com.leliukh.labelmanager.contract.dto.rating.RatingDto
import com.leliukh.labelmanager.contract.dto.rating.RatingEntryDto
import com.leliukh.labelmanager.contract.dto.rating.RatingsDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.contract.serialization.ApiJson
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import com.leliukh.labelmanager.core.network.data.createApiClient
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.rating.data.api.RatingApi
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class RatingRepositoryImplTest {

    private val lagos = LabelSummaryDto(id = "label-2", name = "Lagos Sound", countryCode = "NG")
    private val rhein =
        LabelSummaryDto(id = "label-1", name = "Rhein Valley Records", countryCode = "DE")

    @Test
    fun `ratings are requested as the signed-in user`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val repository = repository { request ->
            requests += request
            respondRatings(ratings(own = entry(2, rhein, 10)))
        }

        repository.getRatings()

        assertEquals(ApiRoutes.RATINGS, requests.single().url.encodedPath)
        assertEquals("Bearer access", requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun `every rating keeps its own values`() = runTest {
        val repository = repository { respondRatings(ratings(own = entry(2, rhein, 10))) }

        val ratings = (repository.getRatings() as ApiResult.Success).data

        assertEquals(Instant.parse("2026-10-26T10:00:00Z"), ratings.calculatedAt)
        assertEquals(25, ratings.labelCount)
        assertEquals(
            listOf(96L, 48_200_000L, -300_000L, 12L),
            listOf(ratings.overall, ratings.netWorth, ratings.tradingProfit, ratings.activity)
                .map { it.top.first().value },
        )
    }

    @Test
    fun `the user's label is marked in the top and as the own entry`() = runTest {
        val repository = repository { respondRatings(ratings(own = entry(2, rhein, 10))) }

        val overall = (repository.getRatings() as ApiResult.Success).data.overall

        assertEquals(listOf(false, true), overall.top.map { it.isMine })
        assertEquals(listOf(3, null), overall.top.map { it.positionChange })
        assertEquals(overall.top.last(), overall.own)
    }

    @Test
    fun `without an own label nothing is marked`() = runTest {
        val repository = repository { respondRatings(ratings(own = null)) }

        val overall = (repository.getRatings() as ApiResult.Success).data.overall

        assertNull(overall.own)
        assertEquals(listOf(false, false), overall.top.map { it.isMine })
    }

    @Test
    fun `a lost connection is a network error`() = runTest {
        val repository = repository { throw IOException("offline") }

        val result = repository.getRatings()

        assertTrue(result is ApiResult.Failure)
        assertEquals(ApiError.Network, (result as ApiResult.Failure).error)
    }

    private fun repository(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): RatingRepositoryImpl {
        val client = createApiClient(
            engine = MockEngine(handler),
            endpoint = ApiEndpoint("http://label.test/"),
            sessionRepository = FakeSessionRepository(testSession()),
            isLoggingEnabled = false,
        )
        return RatingRepositoryImpl(RatingApi(client))
    }

    private fun MockRequestHandleScope.respondRatings(ratings: RatingsDto) = respond(
        content = ApiJson.encodeToString(RatingsDto.serializer(), ratings),
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )

    private fun ratings(own: RatingEntryDto?) = RatingsDto(
        calculatedAt = Instant.parse("2026-10-26T10:00:00Z"),
        labelCount = 25,
        overall = rating(96, own),
        netWorth = rating(48_200_000, own),
        tradingProfit = rating(-300_000, own),
        activity = rating(12, own),
    )

    private fun rating(best: Long, own: RatingEntryDto?) = RatingDto(
        top = listOf(entry(1, lagos, best, positionChange = 3), entry(2, rhein, 10)),
        own = own,
    )

    private fun entry(
        position: Int,
        label: LabelSummaryDto,
        value: Long,
        positionChange: Int? = null,
    ) = RatingEntryDto(position, label, value, positionChange)
}
