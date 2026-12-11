package com.leliukh.labelmanager.features.activity.data.api

import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.contract.routes.LiveMessages
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.url
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.encodedPath
import io.ktor.http.isSecure
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import javax.inject.Inject
import javax.inject.Singleton

/** A connection over which the server tells about new activity. */
fun interface LiveActivityConnection {

    /**
     * Connects and listens until the connection ends. Throws when it cannot be opened or breaks.
     *
     * @param onNewActivity called once when the server starts listening, and for every change
     */
    suspend fun listen(onNewActivity: suspend () -> Unit)
}

/**
 * [LiveActivityConnection] over the WebSocket of the API. It uses the shared client on purpose: an
 * expired access token is refreshed like for any request, and a refresh token works only once, so two
 * clients refreshing it at the same time would sign the user out.
 *
 * @param client the shared API client
 * @param endpoint where the API lives; a WebSocket needs its own scheme
 */
@Singleton
class LiveActivityApi @Inject constructor(
    private val client: HttpClient,
    private val endpoint: ApiEndpoint,
) : LiveActivityConnection {

    override suspend fun listen(onNewActivity: suspend () -> Unit) {
        val address = URLBuilder(endpoint.baseUrl).apply {
            protocol = if (protocol.isSecure()) URLProtocol.WSS else URLProtocol.WS
            encodedPath = ApiRoutes.ACTIVITY_LIVE
        }.build()
        client.webSocket(request = { url(address) }) {
            for (frame in incoming) {
                if (frame is Frame.Text && frame.readText() == LiveMessages.NEW_ACTIVITY) {
                    onNewActivity()
                }
            }
        }
    }
}
