package com.leliukh.labelmanager.contract.routes

/**
 * Paths of every endpoint of the Label Manager REST API, version 1.
 *
 * Templates use `{name}` placeholders; the matching builder functions fill them in.
 * All endpoints except the `auth` ones, [COUNTRIES] and [RATINGS] require an
 * `Authorization: Bearer <access token>` header. [RATINGS] accepts one to add the caller's own
 * label; an expired token is still rejected.
 */
public object ApiRoutes {

    public const val PREFIX: String = "/api/v1"

    public const val REGISTER: String = "$PREFIX/auth/register"
    public const val LOGIN: String = "$PREFIX/auth/login"
    public const val REFRESH: String = "$PREFIX/auth/refresh"
    public const val LOGOUT: String = "$PREFIX/auth/logout"

    public const val ME: String = "$PREFIX/me"
    public const val LABEL: String = "$PREFIX/label"
    public const val ARTIST: String = "$PREFIX/artists/{artistId}"

    public const val LISTINGS: String = "$PREFIX/market/listings"
    public const val LISTING: String = "$PREFIX/market/listings/{listingId}"
    public const val LISTING_PURCHASE: String = "$PREFIX/market/listings/{listingId}/purchase"

    public const val ACTIVITY: String = "$PREFIX/activity"
    /** WebSocket that sends [LiveMessages]; every other path is plain HTTP. */
    public const val ACTIVITY_LIVE: String = "$PREFIX/activity/live"
    public const val ACTIVITY_READ: String = "$PREFIX/activity/read"
    public const val ACTIVITY_EVENT_READ: String = "$PREFIX/activity/{eventId}/read"

    public const val FAVORITES: String = "$PREFIX/favorites"
    public const val FAVORITE: String = "$PREFIX/favorites/{artistId}"

    public const val RATINGS: String = "$PREFIX/ratings"

    public const val COUNTRIES: String = "$PREFIX/countries"

    public const val ARTIST_ID: String = "artistId"
    public const val LISTING_ID: String = "listingId"
    public const val EVENT_ID: String = "eventId"

    /**
     * @param artistId id of the artist
     */
    public fun artist(artistId: String): String = ARTIST.replace("{$ARTIST_ID}", artistId)

    /**
     * @param listingId id of the listing
     */
    public fun listing(listingId: String): String =
        LISTING.replace("{$LISTING_ID}", listingId)

    /**
     * @param listingId id of the listing to buy
     */
    public fun listingPurchase(listingId: String): String =
        LISTING_PURCHASE.replace("{$LISTING_ID}", listingId)

    /**
     * @param artistId id of the artist to add to or remove from the favorites
     */
    public fun favorite(artistId: String): String = FAVORITE.replace("{$ARTIST_ID}", artistId)

    /**
     * @param eventId id of the activity event to mark read
     */
    public fun activityEventRead(eventId: String): String =
        ACTIVITY_EVENT_READ.replace("{$EVENT_ID}", eventId)
}
