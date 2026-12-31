package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.core.coroutines.domain.runSuspendCatching
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Everything the app does while it is not on screen, in one go, for a platform that gives it one short
 * time for that: iOS. It sends favorite changes that could not be sent when they were made, then
 * announces new events. Android has a worker for each.
 *
 * @param sessionRepository whether someone is signed in; signed out there is nothing to do
 * @param favoritesInteractor sends the changes
 * @param alertsInteractor announces what was not announced yet
 * @param applicationScope the scope that lives as long as the app
 */
internal class BackgroundCheck(
    private val sessionRepository: SessionRepository,
    private val favoritesInteractor: FavoritesInteractor,
    private val alertsInteractor: AlertsInteractor,
    private val applicationScope: CoroutineScope,
) {

    /**
     * Starts one check.
     *
     * The two parts do not depend on each other: when one fails, the other still runs. An unexpected
     * exception does not end the app, as in Android's workers.
     *
     * @param onFailure called with every unexpected exception
     * @param onFinished called exactly once, with whether everything was done; after
     *   [RunningCheck.stop] with false
     * @return the check, to stop it when the time is over
     */
    fun start(onFailure: (Throwable) -> Unit, onFinished: (isComplete: Boolean) -> Unit): RunningCheck {
        val outcome = CompletableDeferred<Boolean>()
        fun finish(isComplete: Boolean) {
            if (outcome.complete(isComplete)) onFinished(isComplete)
        }
        val job = applicationScope.launch { finish(run(onFailure)) }
        return RunningCheck {
            job.cancel()
            finish(false)
        }
    }

    private suspend fun run(onFailure: (Throwable) -> Unit): Boolean = attempt(onFailure) {
        if (sessionRepository.current() == null) return@attempt true
        val isSent = attempt(onFailure) { favoritesInteractor.syncPending().isComplete }
        val isAnnounced = attempt(onFailure) { alertsInteractor.announceNew() is ApiResult.Success }
        isSent && isAnnounced
    }

    private suspend fun attempt(onFailure: (Throwable) -> Unit, block: suspend () -> Boolean): Boolean =
        runSuspendCatching { block() }.onFailure(onFailure).getOrDefault(false)
}

/** A [BackgroundCheck] that was started. */
internal fun interface RunningCheck {

    /** Stops it; nothing happens when it has finished. What was not done waits for the next check. */
    fun stop()
}
