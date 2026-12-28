package com.leliukh.labelmanager.core.formatting.presentation

private const val REGIONAL_INDICATOR_A = 0x1F1E6
private const val SUPPLEMENTARY_PLANE = 0x10000
private const val HIGH_SURROGATE = 0xD800
private const val LOW_SURROGATE = 0xDC00
private const val SURROGATE_BITS = 10
private const val LOW_MASK = 0x3FF
private const val COUNTRY_CODE_LENGTH = 2

/**
 * Turns an ISO 3166-1 alpha-2 code into its flag emoji, e.g. `DE` into 🇩🇪.
 *
 * A flag emoji is the pair of regional indicator symbols for the code's two letters, so every
 * country gets a flag without bundling images.
 *
 * @param countryCode two ASCII letters, any case
 * @return the flag, or an empty string for anything that is not two letters
 */
internal fun countryFlagEmoji(countryCode: String): String {
    val code = countryCode.uppercase()
    if (code.length != COUNTRY_CODE_LENGTH || code.any { it !in 'A'..'Z' }) return ""
    return buildString {
        code.forEach { letter ->
            val offset = REGIONAL_INDICATOR_A + (letter - 'A') - SUPPLEMENTARY_PLANE
            append((HIGH_SURROGATE + (offset shr SURROGATE_BITS)).toChar())
            append((LOW_SURROGATE + (offset and LOW_MASK)).toChar())
        }
    }
}
