package com.leliukh.labelmanager.core.formatting.presentation

import com.leliukh.labelmanager.core.math.presentation.percentChange
import kotlin.math.abs

private const val THOUSAND = 1_000L
private const val MILLION = 1_000_000L
private const val BILLION = 1_000_000_000L
private const val MASK = "•••••••"
private const val GROUP_SIZE = 3
private const val HUNDRED = 100L
private const val TEN = 10L

/**
 * Formats whole US dollars in full, e.g. `$3,482,150`.
 *
 * Money is always US dollars in this game, so the US format is used whatever the device
 * locale is.
 *
 * @param amount amount in whole dollars
 */
internal fun formatMoney(amount: Long): String {
    val digits = abs(amount).toString().reversed().chunked(GROUP_SIZE).joinToString(",").reversed()
    return if (amount < 0) "-$$digits" else "$$digits"
}

/**
 * Formats whole US dollars compactly for dense lists: `$940K`, `$1.45M`, `$23.64M`.
 *
 * @param amount amount in whole dollars
 */
internal fun formatMoneyCompact(amount: Long): String {
    val absolute = abs(amount)
    val sign = if (amount < 0) "-" else ""
    val body = when {
        absolute >= BILLION -> scaled(absolute, BILLION) + "B"

        absolute >= MILLION -> scaled(absolute, MILLION) + "M"

        absolute >= THOUSAND -> scaled(absolute, THOUSAND) + "K"

        else -> absolute.toString()
    }
    return "$sign$$body"
}

/**
 * The placeholder shown instead of an amount while the budget is hidden.
 */
internal fun maskedMoney(): String = "$$MASK"

/**
 * Formats a whole percentage, e.g. `38%`.
 *
 * @param percent the percentage
 */
internal fun formatPercent(percent: Int): String = "$percent%"

/**
 * Formats the relative change between two amounts as a whole percentage, e.g. `38%`; see
 * [percentChange].
 *
 * @param before the earlier amount; zero yields `0%`
 * @param after the later amount
 * @param minPercent the smallest percentage shown for two different amounts
 */
internal fun formatPercentChange(before: Long, after: Long, minPercent: Int = 0): String =
    formatPercent(percentChange(before, after, minPercent))

/** [value] in [unit]s, rounded half up to two decimals without trailing zeros, e.g. `1.45`. */
private fun scaled(value: Long, unit: Long): String {
    val hundredths = value / unit * HUNDRED + (value % unit * HUNDRED + unit / 2) / unit
    val whole = hundredths / HUNDRED
    val fraction = hundredths % HUNDRED
    return when {
        fraction == 0L -> "$whole"
        fraction % TEN == 0L -> "$whole.${fraction / TEN}"
        else -> "$whole.${fraction.toString().padStart(2, '0')}"
    }
}
