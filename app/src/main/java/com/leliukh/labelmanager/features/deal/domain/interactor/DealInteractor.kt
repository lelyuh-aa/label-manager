package com.leliukh.labelmanager.features.deal.domain.interactor

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.deal.domain.models.ListingPrice
import com.leliukh.labelmanager.features.deal.domain.models.Purchase
import com.leliukh.labelmanager.features.deal.domain.repository.DealRepository
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.label.domain.repository.LabelRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Buying another label's artist, from wherever the listing is shown.
 *
 * A purchase changes the user's budget and roster, so the cached label is refreshed and the
 * Roster tab is up to date without a pull. It also adds an activity event, so the activity is
 * checked at once and the badge does not wait for the next poll. The bought artist is no longer
 * another label's, so it leaves the favorites.
 *
 * @param dealRepository the deal endpoints
 * @param labelRepository the cached label
 * @param activityInteractor the activity feed and its unread count
 * @param favoritesInteractor a bought artist leaves the favorites
 */
@Singleton
class DealInteractor @Inject constructor(
    private val dealRepository: DealRepository,
    private val labelRepository: LabelRepository,
    private val activityInteractor: ActivityInteractor,
    private val favoritesInteractor: FavoritesInteractor,
) {

    /**
     * @param listingId another label's listing
     * @return its asking price now
     */
    suspend fun listingPrice(listingId: String): ApiResult<ListingPrice> =
        dealRepository.listingPrice(listingId)

    /**
     * @param listingId another label's listing
     * @param expectedPrice the asking price the buyer agreed to
     */
    suspend fun purchase(listingId: String, expectedPrice: Long): ApiResult<Purchase> =
        dealRepository.purchase(listingId, expectedPrice).onSuccess { purchase ->
            favoritesInteractor.forget(purchase.artist.id)
            labelRepository.refreshLabel()
            activityInteractor.check()
        }
}
