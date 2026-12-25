package com.leliukh.labelmanager.core.text.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosTextCollationTest {

    private val collation = IosTextCollation()

    @Test
    fun `search ignores case and accents`() {
        assertTrue(collation.matches("Théo Marchand", "THEO"))
        assertTrue(collation.matches("Côte d’Ivoire", "cote"))
        assertFalse(collation.matches("Théo Marchand", "Zidane"))
    }

    @Test
    fun `a blank query matches everything`() {
        assertTrue(collation.matches("Théo Marchand", "  "))
    }

    @Test
    fun `accented names sort next to their plain letters`() {
        val sorted = listOf("Fatou", "Émile", "Eli").sortedWith(collation.comparator())

        assertEquals(listOf("Eli", "Émile", "Fatou"), sorted)
    }
}
