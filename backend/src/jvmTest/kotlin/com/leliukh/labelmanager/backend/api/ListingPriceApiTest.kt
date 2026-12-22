package com.leliukh.labelmanager.backend.api

import com.leliukh.labelmanager.backend.BackendConfig
import com.leliukh.labelmanager.backend.LabelBackendFactory
import com.leliukh.labelmanager.backend.SimulationConfig
import com.leliukh.labelmanager.backend.data.memory.InMemoryBackendStore
import com.leliukh.labelmanager.backend.testing.TestApiClient
import com.leliukh.labelmanager.backend.testing.TestClock
import com.leliukh.labelmanager.backend.testing.decode
import com.leliukh.labelmanager.backend.testing.error
import com.leliukh.labelmanager.contract.dto.activity.ActivityPageDto
import com.leliukh.labelmanager.contract.dto.activity.ActivityTypeDto
import com.leliukh.labelmanager.contract.dto.artist.ArtistDetailsDto
import com.leliukh.labelmanager.contract.dto.auth.AuthResponseDto
import com.leliukh.labelmanager.contract.dto.common.PageDto
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.contract.dto.label.LabelDto
import com.leliukh.labelmanager.contract.dto.market.ChangeListingPriceRequestDto
import com.leliukh.labelmanager.contract.dto.market.CreateListingRequestDto
import com.leliukh.labelmanager.contract.dto.market.ListingDto
import com.leliukh.labelmanager.contract.dto.market.PurchaseRequestDto
import com.leliukh.labelmanager.contract.dto.market.PurchaseResultDto
import com.leliukh.labelmanager.contract.routes.ApiRoutes
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Changing a listing's price and buying a repriced listing, end to end through the API. */
class ListingPriceApiTest {

    private val clock = TestClock()
    private val config =
        BackendConfig(
            passwordHashIterations = 1_000,
            simulation = SimulationConfig(isEnabled = false),
        )
    private val backend =
        LabelBackendFactory.create(
            store = InMemoryBackendStore(snapshotFile = null),
            clock = clock,
            random = Random(5),
            config = config,
        )
    private val api = TestApiClient(backend)

    @Test
    fun `a seller changes the price and everyone sees the history`() = runTest {
        val seller = api.register("seller")
        val watcher = api.register("watcher")
        val listing = list(seller, 1_500_000)
        api.send("PUT", ApiRoutes.favorite(listing.artist.id), watcher.accessToken)

        val tooSoon = changePrice(seller, listing.id, 1_200_000).error(409)
        clock.advanceBy(config.priceChangeCooldown)
        val changed = changePrice(seller, listing.id, 1_200_000).decode(ListingDto.serializer())

        assertEquals(ErrorCodeDto.PRICE_CHANGE_TOO_SOON, tooSoon.code)
        assertEquals(clock.now - config.priceChangeCooldown, listing.listedAt)
        assertEquals(listing.listedAt + config.priceChangeCooldown, listing.priceChangeableAt)
        assertEquals(1_200_000L, changed.askingPrice)
        assertEquals(1_500_000L, changed.initialPrice)
        assertEquals(1, changed.priceChangeCount)
        assertEquals(clock.now, changed.priceChangedAt)
        assertEquals(clock.now + config.priceChangeCooldown, changed.priceChangeableAt)
        assertEquals(listing.listedAt, changed.listedAt)
        val seen =
            api.send("GET", ApiRoutes.listing(listing.id), watcher.accessToken)
                .decode(ListingDto.serializer())
        assertEquals(changed.copy(isFavorite = true), seen)
        val market =
            api.send("GET", ApiRoutes.LISTINGS, watcher.accessToken)
                .decode(PageDto.serializer(ListingDto.serializer()))
        assertEquals(seen, market.items.single())
        val embedded =
            api.send("GET", ApiRoutes.artist(listing.artist.id), watcher.accessToken)
                .decode(ArtistDetailsDto.serializer())
                .artist
                .listing
        assertEquals(1_500_000L, embedded?.initialPrice)
        assertEquals(1, embedded?.priceChangeCount)
        assertEquals(changed.priceChangeableAt, embedded?.priceChangeableAt)
        val own = activity(seller).items.first()
        assertEquals(ActivityTypeDto.ARTIST_REPRICED, own.type)
        assertEquals(1_200_000L, own.amount)
        assertEquals(1_500_000L, own.previousAmount)
        assertNull(own.counterparty)
        val news = activity(watcher).items.first()
        assertEquals(ActivityTypeDto.FAVORITE_REPRICED, news.type)
        assertEquals(seller.user.labelId, news.counterparty?.id)
        assertEquals(1_200_000L to 1_500_000L, news.amount to news.previousAmount)
    }

    @Test
    fun `a buyer confirms a changed price before the deal goes through`() = runTest {
        val seller = api.register("seller")
        val buyer = api.register("buyer")
        val budget = budget(buyer)
        val listing = list(seller, 1_500_000)
        clock.advanceBy(config.priceChangeCooldown)
        changePrice(seller, listing.id, 1_800_000).decode(ListingDto.serializer())

        val stale = purchase(buyer, listing.id, expectedPrice = 1_500_000).error(409)
        val reloaded =
            api.send("GET", ApiRoutes.listing(listing.id), buyer.accessToken)
                .decode(ListingDto.serializer())
        val deal =
            purchase(buyer, listing.id, expectedPrice = reloaded.askingPrice)
                .decode(PurchaseResultDto.serializer())

        assertEquals(ErrorCodeDto.PRICE_CHANGED, stale.code)
        assertEquals(1_800_000L, reloaded.askingPrice)
        assertEquals(1_800_000L, deal.deal.price)
        assertEquals(budget - 1_800_000, deal.budget)
        assertEquals(
            ErrorCodeDto.NOT_FOUND,
            api.send("GET", ApiRoutes.listing(listing.id), buyer.accessToken).error(404).code,
        )
        assertEquals(
            ErrorCodeDto.LISTING_NOT_AVAILABLE,
            changePrice(seller, listing.id, 1_000).error(409).code,
        )
    }

    @Test
    fun `a purchase without a body buys at the current price`() = runTest {
        val seller = api.register("seller")
        val buyer = api.register("buyer")
        val listing = list(seller, 1_500_000)
        clock.advanceBy(config.priceChangeCooldown)
        changePrice(seller, listing.id, 1_300_000).decode(ListingDto.serializer())

        val deal =
            api.send("POST", ApiRoutes.listingPurchase(listing.id), buyer.accessToken)
                .decode(PurchaseResultDto.serializer())

        assertEquals(1_300_000L, deal.deal.price)
    }

    @Test
    fun `price change rules and malformed bodies map to their codes`() = runTest {
        val seller = api.register("seller")
        val stranger = api.register("stranger")
        val listing = list(seller, 1_500_000)
        clock.advanceBy(config.priceChangeCooldown)

        assertEquals(
            ErrorCodeDto.FORBIDDEN,
            changePrice(stranger, listing.id, 1_000).error(403).code,
        )
        val invalid = changePrice(seller, listing.id, 0).error(422)
        assertEquals(ErrorCodeDto.VALIDATION_FAILED, invalid.code)
        assertTrue("askingPrice" in invalid.fieldErrors)
        assertEquals(
            ErrorCodeDto.VALIDATION_FAILED,
            api.send("PATCH", ApiRoutes.listing(listing.id), seller.accessToken).error(422).code,
        )
        assertEquals(
            ErrorCodeDto.VALIDATION_FAILED,
            api.send(
                    "POST",
                    ApiRoutes.listingPurchase(listing.id),
                    stranger.accessToken,
                    body = "{\"expectedPrice\":\"cheap\"}",
                )
                .error(422)
                .code,
        )
        assertEquals(
            ErrorCodeDto.UNAUTHORIZED,
            api.send("GET", ApiRoutes.listing(listing.id)).error(401).code,
        )
        assertEquals(1_500_000L, listingPrice(stranger, listing.id))
    }

    private suspend fun list(seller: AuthResponseDto, price: Long): ListingDto {
        val artist =
            api.send("GET", ApiRoutes.LABEL, seller.accessToken)
                .decode(LabelDto.serializer())
                .artists
                .first()
        val body =
            api.json(
                CreateListingRequestDto.serializer(),
                CreateListingRequestDto(artist.id, price),
            )
        return api.send("POST", ApiRoutes.LISTINGS, seller.accessToken, body = body)
            .decode(ListingDto.serializer(), 201)
    }

    private suspend fun changePrice(caller: AuthResponseDto, listingId: String, price: Long) =
        api.send(
            "PATCH",
            ApiRoutes.listing(listingId),
            caller.accessToken,
            body =
                api.json(
                    ChangeListingPriceRequestDto.serializer(),
                    ChangeListingPriceRequestDto(price),
                ),
        )

    private suspend fun purchase(buyer: AuthResponseDto, listingId: String, expectedPrice: Long) =
        api.send(
            "POST",
            ApiRoutes.listingPurchase(listingId),
            buyer.accessToken,
            body = api.json(PurchaseRequestDto.serializer(), PurchaseRequestDto(expectedPrice)),
        )

    private suspend fun activity(caller: AuthResponseDto): ActivityPageDto =
        api.send("GET", ApiRoutes.ACTIVITY, caller.accessToken).decode(ActivityPageDto.serializer())

    private suspend fun budget(caller: AuthResponseDto): Long =
        api.send("GET", ApiRoutes.LABEL, caller.accessToken).decode(LabelDto.serializer()).budget

    private suspend fun listingPrice(caller: AuthResponseDto, listingId: String): Long =
        api.send("GET", ApiRoutes.listing(listingId), caller.accessToken)
            .decode(ListingDto.serializer())
            .askingPrice
}
