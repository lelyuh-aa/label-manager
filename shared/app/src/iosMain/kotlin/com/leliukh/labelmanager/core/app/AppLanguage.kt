package com.leliukh.labelmanager.core.app

import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

/** Where iOS keeps the list of languages of an app, the most preferred first. */
private const val LANGUAGES_KEY = "AppleLanguages"

/**
 * Makes the texts of the app follow the language iOS chose for it. Called once when the app starts,
 * before the first text.
 *
 * iOS goes through the user's languages and takes the first one the app has; dates and names of
 * countries from iOS are in that one. Compose resources look only at the first language of the list and
 * fall back to English. With Italian before German on the phone, the texts would be English and the dates
 * German. So the language iOS chose is put first in the list this process sees.
 *
 * The list is changed in memory only, in the domain that launch arguments such as `-AppleLanguages` use.
 * Nothing is stored, so the choice of the user in the Settings app stays the only lasting one; changing it
 * restarts the app.
 */
internal fun alignTextsWithAppLanguage() {
    val languages = languagesWithChosenFirst(
        preferred = preferredLanguages(),
        chosen = NSBundle.mainBundle.preferredLocalizations.firstOrNull() as? String,
    ) ?: return
    overrideLanguages(languages)
    if (preferredLanguages().firstOrNull() != languages.first()) {
        logToSystem("Label Manager: the texts do not follow the app language ${languages.first()}")
    }
}

/**
 * @param preferred the user's languages, e.g. `it-DE`, `de-DE`
 * @param chosen the localization iOS chose for the app, e.g. `de`
 * @return the languages with the chosen one first; null when the first one already is that language, in
 *   whatever region, or when nothing was chosen
 */
internal fun languagesWithChosenFirst(preferred: List<String>, chosen: String?): List<String>? {
    if (chosen == null || preferred.firstOrNull()?.languageCode() == chosen.languageCode()) return null
    return listOf(chosen) + preferred
}

/** Replaces the languages this process sees, in memory, and keeps other launch arguments. */
internal fun overrideLanguages(languages: List<String>) {
    val defaults = NSUserDefaults.standardUserDefaults
    val arguments = defaults.volatileDomainForName(NSArgumentDomain)
    defaults.removeVolatileDomainForName(NSArgumentDomain)
    defaults.setVolatileDomain(arguments + (LANGUAGES_KEY to languages), forName = NSArgumentDomain)
}

private fun preferredLanguages(): List<String> = NSLocale.preferredLanguages.filterIsInstance<String>()

private fun String.languageCode(): String = substringBefore('-').substringBefore('_')
