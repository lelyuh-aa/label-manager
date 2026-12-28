package com.leliukh.labelmanager.core.formatting.presentation

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSDateFormatterStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeZoneForSecondsFromGMT
import kotlin.time.Instant

private const val MILLIS_PER_SECOND = 1000.0
private const val NUMERIC_DATE_TEMPLATE = "yyyyMd"

internal actual fun formatRecentMoment(instant: Instant, now: Instant): String =
    formatRecentMoment(instant, now, NSTimeZone.localTimeZone, NSLocale.currentLocale)

internal actual fun formatDate(date: LocalDate): String = formatDate(date, NSLocale.currentLocale)

internal actual fun formatNumericDate(date: LocalDate): String =
    formatNumericDate(date, NSLocale.currentLocale)

internal actual fun formatTime(instant: Instant): String =
    formatTime(instant, NSTimeZone.localTimeZone, NSLocale.currentLocale)

internal actual fun formatDate(instant: Instant): String =
    formatDate(instant, NSTimeZone.localTimeZone, NSLocale.currentLocale)

/**
 * [formatRecentMoment] in [zone] and [locale].
 *
 * @param instant the moment
 * @param now the current moment
 * @param zone the user's time zone
 * @param locale the user's language
 */
internal fun formatRecentMoment(
    instant: Instant,
    now: Instant,
    zone: NSTimeZone,
    locale: NSLocale,
): String {
    val calendar = NSCalendar.currentCalendar.apply { timeZone = zone }
    val moment = instant.toNSDate()
    val isToday = calendar.isDate(moment, inSameDayAsDate = now.toNSDate())
    val dateStyle = if (isToday) NSDateFormatterNoStyle else NSDateFormatterShortStyle
    return formatter(locale, zone, dateStyle, NSDateFormatterShortStyle).stringFromDate(moment)
}

/**
 * [formatDate] of a calendar date in [locale].
 *
 * @param date the date
 * @param locale the user's language
 */
internal fun formatDate(date: LocalDate, locale: NSLocale): String =
    formatter(locale, utc(), NSDateFormatterMediumStyle, NSDateFormatterNoStyle)
        .stringFromDate(date.toNSDate())

/**
 * [formatNumericDate] in [locale]: the numeric date of the language with a four-digit year,
 * from the template `yyyyMd`.
 *
 * @param date the date
 * @param locale the user's language
 */
internal fun formatNumericDate(date: LocalDate, locale: NSLocale): String {
    val formatter = NSDateFormatter().apply {
        this.locale = locale
        timeZone = utc()
        dateFormat = NSDateFormatter.dateFormatFromTemplate(NUMERIC_DATE_TEMPLATE, 0u, locale)
            ?: NUMERIC_DATE_TEMPLATE
    }
    return formatter.stringFromDate(date.toNSDate())
}

/**
 * [formatTime] in [zone] and [locale].
 *
 * @param instant the moment
 * @param zone the user's time zone
 * @param locale the user's language
 */
internal fun formatTime(instant: Instant, zone: NSTimeZone, locale: NSLocale): String =
    formatter(locale, zone, NSDateFormatterNoStyle, NSDateFormatterShortStyle)
        .stringFromDate(instant.toNSDate())

/**
 * [formatDate] of a moment in [zone] and [locale].
 *
 * @param instant the moment
 * @param zone the user's time zone
 * @param locale the user's language
 */
internal fun formatDate(instant: Instant, zone: NSTimeZone, locale: NSLocale): String =
    formatter(locale, zone, NSDateFormatterMediumStyle, NSDateFormatterNoStyle)
        .stringFromDate(instant.toNSDate())

private fun formatter(
    locale: NSLocale,
    zone: NSTimeZone,
    dateStyle: NSDateFormatterStyle,
    timeStyle: NSDateFormatterStyle,
): NSDateFormatter = NSDateFormatter().apply {
    this.locale = locale
    timeZone = zone
    this.dateStyle = dateStyle
    this.timeStyle = timeStyle
}

private fun utc(): NSTimeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)

/** The same moment as an `NSDate`, to the millisecond. */
internal fun Instant.toNSDate(): NSDate =
    NSDate.dateWithTimeIntervalSince1970(toEpochMilliseconds() / MILLIS_PER_SECOND)

/** Midnight of the date in UTC; formatted in UTC, it is the same calendar date everywhere. */
private fun LocalDate.toNSDate(): NSDate = atStartOfDayIn(TimeZone.UTC).toNSDate()
