package com.leliukh.labelmanager.features.auth.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** First screen of a signed-out user: sign in or create an account. */
@Serializable
internal data object WelcomeRoute : NavKey

/** Sign-in form. */
@Serializable
internal data object SignInRoute : NavKey

/** Account creation form. */
@Serializable
internal data object SignUpRoute : NavKey
