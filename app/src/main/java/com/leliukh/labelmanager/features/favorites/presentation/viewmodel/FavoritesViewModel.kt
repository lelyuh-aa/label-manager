package com.leliukh.labelmanager.features.favorites.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.presentation.mapper.sectionBetween
import com.leliukh.labelmanager.features.favorites.presentation.mapper.toItem
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteItemVO
import com.leliukh.labelmanager.features.market.presentation.mapper.toBuyOffer
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.market.presentation.models.MarketListingVO
import com.leliukh.labelmanager.features.deal.presentation.navigation.DealDoneRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The Favorites screen: the user's shortlist from the device, the artists for sale first, each
 * section most recently added first. It works offline; coming on screen and pulling down fetch
 * the server's list. A star tap removes the artist at once, and Buy opens the buy sheet.
 *
 * @param favoritesInteractor the user's favorites
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favoritesInteractor: FavoritesInteractor,
) : ViewModel() {

    /** Shown favorites by artist id, to remove one with the data the device keeps. */
    private val shown = ConcurrentHashMap<String, Favorite>()

    private val mutableState = MutableStateFlow(FavoritesViewState())
    private val events = Channel<FavoritesViewEvent>(Channel.BUFFERED)

    val viewState: StateFlow<FavoritesViewState> = mutableState.asStateFlow()

    val uiEventsFlow: Flow<FavoritesViewEvent> = events.receiveAsFlow()

    /** The favorites page by page, with a header above each section. */
    val items: Flow<PagingData<FavoriteItemVO>> = favoritesInteractor.favorites()
        .map { page ->
            page.map { favorite ->
                shown[favorite.artist.id] = favorite
                favorite.toItem()
            }.insertSeparators { before: FavoriteItemVO?, after: FavoriteItemVO? ->
                sectionBetween(before, after)
            }
        }
        .cachedIn(viewModelScope)

    /**
     * @param action what the user did
     */
    fun handleUiAction(action: FavoritesViewAction) {
        when (action) {
            FavoritesViewAction.Shown -> viewModelScope.launch { favoritesInteractor.refresh() }

            FavoritesViewAction.Refresh -> refresh()

            is FavoritesViewAction.ArtistClicked ->
                events.trySend(FavoritesViewEvent.OpenArtist(action.artistId))

            is FavoritesViewAction.FavoriteRemoved -> remove(action.artistId)

            is FavoritesViewAction.BuyClicked ->
                mutableState.update { it.copy(buyOffer = action.listing.toBuyOffer()) }

            is FavoritesViewAction.DealDone -> {
                mutableState.update { it.copy(buyOffer = null) }
                events.trySend(FavoritesViewEvent.OpenDealDone(action.route))
            }

            FavoritesViewAction.ListingChanged ->
                viewModelScope.launch { favoritesInteractor.refresh() }

            FavoritesViewAction.DismissBuy -> mutableState.update { it.copy(buyOffer = null) }

            FavoritesViewAction.SellClicked -> {
                mutableState.update { it.copy(buyOffer = null) }
                events.trySend(FavoritesViewEvent.OpenSellArtist)
            }
        }
    }

    // Offline is not an error here: the list from the device stays as it is.
    private fun refresh() {
        if (mutableState.value.isRefreshing) return
        mutableState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            favoritesInteractor.refresh()
            mutableState.update { it.copy(isRefreshing = false) }
        }
    }

    private fun remove(artistId: String) {
        val favorite = shown[artistId] ?: return
        viewModelScope.launch {
            favoritesInteractor.setFavorite(favorite.artist, favorite.label, isFavorite = false)
        }
    }

}

/**
 * @property isRefreshing whether a pull-to-refresh is running
 * @property buyOffer the offer in the open buy sheet; null while it is closed
 */
data class FavoritesViewState(
    val isRefreshing: Boolean = false,
    val buyOffer: BuyOfferVO? = null,
)

/** What the user does on the Favorites screen. */
sealed interface FavoritesViewAction {

    /** The screen came on screen. */
    data object Shown : FavoritesViewAction

    /** The user pulled the list down. */
    data object Refresh : FavoritesViewAction

    /** @property artistId the tapped artist */
    data class ArtistClicked(val artistId: String) : FavoritesViewAction

    /** @property artistId the artist whose star was turned off */
    data class FavoriteRemoved(val artistId: String) : FavoritesViewAction

    /** @property listing the listing to buy */
    data class BuyClicked(val listing: MarketListingVO) : FavoritesViewAction

    /** @property route what the deal-done moment shows after the purchase */
    data class DealDone(val route: DealDoneRoute) : FavoritesViewAction

    /**
     * The listing in the open buy sheet changed: its price changed, or another label bought it.
     * The stored listing is stale, so the server's list is fetched to show it as it is.
     */
    data object ListingChanged : FavoritesViewAction

    data object DismissBuy : FavoritesViewAction

    data object SellClicked : FavoritesViewAction
}

/** One-off results of the Favorites screen. */
sealed interface FavoritesViewEvent {

    /** @property artistId the artist to show */
    data class OpenArtist(val artistId: String) : FavoritesViewEvent

    /** @property route what the deal-done moment shows */
    data class OpenDealDone(val route: DealDoneRoute) : FavoritesViewEvent

    data object OpenSellArtist : FavoritesViewEvent
}
