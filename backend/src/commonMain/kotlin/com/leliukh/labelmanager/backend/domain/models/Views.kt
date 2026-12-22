package com.leliukh.labelmanager.backend.domain.models

import kotlin.time.Instant

/**
 * An artist together with their open listing.
 *
 * @property artist the artist
 * @property listing the open listing, if the artist is on the market
 */
internal data class ArtistView(
    val artist: Artist,
    val listing: Listing?,
)

/**
 * A label with its roster.
 *
 * @property label the label
 * @property artists the roster
 */
internal data class LabelView(
    val label: Label,
    val artists: List<ArtistView>,
) {

    /** Sum of the roster's market values. */
    val value: Long
        get() = artists.sumOf { it.artist.marketValue }
}

/**
 * A deal with both labels resolved.
 *
 * @property deal the deal
 * @property from the selling label
 * @property to the buying label
 */
internal data class DealView(
    val deal: Deal,
    val from: Label,
    val to: Label,
)

/**
 * Everything the artist screen shows.
 *
 * @property artist the artist and their listing
 * @property label the owning label
 * @property deals the artist's deals, newest first
 * @property isFavorite whether the caller's label has the artist in its favorites
 */
internal data class ArtistDetailsView(
    val artist: ArtistView,
    val label: Label,
    val deals: List<DealView>,
    val isFavorite: Boolean = false,
)

/**
 * An open listing with the artist and the seller resolved.
 *
 * @property listing the listing
 * @property artist the listed artist
 * @property seller the selling label
 * @property isFavorite whether the caller's label has the artist in its favorites
 */
internal data class ListingView(
    val listing: Listing,
    val artist: ArtistView,
    val seller: Label,
    val isFavorite: Boolean = false,
)

/**
 * A favorite with the artist and the current owner resolved.
 *
 * @property favorite the favorite
 * @property artist the artist and their open listing, if any
 * @property label the label that owns the artist now
 */
internal data class FavoriteView(
    val favorite: Favorite,
    val artist: ArtistView,
    val label: Label,
)

/**
 * Outcome of a purchase.
 *
 * @property deal the completed deal
 * @property artist the bought artist with the new market value
 * @property budget the buyer's budget after paying
 */
internal data class PurchaseView(
    val deal: DealView,
    val artist: ArtistView,
    val budget: Long,
)

/**
 * An activity event with the other label resolved.
 *
 * @property event the event
 * @property counterparty the other label of a deal
 */
internal data class ActivityView(
    val event: ActivityEvent,
    val counterparty: Label?,
)

/**
 * A place in a rating with the label resolved.
 *
 * @property rating the place
 * @property label the rated label
 */
internal data class RatingPlaceView(
    val rating: LabelRating,
    val label: Label,
)

/**
 * One rating as a caller sees it.
 *
 * @property top the best labels, best first
 * @property own the caller's label, also when it is in [top]; null for a caller who is not signed in
 */
internal data class RatingView(
    val top: List<RatingPlaceView>,
    val own: RatingPlaceView?,
)

/**
 * Every rating as a caller sees it.
 *
 * @property calculatedAt moment the ratings were calculated
 * @property labelCount number of rated labels
 * @property ratings one entry per [RatingType]
 */
internal data class RatingsView(
    val calculatedAt: Instant,
    val labelCount: Int,
    val ratings: Map<RatingType, RatingView>,
)

/**
 * One page of a cursor-paginated list.
 *
 * @property items the items of this page
 * @property nextCursor cursor of the next page; null on the last page
 * @property totalCount number of matching items across all pages
 */
internal data class Page<T>(
    val items: List<T>,
    val nextCursor: String?,
    val totalCount: Int,
)

/**
 * A page of activity events.
 *
 * @property page the events
 * @property unreadCount number of unread events across all pages
 */
internal data class ActivityPage(
    val page: Page<ActivityView>,
    val unreadCount: Int,
)
