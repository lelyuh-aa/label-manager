package com.leliukh.labelmanager.core.settings.domain.repository

import com.leliukh.labelmanager.core.settings.domain.models.AppSettings
import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * The user's preferences, kept on the device.
 */
public interface SettingsRepository {

    /** The current settings, emitted again after every change. */
    public val settings: Flow<AppSettings>

    /** @param mode the new palette */
    public suspend fun setThemeMode(mode: ThemeMode)

    /** @param isEnabled whether to announce news about favorites */
    public suspend fun setFavoriteAlertsEnabled(isEnabled: Boolean)

    /** @param isEnabled whether to announce sales */
    public suspend fun setSaleAlertsEnabled(isEnabled: Boolean)

    /** @param isHidden whether to mask the label budget */
    public suspend fun setBudgetHidden(isHidden: Boolean)
}
