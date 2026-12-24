package com.leliukh.labelmanager.features.favorites.data.db.dao

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import com.leliukh.labelmanager.features.favorites.data.db.entity.FavoriteEntity
import com.leliukh.labelmanager.features.favorites.data.db.entity.FavoriteState
import com.leliukh.labelmanager.features.favorites.data.db.entity.SyncState
import kotlinx.coroutines.flow.Flow

/**
 * Reads and writes the favorites on the device. Rows waiting for the server are never replaced
 * by server data, and every state change after a request checks that the row is still in the
 * state that was sent, so a tap during a request is never lost.
 */
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
@Dao
public interface FavoritesDao {

    /** @return favorites the screens show: for sale first, then most recently added first */
    @Query(
        "SELECT * FROM favorites WHERE syncState != 'PENDING_REMOVE' " +
            "ORDER BY (listingId IS NULL) ASC, addedAtMillis DESC, artistId ASC",
    )
    public fun pagingSource(): PagingSource<Int, FavoriteEntity>

    /** @return how many favorites the screens show, emitted again after every change */
    @Query("SELECT COUNT(*) FROM favorites WHERE syncState != 'PENDING_REMOVE'")
    public fun observeCount(): Flow<Int>

    /** @return the state of every row, emitted again after every change */
    @Query("SELECT artistId, syncState FROM favorites")
    public fun observeStates(): Flow<List<FavoriteState>>

    /** @return rows waiting for the server, oldest first */
    @Query("SELECT * FROM favorites WHERE syncState != 'SYNCED' ORDER BY addedAtMillis ASC")
    public suspend fun pending(): List<FavoriteEntity>

    /** @return the row of the artist, or null */
    @Query("SELECT * FROM favorites WHERE artistId = :artistId")
    public suspend fun find(artistId: String): FavoriteEntity?

    @Upsert
    public suspend fun upsert(favorite: FavoriteEntity)

    /**
     * @return 1 when the row was in [from] and is now in [to], 0 when it had changed meanwhile
     */
    @Query("UPDATE favorites SET syncState = :to WHERE artistId = :artistId AND syncState = :from")
    public suspend fun changeState(artistId: String, from: SyncState, to: SyncState): Int

    /** @return 1 when the row was in [state] and is now deleted, 0 when it had changed */
    @Query("DELETE FROM favorites WHERE artistId = :artistId AND syncState = :state")
    public suspend fun deleteIn(artistId: String, state: SyncState): Int

    @Query("DELETE FROM favorites WHERE artistId = :artistId")
    public suspend fun delete(artistId: String)

    /**
     * Replaces the synced rows with the server's favorites in one transaction; rows waiting for
     * the server stay as they are.
     *
     * @param favorites every favorite the server has, as [SyncState.SYNCED] rows
     */
    @Transaction
    public suspend fun replaceSynced(favorites: List<FavoriteEntity>) {
        deleteSynced()
        insertMissing(favorites)
    }

    @Query("DELETE FROM favorites WHERE syncState = 'SYNCED'")
    public suspend fun deleteSynced()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public suspend fun insertMissing(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorites")
    public suspend fun clear()
}
