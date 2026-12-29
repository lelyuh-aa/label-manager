package com.leliukh.labelmanager.core.formatting.presentation

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Instant
import kotlin.time.toJavaInstant

internal actual fun formatRecentMoment(instant: Instant, now: Instant): String =
    formatRecentMoment(instant, now, ZoneId.systemDefault(), Locale.getDefault())

internal actual fun formatDate(date: LocalDate): String = formatDate(date, Locale.getDefault())

internal actual fun formatNumericDate(date: LocalDate): String = formatNumericDate(date, Locale.getDefault())

internal actual fun formatTime(instant: Instant): String =
    formatTime(instant, ZoneId.systemDefault(), Locale.getDefault())

internal actual fun formatDate(instant: Instant): String =
    formatDate(instant, ZoneId.systemDefault(), Locale.getDefault())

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
    zone: ZoneId,
    locale: Locale,
): String {
    val moment = instant.toJavaInstant().atZone(zone)
    val isToday = moment.toLocalDate() == now.toJavaInstant().atZone(zone).toLocalDate()
    val formatter = if (isToday) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    } else {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
    }
    return formatter.withLocale(locale).format(moment)
}

/**
 * [formatDate] of a calendar date in [locale].
 *
 * @param date the date
 * @param locale the user's language
 */
internal fun formatDate(date: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(locale)
        .format(date.toJavaLocalDate())

/**
 * [formatNumericDate] in [locale]: the short style of the language, with a four-digit year.
 *
 * @param date the date
 * @param locale the user's language
 */
internal fun formatNumericDate(date: LocalDate, locale: Locale): String {
    val shortPattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
        FormatStyle.SHORT,
        null,
        IsoChronology.INSTANCE,
        locale,
    )
    return DateTimeFormatter.ofPattern(shortPattern.replace(Regex("y+"), "yyyy"), locale)
        .format(date.toJavaLocalDate())
}

/**
 * [formatTime] in [zone] and [locale].
 *
 * @param instant the moment
 * @param zone the user's time zone
 * @param locale the user's language
 */
internal fun formatTime(instant: Instant, zone: ZoneId, locale: Locale): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        .withLocale(locale)
        .format(instant.toJavaInstant().atZone(zone))

/**
 * [formatDate] of a moment in [zone] and [locale].
 *
 * @param instant the moment
 * @param zone the user's time zone
 * @param locale the user's language
 */
internal fun formatDate(
    instant: Instant,
    zone: ZoneId,
    locale: Locale,
): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(locale)
    .format(instant.toJavaInstant().atZone(zone))
