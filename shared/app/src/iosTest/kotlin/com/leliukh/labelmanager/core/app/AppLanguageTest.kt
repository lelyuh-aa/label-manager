package com.leliukh.labelmanager.core.app

import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppLanguageTest {

    private val defaults = NSUserDefaults.standardUserDefaults
    private val arguments = defaults.volatileDomainForName(NSArgumentDomain)

    @AfterTest
    fun restoreArguments() {
        defaults.removeVolatileDomainForName(NSArgumentDomain)
        defaults.setVolatileDomain(arguments, forName = NSArgumentDomain)
    }

    @Test
    fun `the first supported language comes before one the app does not have`() {
        assertEquals(
            listOf("de", "it-DE", "de-DE"),
            languagesWithChosenFirst(preferred = listOf("it-DE", "de-DE"), chosen = "de"),
        )
    }

    @Test
    fun `English comes first when the app has none of the languages`() {
        assertEquals(listOf("en", "it-IT"), languagesWithChosenFirst(preferred = listOf("it-IT"), chosen = "en"))
    }

    @Test
    fun `nothing changes when the first language is the chosen one in any region`() {
        assertNull(languagesWithChosenFirst(preferred = listOf("de-AT", "en-AT"), chosen = "de"))
        assertNull(languagesWithChosenFirst(preferred = listOf("en"), chosen = "en"))
    }

    @Test
    fun `nothing changes when iOS chose nothing`() {
        assertNull(languagesWithChosenFirst(preferred = listOf("it-IT"), chosen = null))
    }

    /** Compose resources take the language from this list, so this is what the fix depends on. */
    @Test
    fun `iOS reports the languages set in memory`() {
        overrideLanguages(listOf("fr", "it-IT"))

        assertEquals("fr", NSLocale.preferredLanguages.first())
    }

    @Test
    fun `nothing is stored so the user's languages are back without the override`() {
        val languages = NSLocale.preferredLanguages

        overrideLanguages(listOf("fr", "it-IT"))
        restoreArguments()

        assertEquals(languages, NSLocale.preferredLanguages)
    }
}
