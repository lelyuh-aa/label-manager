package com.leliukh.labelmanager.core.formatting.presentation

import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A moment as the user reads it in a "data from …" notice: only the time for today, e.g.
 * "14:32", and the date with the time otherwise. In the user's time zone and language.
 *
 * @param instant the moment
 * @param now the current moment
 */
internal expect fun formatRecentMoment(instant: Instant, now: Instant = Clock.System.now()): String

/**
 * A calendar date in the user's medium style, e.g. "Oct 18, 2026" or "18 окт. 2026 г.".
 *
 * @param date the date
 */
internal expect fun formatDate(date: LocalDate): String

/**
 * A calendar date in digits with the full year, e.g. "09.06.2006" or "6/9/2006": the user's
 * short style, which keeps the order and separators of their language, with a four-digit year.
 *
 * @param date the date
 */
internal expect fun formatNumericDate(date: LocalDate): String

/**
 * The time of a moment in the user's time zone and short style, e.g. "14:32" or "2:32 PM".
 *
 * @param instant the moment
 */
internal expect fun formatTime(instant: Instant): String

/**
 * The date of a moment in the user's time zone, in the medium style.
 *
 * @param instant the moment
 */
internal expect fun formatDate(instant: Instant): String
