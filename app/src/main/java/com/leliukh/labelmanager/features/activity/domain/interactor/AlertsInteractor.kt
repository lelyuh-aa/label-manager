package com.leliukh.labelmanager.features.activity.domain.interactor

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import com.leliukh.labelmanager.features.activity.domain.repository.AlertRepository
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val OVERLAP = 1.minutes
private val RETRY_DELAY = 30.seconds

/**
 * Announces sales of the user's artists and news about the favorites, each event once.
 *
 * A checkpoint on the device says how far the feed was announced. It starts where the feed is at
 * sign-in, so older events stay quiet, and moves on only after the new events were announced: a
 * check that fails or is interrupted repeats an announcement rather than losing it. Every check
 * also looks a little behind the checkpoint, for events that reached the feed out of order.
 *
 * @param sessionRepository the signed-in user's label
 * @param settingsRepository which alerts are on
 * @param activityInteractor the activity feed
 * @param favoritesInteractor the favorites on the device, reloaded before news about them
 * @param alertRepository the checkpoint
 * @param signals tells when to look for new events
 * @param notifier shows the announcements
 */
@Singleton
class AlertsInteractor @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository,
    private val activityInteractor: ActivityInteractor,
    private val favoritesInteractor: FavoritesInteractor,
    private val alertRepository: AlertRepository,
    private val signals: ActivitySignals,
    private val notifier: AlertNotifier,
) {

    private val mutex = Mutex()

    /**
     * Announces every event since the last check, oldest first. The first check of an account
     * only remembers where the feed is. Does nothing while signed out, or when the user signs out or
     * switches the account while the feed is loading.
     *
     * @return a failure when the feed could not be read to the end; nothing was announced then and
     *   the next check starts from the same place
     */
    suspend fun announceNew(): ApiResult<Unit> = mutex.withLock {
        val labelId = currentLabelId() ?: return@withLock ApiResult.Success(Unit)
        val checkpoint = alertRepository.checkpoint(labelId)
        val since = checkpoint?.let { it.reachedAt - OVERLAP }
        val events = when (val result = activityInteractor.eventsSince(since)) {
            is ApiResult.Success -> result.data

            is ApiResult.Failure -> return@withLock result
        }
        if (currentLabelId() != labelId) return@withLock ApiResult.Success(Unit)
        if (checkpoint != null) announce(events.filter { it.id !in checkpoint.recentIds })
        alertRepository.save(labelId, events.checkpointAfter(checkpoint))
        ApiResult.Success(Unit)
    }

    /**
     * Follows the session for the life of the app: a new session sets the checkpoint right away,
     * trying again until the feed can be read, and signing out forgets it. Never returns.
     */
    suspend fun followSession() {
        sessionRepository.session
            .map { it?.labelId }
            .distinctUntilChanged()
            .collectLatest { labelId ->
                if (labelId == null) {
                    mutex.withLock { alertRepository.clear() }
                } else {
                    while (
                        alertRepository.checkpoint(labelId) == null &&
                        announceNew() is ApiResult.Failure
                    ) {
                        delay(RETRY_DELAY)
                    }
                }
            }
    }

    /**
     * Announces new events as soon as they are signalled, for the life of the app. Signals that
     * arrive during a check are answered by one more check, and a check that fails is repeated
     * until it succeeds. Never returns while signals can arrive.
     */
    suspend fun followSignals() {
        signals.newEvents().conflate().collect {
            while (announceNew() is ApiResult.Failure) delay(RETRY_DELAY)
        }
    }

    /**
     * Announces the unread events whose alerts are on. Before news about favorites the list is
     * reloaded, so the app already shows what the announcement says; when that fails, the
     * announcement is still made. Artists whose star was removed on the device are left out.
     *
     * @param events new events, newest first
     */
    private suspend fun announce(events: List<ActivityEvent>) {
        val settings = settingsRepository.settings.first()
        val favoriteStates = if (events.any { it.type.isAboutFavorite }) {
            favoritesInteractor.refresh()
            favoritesInteractor.favoriteStates().first()
        } else {
            emptyMap()
        }
        events.asReversed()
            .filter { !it.isRead }
            .filter { event ->
                when {
                    event.type.isAboutFavorite ->
                        settings.isFavoriteAlertsEnabled && favoriteStates[event.artistId] != false

                    event.type == ActivityType.ArtistSold -> settings.isSaleAlertsEnabled

                    else -> false
                }
            }
            .forEach(notifier::notify)
    }

    private fun List<ActivityEvent>.checkpointAfter(previous: AlertCheckpoint?): AlertCheckpoint {
        val reachedAt = maxOf(
            firstOrNull()?.occurredAt ?: AlertCheckpoint.NOTHING_SEEN,
            previous?.reachedAt ?: AlertCheckpoint.NOTHING_SEEN,
        )
        return AlertCheckpoint(
            reachedAt = reachedAt,
            recentIds = filter { it.occurredAt >= reachedAt - OVERLAP }.mapTo(HashSet()) { it.id },
        )
    }

    private suspend fun currentLabelId(): String? = sessionRepository.current()?.labelId
}
