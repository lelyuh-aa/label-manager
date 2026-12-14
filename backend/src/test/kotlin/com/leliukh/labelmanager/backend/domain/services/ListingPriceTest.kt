package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.domain.errors.DomainException
import com.leliukh.labelmanager.backend.domain.models.ActivityType
import com.leliukh.labelmanager.backend.domain.models.ActivityView
import com.leliukh.labelmanager.backend.testing.ServicesFixture
import com.leliukh.labelmanager.backend.testing.expectFailure
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Changing the asking price of an open listing, and buying a listing whose price changed. */
class ListingPriceTest {

    private val fixture = ServicesFixture()
    private val cooldown = fixture.config.priceChangeCooldown

    @Test
    fun `a new listing starts at its initial price, fixed for the cooldown`() = runTest {
        val seller = register("seller")

        val listing = list(seller, 1_500_000).listing

        assertEquals(1_500_000L, listing.initialPrice)
        assertEquals(0, listing.priceChangeCount)
        assertNull(listing.priceChangedAt)
        assertEquals(fixture.clock.now + cooldown, listing.priceChangeableAt)
    }

    @Test
    fun `the seller changes the price and the listing keeps its age and initial price`() = runTest {
        val seller = register("seller")
        val listing = list(seller, 1_500_000).listing
        fixture.clock.advanceBy(cooldown)

        val repriced = fixture.market.changePrice(seller, listing.id, 1_350_000).listing

        assertEquals(1_350_000L, repriced.askingPrice)
        assertEquals(1_500_000L, repriced.initialPrice)
        assertEquals(1, repriced.priceChangeCount)
        assertEquals(listing.listedAt, repriced.listedAt)
        assertEquals(fixture.clock.now, repriced.priceChangedAt)
        assertEquals(fixture.clock.now + cooldown, repriced.priceChangeableAt)
        assertEquals(repriced, fixture.store.read { findListing(listing.id) })
    }

    @Test
    fun `a price change does not move the listing up the newest first market`() = runTest {
        val seller = register("seller")
        val older = list(seller, 1_000_000).listing
        fixture.clock.advanceBy(1.minutes)
        val newer = list(seller, 1_000_000, artistIndex = 1).listing
        fixture.clock.advanceBy(cooldown)

        fixture.market.changePrice(seller, older.id, 900_000)

        assertEquals(
            listOf(newer.id, older.id),
            fixture.market.listings(seller, ListingQuery()).items.map { it.listing.id },
        )
    }

    @Test
    fun `the price is fixed for the cooldown after listing and after every change`() = runTest {
        val seller = register("seller")
        val listing = list(seller, 1_500_000).listing
        fixture.clock.advanceBy(cooldown - 1.seconds)

        val early =
            expectFailure<DomainException.PriceChangeTooSoon> {
                fixture.market.changePrice(seller, listing.id, 1_400_000)
            }
        assertEquals(listing.priceChangeableAt, early.changeableAt)

        fixture.clock.advanceBy(1.seconds)
        val first = fixture.market.changePrice(seller, listing.id, 1_400_000).listing
        fixture.clock.advanceBy(cooldown - 1.seconds)
        val again =
            expectFailure<DomainException.PriceChangeTooSoon> {
                fixture.market.changePrice(seller, listing.id, 1_300_000)
            }
        assertEquals(first.priceChangeableAt, again.changeableAt)

        fixture.clock.advanceBy(1.seconds)
        val second = fixture.market.changePrice(seller, listing.id, 1_600_000).listing
        assertEquals(1_600_000L, second.askingPrice)
        assertEquals(2, second.priceChangeCount)
        assertEquals(1_500_000L, second.initialPrice)
    }

    @Test
    fun `setting the price the listing already has changes nothing`() = runTest {
        val seller = register("seller")
        val listing = list(seller, 1_500_000).listing

        val same = fixture.market.changePrice(seller, listing.id, 1_500_000).listing

        assertEquals(listing, same)
        assertEquals(listOf(ActivityType.ARTIST_LISTED), types(seller))
    }

    @Test
    fun `only the seller changes the price of an open listing, to a valid price`() = runTest {
        val seller = register("seller")
        val stranger = register("stranger")
        val listing = list(seller, 1_500_000).listing
        fixture.clock.advanceBy(cooldown)

        expectFailure<DomainException.Forbidden> {
            fixture.market.changePrice(stranger, listing.id, 1_000)
        }
        expectFailure<DomainException.ValidationFailed> {
            fixture.market.changePrice(seller, listing.id, 0)
        }
        expectFailure<DomainException.ListingNotAvailable> {
            fixture.market.changePrice(seller, "missing", 1_000)
        }
        assertEquals(1_500_000L, fixture.store.read { findListing(listing.id) }?.askingPrice)
    }

    @Test
    fun `the seller and every watcher hear the old and the new price`() = runTest {
        val seller = register("seller")
        val watchers = listOf(register("watcher"), register("other"))
        val stranger = register("stranger")
        val listing = list(seller, 1_500_000).listing
        watchers.forEach { fixture.favorites.add(it, listing.artistId) }
        fixture.clock.advanceBy(cooldown)

        fixture.market.changePrice(seller, listing.id, 1_200_000)

        val own = feed(seller).first()
        assertEquals(ActivityType.ARTIST_REPRICED, own.event.type)
        assertEquals(1_200_000L, own.event.amount)
        assertEquals(1_500_000L, own.event.previousAmount)
        assertNull(own.counterparty)
        watchers.forEach { watcher ->
            val news = feed(watcher).single()
            assertEquals(ActivityType.FAVORITE_REPRICED, news.event.type)
            assertEquals(listing.artistId, news.event.artistId)
            assertEquals(seller, news.counterparty?.id)
            assertEquals(1_200_000L, news.event.amount)
            assertEquals(1_500_000L, news.event.previousAmount)
            assertFalse(news.event.isRead)
        }
        assertTrue(feed(stranger).isEmpty())
    }

    @Test
    fun `a buyer who agreed to the old price is told the new one and nothing changes`() =
        runTest {
            val seller = register("seller")
            val buyer = register("buyer")
            val listing = list(seller, 1_500_000).listing
            fixture.clock.advanceBy(cooldown)
            fixture.market.changePrice(seller, listing.id, 1_800_000)
            val budgets = budgets(seller, buyer)

            val changed =
                expectFailure<DomainException.PriceChanged> {
                    fixture.market.purchase(buyer, listing.id, expectedPrice = 1_500_000)
                }

            assertEquals(1_800_000L, changed.askingPrice)
            assertEquals(budgets, budgets(seller, buyer))
            assertEquals(seller, fixture.store.read { findArtist(listing.artistId) }?.labelId)
            assertNotNull(fixture.store.read { findListing(listing.id) })
            assertTrue(feed(buyer).isEmpty())
            assertEquals(
                listOf(ActivityType.ARTIST_REPRICED, ActivityType.ARTIST_LISTED),
                types(seller),
            )
        }

    @Test
    fun `a price cut also stops a buyer who agreed to the old price`() = runTest {
        val seller = register("seller")
        val buyer = register("buyer")
        val listing = list(seller, 1_500_000).listing
        fixture.clock.advanceBy(cooldown)
        fixture.market.changePrice(seller, listing.id, 1_200_000)

        val changed =
            expectFailure<DomainException.PriceChanged> {
                fixture.market.purchase(buyer, listing.id, expectedPrice = 1_500_000)
            }

        assertEquals(1_200_000L, changed.askingPrice)
    }

    @Test
    fun `a buyer who confirms the new price buys at it`() = runTest {
        val seller = register("seller")
        val buyer = register("buyer")
        val listing = list(seller, 1_500_000).listing
        fixture.clock.advanceBy(cooldown)
        fixture.market.changePrice(seller, listing.id, 1_200_000)
        val (sellerBudget, buyerBudget) = budgets(seller, buyer)

        val purchase = fixture.market.purchase(buyer, listing.id, expectedPrice = 1_200_000)

        assertEquals(1_200_000L, purchase.deal.deal.price)
        assertEquals(buyerBudget - 1_200_000, purchase.budget)
        assertEquals(sellerBudget + 1_200_000, budgets(seller, buyer).first)
    }

    @Test
    fun `a purchase without an expected price pays the current one`() = runTest {
        val seller = register("seller")
        val buyer = register("buyer")
        val listing = list(seller, 1_500_000).listing
        fixture.clock.advanceBy(cooldown)
        fixture.market.changePrice(seller, listing.id, 1_700_000)

        val purchase = fixture.market.purchase(buyer, listing.id)

        assertEquals(1_700_000L, purchase.deal.deal.price)
    }

    @Test
    fun `a price change after a sale finds the listing gone`() = runTest {
        val seller = register("seller")
        val buyer = register("buyer")
        val listing = list(seller, 1_500_000).listing
        fixture.clock.advanceBy(cooldown)
        fixture.market.purchase(buyer, listing.id, expectedPrice = 1_500_000)

        expectFailure<DomainException.ListingNotAvailable> {
            fixture.market.changePrice(seller, listing.id, 1_200_000)
        }
        assertEquals(
            listOf(ActivityType.ARTIST_SOLD, ActivityType.ARTIST_LISTED),
            types(seller),
        )
    }

    @Test
    fun `a listing is looked up with its price history and the caller's favorite flag`() =
        runTest {
            val seller = register("seller")
            val watcher = register("watcher")
            val listing = list(seller, 1_500_000).listing
            fixture.favorites.add(watcher, listing.artistId)
            fixture.clock.advanceBy(cooldown)
            fixture.market.changePrice(seller, listing.id, 1_300_000)

            val seen = fixture.market.listing(watcher, listing.id)

            assertTrue(seen.isFavorite)
            assertEquals(1_300_000L, seen.listing.askingPrice)
            assertEquals(1_500_000L, seen.listing.initialPrice)
            assertEquals(1, seen.listing.priceChangeCount)
            assertFalse(fixture.market.listing(seller, listing.id).isFavorite)
            fixture.market.withdraw(seller, listing.id)
            expectFailure<DomainException.NotFound> { fixture.market.listing(watcher, listing.id) }
        }

    private suspend fun register(name: String): String = fixture.register(name).user.labelId

    private suspend fun list(seller: String, price: Long, artistIndex: Int = 0) =
        fixture.market.createListing(
            seller,
            fixture.store.read { artistsOfLabel(seller)[artistIndex].id },
            price,
        )

    private suspend fun budgets(seller: String, buyer: String): Pair<Long, Long> =
        fixture.labels.label(seller).label.budget to fixture.labels.label(buyer).label.budget

    private suspend fun feed(labelId: String): List<ActivityView> =
        fixture.activity.page(labelId, null, 50).page.items

    private suspend fun types(labelId: String): List<ActivityType> =
        feed(labelId).map { it.event.type }
}
