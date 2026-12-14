package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.domain.errors.DomainException
import com.leliukh.labelmanager.backend.domain.models.ActivityType
import com.leliukh.labelmanager.backend.domain.models.Listing
import com.leliukh.labelmanager.backend.testing.ServicesFixture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Price changes racing purchases, withdrawals and each other. Every test starts the operations at
 * the same moment on several threads, repeats that for many listings, and checks that each round
 * ends in one of the states a serial order would give: no money moves twice, nothing is half done.
 */
class ListingPriceRaceTest {

    private val fixture = ServicesFixture()
    private val cooldown = fixture.config.priceChangeCooldown

    @Test
    fun `a price change and a purchase at the old price never both take effect`() = runTest {
        val seller = register("seller")
        val buyer = register("buyer")
        val sellerStart = budget(seller)
        val buyerStart = budget(buyer)
        var purchases = 0

        repeat(ROUNDS) { round ->
            val listing = list(seller, OLD_PRICE)

            val (change, purchase) =
                race(
                    { fixture.market.changePrice(seller, listing.id, NEW_PRICE) },
                    { fixture.market.purchase(buyer, listing.id, expectedPrice = OLD_PRICE) },
                )

            val stored = fixture.store.read { findListing(listing.id) }
            val owner = fixture.store.read { findArtist(listing.artistId) }!!.labelId
            when {
                purchase.isSuccess -> {
                    purchases++
                    assertFailure<DomainException.ListingNotAvailable>(change)
                    assertEquals(OLD_PRICE, purchase.getOrThrow().deal.deal.price)
                    assertNull(stored)
                    assertEquals(buyer, owner)
                    assertEquals(
                        listOf(ActivityType.ARTIST_SOLD, ActivityType.ARTIST_LISTED),
                        eventsAbout(seller, listing),
                    )
                }

                change.isSuccess -> {
                    val changed = assertFailure<DomainException.PriceChanged>(purchase)
                    assertEquals(NEW_PRICE, changed.askingPrice)
                    assertEquals(NEW_PRICE, stored?.askingPrice)
                    assertEquals(1, stored?.priceChangeCount)
                    assertEquals(seller, owner)
                    assertTrue(eventsAbout(buyer, listing).isEmpty())
                }

                else -> fail("Round $round: both failed: $change, $purchase")
            }
        }

        assertEquals(sellerStart + purchases * OLD_PRICE, budget(seller))
        assertEquals(buyerStart - purchases * OLD_PRICE, budget(buyer))
    }

    @Test
    fun `a price change among simultaneous buyers lets at most one deal through`() = runTest {
        val seller = register("seller")
        val buyers = List(4) { register("buyer$it") }
        val buyerStart = buyers.sumOf { budget(it) }
        var dealCount = 0

        repeat(ROUNDS) {
            val listing = list(seller, OLD_PRICE)

            val (change, purchases) =
                race(
                    { fixture.market.changePrice(seller, listing.id, NEW_PRICE) },
                    {
                        raceAll(
                            buyers.map { buyer ->
                                suspend {
                                    fixture.market.purchase(
                                        buyer,
                                        listing.id,
                                        expectedPrice = OLD_PRICE,
                                    )
                                }
                            }
                        )
                    },
                )
            val bought = purchases.getOrThrow()

            val deals = bought.count { it.isSuccess }
            dealCount += deals
            if (change.isSuccess) {
                assertEquals(0, deals)
                bought.forEach { assertFailure<DomainException.PriceChanged>(it) }
            } else {
                assertEquals(1, deals)
                assertFailure<DomainException.ListingNotAvailable>(change)
                bought
                    .filter { it.isFailure }
                    .forEach { assertFailure<DomainException.ListingNotAvailable>(it) }
            }
        }

        assertEquals(buyerStart - dealCount * OLD_PRICE, buyers.sumOf { budget(it) })
        assertEquals(16 - dealCount, fixture.labels.label(seller).artists.size)
    }

    @Test
    fun `of simultaneous price changes exactly one wins`() = runTest {
        val seller = register("seller")
        val watcher = register("watcher")

        repeat(ROUNDS) {
            val listing = list(seller, OLD_PRICE)
            fixture.favorites.add(watcher, listing.artistId)

            val results =
                raceAll(
                    List(6) { index ->
                        suspend {
                            fixture.market.changePrice(seller, listing.id, NEW_PRICE + index)
                        }
                    }
                )

            assertEquals(1, results.count { it.isSuccess })
            results
                .filter { it.isFailure }
                .forEach { assertFailure<DomainException.PriceChangeTooSoon>(it) }
            val winner = results.single { it.isSuccess }.getOrThrow().listing
            val stored = fixture.store.read { findListing(listing.id) }!!
            assertEquals(winner, stored)
            assertEquals(1, stored.priceChangeCount)
            assertEquals(OLD_PRICE, stored.initialPrice)
            assertEquals(
                1,
                eventsAbout(seller, listing).count { it == ActivityType.ARTIST_REPRICED },
            )
            assertEquals(
                listOf(ActivityType.FAVORITE_REPRICED),
                eventsAbout(watcher, listing),
            )
        }
    }

    @Test
    fun `a price change and a withdrawal end with the listing gone`() = runTest {
        val seller = register("seller")

        repeat(ROUNDS) {
            val listing = list(seller, OLD_PRICE)

            val (change, withdrawal) =
                race(
                    { fixture.market.changePrice(seller, listing.id, NEW_PRICE) },
                    { fixture.market.withdraw(seller, listing.id) },
                )

            assertTrue(withdrawal.isSuccess)
            assertNull(fixture.store.read { findListing(listing.id) })
            val events = eventsAbout(seller, listing).toSet()
            if (change.isSuccess) {
                assertEquals(
                    setOf(
                        ActivityType.ARTIST_LISTED,
                        ActivityType.ARTIST_REPRICED,
                        ActivityType.ARTIST_UNLISTED,
                    ),
                    events,
                )
            } else {
                assertFailure<DomainException.ListingNotAvailable>(change)
                assertEquals(
                    setOf(ActivityType.ARTIST_LISTED, ActivityType.ARTIST_UNLISTED),
                    events,
                )
            }
        }
    }

    private suspend fun register(name: String): String = fixture.register(name).user.labelId

    private suspend fun budget(labelId: String): Long = fixture.labels.label(labelId).label.budget

    /**
     * Lists an artist of the seller that is not on the market and moves the clock past the
     * cooldown. The clock moves before listing too, so the events of one round are all later than
     * those of the round before.
     */
    private suspend fun list(seller: String, price: Long): Listing {
        fixture.clock.advanceBy(1.minutes)
        val artistId =
            fixture.store.read {
                artistsOfLabel(seller).first { findListingOfArtist(it.id) == null }.id
            }
        val listing = fixture.market.createListing(seller, artistId, price).listing
        fixture.clock.advanceBy(cooldown)
        return listing
    }

    /** @return the label's events about the listed artist since the listing, newest first */
    private suspend fun eventsAbout(labelId: String, listing: Listing): List<ActivityType> =
        fixture.activity
            .page(labelId, null, 200)
            .page
            .items
            .filter { it.event.artistId == listing.artistId }
            .filter { it.event.occurredAt >= listing.listedAt }
            .map { it.event.type }

    private suspend fun <A, B> race(
        first: suspend () -> A,
        second: suspend () -> B,
    ): Pair<Result<A>, Result<B>> =
        withContext(Dispatchers.Default) {
            val a = async { runCatching { first() } }
            val b = async { runCatching { second() } }
            a.await() to b.await()
        }

    private suspend fun <T> raceAll(blocks: List<suspend () -> T>): List<Result<T>> =
        withContext(Dispatchers.Default) {
            blocks.map { block -> async { runCatching { block() } } }.awaitAll()
        }

    private inline fun <reified T : DomainException> assertFailure(result: Result<*>): T {
        val error = result.exceptionOrNull()
        if (error !is T) fail("Expected ${T::class.simpleName}, got ${result.getOrNull() ?: error}")
        return error as T
    }

    private companion object {
        const val ROUNDS = 10
        const val OLD_PRICE = 1_000L
        const val NEW_PRICE = 1_100L
    }
}
