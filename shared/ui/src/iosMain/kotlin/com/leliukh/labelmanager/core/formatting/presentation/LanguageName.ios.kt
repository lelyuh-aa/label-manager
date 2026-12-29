package com.leliukh.labelmanager.core.formatting.presentation

import androidx.compose.runtime.Composable
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleLanguageCode
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

@Composable
internal actual fun appLanguageName(): String = languageName(NSLocale.currentLocale)

/**
 * The name of [locale]'s language in that language, capitalised.
 *
 * @param locale the language
 */
internal fun languageName(locale: NSLocale): String {
    val code = locale.languageCode
    val name = locale.displayNameForKey(NSLocaleLanguageCode, value = code) ?: code
    return name.replaceFirstChar { it.titlecase() }
}
