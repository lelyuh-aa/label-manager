package com.leliukh.labelmanager.backend.simulation

import com.leliukh.labelmanager.backend.SimulationConfig
import com.leliukh.labelmanager.backend.domain.models.ActivityType
import com.leliukh.labelmanager.backend.domain.models.Deal
import com.leliukh.labelmanager.backend.domain.rules.RatingRules
import com.leliukh.labelmanager.backend.generation.LabelGenerator
import com.leliukh.labelmanager.backend.testing.ServicesFixture
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RivalMarketSimulatorTest {

    @Test
    fun `the first run creates rival labels with a lively market`() = runTest {
        val fixture = ServicesFixture()
        val simulator = fixture.simulator()

        simulator.catchUp()

        val labels = fixture.store.read { allLabels() }
        assertEquals(24, labels.size)
        assertTrue(labels.none { it.isUserOwned })
        assertEquals(24 * 16, fixture.store.read { labels.sumOf { artistsOfLabel(it.id).size } })
        assertTrue(fixture.store.read { allListings() }.size in 20..30)
        assertTrue(fixture.store.read { allListings() }.all { it.listedAt <= fixture.clock.now })
        assertEquals(fixture.clock.now, fixture.store.read { simulatedUntil() })
        val signedArtists =
            fixture.store.read {
                labels.flatMap { artistsOfLabel(it.id) }.flatMap { dealsOfArtist(it.id) }
            }
        assertTrue(signedArtists.size >= 20)
        assertTrue(signedArtists.all { it.valueAfter > it.valueBefore })
    }

    @Test
    fun `seeding happens once`() = runTest {
        val fixture = ServicesFixture()
        val simulator = fixture.simulator()

        simulator.catchUp()
        fixture.clock.advanceBy(1.minutes)
        simulator.catchUp()

        assertEquals(24, fixture.store.read { allLabels() }.size)
    }

    @Test
    fun `rival trading keeps money and artists in the game`() = runTest {
        val fixture = ServicesFixture()
        val simulator = fixture.simulator()
        simulator.catchUp()
        val budgetBefore = fixture.store.read { allLabels().sumOf { it.budget } }
        val dealsBefore = fixture.dealCount()

        repeat(10) {
            fixture.clock.advanceBy(1.hours)
            simulator.catchUp()
        }

        assertEquals(budgetBefore, fixture.store.read { allLabels().sumOf { it.budget } })
        assertEquals(24 * 16, fixture.store.read { allLabels().sumOf { artistsOfLabel(it.id).size } })
        assertTrue(fixture.dealCount() > dealsBefore)
        assertTrue(fixture.store.read { allListings() }.isNotEmpty())
        assertTrue(fixture.store.read { allLabels() }.all { it.budget >= 0 })
    }

    @Test
    fun `a fairly priced user listing gets bought by a rival`() = runTest {
        val fixture = ServicesFixture()
        val simulator = fixture.simulator()
        simulator.catchUp()
        val seller = fixture.register("seller")
        val budget = fixture.labels.label(seller.user.labelId).label.budget
        val artistId = fixture.anyArtistOf(seller.user.labelId)
        fixture.market.createListing(seller.user.labelId, artistId, 1_000_000)

        repeat(12) {
            fixture.clock.advanceBy(1.hours)
            simulator.catchUp()
        }

        val firstSale = fixture.artists.details(seller.user.labelId, artistId).deals.last()
        assertEquals(seller.user.labelId, firstSale.from.id)
        assertTrue(!firstSale.to.isUserOwned)
        assertEquals(1_000_000L, firstSale.deal.price)
        assertEquals(budget + 1_000_000, fixture.labels.label(seller.user.labelId).label.budget)
        val sold = fixture.activity.page(seller.user.labelId, null, 10).page.items.first()
        assertEquals(ActivityType.ARTIST_SOLD, sold.event.type)
        assertEquals(firstSale.to.id, sold.counterparty?.id)
    }

    @Test
    fun `rivals ignore absurd asking prices and never overspend`() = runTest {
        val fixture = ServicesFixture()
        val simulator = fixture.simulator()
        simulator.catchUp()
        val seller = fixture.register("seller")
        val artistId = fixture.anyArtistOf(seller.user.labelId)
        val listing = fixture.market.createListing(seller.user.labelId, artistId, 50_000_000)

        repeat(24) {
            fixture.clock.advanceBy(1.hours)
            simulator.catchUp()
        }

        assertEquals(seller.user.labelId, fixture.store.read { findArtist(artistId) }?.labelId)
        assertEquals(listing.listing.id, fixture.store.read { findListingOfArtist(artistId) }?.id)
    }

    @Test
    fun `rival labels listing, trading and withdrawing favorites reach the user`() = runTest {
        val fixture = ServicesFixture()
        val simulator = fixture.simulator()
        simulator.catchUp()
        val watcher = fixture.register("watcher").user.labelId
        val rivalArtists =
            fixture.store.read {
                allLabels().filter { !it.isUserOwned }.flatMap { artistsOfLabel(it.id) }
            }
        rivalArtists.forEach { fixture.favorites.add(watcher, it.id) }
        val dealsBefore = fixture.dealCount()

        fixture.clock.advanceBy(2.hours)
        simulator.catchUp()
        fixture.clock.advanceBy(5.days)
        simulator.catchUp()

        val events = fixture.store.read { activityOfLabel(watcher) }.groupBy { it.type }
        assertEquals(
            setOf(
                ActivityType.FAVORITE_LISTED,
                ActivityType.FAVORITE_SOLD,
                ActivityType.FAVORITE_UNLISTED,
            ),
            events.keys,
        )
        assertEquals(
            fixture.dealCount() - dealsBefore,
            events.getValue(ActivityType.FAVORITE_SOLD).size,
        )
    }

    /** With every artist on the market, all of them are withdrawn in the same tick. */
    @Test
    fun `an artist is never withdrawn and listed again in the same moment`() = runTest {
        repeat(20) { seed ->
            val fixture = ServicesFixture(seed)
            val simulator = fixture.simulator(SimulationConfig(maxCatchUpTicks = 1))
            simulator.catchUp()
            fixture.store.write {
                allLabels()
                    .flatMap { artistsOfLabel(it.id) }
                    .filter { findListingOfArtist(it.id) == null }
                    .forEach { with(fixture.executor) { list(it, 1_000_000, fixture.clock.now) } }
            }

            fixture.clock.advanceBy(5.days)
            simulator.catchUp()

            assertTrue(fixture.store.read { allListings() }.isEmpty())
        }
    }

    @Test
    fun `a long pause replays a capped number of ticks`() = runTest {
        val fixture = ServicesFixture()
        val simulator = fixture.simulator(SimulationConfig(maxCatchUpTicks = 5))
        simulator.catchUp()
        val dealsBefore = fixture.dealCount()

        fixture.clock.advanceBy(30.days)
        simulator.catchUp()

        assertEquals(fixture.clock.now, fixture.store.read { simulatedUntil() })
        assertTrue(fixture.dealCount() - dealsBefore <= 5)
    }

    /** Two rivals can only trade with each other, so every second deal of an artist is a return. */
    @Test
    fun `rivals buy an artist back only after 30 days`() = runTest {
        val fixture = ServicesFixture()
        val simulator =
            fixture.simulator(SimulationConfig(rivalLabelCount = 2, historicalDeals = 0))
        simulator.catchUp()

        repeat(45 * 8) {
            fixture.clock.advanceBy(3.hours)
            simulator.catchUp()
        }

        val returnTimes = fixture.returnTimes()
        assertTrue(returnTimes.isNotEmpty())
        assertTrue(returnTimes.all { it >= RatingRules.RETURN_WINDOW })
    }

    @Test
    fun `a rival does not buy back artists it sold to a user`() = runTest {
        val fixture = ServicesFixture()
        val simulator =
            fixture.simulator(
                SimulationConfig(rivalLabelCount = 2, initialListings = 0, historicalDeals = 0)
            )
        simulator.catchUp()
        val user = fixture.register("user").user.labelId
        val (formerOwner, otherRival) =
            fixture.store.read { allLabels().filter { !it.isUserOwned } }
        val artistIds = fixture.store.read { artistsOfLabel(formerOwner.id).take(5).map { it.id } }
        artistIds.forEach { artistId ->
            val offer = fixture.market.createListing(formerOwner.id, artistId, 100_000)
            fixture.market.purchase(user, offer.listing.id)
            fixture.market.createListing(user, artistId, 100_000)
        }

        fixture.clock.advanceBy(3.hours)
        simulator.catchUp()

        val buyerIds =
            fixture.store.read {
                artistIds.flatMap(::dealsOfArtist).filter { it.fromLabelId == user }.map {
                    it.toLabelId
                }
            }
        assertEquals(List(5) { otherRival.id }, buyerIds)
    }

    @Test
    fun `the same seed and clock give the same market`() = runTest {
        val first = ServicesFixture(seed = 3)
        val second = ServicesFixture(seed = 3)

        listOf(first, second).forEach { fixture ->
            val simulator = fixture.simulator()
            simulator.catchUp()
            fixture.clock.advanceBy(3.hours)
            simulator.catchUp()
        }

        assertEquals(
            first.store.read { allListings() }.map { it.id }.sorted(),
            second.store.read { allListings() }.map { it.id }.sorted(),
        )
    }

    @Test
    fun `a disabled simulation creates nothing`() = runTest {
        val fixture = ServicesFixture()

        fixture.simulator(SimulationConfig(isEnabled = false)).catchUp()

        assertTrue(fixture.store.read { allLabels() }.isEmpty())
        assertNull(fixture.store.read { simulatedUntil() })
    }

    private fun ServicesFixture.simulator(config: SimulationConfig = SimulationConfig()) =
        RivalMarketSimulator(
            store = store,
            clock = clock,
            random = random,
            executor = executor,
            seeder =
                RivalLabelsSeeder(
                    config,
                    random,
                    LabelGenerator(random, idGenerator),
                    executor,
                    TimeZone.UTC,
                ),
            config = config,
        )

    /** For every artist who came back to a label: the time since that label last sold them. */
    private suspend fun ServicesFixture.returnTimes(): List<Duration> {
        val deals: List<Deal> = store.read { allArtists().flatMap { dealsOfArtist(it.id) } }
        return deals.mapNotNull { back ->
            deals
                .filter { it.artistId == back.artistId && it.fromLabelId == back.toLabelId }
                .filter { it.signedAt < back.signedAt }
                .maxOfOrNull { it.signedAt }
                ?.let { back.signedAt - it }
        }
    }

    private suspend fun ServicesFixture.dealCount(): Int = store.read {
        allLabels().flatMap { artistsOfLabel(it.id) }.sumOf { dealsOfArtist(it.id).size }
    }
}
