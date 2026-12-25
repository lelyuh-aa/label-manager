package com.leliukh.labelmanager.core.math.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

class PercentChangeTest {

    @Test
    fun `the change is rounded half up to whole percent`() {
        assertEquals(30, percentChange(1_000_000, 1_300_000))
        assertEquals(100, percentChange(1_000_000, 2_000_000))
        assertEquals(1, percentChange(1_000, 1_005))
        assertEquals(0, percentChange(1_000, 1_004))
    }

    @Test
    fun `a fall gives the same number as a rise`() {
        assertEquals(7, percentChange(1_450_000, 1_350_000))
    }

    @Test
    fun `a zero start gives zero`() {
        assertEquals(0, percentChange(0, 5))
    }

    @Test
    fun `a tiny change shows at least the minimum but no change stays zero`() {
        assertEquals(1, percentChange(1_000_000, 1_004_000, minPercent = 1))
        assertEquals(0, percentChange(1_000_000, 1_000_000, minPercent = 1))
    }
}
