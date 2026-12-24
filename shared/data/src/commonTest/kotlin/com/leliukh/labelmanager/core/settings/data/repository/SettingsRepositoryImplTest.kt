package com.leliukh.labelmanager.core.settings.data.repository

import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.leliukh.labelmanager.core.preferences.data.FakePreferencesDataStore
import com.leliukh.labelmanager.core.settings.domain.models.AppSettings
import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

class SettingsRepositoryImplTest {

    private val preferences = FakePreferencesDataStore()
    private val repository = SettingsRepositoryImpl(preferences)

    @Test
    fun `nothing stored gives the defaults`() = runTest {
        assertEquals(AppSettings(), repository.settings.first())
    }

    @Test
    fun `every setting is stored`() = runTest {
        repository.setThemeMode(ThemeMode.Dark)
        repository.setFavoriteAlertsEnabled(false)
        repository.setSaleAlertsEnabled(false)
        repository.setBudgetHidden(true)

        assertEquals(
            AppSettings(
                themeMode = ThemeMode.Dark,
                isFavoriteAlertsEnabled = false,
                isSaleAlertsEnabled = false,
                isBudgetHidden = true,
            ),
            repository.settings.first(),
        )
    }

    @Test
    fun `a change is emitted to whoever follows the settings`() = runTest {
        val seen = mutableListOf<AppSettings>()
        val following = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.settings.toList(seen)
        }

        repository.setBudgetHidden(true)
        following.cancel()

        assertEquals(listOf(AppSettings(), AppSettings(isBudgetHidden = true)), seen)
    }

    @Test
    fun `a theme this version does not know falls back to the system one`() = runTest {
        val stored = preferencesOf(stringPreferencesKey("themeMode") to "Sepia")

        val settings = SettingsRepositoryImpl(FakePreferencesDataStore(stored)).settings.first()

        assertEquals(ThemeMode.System, settings.themeMode)
    }

    @Test
    fun `an unreadable file gives the defaults`() = runTest {
        preferences.isReadFailing = true

        assertEquals(AppSettings(), repository.settings.first())
    }

    @Test
    fun `a change that cannot be written is skipped without failing`() = runTest {
        preferences.isWriteFailing = true

        repository.setBudgetHidden(true)

        assertEquals(AppSettings(), repository.settings.first())
    }
}
