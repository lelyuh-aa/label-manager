package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.domain.models.ActivityType
import com.leliukh.labelmanager.backend.domain.models.ActivityView
import com.leliukh.labelmanager.backend.testing.ServicesFixture
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Events about artists in a label's favorites. */
class FavoriteActivityTest {

    private val fixture = ServicesFixture()

    @Test
    fun `everyone who starred a listed artist is told who sells it and for how much`() = runTest {
        val seller = register("seller")
        val watchers = listOf(register("watcher"), register("other"))
        val stranger = register("stranger")
        val artistId = fixture.anyArtistOf(seller)
        watchers.forEach { fixture.favorites.add(it, artistId) }

        fixture.market.createListing(seller, artistId, 1_500_000)

        watchers.forEach { watcher ->
            val view = feed(watcher).single()
            assertEquals(ActivityType.FAVORITE_LISTED, view.event.type)
            assertEquals(artistId, view.event.artistId)
            assertEquals(seller, view.counterparty?.id)
            assertEquals(1_500_000L, view.event.amount)
            assertEquals(1, fixture.activity.page(watcher, null, 20).unreadCount)
        }
        assertEquals(listOf(ActivityType.ARTIST_LISTED), types(seller))
        assertTrue(feed(stranger).isEmpty())
    }

    @Test
    fun `a withdrawal and a new listing are separate events`() = runTest {
        val seller = register("seller")
        val watcher = register("watcher")
        val artistId = fixture.anyArtistOf(seller)
        fixture.favorites.add(watcher, artistId)

        val first = fixture.market.createListing(seller, artistId, 1_500_000)
        fixture.clock.advanceBy(1.minutes)
        fixture.market.withdraw(seller, first.listing.id)
        fixture.clock.advanceBy(1.minutes)
        fixture.market.createListing(seller, artistId, 1_200_000)

        val feed = feed(watcher)
        assertEquals(
            listOf(
                ActivityType.FAVORITE_LISTED to 1_200_000L,
                ActivityType.FAVORITE_UNLISTED to null,
                ActivityType.FAVORITE_LISTED to 1_500_000L,
            ),
            feed.map { it.event.type to it.event.amount },
        )
        assertTrue(feed.all { it.counterparty?.id == seller })
    }

    @Test
    fun `a sale names the buyer, who sees only the own purchase`() = runTest {
        val seller = register("seller")
        val buyer = register("buyer")
        val watcher = register("watcher")
        val artistId = fixture.anyArtistOf(seller)
        fixture.favorites.add(buyer, artistId)
        fixture.favorites.add(watcher, artistId)
        val listing = fixture.market.createListing(seller, artistId, 1_500_000)
        fixture.clock.advanceBy(1.minutes)

        fixture.market.purchase(buyer, listing.listing.id)

        val sold = feed(watcher).first()
        assertEquals(ActivityType.FAVORITE_SOLD, sold.event.type)
        assertEquals(buyer, sold.counterparty?.id)
        assertEquals(1_500_000L, sold.event.amount)
        assertNull(sold.event.valueAfter)
        assertEquals(listOf(ActivityType.ARTIST_BOUGHT, ActivityType.FAVORITE_LISTED), types(buyer))
        assertEquals(listOf(ActivityType.ARTIST_SOLD, ActivityType.ARTIST_LISTED), types(seller))
    }

    @Test
    fun `a favorite is followed to its new label`() = runTest {
        val seller = register("seller")
        val buyer = register("buyer")
        val watcher = register("watcher")
        val artistId = fixture.anyArtistOf(seller)
        fixture.favorites.add(watcher, artistId)
        val listing = fixture.market.createListing(seller, artistId, 1_000)
        fixture.market.purchase(buyer, listing.listing.id)
        fixture.clock.advanceBy(1.minutes)

        fixture.market.createListing(buyer, artistId, 2_000)

        val listed = feed(watcher).first()
        assertEquals(ActivityType.FAVORITE_LISTED, listed.event.type)
        assertEquals(buyer, listed.counterparty?.id)
    }

    @Test
    fun `several favorites listed at the same moment give an event each`() = runTest {
        val seller = register("seller")
        val watcher = register("watcher")
        val artistIds = fixture.store.read { artistsOfLabel(seller) }.take(3).map { it.id }
        artistIds.forEach { fixture.favorites.add(watcher, it) }

        artistIds.forEach { fixture.market.createListing(seller, it, 1_000) }

        assertEquals(artistIds.toSet(), feed(watcher).map { it.event.artistId }.toSet())
        assertEquals(3, feed(watcher).size)
    }

    @Test
    fun `starring a listed artist tells nothing and removing the star ends the events`() = runTest {
        val seller = register("seller")
        val watcher = register("watcher")
        val artistId = fixture.anyArtistOf(seller)
        val listing = fixture.market.createListing(seller, artistId, 1_000)

        fixture.favorites.add(watcher, artistId)
        assertTrue(feed(watcher).isEmpty())

        fixture.favorites.remove(watcher, artistId)
        fixture.market.withdraw(seller, listing.listing.id)
        assertTrue(feed(watcher).isEmpty())
    }

    private suspend fun register(name: String): String = fixture.register(name).user.labelId

    private suspend fun feed(labelId: String): List<ActivityView> =
        fixture.activity.page(labelId, null, 20).page.items

    private suspend fun types(labelId: String): List<ActivityType> =
        feed(labelId).map { it.event.type }
}
