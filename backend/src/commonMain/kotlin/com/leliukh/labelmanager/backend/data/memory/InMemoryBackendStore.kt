package com.leliukh.labelmanager.backend.data.memory

import com.leliukh.labelmanager.backend.data.BackendStore
import com.leliukh.labelmanager.backend.data.StoreReader
import com.leliukh.labelmanager.backend.data.StoreWriter
import com.leliukh.labelmanager.backend.domain.models.ActivityEvent
import com.leliukh.labelmanager.backend.domain.models.Listing
import com.leliukh.labelmanager.backend.domain.models.Artist
import com.leliukh.labelmanager.backend.domain.models.RefreshToken
import com.leliukh.labelmanager.backend.domain.models.Label
import com.leliukh.labelmanager.backend.domain.models.Deal
import com.leliukh.labelmanager.backend.domain.models.Favorite
import com.leliukh.labelmanager.backend.domain.models.LabelRating
import com.leliukh.labelmanager.backend.domain.models.RatingType
import com.leliukh.labelmanager.backend.domain.models.User
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * [BackendStore] that keeps the state in memory and, when a [SnapshotStorage] is given, mirrors it
 * to a JSON snapshot after every write.
 *
 * Transactions are serialised by a mutex. A write works on a copy of the state, which replaces the
 * current one only after the block returns and the snapshot is written, so a throwing block or a
 * failed write leaves the state untouched.
 *
 * The state is loaded lazily on the first access. A snapshot whose content makes no sense is
 * discarded. One the storage cannot read, such as a file on a phone that was not unlocked yet, may
 * be fine: the access fails, nothing is replaced, and the next access tries again.
 *
 * @param snapshotStorage where to persist the state; null keeps it in memory only
 * @param ioDispatcher dispatcher for the storage access; by default one worker of the default
 *   dispatcher, as the common code has no IO dispatcher and the storage is used by one write at a
 *   time anyway
 */
internal class InMemoryBackendStore(
    private val snapshotStorage: SnapshotStorage?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1),
) : BackendStore {

    private val mutex = Mutex()
    private var state: MemoryState? = null

    override suspend fun <T> read(block: StoreReader.() -> T): T = mutex.withLock {
        MemoryAccess(loadedState()).block()
    }

    override suspend fun <T> write(block: StoreWriter.() -> T): T = mutex.withLock {
        val working = loadedState().copy()
        val result = MemoryAccess(working).block()
        snapshotStorage?.let { storage ->
            withContext(ioDispatcher) { storage.write(encode(working)) }
        }
        state = working
        result
    }

    private suspend fun loadedState(): MemoryState =
        state
            ?: withContext(ioDispatcher) {
                    MemoryState.from(snapshotStorage?.let(::readSnapshot) ?: StoreSnapshot())
                }
                .also { state = it }

    private fun readSnapshot(storage: SnapshotStorage): StoreSnapshot? {
        val content = storage.read() ?: return null
        return runCatching { snapshotJson.decodeFromString(StoreSnapshot.serializer(), content) }
            .getOrNull()
            ?.takeIf { it.version == StoreSnapshot.CURRENT_VERSION }
    }

    private fun encode(state: MemoryState): String =
        snapshotJson.encodeToString(StoreSnapshot.serializer(), state.toSnapshot())

    private companion object {
        val snapshotJson = Json { ignoreUnknownKeys = true }
    }
}

private class MemoryAccess(private val state: MemoryState) : StoreWriter {

    override fun findUser(userId: String): User? = state.users[userId]

    override fun findUserByEmail(email: String): User? =
        state.users.values.firstOrNull { it.email == email }

    override fun findLabel(labelId: String): Label? = state.labels[labelId]

    override fun allLabels(): List<Label> = state.labels.values.toList()

    override fun findArtist(artistId: String): Artist? = state.artists[artistId]

    override fun artistsOfLabel(labelId: String): List<Artist> =
        state.artists.values.filter { it.labelId == labelId }

    override fun allArtists(): List<Artist> = state.artists.values.toList()

    override fun findListing(listingId: String): Listing? = state.listings[listingId]

    override fun findListingOfArtist(artistId: String): Listing? =
        state.listings.values.firstOrNull { it.artistId == artistId }

    override fun allListings(): List<Listing> = state.listings.values.toList()

    override fun dealsOfArtist(artistId: String): List<Deal> =
        state.deals.values.filter { it.artistId == artistId }

    override fun dealsSince(since: Instant): List<Deal> =
        state.deals.values.filter { it.signedAt >= since }

    override fun activityOfLabel(labelId: String): List<ActivityEvent> =
        state.activity.values.filter { it.labelId == labelId }

    override fun findFavorite(labelId: String, artistId: String): Favorite? =
        state.favorites[favoriteKey(labelId, artistId)]

    override fun favoritesOfLabel(labelId: String): List<Favorite> =
        state.favorites.values.filter { it.labelId == labelId }

    override fun favoritesOfArtist(artistId: String): List<Favorite> =
        state.favorites.values.filter { it.artistId == artistId }

    override fun topRatings(type: RatingType, lastPosition: Int): List<LabelRating> =
        state.ratings.filter {
            it.type == type && it.position <= lastPosition && it.isTopCandidate
        }

    override fun ratingsOfLabel(labelId: String): List<LabelRating> =
        state.ratings.filter { it.labelId == labelId }

    override fun ratedLabelCount(): Int = state.ratings.count { it.type == RatingType.OVERALL }

    override fun ratingsCalculatedAt(): Instant? = state.ratingsCalculatedAt

    override fun findRefreshToken(tokenHash: String): RefreshToken? = state.refreshTokens[tokenHash]

    override fun simulatedUntil(): Instant? = state.simulatedUntil

    override fun saveUser(user: User) {
        state.users[user.id] = user
    }

    override fun saveLabel(label: Label) {
        state.labels[label.id] = label
    }

    override fun saveArtist(artist: Artist) {
        state.artists[artist.id] = artist
    }

    override fun saveListing(listing: Listing) {
        state.listings[listing.id] = listing
    }

    override fun deleteListing(listingId: String) {
        state.listings.remove(listingId)
    }

    override fun saveDeal(deal: Deal) {
        state.deals[deal.id] = deal
    }

    override fun saveActivity(event: ActivityEvent) {
        state.activity[event.id] = event
    }

    override fun markActivityRead(labelId: String, eventId: String?) {
        for (entry in state.activity.entries) {
            val event = entry.value
            val isTarget = event.labelId == labelId && (eventId == null || entry.key == eventId)
            if (isTarget && !event.isRead) entry.setValue(event.copy(isRead = true))
        }
    }

    override fun saveFavorite(favorite: Favorite) {
        state.favorites[favoriteKey(favorite.labelId, favorite.artistId)] = favorite
    }

    override fun deleteFavorite(labelId: String, artistId: String) {
        state.favorites.remove(favoriteKey(labelId, artistId))
    }

    override fun replaceRatings(ratings: List<LabelRating>, calculatedAt: Instant) {
        state.ratings = ratings.toList()
        state.ratingsCalculatedAt = calculatedAt
    }

    override fun saveRefreshToken(token: RefreshToken) {
        state.refreshTokens[token.tokenHash] = token
    }

    override fun deleteRefreshToken(tokenHash: String) {
        state.refreshTokens.remove(tokenHash)
    }

    override fun setSimulatedUntil(instant: Instant) {
        state.simulatedUntil = instant
    }
}
