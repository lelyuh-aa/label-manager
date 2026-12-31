package com.leliukh.labelmanager.features.entry.presentation.viewmodel

import com.leliukh.labelmanager.core.session.domain.models.AuthSession
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.core.settings.domain.models.AppSettings
import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import com.leliukh.labelmanager.core.settings.domain.repository.FakeSettingsRepository
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.activity.domain.repository.FakeActivityRepository
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelTest {

    private val activity = FakeActivityRepository()
    private val activityInteractor = ActivityInteractor(activity, FakeLabelRepository())

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `stays loading until the stored session is read`() = runTest {
        val sessions = MutableSharedFlow<AuthSession?>()
        val viewModel = entryViewModel(sessions)

        assertEquals(loading, viewModel.viewState.value)

        sessions.emit(session)

        assertEquals(signedIn, viewModel.viewState.value)
    }

    @Test
    fun `a missing session starts signed out`() = runTest {
        val sessions = MutableSharedFlow<AuthSession?>()
        val viewModel = entryViewModel(sessions)

        sessions.emit(null)

        assertEquals(signedOut, viewModel.viewState.value)
    }

    @Test
    fun `an unreadable session starts signed out instead of crashing`() = runTest {
        val viewModel = entryViewModel(flow { throw IllegalStateException("disk error") })

        assertEquals(signedOut, viewModel.viewState.value)
    }

    @Test
    fun `the chosen theme is read only once the session is known`() = runTest {
        val sessions = MutableSharedFlow<AuthSession?>()
        var storedTheme = ThemeMode.System
        val settings = object : SettingsRepository by FakeSettingsRepository() {
            override val settings = flow { emit(AppSettings(themeMode = storedTheme)) }
        }
        val viewModel = entryViewModel(sessions, settings)

        storedTheme = ThemeMode.Dark
        sessions.emit(session)

        assertEquals(signedIn.copy(themeMode = ThemeMode.Dark), viewModel.viewState.value)
    }

    @Test
    fun `a tapped notification opens its artist once and is marked read`() = runTest {
        activity.events = listOf(testEvent("e1"), testEvent("e2"))
        val viewModel = entryViewModel(flowOf(session))

        viewModel.openAlert(OpenedAlert(eventId = "e1", artistId = "artist-e1"))

        assertEquals("artist-e1", viewModel.viewState.value.artistToOpen)
        assertEquals(listOf("e1"), activity.events.filter { it.isRead }.map { it.id })
        assertEquals(1, activityInteractor.unreadCount.value)

        viewModel.onArtistOpened()
        assertNull(viewModel.viewState.value.artistToOpen)
    }

    @Test
    fun `a notification tapped while signed out opens nothing`() = runTest {
        activity.events = listOf(testEvent("e1"))
        val viewModel = entryViewModel(flowOf(null))

        viewModel.openAlert(OpenedAlert(eventId = "e1", artistId = "artist-e1"))

        assertNull(viewModel.viewState.value.artistToOpen)
        assertFalse(activity.events.single().isRead)
    }

    private fun entryViewModel(
        sessions: Flow<AuthSession?>,
        settings: SettingsRepository = FakeSettingsRepository(),
    ) = EntryViewModel(
        sessionRepository = FakeSessionRepository(sessions),
        settingsRepository = settings,
        activityInteractor = activityInteractor,
    )

    private val loading = EntryViewState(isLoading = true, isSignedIn = false)
    private val signedIn = EntryViewState(isLoading = false, isSignedIn = true)
    private val signedOut = EntryViewState(isLoading = false, isSignedIn = false)

    private val session = AuthSession(
        userId = "user-1",
        email = "producer@example.com",
        labelId = "label-1",
        accessToken = "access",
        accessTokenExpiresAt = Instant.parse("2026-10-25T12:00:00Z"),
        refreshToken = "refresh",
    )

    private class FakeSessionRepository(override val session: Flow<AuthSession?>) :
        SessionRepository {

        override suspend fun current(): AuthSession? = null

        override suspend fun save(session: AuthSession) = Unit

        override suspend fun clear() = Unit
    }
}
