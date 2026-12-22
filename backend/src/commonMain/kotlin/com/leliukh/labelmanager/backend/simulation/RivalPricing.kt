package com.leliukh.labelmanager.backend.simulation

import com.leliukh.labelmanager.backend.domain.models.Artist
import com.leliukh.labelmanager.backend.domain.models.Listing
import kotlin.math.ceil
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * How a rival label changes the price of its own unsold listing. Two rules, never both for the same
 * price:
 * - **Price cut**: a listing at least [CUT_AFTER] old whose price has not changed for [CUT_AFTER]
 *   is cut by 5–10 %, never below 90 % of the artist's market value. Without other changes the cuts
 *   come on day 1, 2 and 3; a rival withdraws a listing after 3.5 days, so there are at most three.
 * - **Underpriced correction**: a listing that is between [RISE_AFTER] and [CUT_AFTER] old, still at
 *   its initial price and priced below the market value rises by 5–10 %, and to at least the market
 *   value. Starting below the value, it stays under 110 % of it. Afterwards the price is no longer
 *   the initial one, so it rises at most once, and only before the first cut; the cuts that follow
 *   cannot make it rise again.
 *
 * Prices are rounded to [PRICE_STEP]. The rules only say what is due; how likely a due change is in
 * one tick is up to the simulation.
 */
internal object RivalPricing {

    val CUT_AFTER = 1.days
    val RISE_AFTER = 3.hours
    const val PRICE_STEP = 5_000L

    private const val MIN_CHANGE = 0.05
    private const val MAX_CHANGE = 0.10
    private const val FLOOR_TO_VALUE = 0.90

    /**
     * @param listing a rival label's open listing
     * @param artist the listed artist
     * @param at the current moment
     * @param random source of the size of the change
     * @return the new price when a change is due and makes a difference, otherwise null
     */
    fun newPrice(listing: Listing, artist: Artist, at: Instant, random: Random): Long? =
        when {
            at < listing.priceChangeableAt -> null

            isCutDue(listing, at) -> cutPrice(listing, artist, random)

            isRiseDue(listing, artist, at) -> risePrice(listing, artist, random)

            else -> null
        }

    /**
     * @param listing the listing to cut
     * @param artist the listed artist
     * @param random source of the size of the cut
     * @return a price 5–10 % lower, but not below 90 % of the market value; null when the price is
     *   already at that floor
     */
    fun cutPrice(listing: Listing, artist: Artist, random: Random): Long? {
        val cut = roundDown(listing.askingPrice * (1 - random.nextDouble(MIN_CHANGE, MAX_CHANGE)))
        val floor = roundUp(artist.marketValue * FLOOR_TO_VALUE)
        return maxOf(cut, floor).takeIf { it < listing.askingPrice }
    }

    private fun risePrice(listing: Listing, artist: Artist, random: Random): Long {
        val rise = listing.askingPrice * (1 + random.nextDouble(MIN_CHANGE, MAX_CHANGE))
        return roundUp(maxOf(rise, artist.marketValue.toDouble()))
    }

    private fun isCutDue(listing: Listing, at: Instant): Boolean =
        at - listing.listedAt >= CUT_AFTER &&
            at - (listing.priceChangedAt ?: listing.listedAt) >= CUT_AFTER

    private fun isRiseDue(listing: Listing, artist: Artist, at: Instant): Boolean =
        listing.priceChangeCount == 0 &&
            at - listing.listedAt in RISE_AFTER..<CUT_AFTER &&
            listing.askingPrice < artist.marketValue

    private fun roundDown(price: Double): Long = (price / PRICE_STEP).toLong() * PRICE_STEP

    private fun roundUp(price: Double): Long = ceil(price / PRICE_STEP).toLong() * PRICE_STEP
}
