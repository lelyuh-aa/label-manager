package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.domain.errors.DomainException
import com.leliukh.labelmanager.backend.testing.ServicesFixture
import com.leliukh.labelmanager.backend.testing.expectFailure
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesServiceTest {

    private val fixture = ServicesFixture()

    @Test
    fun `adding twice keeps the first time and removing twice is fine`() = runTest {
        val watcher = fixture.register("watcher")
        val owner = fixture.register("owner")
        val artistId = fixture.anyArtistOf(owner.user.labelId)
        val firstTime = fixture.clock.now()

        fixture.favorites.add(watcher.user.labelId, artistId)
        fixture.clock.advanceBy(5.minutes)
        fixture.favorites.add(watcher.user.labelId, artistId)

        assertEquals(
            firstTime,
            fixture.store.read { findFavorite(watcher.user.labelId, artistId) }?.addedAt,
        )

        fixture.favorites.remove(watcher.user.labelId, artistId)
        fixture.favorites.remove(watcher.user.labelId, artistId)

        assertNull(fixture.store.read { findFavorite(watcher.user.labelId, artistId) })
    }

    @Test
    fun `a label cannot favorite its own or an unknown artist`() = runTest {
        val owner = fixture.register("owner")
        val artistId = fixture.anyArtistOf(owner.user.labelId)

        expectFailure<DomainException.CannotFavoriteOwnArtist> {
            fixture.favorites.add(owner.user.labelId, artistId)
        }
        expectFailure<DomainException.NotFound> {
            fixture.favorites.add(owner.user.labelId, "missing")
        }
        assertTrue(fixture.store.read { favoritesOfLabel(owner.user.labelId) }.isEmpty())
    }

    @Test
    fun `favorites of one label are invisible to another`() = runTest {
        val watcher = fixture.register("watcher")
        val other = fixture.register("other")
        val owner = fixture.register("owner")
        val artistId = fixture.anyArtistOf(owner.user.labelId)

        fixture.favorites.add(watcher.user.labelId, artistId)
        fixture.favorites.remove(other.user.labelId, artistId)

        assertNotNull(fixture.store.read { findFavorite(watcher.user.labelId, artistId) })
        assertEquals(0, fixture.favorites.page(other.user.labelId, null, 10).totalCount)
    }

    @Test
    fun `pages are newest first without repeats and resolve artist, listing and owner`() =
        runTest {
            val watcher = fixture.register("watcher")
            val owner = fixture.register("owner")
            val roster = fixture.store.read { artistsOfLabel(owner.user.labelId) }
            roster.forEach { artist ->
                fixture.clock.advanceBy(1.minutes)
                fixture.favorites.add(watcher.user.labelId, artist.id)
            }
            val listing =
                fixture.market.createListing(owner.user.labelId, roster.first().id, 1_000_000)

            val collected = mutableListOf<String>()
            var cursor: String? = null
            do {
                val page = fixture.favorites.page(watcher.user.labelId, cursor, 5)
                assertEquals(roster.size, page.totalCount)
                page.items.forEach { view ->
                    assertEquals(owner.user.labelId, view.label.id)
                    assertEquals(view.favorite.artistId, view.artist.artist.id)
                }
                collected += page.items.map { it.favorite.artistId }
                cursor = page.nextCursor
            } while (cursor != null)

            assertEquals(roster.map { it.id }.reversed(), collected)
            val first = fixture.favorites.page(watcher.user.labelId, null, roster.size).items
            assertEquals(listing.listing, first.last().artist.listing)
            expectFailure<DomainException.ValidationFailed> {
                fixture.favorites.page(watcher.user.labelId, "not-a-cursor", 5)
            }
        }
}
