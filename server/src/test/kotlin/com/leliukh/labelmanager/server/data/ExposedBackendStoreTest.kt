package com.leliukh.labelmanager.server.data

import com.leliukh.labelmanager.backend.domain.models.ActivityEvent
import com.leliukh.labelmanager.backend.domain.models.ActivityType
import com.leliukh.labelmanager.backend.domain.models.Listing
import com.leliukh.labelmanager.backend.domain.models.Artist
import com.leliukh.labelmanager.backend.domain.models.Genre
import com.leliukh.labelmanager.backend.domain.models.RefreshToken
import com.leliukh.labelmanager.backend.domain.models.Label
import com.leliukh.labelmanager.backend.domain.models.Deal
import com.leliukh.labelmanager.backend.domain.models.Favorite
import com.leliukh.labelmanager.backend.domain.models.LabelRating
import com.leliukh.labelmanager.backend.domain.models.RatingType
import com.leliukh.labelmanager.backend.domain.models.User
import java.sql.DriverManager
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExposedBackendStoreTest {

    @get:Rule val folder = TemporaryFolder()

    private val now = Instant.parse("2026-10-25T12:00:00Z")

    @Test
    fun `every entity round-trips through SQLite and survives a reopen`() = runTest {
        val file = folder.root.resolve("data/test.db")
        val store = ExposedBackendStore.sqlite(file)
        store.write {
            saveLabel(label)
            saveUser(user)
            saveArtist(artist)
            saveListing(listing)
            saveDeal(deal)
            saveActivity(event)
            saveFavorite(favorite)
            saveRefreshToken(token)
            setSimulatedUntil(now)
        }

        val reopened = ExposedBackendStore.sqlite(file)

        reopened.read {
            assertEquals(label, findLabel(label.id))
            assertEquals(user, findUserByEmail(user.email))
            assertEquals(artist, findArtist(artist.id))
            assertEquals(listOf(artist), artistsOfLabel(label.id))
            assertEquals(listing, findListingOfArtist(artist.id))
            assertEquals(listOf(deal), dealsOfArtist(artist.id))
            assertEquals(listOf(event), activityOfLabel(label.id))
            assertEquals(favorite, findFavorite(favorite.labelId, favorite.artistId))
            assertEquals(listOf(favorite), favoritesOfLabel(favorite.labelId))
            assertEquals(token, findRefreshToken(token.tokenHash))
            assertEquals(now, simulatedUntil())
        }
    }

    @Test
    fun `updates, deletes and marking activity read`() = runTest {
        val store = ExposedBackendStore.sqlite(folder.root.resolve("test.db"))
        store.write {
            saveLabel(label)
            saveListing(listing)
            saveActivity(event)
            saveRefreshToken(token)
        }

        store.write {
            saveLabel(label.copy(budget = 1))
            deleteListing(listing.id)
            markActivityRead(label.id)
            deleteRefreshToken(token.tokenHash)
        }

        store.read {
            assertEquals(1L, findLabel(label.id)?.budget)
            assertNull(findListing(listing.id))
            assertTrue(activityOfLabel(label.id).single().isRead)
            assertNull(findRefreshToken(token.tokenHash))
        }
    }

    @Test
    fun `saving a favorite again replaces it and deleting removes only that one`() = runTest {
        val store = ExposedBackendStore.sqlite(folder.root.resolve("test.db"))
        val other = Favorite("label-2", artist.id, now)
        store.write {
            saveFavorite(favorite)
            saveFavorite(other)
            saveFavorite(favorite.copy(addedAt = Instant.parse("2026-10-26T08:00:00Z")))
        }

        assertEquals(
            listOf(favorite.copy(addedAt = Instant.parse("2026-10-26T08:00:00Z"))),
            store.read { favoritesOfLabel(favorite.labelId) },
        )
        assertEquals(
            setOf(favorite.labelId, other.labelId),
            store.read { favoritesOfArtist(artist.id) }.map { it.labelId }.toSet(),
        )
        assertTrue(store.read { favoritesOfArtist("artist-unknown") }.isEmpty())

        store.write {
            deleteFavorite(favorite.labelId, favorite.artistId)
            deleteFavorite(favorite.labelId, "artist-unknown")
        }

        store.read {
            assertNull(findFavorite(favorite.labelId, favorite.artistId))
            assertEquals(other, findFavorite(other.labelId, other.artistId))
        }
    }

    @Test
    fun `new ratings replace the old ones and survive a reopen`() = runTest {
        val file = folder.root.resolve("test.db")
        val store = ExposedBackendStore.sqlite(file)
        store.write {
            replaceRatings(listOf(rating(RatingType.OVERALL, "label-old", position = 1)), now)
        }
        store.write { replaceRatings(ratings, now + 1.seconds) }

        ExposedBackendStore.sqlite(file).read {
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
            assertEquals(now + 1.seconds, ratingsCalculatedAt())
        }
    }

    @Test
    fun `a database created before ratings existed gets the table`() = runTest {
        val file = folder.root.resolve("test.db")
        ExposedBackendStore.sqlite(file).write { saveLabel(label) }
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { connection ->
            connection.createStatement().use { it.execute("DROP TABLE ratings") }
        }

        val store = ExposedBackendStore.sqlite(file)

        assertNull(store.read { ratingsCalculatedAt() })
        store.write { replaceRatings(ratings, now) }
        assertEquals(3, store.read { ratedLabelCount() })
        assertEquals(label, store.read { findLabel(label.id) })
    }

    @Test
    fun `a repriced listing and its event keep the price history`() = runTest {
        val file = folder.root.resolve("test.db")
        val repriced =
            listing.copy(
                askingPrice = 1_350_000,
                priceChangeCount = 2,
                priceChangedAt = now + 3.seconds,
                priceChangeableAt = now + 603.seconds,
            )
        val repricedEvent =
            event.copy(
                id = "event-2",
                type = ActivityType.FAVORITE_REPRICED,
                amount = 1_350_000,
                previousAmount = 1_500_000,
                valueBefore = null,
                valueAfter = null,
            )
        ExposedBackendStore.sqlite(file).write {
            saveListing(repriced)
            saveActivity(repricedEvent)
        }

        val reopened = ExposedBackendStore.sqlite(file)

        assertEquals(1_500_000L, repriced.initialPrice)
        assertEquals(repriced, reopened.read { findListing(listing.id) })
        assertEquals(listOf(repricedEvent), reopened.read { activityOfLabel(label.id) })
    }

    @Test
    fun `a database created before price changes existed gets the columns and keeps its rows`() =
        runTest {
            val file = folder.root.resolve("test.db")
            ExposedBackendStore.sqlite(file).write { saveLabel(label) }
            DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { connection ->
                connection.createStatement().use {
                    it.execute("DROP TABLE listings")
                    it.execute(
                        "CREATE TABLE listings (id VARCHAR(36) PRIMARY KEY, " +
                            "artist_id VARCHAR(36) NOT NULL UNIQUE, " +
                            "seller_label_id VARCHAR(36) NOT NULL, " +
                            "asking_price BIGINT NOT NULL, listed_at BIGINT NOT NULL)"
                    )
                    it.execute(
                        "INSERT INTO listings VALUES " +
                            "('listing-1', 'artist-1', 'label-1', 1500000, " +
                            "${now.toEpochMilliseconds()})"
                    )
                    it.execute("ALTER TABLE activity_events DROP COLUMN previous_amount")
                }
            }

            val store = ExposedBackendStore.sqlite(file)

            assertEquals(listing, store.read { findListing(listing.id) })
            store.write { saveActivity(event.copy(previousAmount = 1_000)) }
            assertEquals(1_000L, store.read { activityOfLabel(label.id) }.single().previousAmount)
            assertEquals(listing, ExposedBackendStore.sqlite(file).read { findListing(listing.id) })
        }

    @Test
    fun `deals since a moment include that moment, and artists of every label are listed`() =
        runTest {
            val store = ExposedBackendStore.sqlite(folder.root.resolve("test.db"))
            val otherArtist = artist.copy(id = "artist-2", labelId = "label-2")
            store.write {
                saveArtist(artist)
                saveArtist(otherArtist)
                saveDeal(deal.copy(id = "deal-0", signedAt = now - 1.seconds))
                saveDeal(deal)
                saveDeal(deal.copy(id = "deal-2", signedAt = now + 1.seconds))
            }

            store.read {
                assertEquals(setOf("deal-1", "deal-2"), dealsSince(now).map { it.id }.toSet())
                assertEquals(setOf(artist, otherArtist), allArtists().toSet())
            }
        }

    @Test
    fun `a throwing write rolls back`() = runTest {
        val store = ExposedBackendStore.sqlite(folder.root.resolve("test.db"))
        store.write { saveLabel(label) }

        runCatching {
            store.write {
                saveLabel(label.copy(budget = 0))
                error("rejected")
            }
        }

        assertEquals(label.budget, store.read { findLabel(label.id)?.budget })
    }

    @Test
    fun `concurrent writes do not lose updates`() = runTest {
        val store = ExposedBackendStore.sqlite(folder.root.resolve("test.db"))
        store.write { saveLabel(label.copy(budget = 0)) }

        withContext(Dispatchers.Default) {
            List(50) {
                    async {
                        store.write {
                            val current = requireNotNull(findLabel(label.id))
                            saveLabel(current.copy(budget = current.budget + 1))
                        }
                    }
                }
                .awaitAll()
        }

        assertEquals(50L, store.read { findLabel(label.id)?.budget })
    }

    private val label = Label("label-1", "Rhein Valley Records", "DE", 3_482_150, ownerUserId = "user-1")
    private val user = User("user-1", "producer@example.com", "hash", label.id, now)
    private val artist =
        Artist(
            id = "artist-1",
            labelId = label.id,
            firstName = "Lukas",
            lastName = "Brenner",
            countryCode = "DE",
            genre = Genre.POP,
            birthDate = LocalDate(1999, 3, 14),
            marketValue = 1_000_000,
            hits = 1,
        )
    private val listing = Listing("listing-1", artist.id, label.id, 1_500_000, now)
    private val deal =
        Deal(
            "deal-1",
            artist.id,
            "Lukas Brenner",
            "label-2",
            label.id,
            900_000,
            1_000_000,
            1_380_000,
            now,
        )
    private val event =
        ActivityEvent(
            id = "event-1",
            labelId = label.id,
            type = ActivityType.ARTIST_BOUGHT,
            occurredAt = now,
            artistId = artist.id,
            artistFirstName = "Lukas",
            artistLastName = "Brenner",
            artistGenre = Genre.POP,
            counterpartyLabelId = "label-2",
            amount = 900_000,
            valueBefore = 1_000_000,
            valueAfter = 1_380_000,
        )
    private val favorite = Favorite("label-3", artist.id, now)
    private val ratings =
        listOf(
            rating(RatingType.OVERALL, "label-2", position = 2, positionChange = -1),
            rating(RatingType.OVERALL, "label-1", position = 2),
            rating(RatingType.OVERALL, "label-3", position = 1, positionChange = 3),
            rating(RatingType.NET_WORTH, "label-1", position = 1, positionChange = 0),
            rating(RatingType.ACTIVITY, "label-1", position = 1, isTopCandidate = false),
        )
    private val token = RefreshToken("abc123", user.id, now)

    private fun rating(
        type: RatingType,
        labelId: String,
        position: Int,
        positionChange: Int? = null,
        isTopCandidate: Boolean = true,
    ) = LabelRating(type, labelId, position, 1_000L - position, positionChange, isTopCandidate)
}
