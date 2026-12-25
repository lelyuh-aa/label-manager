package com.leliukh.labelmanager.features.favorites.domain.interactor

import androidx.paging.PagingData
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.favorites.domain.models.FavoritesSyncResult
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler
import com.leliukh.labelmanager.features.label.domain.models.Artist
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull

private val SIGN_OUT_SYNC_TIMEOUT = 5.seconds

/**
 * The user's favorites, offline first.
 *
 * A tap is stored on the device and shown at once, then sent right away; if the network fails,
 * a background job sends it later. A change the server refuses is undone and reported through
 * [rejections]. Every new session loads all favorites to the device, so the list works offline;
 * signing out sends what it can, then forgets them.
 *
 * @param sessionRepository the signed-in user's label
 * @param repository favorites on the device and the server
 * @param scheduler the background sync
 */
public class FavoritesInteractor(
    private val sessionRepository: SessionRepository,
    private val repository: FavoritesRepository,
    private val scheduler: FavoritesSyncScheduler,
) {

    /** Changes the server refused and that the user has not been told about yet. */
    public val rejections: Flow<List<FavoriteRejection>> = repository.rejections

    /** @return the favorites, most recently added first, page by page */
    public fun favorites(): Flow<PagingData<Favorite>> = repository.favorites()

    /** @return how many favorites there are */
    public fun count(): Flow<Int> = repository.count()

    /**
     * @return artist id to favorite flag for artists the device knows better than the server
     *   response a screen holds
     */
    public fun favoriteStates(): Flow<Map<String, Boolean>> = repository.favoriteStates()

    /**
     * @param artistId the artist
     * @param serverValue the flag from the server response the screen holds
     * @return whether the artist is a favorite, following changes on the device
     */
    public fun isFavorite(artistId: String, serverValue: Boolean): Flow<Boolean> =
        repository.favoriteStates().map { it[artistId] ?: serverValue }.distinctUntilChanged()

    /**
     * Adds or removes a favorite. The user's own artists are ignored: the server refuses them.
     *
     * @param artist the artist as shown
     * @param label the artist's label
     * @param isFavorite whether the artist should be a favorite
     */
    public suspend fun setFavorite(artist: Artist, label: LabelSummary, isFavorite: Boolean) {
        if (label.id == sessionRepository.current()?.labelId) return
        repository.setFavorite(artist, label, isFavorite)
        syncPending()
    }

    /**
     * Removes a favorite the device keeps, such as one on the favorites list, and sends the
     * change like [setFavorite]. Unlike [setFavorite] it needs only the artist's id, as the
     * device already has the rest.
     *
     * @param artistId the artist
     */
    public suspend fun removeFavorite(artistId: String) {
        if (repository.removeFavorite(artistId)) syncPending()
    }

    /**
     * Sends waiting changes; whatever the network kept from the server is left to the
     * background job. After accepted changes the list is reloaded, so it shows the server's
     * order and data.
     *
     * @return what was sent and what was refused
     */
    public suspend fun syncPending(): FavoritesSyncResult {
        var isComplete = false
        try {
            val result = repository.syncPending()
            isComplete = result.isComplete
            if (isComplete && result.sentCount > 0) repository.refresh()
            return result
        } finally {
            if (!isComplete) scheduler.schedule()
        }
    }

    /** Sends waiting changes, then loads every favorite from the server. */
    public suspend fun refresh(): ApiResult<Unit> {
        val sync = repository.syncPending()
        if (!sync.isComplete) scheduler.schedule()
        return repository.refresh()
    }

    /** @param artistId an artist the user just bought, so no longer another label's */
    public suspend fun forget(artistId: String) {
        repository.forget(artistId)
    }

    /** Marks the current [rejections] as shown. */
    public suspend fun acknowledgeRejections() {
        repository.acknowledgeRejections()
    }

    /**
     * Gives waiting changes a short chance to reach the server before signing out; they are
     * lost after that, together with the session.
     */
    public suspend fun syncBeforeSignOut() {
        withTimeoutOrNull(SIGN_OUT_SYNC_TIMEOUT) { repository.syncPending() }
    }

    /**
     * Follows the session for the life of the app: a new session loads every favorite to the
     * device, signing out forgets them and drops the background job. Never returns.
     */
    public suspend fun followSession() {
        sessionRepository.session
            .map { it?.labelId }
            .distinctUntilChanged()
            .collectLatest { labelId ->
                if (labelId == null) {
                    scheduler.cancel()
                    repository.clear()
                } else {
                    refresh()
                }
            }
    }
}
