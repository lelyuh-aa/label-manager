package com.leliukh.labelmanager.core.formatting.presentation

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.localizedStringForCountryCode

internal actual fun countryDisplayName(countryCode: String): String =
    countryDisplayName(countryCode, NSLocale.currentLocale)

/**
 * [countryDisplayName] in [locale].
 *
 * @param countryCode ISO 3166-1 alpha-2 code
 * @param locale language of the name
 */
internal fun countryDisplayName(countryCode: String, locale: NSLocale): String =
    locale.localizedStringForCountryCode(countryCode)?.takeIf { it.isNotBlank() } ?: countryCode
