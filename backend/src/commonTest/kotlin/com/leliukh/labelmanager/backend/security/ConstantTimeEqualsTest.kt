package com.leliukh.labelmanager.backend.security

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConstantTimeEqualsTest {

    private val value = byteArrayOf(1, 2, 3, 4)

    @Test
    fun `equal values match`() {
        assertTrue(constantTimeEquals(value, value.copyOf()))
        assertTrue(constantTimeEquals(ByteArray(0), ByteArray(0)))
    }

    @Test
    fun `a difference in any position is found`() {
        value.indices.forEach { index ->
            val changed = value.copyOf().also { it[index] = (it[index] + 1).toByte() }

            assertFalse(constantTimeEquals(value, changed), "byte $index")
        }
    }

    @Test
    fun `values of different lengths never match`() {
        assertFalse(constantTimeEquals(value, value.copyOf(3)))
        assertFalse(constantTimeEquals(value.copyOf(3), value))
        assertFalse(constantTimeEquals(value, value + 0))
        assertFalse(constantTimeEquals(ByteArray(0), byteArrayOf(0)))
    }

    @Test
    fun `bytes that differ only in the sign bit are different`() {
        assertFalse(constantTimeEquals(byteArrayOf(-128), byteArrayOf(0)))
        assertFalse(constantTimeEquals(byteArrayOf(-1), byteArrayOf(127)))
    }
}
