package com.leliukh.labelmanager.core.settings.domain.models

/** Light or dark palette. */
public enum class ThemeMode {
    System,
    Light,
    Dark,
}

/**
 * Preferences the user sets on the Profile tab.
 *
 * @property themeMode light, dark, or following the system
 * @property isFavoriteAlertsEnabled whether news about the user's favorites is announced
 * @property isSaleAlertsEnabled whether sales of the user's artists are announced
 * @property isBudgetHidden whether the label budget is masked on the Roster and Market tabs
 */
public data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val isFavoriteAlertsEnabled: Boolean = true,
    val isSaleAlertsEnabled: Boolean = true,
    val isBudgetHidden: Boolean = false,
)
