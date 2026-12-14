package com.leliukh.labelmanager.features.market.domain.interactor

import androidx.paging.PagingData
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.market.domain.models.Listing
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import com.leliukh.labelmanager.features.market.domain.repository.MarketRepository
import com.leliukh.labelmanager.features.label.domain.repository.LabelRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The market as the signed-in user sees it.
 *
 * Own listings are marked from the session. A new listing, a price change or a withdrawal
 * changes the user's roster, so the cached label is refreshed and the Roster tab is up to date
 * without a pull. Each also adds an activity event, so the activity is checked at once and the
 * badge does not wait for the next poll. Buying is a deal, see `DealInteractor`.
 *
 * @param sessionRepository source of the signed-in user's label id
 * @param marketRepository the market endpoints
 * @param labelRepository the cached label
 * @param activityInteractor the activity feed and its unread count
 */
@Singleton
class MarketInteractor @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val marketRepository: MarketRepository,
    private val labelRepository: LabelRepository,
    private val activityInteractor: ActivityInteractor,
) {

    /**
     * @param filter which listings to show
     * @return the listings page by page
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun listings(filter: ListingFilter): Flow<PagingData<Listing>> =
        flow { emit(sessionRepository.current()?.labelId) }
            .flatMapLatest { myLabelId -> marketRepository.listings(filter, myLabelId) }

    /**
     * @param filter which listings to count
     */
    suspend fun countListings(filter: ListingFilter): ApiResult<Int> =
        marketRepository.countListings(filter)

    /**
     * @param artistId one of the user's artists
     * @param askingPrice price a buyer will pay
     */
    suspend fun createListing(artistId: String, askingPrice: Long): ApiResult<Unit> =
        marketRepository.createListing(artistId, askingPrice).refreshingLabel()

    /**
     * @param listingId one of the user's listings
     * @param askingPrice the new price a buyer will pay
     */
    suspend fun changePrice(listingId: String, askingPrice: Long): ApiResult<Listing> =
        marketRepository.changePrice(listingId, askingPrice, sessionRepository.current()?.labelId)
            .refreshingLabel()

    /**
     * @param listingId one of the user's listings
     */
    suspend fun withdrawListing(listingId: String): ApiResult<Unit> =
        marketRepository.withdrawListing(listingId).refreshingLabel()

    private suspend fun <T> ApiResult<T>.refreshingLabel(): ApiResult<T> {
        onSuccess {
            labelRepository.refreshLabel()
            activityInteractor.check()
        }
        return this
    }
}
