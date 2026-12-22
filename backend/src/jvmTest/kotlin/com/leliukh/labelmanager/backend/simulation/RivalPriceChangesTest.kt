package com.leliukh.labelmanager.backend.simulation

import com.leliukh.labelmanager.backend.SimulationConfig
import com.leliukh.labelmanager.backend.domain.errors.DomainException
import com.leliukh.labelmanager.backend.domain.models.ActivityEvent
import com.leliukh.labelmanager.backend.domain.models.ActivityType
import com.leliukh.labelmanager.backend.testing.ServicesFixture
import com.leliukh.labelmanager.backend.testing.race
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rival labels changing the prices of their listings, as the simulation runs. */
class RivalPriceChangesTest {

    @Test
    fun `seeded listings older than a day start with their past price cuts`() = runTest {
        val fixture = ServicesFixture()

        fixture.simulator().catchUp()

        val now = fixture.clock.now
        val listings = fixture.store.read { allListings() }
        assertTrue(listings.any { it.priceChangeCount > 0 })
        listings.forEach { listing ->
            val value = fixture.store.read { findArtist(listing.artistId) }!!.marketValue
            val age = now - listing.listedAt
            assertTrue(listing.priceChangeCount <= (age / 1.days).toInt())
            if (age >= 1.days + 1.hours) assertTrue(listing.priceChangeCount >= 1)
            assertEquals(listing.priceChangeCount > 0, listing.askingPrice < listing.initialPrice)
            assertTrue(listing.askingPrice >= value * 0.9)
            listing.priceChangedAt?.let { changedAt ->
                assertTrue(changedAt < now)
                assertTrue(changedAt - listing.listedAt >= RivalPricing.CUT_AFTER)
            }
        }
    }

    /**
     * Follows every listing of a favorite through the watcher's events, from listing to sale or
     * withdrawal, and checks each price change against the rules of [RivalPricing].
     */
    @Test
    fun `rival listings rise at most once before their cuts and are cut at most once a day`() =
        runTest {
            val fixture = ServicesFixture()
            val simulator = fixture.simulator()
            simulator.catchUp()
            val watcher = fixture.register("watcher").user.labelId
            fixture.store
                .read { allLabels().filter { !it.isUserOwned }.flatMap { artistsOfLabel(it.id) } }
                .forEach { fixture.favorites.add(watcher, it.id) }

            repeat(4 * 24) {
                fixture.clock.advanceBy(1.hours)
                simulator.catchUp()
            }

            val events = fixture.store.read { activityOfLabel(watcher) }
            var cuts = 0
            events.groupBy { it.artistId }.values.forEach { ofArtist ->
                cuts += checkListingLives(ofArtist.sortedBy { it.occurredAt })
            }
            assertTrue(cuts > 0)
        }

    @Test
    fun `a rival price cut and a user's purchase at the old price never both take effect`() =
        runTest {
            repeat(10) { seed ->
                val fixture = ServicesFixture(seed)
                val config =
                    SimulationConfig(
                        priceChangeChance = 1.0,
                        initialListings = 0,
                        historicalDeals = 0,
                    )
                val simulator = fixture.simulator(config)
                simulator.catchUp()
                val buyer = fixture.register("buyer").user.labelId
                val budget = fixture.labels.label(buyer).label.budget
                val (rival, artist) =
                    fixture.store.read {
                        val rival = allLabels().first { !it.isUserOwned }
                        rival to artistsOfLabel(rival.id).first()
                    }
                val price = (artist.marketValue * 13 / 10 / 10_000 + 1) * 10_000
                val listing =
                    fixture.store.write {
                        with(fixture.executor) { list(artist, price, fixture.clock.now) }
                    }
                fixture.clock.advanceBy(RivalPricing.CUT_AFTER - config.tick)
                fixture.store.write { setSimulatedUntil(fixture.clock.now) }
                fixture.clock.advanceBy(config.tick)

                val (tick, purchase) =
                    race(
                        { simulator.catchUp() },
                        { fixture.market.purchase(buyer, listing.id, expectedPrice = price) },
                    )

                assertTrue(tick.isSuccess)
                val stored = fixture.store.read { findListing(listing.id) }
                val owner = fixture.store.read { findArtist(artist.id) }!!.labelId
                if (purchase.isSuccess) {
                    assertEquals(price, purchase.getOrThrow().deal.deal.price)
                    assertNull(stored)
                    assertEquals(buyer, owner)
                } else {
                    val changed = purchase.exceptionOrNull() as DomainException.PriceChanged
                    assertTrue(changed.askingPrice < price)
                    assertEquals(changed.askingPrice, stored?.askingPrice)
                    assertEquals(1, stored?.priceChangeCount)
                    assertEquals(rival.id, owner)
                    assertEquals(budget, fixture.labels.label(buyer).label.budget)
                }
            }
        }

    /** @return number of price cuts checked */
    private fun checkListingLives(events: List<ActivityEvent>): Int {
        var cuts = 0
        var life: ListingLife? = null
        val soldAt = events.filter { it.type == ActivityType.FAVORITE_SOLD }.map { it.occurredAt }
        events.forEach { event ->
            when (event.type) {
                ActivityType.FAVORITE_LISTED -> life = ListingLife(event.occurredAt)

                ActivityType.FAVORITE_REPRICED -> {
                    assertFalse(event.occurredAt in soldAt)
                    val current = life ?: return@forEach
                    val price = event.amount!!
                    val previous = event.previousAmount!!
                    assertEquals(0L, price % RivalPricing.PRICE_STEP)
                    if (price > previous) {
                        assertFalse(current.hasRisen)
                        assertEquals(0, current.cuts)
                        val age = event.occurredAt - current.listedAt
                        assertTrue(age >= RivalPricing.RISE_AFTER && age < RivalPricing.CUT_AFTER)
                        current.hasRisen = true
                    } else {
                        assertTrue(event.occurredAt - current.lastChange >= RivalPricing.CUT_AFTER)
                        assertTrue(price >= previous * 0.9 - RivalPricing.PRICE_STEP)
                        current.cuts++
                        cuts++
                        assertTrue(current.cuts <= 3)
                    }
                    current.lastChange = event.occurredAt
                }

                else -> life = null
            }
        }
        return cuts
    }

    /** What happened to one listing so far. */
    private class ListingLife(val listedAt: Instant) {
        var lastChange: Instant = listedAt
        var cuts: Int = 0
        var hasRisen: Boolean = false
    }
}
