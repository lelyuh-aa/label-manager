package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.data.BackendStore
import com.leliukh.labelmanager.backend.domain.errors.DomainException
import com.leliukh.labelmanager.backend.domain.models.Favorite
import com.leliukh.labelmanager.backend.domain.models.FavoriteView
import com.leliukh.labelmanager.backend.domain.models.Page
import com.leliukh.labelmanager.backend.domain.paging.keysetPage
import kotlin.time.Clock

/**
 * The favorite artists of a user-owned label: a shortlist of other labels' artists for future
 * purchases. Adding and removing are idempotent, so a client can safely retry them.
 *
 * @param store persistent state
 * @param clock source of the current time
 */
internal class FavoritesService(
    private val store: BackendStore,
    private val clock: Clock,
) {

    /**
     * Adds an artist to the caller's favorites; an artist already there keeps its original time.
     *
     * @param callerLabelId id of the caller's label
     * @param artistId id of an artist of another label
     * @throws DomainException.NotFound for an unknown artist
     * @throws DomainException.CannotFavoriteOwnArtist when the caller owns the artist
     */
    suspend fun add(callerLabelId: String, artistId: String) {
        store.write {
            val artist = requireArtist(artistId)
            if (artist.labelId == callerLabelId) throw DomainException.CannotFavoriteOwnArtist()
            if (findFavorite(callerLabelId, artistId) == null) {
                saveFavorite(Favorite(callerLabelId, artistId, clock.now()))
            }
        }
    }

    /**
     * Removes an artist from the caller's favorites; does nothing when it is not there.
     *
     * @param callerLabelId id of the caller's label
     * @param artistId id of the artist
     */
    suspend fun remove(callerLabelId: String, artistId: String) {
        store.write { deleteFavorite(callerLabelId, artistId) }
    }

    /**
     * @param callerLabelId id of the caller's label
     * @param cursor cursor of the previous page; null for the first page
     * @param limit page size
     * @return the caller's favorites, most recently added first
     */
    suspend fun page(
        callerLabelId: String,
        cursor: String?,
        limit: Int,
    ): Page<FavoriteView> =
        store.read {
            val page =
                favoritesOfLabel(callerLabelId)
                    .keysetPage(
                        cursor = cursor,
                        limit = limit,
                        key = { -it.addedAt.toEpochMilliseconds() },
                        id = { it.artistId },
                    )
            Page(
                items =
                    page.items.map { favorite ->
                        val artist = requireArtist(favorite.artistId)
                        FavoriteView(favorite, artistView(artist), requireLabel(artist.labelId))
                    },
                nextCursor = page.nextCursor,
                totalCount = page.totalCount,
            )
        }
}
