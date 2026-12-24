package com.leliukh.labelmanager.core.settings.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.leliukh.labelmanager.core.preferences.data.dataOrEmpty
import com.leliukh.labelmanager.core.preferences.data.editOrSkip
import com.leliukh.labelmanager.core.settings.domain.models.AppSettings
import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val KEY_THEME_MODE = stringPreferencesKey("themeMode")
private val KEY_FAVORITE_ALERTS = booleanPreferencesKey("favoriteAlerts")
private val KEY_SALE_ALERTS = booleanPreferencesKey("saleAlerts")
private val KEY_BUDGET_HIDDEN = booleanPreferencesKey("budgetHidden")

/**
 * [SettingsRepository] in a small preferences file. Nothing in it is personal, so it needs no
 * encryption; the theme is read on start, before the first frame.
 *
 * @param preferences the preferences file
 */
internal class SettingsRepositoryImpl(
    private val preferences: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = preferences.dataOrEmpty.map { stored ->
        AppSettings(
            themeMode = stored[KEY_THEME_MODE]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: ThemeMode.System,
            isFavoriteAlertsEnabled = stored[KEY_FAVORITE_ALERTS] ?: true,
            isSaleAlertsEnabled = stored[KEY_SALE_ALERTS] ?: true,
            isBudgetHidden = stored[KEY_BUDGET_HIDDEN] ?: false,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        preferences.editOrSkip { it[KEY_THEME_MODE] = mode.name }
    }

    override suspend fun setFavoriteAlertsEnabled(isEnabled: Boolean) {
        preferences.editOrSkip { it[KEY_FAVORITE_ALERTS] = isEnabled }
    }

    override suspend fun setSaleAlertsEnabled(isEnabled: Boolean) {
        preferences.editOrSkip { it[KEY_SALE_ALERTS] = isEnabled }
    }

    override suspend fun setBudgetHidden(isHidden: Boolean) {
        preferences.editOrSkip { it[KEY_BUDGET_HIDDEN] = isHidden }
    }
}
