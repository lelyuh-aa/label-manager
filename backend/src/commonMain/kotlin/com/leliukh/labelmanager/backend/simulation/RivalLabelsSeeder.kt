package com.leliukh.labelmanager.backend.simulation

import com.leliukh.labelmanager.backend.SimulationConfig
import com.leliukh.labelmanager.backend.data.StoreWriter
import com.leliukh.labelmanager.backend.domain.models.Artist
import com.leliukh.labelmanager.backend.domain.models.Listing
import com.leliukh.labelmanager.backend.domain.services.DealExecutor
import com.leliukh.labelmanager.backend.generation.LabelGenerator
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Creates the rival labels on the first start, so a new user finds a lively market: labels with full
 * rosters, some artists with a deal history and open listings of various ages. A listing older than
 * a day already had the price cuts of [RivalPricing], so the market shows price changes at once.
 *
 * @param config how many labels, listings and past deals to create
 * @param random source of randomness
 * @param labelGenerator creates the labels
 * @param executor applies the market rules to the past deals and listings
 * @param timeZone time zone that defines "today" for artist ages
 */
internal class RivalLabelsSeeder(
    private val config: SimulationConfig,
    private val random: Random,
    private val labelGenerator: LabelGenerator,
    private val executor: DealExecutor,
    private val timeZone: TimeZone,
) {

    /**
     * @param writer the open transaction
     * @param now the current moment; past deals and listings are dated before it
     */
    fun seed(writer: StoreWriter, now: Instant) {
        val today = now.toLocalDateTime(timeZone).date
        val takenNames = writer.allLabels().map { it.name }.toMutableSet()
        val rivals =
            List(config.rivalLabelCount) {
                val (label, artists) = labelGenerator.generate(null, takenNames, today)
                takenNames += label.name
                writer.saveLabel(label)
                artists.forEach(writer::saveArtist)
                label
            }
        if (rivals.size < 2) return
        val historyTimes =
            List(config.historicalDeals) {
                    now - random.nextLong(2.days.inWholeHours, 30.days.inWholeHours).hours
                }
                .sorted()
        historyTimes.forEach { listedAt ->
            val seller = rivals.random(random)
            val buyer = rivals.filter { it.id != seller.id }.random(random)
            val artist = writer.artistsOfLabel(seller.id).randomOrNull(random) ?: return@forEach
            val price = askingPrice(artist, random)
            val listing = with(executor) { writer.list(artist, price, listedAt) }
            val soldAt = listedAt + random.nextLong(1, 60).minutes
            runCatching { with(executor) { writer.purchase(listing, buyer.id, soldAt) } }
                .onFailure { writer.deleteListing(listing.id) }
        }
        repeat(config.initialListings) {
            val seller = rivals.random(random)
            val artist =
                writer
                    .artistsOfLabel(seller.id)
                    .filter { writer.findListingOfArtist(it.id) == null }
                    .randomOrNull(random) ?: return@repeat
            val listedAt = now - random.nextLong(5, 3 * 24 * 60).minutes
            val price = askingPrice(artist, random)
            val listing = with(executor) { writer.list(artist, price, listedAt) }
            writer.cutPastPrices(listing, artist, now)
        }
        writer.setSimulatedUntil(now)
    }

    /** Cuts the price once for every day the listing spent on the market, up to [now]. */
    private fun StoreWriter.cutPastPrices(listing: Listing, artist: Artist, now: Instant) {
        var current = listing
        var cutAt = current.listedAt + RivalPricing.CUT_AFTER + random.nextLong(0, 60).minutes
        while (cutAt < now) {
            val price = RivalPricing.cutPrice(current, artist, random) ?: return
            current = with(executor) { reprice(current, price, cutAt) }
            cutAt += RivalPricing.CUT_AFTER + random.nextLong(0, 60).minutes
        }
    }
}

/**
 * A rival label's asking price: 95–160 % of the market value, rounded to ten thousand dollars.
 *
 * @param artist the artist to price
 * @param random source of randomness
 * @return the asking price
 */
internal fun askingPrice(artist: Artist, random: Random): Long {
    val raw = artist.marketValue * random.nextDouble(0.95, 1.6)
    return (raw / PRICE_STEP).toLong().coerceAtLeast(1) * PRICE_STEP
}

private const val PRICE_STEP = 10_000L
