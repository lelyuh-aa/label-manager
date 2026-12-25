package com.leliukh.labelmanager.features.market.presentation.viewmodel.market

import com.leliukh.labelmanager.core.savedstate.presentation.getEnum
import com.leliukh.labelmanager.core.savedstate.presentation.setEnum
import com.leliukh.labelmanager.features.deal.presentation.models.DealDoneVO
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.market.domain.models.Listing
import kotlinx.coroutines.flow.combine
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import com.leliukh.labelmanager.features.market.domain.models.ListingSort
import com.leliukh.labelmanager.features.market.domain.models.SearchScope
import com.leliukh.labelmanager.features.market.presentation.mapper.toChips
import com.leliukh.labelmanager.features.market.presentation.mapper.toBuyOffer
import com.leliukh.labelmanager.features.market.presentation.mapper.toVO
import com.leliukh.labelmanager.features.market.presentation.mapper.without
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.market.presentation.models.FilterChipVO
import com.leliukh.labelmanager.features.market.presentation.models.MarketListingVO
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val KEY_QUERY = "query"
private const val KEY_SCOPE = "scope"
private const val SEARCH_DEBOUNCE_MS = 300L

/**
 * The Market tab: other labels' artists on the market, searched by artist or label name,
 * filtered, sorted and bought.
 *
 * Typing is debounced before a new search; every change of the search or the filters starts
 * the paged list again from the first page and recounts the matches. The filter sheet edits a
 * draft and shows how many artists it would match before it is applied. Stars follow favorite
 * changes on the device at once, without reloading the list.
 *
 * @param marketInteractor the market
 * @param labelInteractor the user's label, for the budget
 * @param settingsRepository keeps the budget mask
 * @param savedStateHandle keeps the search text and the scope
 * @param favoritesInteractor the user's favorites
 */
public class MarketViewModel(
    private val marketInteractor: MarketInteractor,
    private val labelInteractor: LabelInteractor,
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
    private val favoritesInteractor: FavoritesInteractor,
) : ViewModel() {

    /**
     * Loaded listings by artist id, to star an artist with the data a favorite keeps. Filled as
     * pages load and kept when the search changes: the rows of the previous search stay on screen
     * until the new ones arrive, or for good when that request fails, and their stars still have
     * to work. Changed only through `update`, which is atomic on whatever thread Paging maps the
     * pages.
     */
    private val shownListings = MutableStateFlow<Map<String, Listing>>(emptyMap())

    private val mutableState = MutableStateFlow(
        MarketViewState(
            query = savedStateHandle[KEY_QUERY] ?: "",
            scope = savedStateHandle.getEnum(KEY_SCOPE, SearchScope.Artists),
        ),
    )
    private var draftCountJob: Job? = null
    private val events = Channel<MarketViewEvent>(Channel.BUFFERED)

    @OptIn(FlowPreview::class)
    private val appliedFilter: Flow<ListingFilter> = mutableState
        .map { it.appliedFilter }
        .distinctUntilChanged()
        .debounce(SEARCH_DEBOUNCE_MS)

    public val viewState: StateFlow<MarketViewState> = mutableState.asStateFlow()

    public val uiEventsFlow: Flow<MarketViewEvent> = events.receiveAsFlow()

    /**
     * The listings for the current search and filters, page by page. Favorite states from the
     * device are applied after caching, so a star change maps the cached pages again instead of
     * loading them.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    public val listings: Flow<PagingData<MarketListingVO>> = appliedFilter
        .flatMapLatest { filter -> marketInteractor.listings(filter) }
        .map { page -> page.map { listing -> listing.also(::remember) } }
        .cachedIn(viewModelScope)
        .combine(favoritesInteractor.favoriteStates()) { page, states ->
            page.map { listing ->
                listing.copy(isFavorite = states[listing.artist.id] ?: listing.isFavorite).toVO()
            }
        }

    init {
        viewModelScope.launch {
            labelInteractor.observeLabel().filterNotNull().collect { cached ->
                mutableState.update { it.copy(budget = cached.label.budget) }
            }
        }
        viewModelScope.launch {
            favoritesInteractor.count().collect { count ->
                mutableState.update { it.copy(favoritesCount = count) }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                mutableState.update { it.copy(isBudgetHidden = settings.isBudgetHidden) }
            }
        }
        viewModelScope.launch {
            appliedFilter.collectLatest { filter ->
                val count = (marketInteractor.countListings(filter) as? ApiResult.Success)?.data
                mutableState.update { it.copy(totalCount = count) }
            }
        }
    }

    /**
     * @param action what the user did
     */
    public fun handleUiAction(action: MarketViewAction) {
        when (action) {
            is MarketViewAction.QueryChanged -> {
                savedStateHandle[KEY_QUERY] = action.query
                mutableState.update { it.copy(query = action.query) }
            }

            is MarketViewAction.ScopeChanged -> {
                savedStateHandle.setEnum(KEY_SCOPE, action.scope)
                mutableState.update { it.copy(scope = action.scope) }
            }

            is MarketViewAction.SortChosen ->
                mutableState.update { it.copy(filter = it.filter.copy(sort = action.sort)) }

            MarketViewAction.ToggleBudget -> viewModelScope.launch {
                settingsRepository.setBudgetHidden(!mutableState.value.isBudgetHidden)
            }

            is MarketViewAction.ChipRemoved -> updateFilter { without(action.chip) }

            MarketViewAction.ClearFilters -> updateFilter { ListingFilter(sort = sort) }

            MarketViewAction.OpenFilters -> openDraft()

            is MarketViewAction.DraftChanged -> changeDraft(action.draft)

            MarketViewAction.ResetDraft ->
                changeDraft(ListingFilter(sort = mutableState.value.filter.sort))

            MarketViewAction.ApplyDraft -> applyDraft()

            MarketViewAction.CloseFilters -> mutableState.update { it.copy(draft = null) }

            is MarketViewAction.ListingClicked ->
                events.trySend(MarketViewEvent.OpenArtist(action.listing.artistId))

            is MarketViewAction.BuyClicked ->
                mutableState.update { it.copy(buyOffer = action.listing.toBuyOffer()) }

            is MarketViewAction.DealDone -> {
                mutableState.update { it.copy(buyOffer = null) }
                events.trySend(MarketViewEvent.ListingsChanged)
                events.trySend(MarketViewEvent.OpenDealDone(action.deal))
            }

            MarketViewAction.ListingChanged -> events.trySend(MarketViewEvent.ListingsChanged)

            MarketViewAction.DismissBuy -> mutableState.update { it.copy(buyOffer = null) }

            MarketViewAction.SellClicked -> {
                mutableState.update { it.copy(buyOffer = null) }
                events.trySend(MarketViewEvent.OpenSellArtist)
            }

            is MarketViewAction.FavoriteToggled -> toggleFavorite(action.listing, action.isFavorite)
        }
    }

    private fun toggleFavorite(row: MarketListingVO, isFavorite: Boolean) {
        val listing = shownListings.value[row.artistId] ?: return
        viewModelScope.launch {
            favoritesInteractor.setFavorite(listing.artist, listing.seller, isFavorite)
        }
    }

    private fun remember(listing: Listing) {
        shownListings.update { it + (listing.artist.id to listing) }
    }

    private fun updateFilter(transform: ListingFilter.() -> ListingFilter) {
        mutableState.update { it.copy(filter = it.filter.transform()) }
    }

    private fun openDraft() {
        val filter = mutableState.value.filter
        mutableState.update { it.copy(draft = filter, draftCount = it.totalCount) }
    }

    private fun changeDraft(draft: ListingFilter) {
        mutableState.update { it.copy(draft = draft, draftCount = null) }
        draftCountJob?.cancel()
        draftCountJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            val withSearch = mutableState.value.appliedFilter.let { applied ->
                draft.copy(text = applied.text, scope = applied.scope)
            }
            val count = (marketInteractor.countListings(withSearch) as? ApiResult.Success)?.data
            mutableState.update { it.copy(draftCount = count) }
        }
    }

    private fun applyDraft() {
        val draft = mutableState.value.draft ?: return
        mutableState.update { it.copy(filter = draft, draft = null) }
    }

}

/**
 * @property budget the user's budget; null until the label is loaded
 * @property isBudgetHidden whether the budget is masked
 * @property query text in the search field
 * @property scope what [query] is matched against
 * @property filter the applied filters and sort order, without the search text
 * @property totalCount how many listings match; null while counting or offline
 * @property draft filters being edited in the open filter sheet; null while it is closed
 * @property draftCount how many listings [draft] would match; null while counting
 * @property buyOffer the offer in the open buy sheet; null while it is closed
 * @property favoritesCount how many favorites the user has, for the Favorites button
 */
public data class MarketViewState(
    val budget: Long? = null,
    val isBudgetHidden: Boolean = false,
    val query: String = "",
    val scope: SearchScope = SearchScope.Artists,
    val filter: ListingFilter = ListingFilter(),
    val totalCount: Int? = null,
    val draft: ListingFilter? = null,
    val draftCount: Int? = null,
    val buyOffer: BuyOfferVO? = null,
    val favoritesCount: Int = 0,
) {

    /** The filters as chips under the search field. */
    val chips: List<FilterChipVO>
        get() = filter.toChips()

    /** The search and the filters together, as sent to the server. */
    val appliedFilter: ListingFilter
        get() = filter.copy(text = query, scope = scope)
}

/** What the user does on the Market tab. */
public sealed interface MarketViewAction {

    /** @property query the new search text */
    public data class QueryChanged(val query: String) : MarketViewAction

    /** @property scope what the search text is matched against */
    public data class ScopeChanged(val scope: SearchScope) : MarketViewAction

    /** @property sort the new order */
    public data class SortChosen(val sort: ListingSort) : MarketViewAction

    public data object ToggleBudget : MarketViewAction

    /** @property chip the removed filter */
    public data class ChipRemoved(val chip: FilterChipVO) : MarketViewAction

    public data object ClearFilters : MarketViewAction

    public data object OpenFilters : MarketViewAction

    /** @property draft the edited filters */
    public data class DraftChanged(val draft: ListingFilter) : MarketViewAction

    public data object ResetDraft : MarketViewAction

    public data object ApplyDraft : MarketViewAction

    public data object CloseFilters : MarketViewAction

    /** @property listing the tapped row */
    public data class ListingClicked(val listing: MarketListingVO) : MarketViewAction

    /** @property listing the listing to buy */
    public data class BuyClicked(val listing: MarketListingVO) : MarketViewAction

    /** @property deal what the deal-done moment shows after the purchase */
    public data class DealDone(val deal: DealDoneVO) : MarketViewAction

    /** The listing in the open buy sheet changed: its price changed, or another label bought it. */
    public data object ListingChanged : MarketViewAction

    public data object DismissBuy : MarketViewAction

    public data object SellClicked : MarketViewAction

    /**
     * @property listing the row whose star was tapped
     * @property isFavorite whether the artist should be a favorite
     */
    public data class FavoriteToggled(val listing: MarketListingVO, val isFavorite: Boolean) :
        MarketViewAction
}

/** One-off results of the Market tab. */
public sealed interface MarketViewEvent {

    /** @property artistId the artist to show */
    public data class OpenArtist(val artistId: String) : MarketViewEvent

    /** @property deal what the deal-done moment shows */
    public data class OpenDealDone(val deal: DealDoneVO) : MarketViewEvent

    public data object OpenSellArtist : MarketViewEvent

    /** The market changed under the list, which should load again. */
    public data object ListingsChanged : MarketViewEvent
}
