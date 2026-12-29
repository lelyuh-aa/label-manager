package com.leliukh.labelmanager.core.formatting.presentation

import kotlinx.datetime.LocalDate
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneForSecondsFromGMT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class IosFormattingTest {

    private val russian = NSLocale(localeIdentifier = "ru_RU")
    private val english = NSLocale(localeIdentifier = "en_US")
    private val utc = NSTimeZone.timeZoneForSecondsFromGMT(0)
    private val date = LocalDate(2006, 6, 9)

    @Test
    fun `a numeric date keeps the order of the language and the full year`() {
        assertEquals("09.06.2006", formatNumericDate(date, russian))
        assertEquals("6/9/2006", formatNumericDate(date, english))
    }

    @Test
    fun `a country is named in the language`() {
        assertEquals("Germany", countryDisplayName("DE", english))
        assertEquals("Германия", countryDisplayName("DE", russian))
    }

    @Test
    fun `a moment of today shows only the time`() {
        val now = Instant.parse("2026-12-28T18:00:00Z")
        val moment = Instant.parse("2026-12-28T14:32:00Z")

        assertEquals("14:32", formatRecentMoment(moment, now, utc, russian))
    }

    @Test
    fun `a moment of another day shows the date as well`() {
        val now = Instant.parse("2026-12-28T18:00:00Z")
        val moment = Instant.parse("2026-12-27T14:32:00Z")

        assertEquals("27.12.2026, 14:32", formatRecentMoment(moment, now, utc, russian))
    }

    @Test
    fun `a time has the short style of the language`() {
        assertEquals("14:32", formatTime(Instant.parse("2026-12-28T14:32:00Z"), utc, russian))
    }

    @Test
    fun `a language is named in itself`() {
        assertEquals("Русский", languageName(russian))
        assertEquals("Deutsch", languageName(NSLocale(localeIdentifier = "de_DE")))
    }

    @Test
    fun `time ago counts whole minutes`() {
        val now = Instant.parse("2026-12-28T18:00:00Z")

        assertEquals("25 min. ago", timeAgo(now - 25.minutes - 30.seconds, now, english))
        assertEquals("25 мин. назад", timeAgo(now - 25.minutes - 30.seconds, now, russian))
    }
}
