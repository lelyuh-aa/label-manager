package com.leliukh.labelmanager.core.formatting.presentation

import androidx.compose.runtime.Composable

/**
 * The name of the language the app shows, in that language and capitalised, e.g. "Deutsch" or
 * "Русский".
 */
@Composable
internal expect fun appLanguageName(): String
