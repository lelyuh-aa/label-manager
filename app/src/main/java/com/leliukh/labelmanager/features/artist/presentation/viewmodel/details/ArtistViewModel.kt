package com.leliukh.labelmanager.features.artist.presentation.viewmodel.details

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.domain.onFailure
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.core.ui_utils.presentation.messageRes
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.deal.presentation.navigation.DealDoneRoute
import com.leliukh.labelmanager.features.artist.domain.interactor.ArtistInteractor
import com.leliukh.labelmanager.features.artist.domain.models.ArtistDetails
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.artist.presentation.mapper.toBuyOffer
import com.leliukh.labelmanager.features.artist.presentation.mapper.toProfileVO
import com.leliukh.labelmanager.features.artist.presentation.models.ArtistProfileVO
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Artist profile: the artist, their label, value and deal history, with the market action
 * that fits: list an own artist, change the price of their listing or withdraw it, buy another
 * label's listed artist. Another label's
 * artist can be starred; the star follows changes on the device at once.
 *
 * The profile is loaded every time the screen comes to the foreground, so it shows the new
 * name or listing right after another screen closes. A reload keeps the shown profile until
 * the new one arrives; only the first load shows a skeleton or an error.
 *
 * @param artistId id of the artist
 * @param artistInteractor source of the profile
 * @param marketInteractor withdraws listings
 * @param labelInteractor the user's label, for the budget
 * @param favoritesInteractor the user's favorites
 */
@HiltViewModel(assistedFactory = ArtistViewModel.Factory::class)
class ArtistViewModel @AssistedInject constructor(
    @Assisted private val artistId: String,
    private val artistInteractor: ArtistInteractor,
    private val marketInteractor: MarketInteractor,
    private val labelInteractor: LabelInteractor,
    private val favoritesInteractor: FavoritesInteractor,
) : ViewModel() {

    private var loadJob: Job? = null
    private var favoriteJob: Job? = null
    private var details: ArtistDetails? = null
    private val mutableState = MutableStateFlow(ArtistViewState())
    private val events = Channel<ArtistViewEvent>(Channel.BUFFERED)

    val viewState: StateFlow<ArtistViewState> = mutableState.asStateFlow()

    val uiEventsFlow: Flow<ArtistViewEvent> = events.receiveAsFlow()

    /**
     * @param action what the user did
     */
    fun handleUiAction(action: ArtistViewAction) {
        when (action) {
            ArtistViewAction.ScreenShown, ArtistViewAction.Retry -> load()

            ArtistViewAction.EditClicked -> events.trySend(ArtistViewEvent.OpenEdit(artistId))

            ArtistViewAction.PutOnListClicked ->
                events.trySend(ArtistViewEvent.OpenCreateListing(artistId))

            ArtistViewAction.ChangePriceClicked -> mutableState.value.profile?.listing?.let {
                events.trySend(ArtistViewEvent.OpenChangePrice(artistId, it.listingId))
            }

            ArtistViewAction.RemoveFromListClicked -> withdraw()

            ArtistViewAction.BuyClicked ->
                mutableState.update { it.copy(buyOffer = it.profile?.toBuyOffer()) }

            is ArtistViewAction.DealDone -> {
                mutableState.update { it.copy(buyOffer = null) }
                events.trySend(ArtistViewEvent.OpenDealDone(action.route))
            }

            ArtistViewAction.ListingChanged -> load()

            ArtistViewAction.DismissBuy -> mutableState.update { it.copy(buyOffer = null) }

            ArtistViewAction.SellClicked -> {
                mutableState.update { it.copy(buyOffer = null) }
                events.trySend(ArtistViewEvent.OpenSellArtist)
            }

            ArtistViewAction.Back -> events.trySend(ArtistViewEvent.Close)

            is ArtistViewAction.FavoriteToggled -> toggleFavorite(action.isFavorite)
        }
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        mutableState.update { it.copy(isError = false, isLoading = it.profile == null) }
        loadJob = viewModelScope.launch {
            val budget = labelInteractor.cachedLabel()?.label?.budget
            artistInteractor.getArtist(artistId)
                .onSuccess { loaded ->
                    details = loaded
                    val profile = loaded.toProfileVO()
                    mutableState.update {
                        it.copy(isLoading = false, profile = profile, budget = budget)
                    }
                    followFavorite(loaded)
                }
                .onFailure {
                    mutableState.update { it.copy(isLoading = false, isError = it.profile == null) }
                }
        }
    }

    private fun followFavorite(loaded: ArtistDetails) {
        favoriteJob?.cancel()
        if (loaded.isMine) return
        favoriteJob = viewModelScope.launch {
            favoritesInteractor.isFavorite(artistId, loaded.isFavorite).collect { isFavorite ->
                mutableState.update { state ->
                    state.copy(profile = state.profile?.copy(isFavorite = isFavorite))
                }
            }
        }
    }

    private fun toggleFavorite(isFavorite: Boolean) {
        val loaded = details ?: return
        viewModelScope.launch {
            favoritesInteractor.setFavorite(loaded.artist, loaded.label, isFavorite)
        }
    }

    private fun withdraw() {
        val listing = mutableState.value.profile?.listing ?: return
        if (mutableState.value.isWorking) return
        mutableState.update { it.copy(isWorking = true, errorRes = null) }
        viewModelScope.launch {
            val result = marketInteractor.withdrawListing(listing.listingId)
            val errorRes = (result as? ApiResult.Failure)?.error?.messageRes
            mutableState.update { it.copy(isWorking = false, errorRes = errorRes) }
            load()
        }
    }

    /** Creates the view model for one artist. */
    @AssistedFactory
    interface Factory {

        /** @param artistId id of the artist */
        fun create(artistId: String): ArtistViewModel
    }
}

/**
 * @property isLoading whether the first load is running
 * @property isError whether the first load failed
 * @property profile the loaded profile
 * @property budget the user's budget, for buying; null when unknown
 * @property isWorking whether a listing is being withdrawn
 * @property errorRes why the last action failed
 * @property buyOffer the offer in the open buy sheet; null while it is closed
 */
data class ArtistViewState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val profile: ArtistProfileVO? = null,
    val budget: Long? = null,
    val isWorking: Boolean = false,
    @param:StringRes val errorRes: Int? = null,
    val buyOffer: BuyOfferVO? = null,
)

/** What the user does on the artist profile. */
sealed interface ArtistViewAction {

    /** The screen came to the foreground. */
    data object ScreenShown : ArtistViewAction

    data object Retry : ArtistViewAction

    data object EditClicked : ArtistViewAction

    data object PutOnListClicked : ArtistViewAction

    data object ChangePriceClicked : ArtistViewAction

    data object RemoveFromListClicked : ArtistViewAction

    data object BuyClicked : ArtistViewAction

    /** @property route what the deal-done moment shows after the purchase */
    data class DealDone(val route: DealDoneRoute) : ArtistViewAction

    /** The listing in the open buy sheet changed: its price changed, or another label bought it. */
    data object ListingChanged : ArtistViewAction

    data object DismissBuy : ArtistViewAction

    data object SellClicked : ArtistViewAction

    data object Back : ArtistViewAction

    /** @property isFavorite whether the artist should be a favorite */
    data class FavoriteToggled(val isFavorite: Boolean) : ArtistViewAction
}

/** One-off results of the artist profile. */
sealed interface ArtistViewEvent {

    /** @property artistId the artist to edit */
    data class OpenEdit(val artistId: String) : ArtistViewEvent

    /** @property artistId the artist to list */
    data class OpenCreateListing(val artistId: String) : ArtistViewEvent

    /**
     * @property artistId the listed artist
     * @property listingId the listing whose price changes
     */
    data class OpenChangePrice(val artistId: String, val listingId: String) : ArtistViewEvent

    /** @property route what the deal-done moment shows */
    data class OpenDealDone(val route: DealDoneRoute) : ArtistViewEvent

    data object OpenSellArtist : ArtistViewEvent

    data object Close : ArtistViewEvent
}
