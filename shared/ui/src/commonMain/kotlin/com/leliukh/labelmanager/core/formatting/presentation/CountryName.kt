package com.leliukh.labelmanager.core.formatting.presentation

/**
 * The country's name in the device language, e.g. `DE` → "Germany" or "Германия".
 *
 * @param countryCode ISO 3166-1 alpha-2 code
 * @return the localised name, or the code itself when the platform does not know it
 */
internal expect fun countryDisplayName(countryCode: String): String
