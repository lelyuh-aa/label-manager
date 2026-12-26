package com.leliukh.labelmanager.core.formatting.presentation

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyVisualTransformationTest {

    @Test
    fun `digits are shown as money`() {
        assertEquals("$6", shown("6"))
        assertEquals("$612,345", shown("612345"))
        assertEquals("$1,000,000", shown("1000000"))
    }

    @Test
    fun `text that is not a plain number is shown as it is`() {
        assertEquals("", shown(""))
        assertEquals("05", shown("05"))
        assertEquals("12a", shown("12a"))
    }

    @Test
    fun `the cursor follows its digit`() {
        val offsets = MoneyVisualTransformation.filter(AnnotatedString("1234567")).offsetMapping

        assertEquals(
            listOf(1, 2, 4, 5, 6, 8, 9, 10),
            (0..7).map(offsets::originalToTransformed),
        )
        assertEquals(
            listOf(0, 0, 1, 1, 2, 3, 4, 4, 5, 6, 7),
            (0..10).map(offsets::transformedToOriginal),
        )
    }

    private fun shown(text: String): String =
        MoneyVisualTransformation.filter(AnnotatedString(text)).text.text
}
