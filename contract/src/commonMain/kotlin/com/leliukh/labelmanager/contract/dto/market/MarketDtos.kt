package com.leliukh.labelmanager.contract.dto.market

import com.leliukh.labelmanager.contract.dto.artist.ArtistDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import com.leliukh.labelmanager.contract.dto.deal.DealDto
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * An artist on the market, as returned by
 * [com.leliukh.labelmanager.contract.routes.ApiRoutes.LISTINGS].
 *
 * @property id unique listing id
 * @property artist the listed artist
 * @property seller the label selling the artist
 * @property askingPrice price a buyer pays, in whole US dollars
 * @property listedAt moment the artist was put on the market; a price change keeps it
 * @property isFavorite whether the artist is in the caller's favorites; always false for the
 * caller's own listings
 * @property initialPrice asking price the listing started with; [askingPrice] when an older
 * server leaves it out
 * @property priceChangeCount how many times the seller changed the asking price
 * @property priceChangedAt moment of the last price change; null while the price is the initial one
 * @property priceChangeableAt earliest moment the seller may change the price again
 */
@Serializable
public data class ListingDto(
    val id: String,
    val artist: ArtistDto,
    val seller: LabelSummaryDto,
    val askingPrice: Long,
    val listedAt: Instant,
    val isFavorite: Boolean = false,
    val initialPrice: Long = askingPrice,
    val priceChangeCount: Int = 0,
    val priceChangedAt: Instant? = null,
    val priceChangeableAt: Instant = listedAt,
)

/**
 * Body of a `PATCH` to [com.leliukh.labelmanager.contract.routes.ApiRoutes.LISTING]. Only the
 * seller may change the price, and not again before
 * [ListingDto.priceChangeableAt]; the listing keeps its [ListingDto.listedAt].
 *
 * @property askingPrice the new price a buyer will pay, in whole US dollars
 */
@Serializable
public data class ChangeListingPriceRequestDto(
    val askingPrice: Long,
)

/**
 * Optional body of a `POST` to
 * [com.leliukh.labelmanager.contract.routes.ApiRoutes.LISTING_PURCHASE].
 *
 * @property expectedPrice the asking price the buyer agreed to; when the listing's price differs,
 * the purchase fails with
 * [com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto.PRICE_CHANGED]. Null buys at whatever
 * the price is.
 */
@Serializable
public data class PurchaseRequestDto(
    val expectedPrice: Long? = null,
)

/**
 * Body of a `POST` to [com.leliukh.labelmanager.contract.routes.ApiRoutes.LISTINGS].
 *
 * @property artistId id of one of the caller's artists that is not listed yet
 * @property askingPrice price a buyer will pay, in whole US dollars
 */
@Serializable
public data class CreateListingRequestDto(
    val artistId: String,
    val askingPrice: Long,
)

/**
 * Response of [com.leliukh.labelmanager.contract.routes.ApiRoutes.LISTING_PURCHASE].
 *
 * @property deal the completed deal
 * @property artist the bought artist, now in the caller's label, with the new market value
 * @property budget the caller's budget after paying
 */
@Serializable
public data class PurchaseResultDto(
    val deal: DealDto,
    val artist: ArtistDto,
    val budget: Long,
)

/**
 * Sort order of [com.leliukh.labelmanager.contract.routes.ApiRoutes.LISTINGS].
 */
@Serializable
public enum class ListingSortDto {
    NEWEST,
    PRICE_ASCENDING,
    PRICE_DESCENDING,
}
