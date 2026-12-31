package com.leliukh.labelmanager.features.entry.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.core.settings.domain.models.AppSettings
import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Decides where the app starts and notices when the session ends.
 *
 * The splash screen stays up while [EntryViewState.isLoading], so the user never sees the
 * Welcome screen flash before a stored session is read. If the session cannot be read at all,
 * the user starts signed out instead of the app crashing: signing in again is the recovery.
 * The chosen palette is read here too, so the first frame already has the right theme. It is read
 * only once the session is known: iOS can start the app before the first unlock of the device, when
 * the session is waited for and the settings would read as the defaults.
 *
 * A tapped notification about a favorite also arrives here: the artist waits in
 * [EntryViewState.artistToOpen] until the navigation has opened it.
 *
 * @param sessionRepository source of the current session
 * @param settingsRepository source of the chosen palette
 * @param activityInteractor marks the event of a tapped notification read
 */
public class EntryViewModel(
    sessionRepository: SessionRepository,
    settingsRepository: SettingsRepository,
    private val activityInteractor: ActivityInteractor,
) : ViewModel() {

    private val isSignedIn: Flow<Boolean> = sessionRepository.session
        .map { session -> session != null }
        .catch { emit(false) }

    private val settings: Flow<AppSettings> = flow {
        isSignedIn.first()
        emitAll(settingsRepository.settings)
    }

    private val artistToOpen = MutableStateFlow<String?>(null)

    public val viewState: StateFlow<EntryViewState> = combine(
        isSignedIn,
        settings,
        artistToOpen,
    ) { isSignedIn, settings, artistToOpen ->
        EntryViewState(
            isLoading = false,
            isSignedIn = isSignedIn,
            themeMode = settings.themeMode,
            artistToOpen = artistToOpen,
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = EntryViewState(isLoading = true, isSignedIn = false),
        )

    /**
     * Opens the artist of a tapped notification and marks its event read. The badge is counted
     * again afterwards, as the event may have been read in the feed before the tap. Does nothing
     * while signed out: the notification is from an earlier session.
     *
     * @param alert the tapped notification
     */
    public fun openAlert(alert: OpenedAlert) {
        viewModelScope.launch {
            if (!isSignedIn.first()) return@launch
            artistToOpen.value = alert.artistId
            activityInteractor.markRead(alert.eventId)
            activityInteractor.check()
        }
    }

    /** The navigation has opened [EntryViewState.artistToOpen]. */
    public fun onArtistOpened() {
        artistToOpen.value = null
    }
}

/**
 * @property isLoading whether the stored session is still being read
 * @property isSignedIn whether a session exists
 * @property themeMode the chosen palette
 * @property artistToOpen artist of a tapped notification, not opened yet
 */
public data class EntryViewState(
    val isLoading: Boolean,
    val isSignedIn: Boolean,
    val themeMode: ThemeMode = ThemeMode.System,
    val artistToOpen: String? = null,
)
