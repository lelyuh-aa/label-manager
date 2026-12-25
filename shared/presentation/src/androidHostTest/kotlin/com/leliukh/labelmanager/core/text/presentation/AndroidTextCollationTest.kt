package com.leliukh.labelmanager.core.text.presentation

import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AndroidTextCollationTest {

    private val collation = AndroidTextCollation()
    private val systemLocale = Locale.getDefault()

    @Before
    fun setUp() {
        Locale.setDefault(Locale.FRANCE)
    }

    @After
    fun tearDown() {
        Locale.setDefault(systemLocale)
    }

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
    fun `names are sorted as the language sorts them`() {
        val sorted = listOf("Fatou", "Émile", "Eli", "zoé").sortedWith(collation.comparator())

        assertEquals(listOf("Eli", "Émile", "Fatou", "zoé"), sorted)
    }
}
