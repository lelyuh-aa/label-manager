package com.leliukh.labelmanager.features.favorites.domain.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.testing.asPagingSourceFactory
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.favorites.domain.models.FavoritesSyncResult
import com.leliukh.labelmanager.features.label.domain.models.Artist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/**
 * [FavoritesRepository] in memory: changes go to [states]; [favoriteList] is what the list
 * pages show; [syncResult] and [refreshResult] decide what the server does.
 */
public class FakeFavoritesRepository : FavoritesRepository {

    public val states: MutableStateFlow<Map<String, Boolean>> = MutableStateFlow(emptyMap())
    public val rejectionList: MutableStateFlow<List<FavoriteRejection>> = MutableStateFlow(emptyList())
    public var syncResult: FavoritesSyncResult = FavoritesSyncResult(isComplete = true, sentCount = 0, rejections = emptyList())
    public var refreshResult: ApiResult<Unit> = ApiResult.Success(Unit)
    public var favoriteList: List<Favorite> = emptyList()
    public val calls: MutableList<String> = mutableListOf()

    override val rejections: Flow<List<FavoriteRejection>> = rejectionList

    // A real Pager rather than PagingData.from: static data never settles once cached.
    override fun favorites(): Flow<PagingData<Favorite>> =
        Pager(PagingConfig(pageSize = 20)) { favoriteList.asPagingSourceFactory().invoke() }.flow

    override fun count(): Flow<Int> = states.map { map -> map.count { it.value } }

    override fun favoriteStates(): Flow<Map<String, Boolean>> = states

    override suspend fun setFavorite(artist: Artist, label: LabelSummary, isFavorite: Boolean) {
        calls += "set ${artist.id} $isFavorite"
        states.value += artist.id to isFavorite
    }

    override suspend fun removeFavorite(artistId: String): Boolean {
        calls += "remove $artistId"
        val isKept = states.value[artistId] == true || favoriteList.any { it.artist.id == artistId }
        if (isKept) states.value += artistId to false
        return isKept
    }

    override suspend fun syncPending(): FavoritesSyncResult {
        calls += "sync"
        return syncResult
    }

    override suspend fun refresh(): ApiResult<Unit> {
        calls += "refresh"
        return refreshResult
    }

    override suspend fun forget(artistId: String) {
        calls += "forget $artistId"
        states.value += artistId to false
    }

    override suspend fun acknowledgeRejections() {
        rejectionList.value = emptyList()
    }

    override suspend fun clear() {
        calls += "clear"
        states.value = emptyMap()
    }
}

/** [FavoritesSyncScheduler] that counts calls. */
public class FakeFavoritesSyncScheduler : FavoritesSyncScheduler {

    public var scheduled: Int = 0
    public var cancelled: Int = 0

    override fun schedule() {
        scheduled++
    }

    override fun cancel() {
        cancelled++
    }
}

/** A sync that stopped at a network failure. */
public val incompleteSync: FavoritesSyncResult = FavoritesSyncResult(isComplete = false, sentCount = 0, rejections = emptyList())

/** A network failure of a refresh. */
public val failedRefresh: ApiResult<Unit> = ApiResult.Failure(ApiError.Network)

/**
 * @param sessions the session the interactor reads
 * @param repository favorites storage
 * @param scheduler background sync
 */
public fun favoritesInteractor(
    sessions: SessionRepository = FakeSessionRepository(),
    repository: FavoritesRepository = FakeFavoritesRepository(),
    scheduler: FavoritesSyncScheduler = FakeFavoritesSyncScheduler(),
): FavoritesInteractor = FavoritesInteractor(sessions, repository, scheduler)

/** An added time for test favorites. */
public val testAddedAt: Instant = Instant.parse("2026-10-25T12:00:00Z")
