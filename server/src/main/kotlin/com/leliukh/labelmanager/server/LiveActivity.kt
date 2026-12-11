package com.leliukh.labelmanager.server

import com.leliukh.labelmanager.backend.api.LabelBackend
import com.leliukh.labelmanager.backend.api.LiveAccess
import com.leliukh.labelmanager.backend.security.AccessClaims
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import com.leliukh.labelmanager.contract.routes.LiveMessages
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.install
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.webSocket
import io.ktor.util.AttributeKey
import io.ktor.websocket.CloseReason
import io.ktor.websocket.close
import io.ktor.websocket.send
import kotlin.time.Clock
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val ClaimsKey = AttributeKey<AccessClaims>("LiveClaims")

/**
 * The WebSocket at [ApiRoutes.ACTIVITY_LIVE]. The token is checked before the connection is
 * upgraded, so a client with an expired one gets the usual 401 and can refresh it.
 *
 * @param backend checks the token and tells about new events
 */
internal fun Route.liveActivity(backend: LabelBackend) {
    val access =
        createRouteScopedPlugin("LiveAccess") {
            onCall { call ->
                when (val access = backend.authorizeLive(call.toLiveRequest())) {
                    is LiveAccess.Granted -> call.attributes.put(ClaimsKey, access.claims)

                    is LiveAccess.Denied -> call.respondApi(access.response)
                }
            }
        }
    route(ApiRoutes.ACTIVITY_LIVE) {
        install(access)
        webSocket { sendNewActivity(backend, call.attributes[ClaimsKey]) }
    }
}

/**
 * Sends a message when listening starts and after every change of the label's feed, until the
 * client leaves or its access token expires; the client then connects again with a new one. A
 * client that reads slowly gets one message for several changes. What it sends is ignored.
 */
private suspend fun DefaultWebSocketServerSession.sendNewActivity(
    backend: LabelBackend,
    claims: AccessClaims,
) {
    withTimeoutOrNull(claims.expiresAt - Clock.System.now()) {
        val sender = launch {
            backend.newActivity
                .onSubscription { emit(setOf(claims.labelId)) }
                .filter { labelIds -> claims.labelId in labelIds }
                .conflate()
                .collect { send(LiveMessages.NEW_ACTIVITY) }
        }
        incoming.consumeEach {}
        sender.cancel()
    }
    close(CloseReason(CloseReason.Codes.NORMAL, "Connect again"))
}
