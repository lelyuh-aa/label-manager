package com.leliukh.labelmanager.features.favorites.domain.repository

import androidx.paging.PagingData
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.favorites.domain.models.FavoritesSyncResult
import com.leliukh.labelmanager.features.label.domain.models.Artist
import kotlinx.coroutines.flow.Flow

/**
 * The user's favorites, stored on the device first and synced with the server.
 *
 * The device copy is the source of truth for the screens: a change shows at once and waits
 * there until the server has it. Until then it wins over anything the server sends.
 */
public interface FavoritesRepository {

    /** @return the favorites, most recently added first, page by page */
    public fun favorites(): Flow<PagingData<Favorite>>

    /** @return how many favorites there are, as the screens show them */
    public fun count(): Flow<Int>

    /**
     * @return artist id to whether it is a favorite, for every artist the device knows better
     *   than a server response that may be older; other artists keep the server's flag
     */
    public fun favoriteStates(): Flow<Map<String, Boolean>>

    /** Changes the server refused and that the user has not been told about yet. */
    public val rejections: Flow<List<FavoriteRejection>>

    /**
     * Records a change on the device; [syncPending] sends it.
     *
     * @param artist the artist as shown
     * @param label the artist's label
     * @param isFavorite whether the artist should be a favorite
     */
    public suspend fun setFavorite(artist: Artist, label: LabelSummary, isFavorite: Boolean)

    /**
     * Records the removal of a favorite the device keeps; [syncPending] sends it.
     *
     * @param artistId the artist
     * @return whether the device kept the favorite; nothing is recorded otherwise
     */
    public suspend fun removeFavorite(artistId: String): Boolean

    /**
     * Sends every change waiting on the device, until none is left or the network fails.
     *
     * @return what was sent and what was refused
     */
    public suspend fun syncPending(): FavoritesSyncResult

    /**
     * Replaces the synced favorites with the server's, all pages; changes still waiting on the
     * device are kept.
     */
    public suspend fun refresh(): ApiResult<Unit>

    /** @param artistId an artist that left the shortlist without a request, e.g. after buying */
    public suspend fun forget(artistId: String)

    /** Marks the current [rejections] as shown. */
    public suspend fun acknowledgeRejections()

    /** Forgets every favorite and change on the device, e.g. after signing out. */
    public suspend fun clear()
}
