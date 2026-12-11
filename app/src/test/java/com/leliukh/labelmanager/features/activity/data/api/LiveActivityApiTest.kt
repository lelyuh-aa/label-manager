package com.leliukh.labelmanager.features.activity.data.api

import com.leliukh.labelmanager.contract.dto.auth.AuthResponseDto
import com.leliukh.labelmanager.contract.dto.auth.UserDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.contract.routes.LiveMessages
import com.leliukh.labelmanager.contract.serialization.ApiJson
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import com.leliukh.labelmanager.core.network.data.createApiClient
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.send
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The real transport of the remote flavor against a small server on this machine. */
class LiveActivityApiTest {

    private val sessions = FakeSessionRepository(testSession("access", "refresh"))
    private val sentTokens = CopyOnWriteArrayList<String?>()
    private val refreshes = AtomicInteger()
    private var isRefreshAccepted = true
    private var onConnected: suspend DefaultWebSocketServerSession.() -> Unit = {}

    private val server = embeddedServer(Netty, port = 0) {
        install(WebSockets)
        routing {
            post(ApiRoutes.REFRESH) {
                val isFirst = refreshes.incrementAndGet() == 1
                if (isRefreshAccepted && isFirst) {
                    call.respondText(
                        ApiJson.encodeToString(AuthResponseDto.serializer(), refreshed),
                        ContentType.Application.Json,
                    )
                } else {
                    call.respondText(
                        """{"code":"UNAUTHORIZED","message":"Expired"}""",
                        ContentType.Application.Json,
                        HttpStatusCode.Unauthorized,
                    )
                }
            }
            get(ApiRoutes.ACTIVITY) {
                val isExpired = call.request.headers[HttpHeaders.Authorization] == "Bearer expired"
                call.respond(if (isExpired) HttpStatusCode.Unauthorized else HttpStatusCode.OK)
            }
            route(ApiRoutes.ACTIVITY_LIVE) {
                install(
                    createRouteScopedPlugin("Access") {
                        onCall { call ->
                            val token = call.request.headers[HttpHeaders.Authorization]
                            sentTokens += token
                            if (token == "Bearer expired") {
                                call.respond(HttpStatusCode.Unauthorized)
                            }
                        }
                    },
                )
                webSocket { onConnected() }
            }
        }
    }.start()

    private val client = createApiClient(
        engine = OkHttp.create(),
        endpoint = endpoint(),
        sessionRepository = sessions,
        isLoggingEnabled = false,
    )
    private val api = LiveActivityApi(client, endpoint())

    @After
    fun tearDown() {
        client.close()
        server.stop(gracePeriodMillis = 0, timeoutMillis = 1_000)
    }

    @Test
    fun `every known message is passed on until the server ends the connection`() = live {
        onConnected = {
            send(LiveMessages.NEW_ACTIVITY)
            send("SOMETHING_FROM_THE_FUTURE")
            send(LiveMessages.NEW_ACTIVITY)
        }
        var messages = 0

        api.listen { messages++ }

        assertEquals(2, messages)
        assertEquals(listOf("Bearer access"), sentTokens)
    }

    @Test
    fun `an expired token is refreshed and the connection opened with the new one`() = live {
        sessions.save(testSession("expired", "refresh"))
        onConnected = { send(LiveMessages.NEW_ACTIVITY) }
        var messages = 0

        api.listen { messages++ }

        assertEquals(1, messages)
        assertEquals(listOf("Bearer expired", "Bearer new-access"), sentTokens)
        assertEquals(1, refreshes.get())
        assertEquals("new-refresh", sessions.state.value?.refreshToken)
    }

    /** The server accepts a refresh token once, as the real one does. */
    @Test
    fun `connecting while other requests refresh the token keeps the user signed in`() = live {
        sessions.save(testSession("expired", "refresh"))
        onConnected = { send(LiveMessages.NEW_ACTIVITY) }
        var messages = 0

        val requests = List(5) { async(Dispatchers.IO) { client.get(ApiRoutes.ACTIVITY).status } }
        val connection = launch(Dispatchers.IO) { api.listen { messages++ } }

        assertEquals(List(5) { HttpStatusCode.OK }, requests.awaitAll())
        connection.join()
        assertEquals(1, messages)
        assertEquals(1, refreshes.get())
        assertEquals("new-access", sessions.state.value?.accessToken)
    }

    @Test
    fun `a rejected refresh token signs the user out`() = live {
        sessions.save(testSession("expired", "refresh"))
        isRefreshAccepted = false

        val result = runCatching { api.listen {} }

        assertTrue(result.isFailure)
        assertNull(sessions.state.value)
    }

    @Test
    fun `cancelling closes the connection on the server too`() = live {
        val connected = Channel<Unit>(Channel.UNLIMITED)
        val left = CompletableDeferred<Unit>()
        onConnected = {
            send(LiveMessages.NEW_ACTIVITY)
            try {
                incoming.consumeEach {}
            } finally {
                left.complete(Unit)
            }
        }
        val job = launch { api.listen { connected.send(Unit) } }
        connected.receive()

        job.cancel()

        left.await()
    }

    private fun live(block: suspend CoroutineScope.() -> Unit) = runBlocking {
        withTimeout(10.seconds, block)
    }

    private fun endpoint() = ApiEndpoint(
        "http://localhost:${runBlocking { server.engine.resolvedConnectors().first().port }}/",
    )

    private val refreshed: AuthResponseDto
        get() = AuthResponseDto(
            accessToken = "new-access",
            accessTokenExpiresAt = Instant.parse("2026-10-26T12:00:00Z"),
            refreshToken = "new-refresh",
            user = UserDto(id = "user-1", email = "manager@rheinvalley.fm", labelId = "label-1"),
        )
}
