package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.data.BackendStore
import com.leliukh.labelmanager.backend.domain.errors.DomainException
import com.leliukh.labelmanager.backend.domain.models.ListingView
import com.leliukh.labelmanager.backend.domain.models.Page
import com.leliukh.labelmanager.backend.domain.models.ArtistView
import com.leliukh.labelmanager.backend.domain.models.Genre
import com.leliukh.labelmanager.backend.domain.models.PurchaseView
import com.leliukh.labelmanager.backend.domain.paging.keysetPage
import com.leliukh.labelmanager.backend.domain.validation.validate
import kotlin.time.Clock

/** Sort order of the market list. */
internal enum class ListingSort {
    NEWEST,
    PRICE_ASCENDING,
    PRICE_DESCENDING,
}

/**
 * Filters and paging of the market list. Text filters match case-insensitive substrings; null or
 * empty filters match everything.
 *
 * @property artistName part of the artist's full name
 * @property labelName part of the selling label's name
 * @property artistCountry artist's nationality code
 * @property labelCountry selling label's country code
 * @property minPrice lowest asking price, inclusive
 * @property maxPrice highest asking price, inclusive
 * @property genres genres to include
 * @property favoritesOnly only artists in the caller's favorites
 * @property sort sort order
 * @property cursor cursor of the previous page
 * @property limit page size
 */
internal data class ListingQuery(
    val artistName: String? = null,
    val labelName: String? = null,
    val artistCountry: String? = null,
    val labelCountry: String? = null,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val genres: Set<Genre> = emptySet(),
    val favoritesOnly: Boolean = false,
    val sort: ListingSort = ListingSort.NEWEST,
    val cursor: String? = null,
    val limit: Int = 20,
)

/**
 * The market: browsing, listing, repricing, withdrawing and buying artists.
 *
 * @param store persistent state
 * @param clock source of the current time
 * @param executor applies the market rules inside transactions
 */
internal class MarketService(
    private val store: BackendStore,
    private val clock: Clock,
    private val executor: DealExecutor,
) {

    /**
     * @param callerLabelId id of the caller's label, for the favorite flag and filter
     * @param query filters, sort order and paging
     * @return the matching open listings
     */
    suspend fun listings(callerLabelId: String, query: ListingQuery): Page<ListingView> =
        store.read {
            val favoriteIds = favoritesOfLabel(callerLabelId).mapTo(HashSet()) { it.artistId }
            allListings()
                .map { listingView(it).copy(isFavorite = it.artistId in favoriteIds) }
                .filter { it.matches(query) }
                .keysetPage(
                    cursor = query.cursor,
                    limit = query.limit,
                    key = { view ->
                        when (query.sort) {
                            ListingSort.NEWEST -> -view.listing.listedAt.toEpochMilliseconds()

                            ListingSort.PRICE_ASCENDING -> view.listing.askingPrice

                            ListingSort.PRICE_DESCENDING -> -view.listing.askingPrice
                        }
                    },
                    id = { it.listing.id },
                )
        }

    /**
     * @param callerLabelId id of the caller's label, for the favorite flag
     * @param listingId id of the listing
     * @return the open listing as the caller sees it
     * @throws DomainException.NotFound when the listing was sold or withdrawn
     */
    suspend fun listing(callerLabelId: String, listingId: String): ListingView = store.read {
        val listing =
            findListing(listingId)
                ?: throw DomainException.NotFound("No open listing with id $listingId")
        listingView(listing).copy(isFavorite = findFavorite(callerLabelId, listing.artistId) != null)
    }

    /**
     * @param callerLabelId id of the caller's label, which must own the artist
     * @param artistId id of the artist to list
     * @param askingPrice price a buyer will pay
     * @return the new listing
     */
    suspend fun createListing(
        callerLabelId: String,
        artistId: String,
        askingPrice: Long,
    ): ListingView {
        validate { price("askingPrice", askingPrice) }
        return store.write {
            val artist = requireArtist(artistId)
            if (artist.labelId != callerLabelId) {
                throw DomainException.Forbidden("Only the owner can list an artist")
            }
            val listing = with(executor) { list(artist, askingPrice, clock.now()) }
            listingView(listing)
        }
    }

    /**
     * Changes the asking price of one of the caller's listings, see [DealExecutor.reprice].
     *
     * @param callerLabelId id of the caller's label, which must be the seller
     * @param listingId id of the listing to reprice
     * @param askingPrice the new price a buyer will pay
     * @return the listing with the new price
     * @throws DomainException.ListingNotAvailable when the listing was sold or withdrawn
     * @throws DomainException.PriceChangeTooSoon when the price was set too recently
     */
    suspend fun changePrice(
        callerLabelId: String,
        listingId: String,
        askingPrice: Long,
    ): ListingView {
        validate { price("askingPrice", askingPrice) }
        return store.write {
            val listing = findListing(listingId) ?: throw DomainException.ListingNotAvailable()
            if (listing.sellerLabelId != callerLabelId) {
                throw DomainException.Forbidden("Only the seller can change the price")
            }
            val repriced = with(executor) { reprice(listing, askingPrice, clock.now()) }
            listingView(repriced)
        }
    }

    /**
     * @param callerLabelId id of the caller's label, which must be the seller
     * @param listingId id of the listing to withdraw
     */
    suspend fun withdraw(callerLabelId: String, listingId: String) {
        store.write {
            val listing =
                findListing(listingId)
                    ?: throw DomainException.NotFound("No open listing with id $listingId")
            if (listing.sellerLabelId != callerLabelId) {
                throw DomainException.Forbidden("Only the seller can withdraw a listing")
            }
            with(executor) { withdraw(listing, clock.now()) }
        }
    }

    /**
     * Buys a listed artist for the asking price. Atomic: of two simultaneous buyers only one gets
     * the artist, the other gets [DomainException.ListingNotAvailable]. The price is compared with
     * [expectedPrice] in the same transaction, so a price change that comes first fails the
     * purchase with [DomainException.PriceChanged], and one that comes after it finds the listing
     * gone.
     *
     * @param callerLabelId id of the buying label
     * @param listingId id of the listing to buy
     * @param expectedPrice the asking price the buyer agreed to; null accepts the current one
     * @return the deal, the artist and the buyer's new budget
     */
    suspend fun purchase(
        callerLabelId: String,
        listingId: String,
        expectedPrice: Long? = null,
    ): PurchaseView = store.write {
        val listing = findListing(listingId) ?: throw DomainException.ListingNotAvailable()
        val deal = with(executor) { purchase(listing, callerLabelId, clock.now(), expectedPrice) }
        PurchaseView(
            deal = dealView(deal),
            artist = ArtistView(requireArtist(deal.artistId), listing = null),
            budget = requireLabel(callerLabelId).budget,
        )
    }

    private fun ListingView.matches(query: ListingQuery): Boolean =
        query.artistName.matchesPart(artist.artist.fullName) &&
            query.labelName.matchesPart(seller.name) &&
            (query.artistCountry.isNullOrEmpty() ||
                artist.artist.countryCode == query.artistCountry) &&
            (query.labelCountry.isNullOrEmpty() || seller.countryCode == query.labelCountry) &&
            (query.minPrice == null || listing.askingPrice >= query.minPrice) &&
            (query.maxPrice == null || listing.askingPrice <= query.maxPrice) &&
            (query.genres.isEmpty() || artist.artist.genre in query.genres) &&
            (!query.favoritesOnly || isFavorite)

    private fun String?.matchesPart(text: String): Boolean =
        isNullOrBlank() || text.contains(trim(), ignoreCase = true)
}
