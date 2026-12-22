package com.leliukh.labelmanager.features.activity.data.signal

import com.leliukh.labelmanager.backend.LabelBackendFactory
import com.leliukh.labelmanager.backend.api.ApiRequest
import com.leliukh.labelmanager.contract.dto.auth.AuthResponseDto
import com.leliukh.labelmanager.contract.dto.auth.RegisterRequestDto
import com.leliukh.labelmanager.contract.dto.label.LabelDto
import com.leliukh.labelmanager.contract.dto.market.CreateListingRequestDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.core.session.data.models.toSession
import com.leliukh.labelmanager.core.session.domain.models.AuthSession
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class BackendActivitySignalsTest {

    private val backend = LabelBackendFactory.inMemory(snapshotStorage = null, random = Random(7))
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `listing a favorite signals the label that starred it, and nobody else`() = runTest {
        val seller = register("seller")
        val watcher = register("watcher")
        val stranger = register("stranger")
        val roster = json.decodeFromString<LabelDto>(send(seller, "GET", ApiRoutes.LABEL))
        val artistId = roster.artists.first().id
        send(watcher, "PUT", ApiRoutes.favorite(artistId))
        val counts = listOf(watcher, stranger).map { session ->
            val count = mutableListOf<Unit>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                BackendActivitySignals(backend, FakeSessionRepository(session))
                    .newEvents()
                    .collect { count += it }
            }
            count
        }
        assertEquals("one signal when listening starts", listOf(1, 1), counts.map { it.size })

        val listing = CreateListingRequestDto(artistId = artistId, askingPrice = 1_500_000)
        send(seller, "POST", ApiRoutes.LISTINGS, json.encodeToString(listing))

        assertEquals(listOf(2, 1), counts.map { it.size })
    }

    private suspend fun register(name: String): AuthSession {
        val request = RegisterRequestDto("$name@example.com", "secret123")
        val body = send(null, "POST", ApiRoutes.REGISTER, json.encodeToString(request))
        return json.decodeFromString<AuthResponseDto>(body).toSession()
    }

    private suspend fun send(
        session: AuthSession?,
        method: String,
        path: String,
        body: String? = null,
    ): String {
        val headers = session?.let { mapOf("Authorization" to "Bearer ${it.accessToken}") }
        val response = backend.handle(
            ApiRequest(
                method = method,
                path = "/" + path.removePrefix("/"),
                query = emptyMap(),
                headers = headers.orEmpty(),
                body = body,
            ),
        )
        check(response.status in 200..299) { "$method $path: ${response.status} ${response.body}" }
        return response.body.orEmpty()
    }
}
