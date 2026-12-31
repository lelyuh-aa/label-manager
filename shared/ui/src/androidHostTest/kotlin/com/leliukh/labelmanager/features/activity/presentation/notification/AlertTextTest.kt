package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AlertTextTest {

    private val defaultLocale = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun `a sale names the buyer and the price in every language`() = runTest {
        val sale = testEvent("e1", ActivityType.ArtistSold)

        assertEquals(
            mapOf(
                "en" to AlertText("Lagos Sound bought Jonas Vermeulen", "$1,600,000 added to your budget"),
                "ru" to AlertText("Lagos Sound купил Jonas Vermeulen", "$1,600,000 поступило в ваш бюджет"),
                "de" to AlertText("Lagos Sound hat Jonas Vermeulen gekauft", "$1,600,000 deinem Budget gutgeschrieben"),
                "es" to AlertText("Lagos Sound compró a Jonas Vermeulen", "$1,600,000 añadidos a tu presupuesto"),
                "fr" to AlertText("Lagos Sound a acheté Jonas Vermeulen", "$1,600,000 ajoutés à votre budget"),
            ),
            languages.associateWith { language -> textIn(language) { alertText(sale) } },
        )
    }

    @Test
    fun `a listed favorite names the label and the price in every language`() = runTest {
        val listed = testEvent("e1", ActivityType.FavoriteListed)

        assertEquals(
            mapOf(
                "en" to "Listed by Lagos Sound · Asking $1,600,000",
                "ru" to "Выставил лейбл Lagos Sound · Цена $1,600,000",
                "de" to "Angeboten von Lagos Sound · Preis $1,600,000",
                "es" to "Oferta de Lagos Sound · Precio $1,600,000",
                "fr" to "Annonce de Lagos Sound · Prix $1,600,000",
            ),
            languages.associateWith { language -> textIn(language) { alertText(listed)?.text } },
        )
    }

    @Test
    fun `exactly the announced events have a text`() = runTest {
        val announced = ActivityType.entries.filter { it.isAboutFavorite } + ActivityType.ArtistSold

        ActivityType.entries.filter { it !in announced }.forEach { assertNull(alertText(testEvent("e1", it)), "$it") }
        announced.forEach { type ->
            val alert = alertText(testEvent("e1", type))
            assertEquals(true, alert?.title?.contains("Jonas Vermeulen"), "$type")
            assertEquals(true, alert?.text?.isNotBlank(), "$type")
        }
    }

    private val languages = listOf("en", "ru", "de", "es", "fr")

    private suspend fun <T> textIn(language: String, text: suspend () -> T): T {
        Locale.setDefault(Locale.forLanguageTag(language))
        return text()
    }
}
