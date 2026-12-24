package com.leliukh.labelmanager.features.activity.data.signal

import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.data.api.LiveActivityConnection
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val FIRST_PAUSE = 1.seconds
private val LONGEST_PAUSE = 30.seconds

/**
 * [ActivitySignals] from the server, over a connection that is open while the app is on screen and
 * the user is signed in. In the background the periodic check takes over, which costs no battery for
 * a connection.
 *
 * A connection that ends or cannot be opened is tried again, after a pause that doubles with every
 * attempt in a row that brought no message. The server sends a message on every connect, so events
 * missed in between are found.
 *
 * @param connection the connection to the server
 * @param sessionRepository the signed-in label
 * @param isAppOpen whether the app is on screen
 */
public class LiveActivitySignals(
    private val connection: LiveActivityConnection,
    private val sessionRepository: SessionRepository,
    private val isAppOpen: Flow<Boolean>,
) : ActivitySignals {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun newEvents(): Flow<Unit> =
        combine(isAppOpen, sessionRepository.session) { isOpen, session ->
            session?.labelId.takeIf { isOpen }
        }
            .distinctUntilChanged()
            .flatMapLatest { labelId -> if (labelId == null) emptyFlow() else messages() }

    private fun messages(): Flow<Unit> = channelFlow {
        var pause = FIRST_PAUSE
        while (true) {
            listen {
                pause = FIRST_PAUSE
                send(Unit)
            }
            delay(pause * Random.nextDouble(from = 0.5, until = 1.0))
            pause = nextPause(pause)
        }
    }

    /**
     * Returns however the connection ended. A broken connection may surface as a cancellation that
     * is not ours, so only the state of this coroutine tells whether to stop.
     */
    private suspend fun listen(onNewActivity: suspend () -> Unit) {
        try {
            connection.listen(onNewActivity)
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
        }
    }

    private fun nextPause(pause: Duration): Duration = (pause * 2).coerceAtMost(LONGEST_PAUSE)
}
