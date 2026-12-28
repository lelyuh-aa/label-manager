package com.leliukh.labelmanager.core.formatting.presentation

import platform.Foundation.NSLocale
import platform.Foundation.NSRelativeDateTimeFormatter
import platform.Foundation.NSRelativeDateTimeFormatterUnitsStyleAbbreviated
import platform.Foundation.currentLocale
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal actual fun timeAgo(instant: Instant, now: Instant): String =
    timeAgo(instant, now, NSLocale.currentLocale)

/**
 * [timeAgo] in [locale]. Seconds are dropped first, as on Android, so the result never shows
 * them.
 *
 * @param instant the moment
 * @param now the current moment
 * @param locale the user's language
 */
internal fun timeAgo(instant: Instant, now: Instant, locale: NSLocale): String {
    val wholeMinutes = (now - instant).inWholeMinutes.minutes
    val formatter = NSRelativeDateTimeFormatter().apply {
        this.locale = locale
        unitsStyle = NSRelativeDateTimeFormatterUnitsStyleAbbreviated
    }
    return formatter.localizedStringForDate(
        (now - wholeMinutes).toNSDate(),
        relativeToDate = now.toNSDate(),
    )
}
