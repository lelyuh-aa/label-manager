package com.leliukh.labelmanager.features.rating.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.onFailure
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.core.network.presentation.RequestError
import com.leliukh.labelmanager.core.network.presentation.toRequestError
import com.leliukh.labelmanager.core.savedstate.presentation.getEnumFlow
import com.leliukh.labelmanager.core.savedstate.presentation.setEnum
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import com.leliukh.labelmanager.features.rating.domain.models.Ratings
import com.leliukh.labelmanager.features.rating.domain.repository.RatingRepository
import com.leliukh.labelmanager.features.rating.presentation.mapper.toRatingVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab
import com.leliukh.labelmanager.features.rating.presentation.models.RatingVO
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Instant

private const val KEY_TAB = "tabName"
private const val STOP_TIMEOUT_MS = 5_000L
private const val MIN_RETRY_SKELETON_MS = 600L

/**
 * The Rating screen: the best labels of each rating and the place of the user's label.
 *
 * All ratings are loaded together when the screen opens and on pull-to-refresh, so switching
 * between them needs no request. When a refresh fails the loaded ratings stay on screen with a
 * message; only without any does the failure replace the content. The selected rating survives
 * process death.
 *
 * @param ratingRepository the ratings
 * @param settingsRepository tells whether the budget is hidden
 * @param savedStateHandle keeps the selected rating
 */
public class RatingViewModel(
    private val ratingRepository: RatingRepository,
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val loadState = MutableStateFlow(LoadState())
    private val isRulesShown = MutableStateFlow(false)
    private val events = Channel<RatingViewEvent>(Channel.BUFFERED)

    public val viewState: StateFlow<RatingViewState> = combine(
        loadState,
        savedStateHandle.getEnumFlow(KEY_TAB, RatingTab.Overall),
        settingsRepository.settings.map { it.isBudgetHidden }.distinctUntilChanged(),
        isRulesShown,
    ) { load, tab, isBudgetHidden, isRulesShown ->
        toViewState(load, tab, isBudgetHidden).copy(isRulesShown = isRulesShown)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RatingViewState())

    public val uiEventsFlow: Flow<RatingViewEvent> = events.receiveAsFlow()

    init {
        load()
    }

    /**
     * @param action what the user did
     */
    public fun handleUiAction(action: RatingViewAction) {
        when (action) {
            is RatingViewAction.TabSelected -> savedStateHandle.setEnum(KEY_TAB, action.tab)

            RatingViewAction.PullToRefresh -> load()

            RatingViewAction.Retry -> load(minimumMs = MIN_RETRY_SKELETON_MS)

            RatingViewAction.RulesClicked -> isRulesShown.value = true

            RatingViewAction.RulesDismissed -> isRulesShown.value = false

            RatingViewAction.Back -> events.trySend(RatingViewEvent.Close)
        }
    }

    /**
     * @param minimumMs how long the loading state lasts at least; a retry that fails at once would
     *   otherwise look like a dead button
     */
    private fun load(minimumMs: Long = 0) {
        if (loadState.value.isRunning) return
        loadState.update { it.copy(isRunning = true, error = null) }
        viewModelScope.launch {
            val minimum = launch { delay(minimumMs) }
            val result = ratingRepository.getRatings()
            minimum.join()
            result
                .onSuccess { ratings -> loadState.value = LoadState(ratings = ratings) }
                .onFailure { error ->
                    loadState.update { it.copy(isRunning = false, error = error) }
                }
        }
    }

    private fun toViewState(
        load: LoadState,
        tab: RatingTab,
        isBudgetHidden: Boolean,
    ): RatingViewState {
        val ratings = load.ratings
            ?: return RatingViewState(
                isLoading = load.error == null,
                isError = load.error != null,
                tab = tab,
            )
        return RatingViewState(
            isLoading = false,
            isRefreshing = load.isRunning,
            refreshError = load.error?.toRequestError(),
            tab = tab,
            calculatedAt = ratings.calculatedAt,
            rating = ratings.toRatingVO(tab, isBudgetHidden),
        )
    }

    /**
     * @property isRunning whether a load is in flight
     * @property ratings the last loaded ratings
     * @property error why the last load failed; null after a success and while loading
     */
    private data class LoadState(
        val isRunning: Boolean = false,
        val ratings: Ratings? = null,
        val error: ApiError? = null,
    )
}

/**
 * @property isLoading whether nothing is loaded yet and a load is running
 * @property isError whether nothing is loaded and the load failed
 * @property isRefreshing whether the shown ratings are being refreshed
 * @property refreshError why the last refresh failed while older ratings are shown
 * @property tab the selected rating
 * @property calculatedAt moment the server calculated the ratings; null before the first load
 * @property rating the selected rating; null before the first load
 * @property isRulesShown whether the explanation of the rules is open
 */
public data class RatingViewState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val isRefreshing: Boolean = false,
    val refreshError: RequestError? = null,
    val tab: RatingTab = RatingTab.Overall,
    val calculatedAt: Instant? = null,
    val rating: RatingVO? = null,
    val isRulesShown: Boolean = false,
)

/** What the user does on the Rating screen. */
public sealed interface RatingViewAction {

    /** @property tab the rating to show */
    public data class TabSelected(val tab: RatingTab) : RatingViewAction

    public data object PullToRefresh : RatingViewAction

    public data object Retry : RatingViewAction

    public data object RulesClicked : RatingViewAction

    public data object RulesDismissed : RatingViewAction

    public data object Back : RatingViewAction
}

/** One-off results of the Rating screen. */
public sealed interface RatingViewEvent {

    public data object Close : RatingViewEvent
}
