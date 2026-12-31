package com.leliukh.labelmanager.backend.data.memory

import com.leliukh.labelmanager.backend.domain.models.Artist
import com.leliukh.labelmanager.backend.domain.models.Deal
import com.leliukh.labelmanager.backend.domain.models.Favorite
import com.leliukh.labelmanager.backend.domain.models.Genre
import com.leliukh.labelmanager.backend.domain.models.Label
import com.leliukh.labelmanager.backend.domain.models.LabelRating
import com.leliukh.labelmanager.backend.domain.models.Listing
import com.leliukh.labelmanager.backend.domain.models.RatingType
import com.leliukh.labelmanager.backend.testing.LockableSnapshotStorage
import com.leliukh.labelmanager.backend.testing.TemporaryDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.io.IOException

class InMemoryBackendStoreTest {

    private val folder = TemporaryDirectory()

    @AfterTest
    fun deleteFolder() = folder.delete()

    @Test
    fun `a throwing write changes nothing`() = runTest {
        val store = InMemoryBackendStore(snapshotStorage = null)
        store.write { saveLabel(label(budget = 100)) }

        runCatching {
            store.write {
                saveLabel(label(budget = 0))
                error("rejected")
            }
        }

        assertEquals(100L, store.read { findLabel("label-1")?.budget })
    }

    @Test
    fun `the state survives a restart through the snapshot file`() = runTest {
        val storage = FileSnapshotStorage(folder.file("nested/store.json"))
        val first = InMemoryBackendStore(storage, Dispatchers.Unconfined)
        first.write {
            saveLabel(label(budget = 42))
            setSimulatedUntil(Instant.parse("2026-10-25T10:00:00Z"))
        }

        val second = InMemoryBackendStore(storage, Dispatchers.Unconfined)

        assertEquals(42L, second.read { findLabel("label-1")?.budget })
        assertEquals(Instant.parse("2026-10-25T10:00:00Z"), second.read { simulatedUntil() })
        assertEquals(listOf("store.json"), folder.names("nested"))
    }

    @Test
    fun `a corrupt snapshot is discarded`() = runTest {
        val storage = snapshotWith("{not json")

        val store = InMemoryBackendStore(storage, Dispatchers.Unconfined)

        assertNull(store.read { findLabel("label-1") })
        assertTrue(store.read { allLabels() }.isEmpty())
    }

    @Test
    fun `a snapshot that cannot be read fails the access and is kept`() = runTest {
        val storage = LockableSnapshotStorage()
        InMemoryBackendStore(storage, Dispatchers.Unconfined).write { saveLabel(label(budget = 42)) }
        val stored = storage.content
        val store = InMemoryBackendStore(storage, Dispatchers.Unconfined)

        storage.isLocked = true
        assertFailsWith<IOException> { store.read { findLabel("label-1") } }
        assertFailsWith<IOException> { store.write { saveLabel(label(budget = 0)) } }

        assertEquals(stored, storage.content)
    }

    @Test
    fun `a snapshot is loaded once it can be read`() = runTest {
        val storage = LockableSnapshotStorage()
        InMemoryBackendStore(storage, Dispatchers.Unconfined).write { saveLabel(label(budget = 42)) }
        val store = InMemoryBackendStore(storage, Dispatchers.Unconfined)
        storage.isLocked = true
        assertFailsWith<IOException> { store.read { findLabel("label-1") } }

        storage.isLocked = false

        assertEquals(42L, store.read { findLabel("label-1")?.budget })
    }

    @Test
    fun `favorites are kept per label and artist and survive a restart`() = runTest {
        val storage = FileSnapshotStorage(folder.file("store.json"))
        val first = InMemoryBackendStore(storage, Dispatchers.Unconfined)
        first.write {
            saveFavorite(favorite("label-1", "artist-1", at = "2026-10-25T10:00:00Z"))
            saveFavorite(favorite("label-1", "artist-2", at = "2026-10-25T11:00:00Z"))
            saveFavorite(favorite("label-2", "artist-1", at = "2026-10-25T11:30:00Z"))
            saveFavorite(favorite("label-1", "artist-1", at = "2026-10-25T12:00:00Z"))
            deleteFavorite("label-1", "artist-2")
            deleteFavorite("label-1", "artist-unknown")
        }

        val second = InMemoryBackendStore(storage, Dispatchers.Unconfined)

        second.read {
            assertEquals(
                listOf(favorite("label-1", "artist-1", at = "2026-10-25T12:00:00Z")),
                favoritesOfLabel("label-1"),
            )
            assertNull(findFavorite("label-1", "artist-2"))
            assertEquals(
                favorite("label-2", "artist-1", at = "2026-10-25T11:30:00Z"),
                findFavorite("label-2", "artist-1"),
            )
            assertEquals(
                setOf("label-1", "label-2"),
                favoritesOfArtist("artist-1").map { it.labelId }.toSet(),
            )
            assertTrue(favoritesOfArtist("artist-2").isEmpty())
        }
    }

    @Test
    fun `a snapshot written before favorites and ratings existed still loads`() = runTest {
        val storage =
            snapshotWith(
                    """{"version":1,"labels":[{"id":"label-1","name":"Rhein Valley Records",""" +
                        """"countryCode":"DE","budget":42,"ownerUserId":null}]}"""
            )

        val store = InMemoryBackendStore(storage, Dispatchers.Unconfined)

        assertEquals(42L, store.read { findLabel("label-1")?.budget })
        assertTrue(store.read { favoritesOfLabel("label-1") }.isEmpty())
        assertEquals(0, store.read { ratedLabelCount() })
        assertNull(store.read { ratingsCalculatedAt() })
    }

    @Test
    fun `a listing written before price changes existed keeps its price as the initial one`() =
        runTest {
            val storage =
                snapshotWith(
                        """{"version":1,"listings":[{"id":"listing-1","artistId":"artist-1",""" +
                            """"sellerLabelId":"label-1","askingPrice":1500000,""" +
                            """"listedAt":"2026-10-25T12:00:00Z"}]}"""
                )

            val listing = InMemoryBackendStore(storage, Dispatchers.Unconfined).read {
                findListing("listing-1")
            }

            assertEquals(1_500_000L, listing?.initialPrice)
            assertEquals(0, listing?.priceChangeCount)
            assertNull(listing?.priceChangedAt)
            assertEquals(listing?.listedAt, listing?.priceChangeableAt)
        }

    @Test
    fun `a repriced listing survives a restart`() = runTest {
        val storage = FileSnapshotStorage(folder.file("store.json"))
        val listedAt = Instant.parse("2026-10-25T12:00:00Z")
        val listing =
            Listing(
                id = "listing-1",
                artistId = "artist-1",
                sellerLabelId = "label-1",
                askingPrice = 1_350_000,
                listedAt = listedAt,
                initialPrice = 1_500_000,
                priceChangeCount = 1,
                priceChangedAt = listedAt + 1.hours,
                priceChangeableAt = listedAt + 1.hours + 10.minutes,
            )
        InMemoryBackendStore(storage, Dispatchers.Unconfined).write { saveListing(listing) }

        val restored = InMemoryBackendStore(storage, Dispatchers.Unconfined).read {
            findListing(listing.id)
        }

        assertEquals(listing, restored)
    }

    @Test
    fun `new ratings replace the old ones and survive a restart`() = runTest {
        val storage = FileSnapshotStorage(folder.file("store.json"))
        val calculatedAt = Instant.parse("2026-10-25T12:00:00Z")
        val first = InMemoryBackendStore(storage, Dispatchers.Unconfined)
        first.write {
            replaceRatings(
                listOf(rating(RatingType.OVERALL, "label-old", position = 1)),
                Instant.parse("2026-10-25T11:00:00Z"),
            )
        }
        first.write { replaceRatings(ratings, calculatedAt) }

        val second = InMemoryBackendStore(storage, Dispatchers.Unconfined)

        second.read {
            assertEquals(
                setOf("label-1", "label-2", "label-3"),
                topRatings(RatingType.OVERALL, lastPosition = 2).map { it.labelId }.toSet(),
            )
            assertEquals(
                listOf("label-3"),
                topRatings(RatingType.OVERALL, lastPosition = 1).map { it.labelId },
            )
            assertEquals(
                ratings.filter { it.labelId == "label-1" }.toSet(),
                ratingsOfLabel("label-1").toSet(),
            )
            assertTrue(topRatings(RatingType.ACTIVITY, lastPosition = 1).isEmpty())
            assertTrue(ratingsOfLabel("label-old").isEmpty())
            assertEquals(3, ratedLabelCount())
            assertEquals(calculatedAt, ratingsCalculatedAt())
        }
    }

    @Test
    fun `deals since a moment include that moment and artists of every label are listed`() =
        runTest {
            val store = InMemoryBackendStore(snapshotStorage = null)
            store.write {
                saveArtist(artist("artist-1", "label-1"))
                saveArtist(artist("artist-2", "label-2"))
                saveDeal(deal("deal-1", at = "2026-10-25T09:59:59Z"))
                saveDeal(deal("deal-2", at = "2026-10-25T10:00:00Z"))
                saveDeal(deal("deal-3", at = "2026-10-25T11:00:00Z"))
            }

            store.read {
                assertEquals(
                    setOf("deal-2", "deal-3"),
                    dealsSince(Instant.parse("2026-10-25T10:00:00Z")).map { it.id }.toSet(),
                )
                assertEquals(
                    setOf("artist-1", "artist-2"),
                    allArtists().map { it.id }.toSet(),
                )
            }
        }

    @Test
    fun `concurrent writes do not lose updates`() = runTest {
        val store = InMemoryBackendStore(snapshotStorage = null)
        store.write { saveLabel(label(budget = 0)) }

        withContext(Dispatchers.Default) {
            List(200) {
                    async {
                        store.write {
                            val current = requireNotNull(findLabel("label-1"))
                            saveLabel(current.copy(budget = current.budget + 1))
                        }
                    }
                }
                .awaitAll()
        }

        assertEquals(200L, store.read { findLabel("label-1")?.budget })
    }

    private val ratings =
        listOf(
            rating(RatingType.OVERALL, "label-2", position = 2, positionChange = -1),
            rating(RatingType.OVERALL, "label-1", position = 2),
            rating(RatingType.OVERALL, "label-3", position = 1, positionChange = 3),
            rating(RatingType.NET_WORTH, "label-1", position = 1, positionChange = 0),
            rating(RatingType.ACTIVITY, "label-1", position = 1, isTopCandidate = false),
        )

    private fun snapshotWith(content: String): FileSnapshotStorage =
        FileSnapshotStorage(folder.file("store.json")).also { it.write(content) }

    private fun rating(
        type: RatingType,
        labelId: String,
        position: Int,
        positionChange: Int? = null,
        isTopCandidate: Boolean = true,
    ) = LabelRating(type, labelId, position, 1_000L - position, positionChange, isTopCandidate)

    private fun artist(id: String, labelId: String) =
        Artist(id, labelId, "Lukas", "Brenner", "DE", Genre.POP, LocalDate(1999, 3, 14), 1_000_000, 1)

    private fun deal(id: String, at: String) =
        Deal(
            id = id,
            artistId = "artist-1",
            artistName = "Lukas Brenner",
            fromLabelId = "label-2",
            toLabelId = "label-1",
            price = 900_000,
            valueBefore = 1_000_000,
            valueAfter = 1_380_000,
            signedAt = Instant.parse(at),
        )

    private fun favorite(labelId: String, artistId: String, at: String) =
        Favorite(labelId = labelId, artistId = artistId, addedAt = Instant.parse(at))

    private fun label(budget: Long) =
        Label(
            id = "label-1",
            name = "Rhein Valley Records",
            countryCode = "DE",
            budget = budget,
            ownerUserId = null,
        )
}
