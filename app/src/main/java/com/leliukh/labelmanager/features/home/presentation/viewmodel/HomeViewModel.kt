package com.leliukh.labelmanager.features.home.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.favorites.presentation.mapper.toVO
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionVO
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val POLL_INTERVAL = 30.seconds
private const val STOP_TIMEOUT_MS = 5_000L

/**
 * The signed-in home around the tabs: keeps the Activity badge current and tells about favorite
 * changes the server refused, wherever they were made, the background sync included.
 *
 * The feed is checked every [POLL_INTERVAL] while Home is on screen; collecting with the
 * lifecycle stops the checks in the background, where the worker takes over.
 *
 * @param activityInteractor the activity feed
 * @param favoritesInteractor refused favorite changes
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val activityInteractor: ActivityInteractor,
    private val favoritesInteractor: FavoritesInteractor,
) : ViewModel() {

    private val polling = flow {
        while (true) {
            activityInteractor.check()
            emit(Unit)
            delay(POLL_INTERVAL)
        }
    }

    val viewState: StateFlow<HomeViewState> =
        combine(
            activityInteractor.unreadCount,
            favoritesInteractor.rejections,
            polling,
        ) { unreadCount, rejections, _ ->
            HomeViewState(
                activityBadge = unreadCount,
                favoriteRejection = rejections.firstOrNull()?.toVO(),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = HomeViewState(),
        )

    /** The user read the favorite banner; every refused change counts as told. */
    fun dismissFavoriteRejection() {
        viewModelScope.launch { favoritesInteractor.acknowledgeRejections() }
    }
}

/**
 * @property activityBadge unread events, shown on the Activity tab
 * @property favoriteRejection the oldest refused favorite change not shown yet
 */
data class HomeViewState(
    val activityBadge: Int = 0,
    val favoriteRejection: FavoriteRejectionVO? = null,
)
