package com.leliukh.labelmanager.features.favorites.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.contract.dto.favorite.FavoriteDto
import com.leliukh.labelmanager.contract.routes.ApiQuery
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.data.api.FavoritesApi
import com.leliukh.labelmanager.features.favorites.data.db.dao.FavoritesDao
import com.leliukh.labelmanager.features.favorites.data.db.entity.FavoriteEntity
import com.leliukh.labelmanager.features.favorites.data.db.entity.SyncState
import com.leliukh.labelmanager.features.favorites.data.models.artistName
import com.leliukh.labelmanager.features.favorites.data.models.toDomain
import com.leliukh.labelmanager.features.favorites.data.models.toEntity
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.favorites.domain.models.FavoritesSyncResult
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesRepository
import com.leliukh.labelmanager.features.label.domain.models.Artist
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [FavoritesRepository] with Room as the source of truth and the API behind it.
 *
 * Sending and loading run one at a time, so a list loaded while a change is on its way never
 * overwrites the change. Artists removed on the device are remembered for the session, so a
 * screen that still holds an older server response does not show them as favorites again.
 *
 * @param api the favorites endpoints
 * @param dao favorites on the device
 * @param clock time of a change made on the device
 */
internal class FavoritesRepositoryImpl(
    private val api: FavoritesApi,
    private val dao: FavoritesDao,
    private val clock: Clock = Clock.System,
) : FavoritesRepository {

    private val mutex = Mutex()
    private val removed = MutableStateFlow(emptySet<String>())
    private val pendingRejections = MutableStateFlow(emptyList<FavoriteRejection>())

    override val rejections: StateFlow<List<FavoriteRejection>> = pendingRejections

    override fun favorites(): Flow<PagingData<Favorite>> =
        Pager(
            config = PagingConfig(
                pageSize = ApiQuery.DEFAULT_LIMIT,
                initialLoadSize = ApiQuery.DEFAULT_LIMIT,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = dao::pagingSource,
        ).flow.map { page -> page.map { it.toDomain() } }

    override fun count(): Flow<Int> = dao.observeCount()

    override fun favoriteStates(): Flow<Map<String, Boolean>> =
        combine(dao.observeStates(), removed) { rows, removedIds ->
            removedIds.associateWith { false } +
                rows.associate { it.artistId to (it.syncState != SyncState.PENDING_REMOVE) }
        }

    override suspend fun setFavorite(artist: Artist, label: LabelSummary, isFavorite: Boolean) {
        // Every tap is sent, even one that only undoes a waiting change: a request for the
        // previous state may already be on its way, and both requests are idempotent.
        val existing = dao.find(artist.id)
        if (isFavorite) {
            val addedAt = existing?.let { Instant.fromEpochMilliseconds(it.addedAtMillis) }
            dao.upsert(
                Favorite(artist, label, addedAt ?: clock.now()).toEntity(SyncState.PENDING_ADD),
            )
        } else {
            // No row yet when the server's list has not reached the device: the screen showed
            // the server's flag, so the removal is still sent.
            dao.upsert(
                existing?.copy(syncState = SyncState.PENDING_REMOVE)
                    ?: Favorite(artist, label, clock.now()).toEntity(SyncState.PENDING_REMOVE),
            )
        }
    }

    override suspend fun removeFavorite(artistId: String): Boolean {
        val existing = dao.find(artistId) ?: return false
        dao.upsert(existing.copy(syncState = SyncState.PENDING_REMOVE))
        return true
    }

    override suspend fun syncPending(): FavoritesSyncResult = mutex.withLock {
        var sentCount = 0
        val rejections = mutableListOf<FavoriteRejection>()
        while (true) {
            val pending = dao.pending()
            if (pending.isEmpty()) break
            for (row in pending) {
                val adding = row.syncState == SyncState.PENDING_ADD
                val result = if (adding) api.add(row.artistId) else api.remove(row.artistId)
                when (result) {
                    is ApiResult.Success -> {
                        sentCount++
                        if (adding) {
                            dao.changeState(row.artistId, SyncState.PENDING_ADD, SyncState.SYNCED)
                        } else if (dao.deleteIn(row.artistId, SyncState.PENDING_REMOVE) > 0) {
                            removed.update { it + row.artistId }
                        }
                    }

                    is ApiResult.Failure -> {
                        val code = result.error.rejectionCode()
                            ?: return@withLock FavoritesSyncResult(false, sentCount, rejections)
                        if (revert(row)) {
                            rejections += FavoriteRejection(row.artistId, row.artistName, adding, code)
                        }
                    }
                }
            }
        }
        pendingRejections.update { it + rejections }
        FavoritesSyncResult(isComplete = true, sentCount = sentCount, rejections = rejections)
    }

    override suspend fun refresh(): ApiResult<Unit> = mutex.withLock {
        val favorites = mutableListOf<FavoriteDto>()
        var cursor: String? = null
        do {
            when (val page = api.getFavorites(cursor, ApiQuery.MAX_LIMIT)) {
                is ApiResult.Success -> {
                    favorites += page.data.items
                    cursor = page.data.nextCursor
                }

                is ApiResult.Failure -> return@withLock page
            }
        } while (cursor != null)
        dao.replaceSynced(favorites.map { it.toDomain().toEntity(SyncState.SYNCED) })
        ApiResult.Success(Unit)
    }

    override suspend fun forget(artistId: String) {
        mutex.withLock {
            dao.delete(artistId)
            removed.update { it + artistId }
        }
    }

    override suspend fun acknowledgeRejections() {
        pendingRejections.value = emptyList()
    }

    override suspend fun clear() {
        mutex.withLock {
            dao.clear()
            removed.value = emptySet()
            pendingRejections.value = emptyList()
        }
    }

    /** Undoes a refused change, unless the user changed the row again meanwhile. */
    private suspend fun revert(row: FavoriteEntity): Boolean =
        if (row.syncState == SyncState.PENDING_ADD) {
            (dao.deleteIn(row.artistId, SyncState.PENDING_ADD) > 0)
                .also { reverted -> if (reverted) removed.update { it + row.artistId } }
        } else {
            dao.changeState(row.artistId, SyncState.PENDING_REMOVE, SyncState.SYNCED) > 0
        }

    /**
     * The reason when the server refused the change for good; null when it may work later: no
     * network, a server failure, or a session that just ended.
     */
    private fun ApiError.rejectionCode(): ErrorCodeDto? =
        (this as? ApiError.Server)
            ?.takeIf { it.httpStatus in 400..499 && it.code != ErrorCodeDto.UNAUTHORIZED }
            ?.code
}
