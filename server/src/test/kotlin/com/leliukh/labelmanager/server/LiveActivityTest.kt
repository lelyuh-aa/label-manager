package com.leliukh.labelmanager.server

import com.leliukh.labelmanager.backend.BackendConfig
import com.leliukh.labelmanager.backend.LabelBackendFactory
import com.leliukh.labelmanager.contract.dto.auth.AuthResponseDto
import com.leliukh.labelmanager.contract.dto.auth.RegisterRequestDto
import com.leliukh.labelmanager.contract.dto.label.LabelDto
import com.leliukh.labelmanager.contract.dto.market.CreateListingRequestDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.contract.routes.LiveMessages
import com.leliukh.labelmanager.contract.serialization.ApiJson
import com.leliukh.labelmanager.server.data.ExposedBackendStore
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.testing.testApplication
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import java.net.Socket
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The WebSocket that tells signed-in clients about new activity. */
class LiveActivityTest {

    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `listing a favorite reaches the label that starred it, and nobody else`() = liveTest {
        val seller = register("seller")
        val watcher = register("watcher")
        val stranger = register("stranger")
        val artistId = label(seller).artists.first().id
        put(ApiRoutes.favorite(artistId)) { bearerAuth(watcher.accessToken) }

        live(watcher) {
            val watching = this
            assertEquals("sent when listening starts", LiveMessages.NEW_ACTIVITY, message())
            live(stranger) {
                assertEquals(LiveMessages.NEW_ACTIVITY, message())

                post(ApiRoutes.LISTINGS) {
                    bearerAuth(seller.accessToken)
                    header(HttpHeaders.ContentType, "application/json")
                    setBody(
                        ApiJson.encodeToString(
                            CreateListingRequestDto.serializer(),
                            CreateListingRequestDto(artistId, 1_500_000),
                        )
                    )
                }

                assertEquals(LiveMessages.NEW_ACTIVITY, watching.message())
                assertNull(withTimeoutOrNull(300.milliseconds) { incoming.receive() })
            }
        }
    }

    /** Over a plain socket to the real engine: clients hide the answer to a refused upgrade. */
    @Test
    fun `without a valid token the documented error is the answer instead of a connection`() {
        val server =
            embeddedServer(Netty, port = 0) {
                labelManagerModule(backend(15.minutes), simulationInterval = null)
            }
        server.start()
        try {
            val port = runBlocking { server.engine.resolvedConnectors().single().port }

            listOf("", "Authorization: Bearer forged\r\n").forEach { header ->
                val answer = requestUpgrade(port, header)

                assertTrue(answer, answer.startsWith("HTTP/1.1 401"))
                assertTrue(answer, "\"code\":\"UNAUTHORIZED\"" in answer)
            }
        } finally {
            server.stop(gracePeriodMillis = 0, timeoutMillis = 1_000)
        }
    }

    @Test
    fun `the connection ends when the access token expires`() =
        liveTest(accessTokenTtl = 2.seconds) {
            live(register("producer")) {
                assertEquals(LiveMessages.NEW_ACTIVITY, message())

                val end = runCatching { withTimeout(5.seconds) { incoming.receive() } }

                assertEquals(
                    ClosedReceiveChannelException::class,
                    end.exceptionOrNull()?.let { it::class },
                )
                assertEquals(CloseReason.Codes.NORMAL, closeReason.await()?.knownReason)
            }
        }

    private fun liveTest(
        accessTokenTtl: Duration = 15.minutes,
        block: suspend HttpClient.() -> Unit,
    ) = testApplication {
        application { labelManagerModule(backend(accessTokenTtl), simulationInterval = null) }
        createClient { install(WebSockets) }.block()
    }

    private fun backend(accessTokenTtl: Duration) =
        LabelBackendFactory.create(
            store = ExposedBackendStore.sqlite(folder.root.resolve("live.db")),
            config =
                BackendConfig(
                    passwordHashIterations = 1_000,
                    accessTokenTtl = accessTokenTtl,
                ),
        )

    private fun requestUpgrade(port: Int, header: String): String =
        Socket("localhost", port).use { socket ->
            socket.soTimeout = 5_000
            val request =
                "GET ${ApiRoutes.ACTIVITY_LIVE} HTTP/1.1\r\nHost: localhost\r\n" +
                    "Connection: Upgrade\r\nUpgrade: websocket\r\nSec-WebSocket-Version: 13\r\n" +
                    "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\n$header\r\n"
            socket.getOutputStream().write(request.encodeToByteArray())
            val answer = StringBuilder()
            val reader = socket.getInputStream().bufferedReader()
            while ('}' !in answer) {
                val next = reader.read()
                if (next < 0) break
                answer.append(next.toChar())
            }
            answer.toString()
        }

    private suspend fun HttpClient.live(
        auth: AuthResponseDto,
        block: suspend DefaultClientWebSocketSession.() -> Unit,
    ) = webSocket(ApiRoutes.ACTIVITY_LIVE, { bearerAuth(auth.accessToken) }, block)

    private suspend fun DefaultClientWebSocketSession.message(): String =
        withTimeout(5.seconds) { (incoming.receive() as Frame.Text).readText() }

    private suspend fun HttpClient.label(auth: AuthResponseDto): LabelDto =
        ApiJson.decodeFromString(
            LabelDto.serializer(),
            get(ApiRoutes.LABEL) { bearerAuth(auth.accessToken) }.bodyAsText(),
        )

    private suspend fun HttpClient.register(name: String): AuthResponseDto {
        val request = RegisterRequestDto("$name@example.com", "password1")
        val response =
            post(ApiRoutes.REGISTER) {
                header(HttpHeaders.ContentType, "application/json")
                setBody(ApiJson.encodeToString(RegisterRequestDto.serializer(), request))
            }
        return ApiJson.decodeFromString(AuthResponseDto.serializer(), response.bodyAsText())
    }
}
