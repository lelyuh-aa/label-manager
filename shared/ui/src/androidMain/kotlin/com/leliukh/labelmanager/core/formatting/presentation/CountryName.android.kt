package com.leliukh.labelmanager.core.formatting.presentation

import java.util.Locale

internal actual fun countryDisplayName(countryCode: String): String =
    countryDisplayName(countryCode, Locale.getDefault())

/**
 * [countryDisplayName] in [locale].
 *
 * @param countryCode ISO 3166-1 alpha-2 code
 * @param locale language of the name
 */
internal fun countryDisplayName(countryCode: String, locale: Locale): String {
    val name = Locale.Builder().setRegion(countryCode).build().getDisplayCountry(locale)
    return name.ifBlank { countryCode }
}
