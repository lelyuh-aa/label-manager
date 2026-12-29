package com.leliukh.labelmanager.core.formatting.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyFormatTest {

    @Test
    fun `full format groups thousands with commas`() {
        assertEquals("$3,482,150", formatMoney(3_482_150))
        assertEquals("$0", formatMoney(0))
        assertEquals("-$1,450,000", formatMoney(-1_450_000))
    }

    @Test
    fun `compact format keeps up to two decimals and drops trailing zeros`() {
        assertEquals("$940K", formatMoneyCompact(940_000))
        assertEquals("$1M", formatMoneyCompact(1_000_000))
        assertEquals("$1.45M", formatMoneyCompact(1_450_000))
        assertEquals("$23.64M", formatMoneyCompact(23_640_000))
        assertEquals("$1.2B", formatMoneyCompact(1_200_000_000))
        assertEquals("$999", formatMoneyCompact(999))
    }

    @Test
    fun `compact format rounds half up and carries into the whole number`() {
        assertEquals("$1.01M", formatMoneyCompact(1_005_000))
        assertEquals("$1.1M", formatMoneyCompact(1_099_999))
        assertEquals("$1000K", formatMoneyCompact(999_995))
        assertEquals("-$2.5K", formatMoneyCompact(-2_500))
    }

    @Test
    fun `percent change is rounded to a whole percent`() {
        assertEquals("30%", formatPercentChange(1_000_000, 1_300_000))
        assertEquals("100%", formatPercentChange(1_000_000, 2_000_000))
        assertEquals("0%", formatPercentChange(0, 5))
    }

    @Test
    fun `a minimum percent lifts a tiny change but not an equal amount`() {
        assertEquals("1%", formatPercentChange(1_000_000, 1_004_000, minPercent = 1))
        assertEquals("0%", formatPercentChange(1_000_000, 1_004_000))
        assertEquals("0%", formatPercentChange(1_000_000, 1_000_000, minPercent = 1))
        assertEquals("7%", formatPercentChange(1_450_000, 1_350_000, minPercent = 1))
    }

    @Test
    fun `flag emoji is built from regional indicators`() {
        assertEquals("🇩🇪", countryFlagEmoji("de"))
        assertEquals("", countryFlagEmoji("DEU"))
    }
}
