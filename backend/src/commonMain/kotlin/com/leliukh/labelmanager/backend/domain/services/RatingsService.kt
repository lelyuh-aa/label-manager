package com.leliukh.labelmanager.backend.domain.services

import com.leliukh.labelmanager.backend.data.BackendStore
import com.leliukh.labelmanager.backend.data.StoreReader
import com.leliukh.labelmanager.backend.data.StoreWriter
import com.leliukh.labelmanager.backend.domain.models.LabelRating
import com.leliukh.labelmanager.backend.domain.models.RatingPlaceView
import com.leliukh.labelmanager.backend.domain.models.RatingType
import com.leliukh.labelmanager.backend.domain.models.RatingView
import com.leliukh.labelmanager.backend.domain.models.RatingsView
import com.leliukh.labelmanager.backend.domain.rules.RatedLabel
import com.leliukh.labelmanager.backend.domain.rules.RatingRules
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * The public ratings of all labels. They are calculated by [RatingRules] at most once per interval
 * and stored, so reading them is cheap.
 *
 * @param store persistent state
 * @param clock source of the current time
 * @param interval how old the stored ratings may get before they are calculated again
 */
internal class RatingsService(
    private val store: BackendStore,
    private val clock: Clock,
    private val interval: Duration,
) {

    /**
     * Calculates the ratings again when they are older than the interval. A server calls it on a
     * timer; [ratings] calls it on its own.
     */
    suspend fun refresh() {
        recalculateWhen { areOutdated() }
    }

    /**
     * Outdated ratings are calculated again first, and so are ratings without the caller's label,
     * so a new user finds their label at once.
     *
     * @param callerLabelId id of the caller's label; null for a caller who is not signed in
     * @return every rating: the top candidates in the first [RatingRules.TOP_POSITIONS] positions,
     *   ordered by name within a shared position, and the caller's label
     */
    suspend fun ratings(callerLabelId: String?): RatingsView {
        recalculateWhen {
            areOutdated() || (callerLabelId != null && ratingsOfLabel(callerLabelId).isEmpty())
        }
        return store.read {
            val own = callerLabelId?.let(::ratingsOfLabel).orEmpty().associateBy { it.type }
            RatingsView(
                calculatedAt = checkNotNull(ratingsCalculatedAt()),
                labelCount = ratedLabelCount(),
                ratings =
                    RatingType.entries.associateWith { type ->
                        RatingView(
                            top =
                                topRatings(type, RatingRules.TOP_POSITIONS)
                                    .map { placeView(it) }
                                    .sortedWith(placeOrder),
                            own = own[type]?.let { placeView(it) },
                        )
                    },
            )
        }
    }

    /** The condition is checked again inside the write, as another request may have been faster. */
    private suspend fun recalculateWhen(isNeeded: StoreReader.() -> Boolean) {
        if (!store.read(isNeeded)) return
        store.write { if (isNeeded()) recalculate(clock.now()) }
    }

    private fun StoreReader.areOutdated(): Boolean {
        val calculatedAt = ratingsCalculatedAt() ?: return true
        return clock.now() - calculatedAt >= interval
    }

    private fun StoreWriter.recalculate(at: Instant) {
        val rosterValues =
            allArtists().groupingBy { it.labelId }.fold(0L) { sum, artist ->
                sum + artist.marketValue
            }
        val labels =
            allLabels().map { label ->
                RatedLabel(
                    labelId = label.id,
                    netWorth = label.budget + (rosterValues[label.id] ?: 0L),
                    createdAt = label.ownerUserId?.let(::findUser)?.createdAt,
                )
            }
        val deals = dealsSince(at - RatingRules.DEAL_HISTORY)
        replaceRatings(RatingRules.rate(labels, deals, at), at)
    }

    private fun StoreReader.placeView(rating: LabelRating) =
        RatingPlaceView(rating, requireLabel(rating.labelId))

    private companion object {
        val placeOrder: Comparator<RatingPlaceView> =
            compareBy({ it.rating.position }, { it.label.name.lowercase() }, { it.label.id })
    }
}
