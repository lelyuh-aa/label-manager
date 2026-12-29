package com.leliukh.labelmanager.core.formatting.presentation

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale
import kotlin.time.Instant

class DateTimeFormatTest {

    private val date = LocalDate(2006, 6, 9)

    @Test
    fun `a numeric date keeps the order of the language and the full year`() {
        assertEquals("09.06.2006", formatNumericDate(date, Locale.forLanguageTag("ru-RU")))
        assertEquals("6/9/2006", formatNumericDate(date, Locale.US))
    }

    @Test
    fun `a time has the short style of the language`() {
        val moment = Instant.parse("2026-12-28T14:32:00Z")

        assertEquals("14:32", formatTime(moment, ZoneOffset.UTC, Locale.forLanguageTag("ru-RU")))
    }
}
