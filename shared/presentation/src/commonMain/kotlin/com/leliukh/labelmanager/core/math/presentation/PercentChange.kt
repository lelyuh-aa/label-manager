package com.leliukh.labelmanager.core.math.presentation

import kotlin.math.abs

/**
 * The relative change between two amounts in whole percent, rounded half up and without a sign:
 * a fall and a rise of the same size give the same number.
 *
 * @param before the earlier amount; zero yields 0
 * @param after the later amount
 * @param minPercent the smallest result for two different amounts, so that a change too small
 *   to round to a whole percent does not read as no change
 */
public fun percentChange(before: Long, after: Long, minPercent: Int = 0): Int {
    if (before == 0L) return 0
    val scaled = abs(after - before) * 100
    val divisor = abs(before)
    val rounded = ((2 * scaled + divisor) / (2 * divisor)).toInt()
    val percent = if (before < 0) -rounded else rounded
    return if (after != before) maxOf(percent, minPercent) else percent
}
