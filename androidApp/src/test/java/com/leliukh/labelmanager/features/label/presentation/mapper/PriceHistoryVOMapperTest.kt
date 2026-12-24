package com.leliukh.labelmanager.features.label.presentation.mapper

import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class PriceHistoryVOMapperTest {

    private val changes = PriceChanges(
        initialPrice = 1_450_000,
        count = 2,
        lastChangedAt = Instant.parse("2026-10-25T12:30:00Z"),
        changeableAt = Instant.parse("2026-10-25T12:40:00Z"),
    )

    @Test
    fun `a price never changed has no history`() {
        assertNull(changes.copy(count = 0, lastChangedAt = null).toVO(1_450_000))
    }

    @Test
    fun `a lower price shows the drop from the initial price and the change count`() {
        val history = changes.toVO(1_350_000)!!

        assertEquals(1_450_000L, history.initialPrice)
        assertEquals("7%", history.percent)
        assertFalse(history.isIncrease)
        assertEquals(2, history.changeCount)
    }

    @Test
    fun `a higher price shows the rise`() {
        val history = changes.copy(count = 1).toVO(1_595_000)!!

        assertEquals("10%", history.percent)
        assertTrue(history.isIncrease)
    }

    @Test
    fun `a price back at the initial one shows only the change count`() {
        val history = changes.toVO(1_450_000)!!

        assertNull(history.percent)
        assertEquals(2, history.changeCount)
    }

    @Test
    fun `a change under one percent shows as one percent`() {
        assertEquals("1%", changes.toVO(1_451_000)!!.percent)
    }
}
