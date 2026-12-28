package com.leliukh.labelmanager.features.home.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The signed-in home: Roster, Market, Favorites (while it fits), Activity and Profile tabs
 * behind the floating navigation bar.
 */
@Serializable
internal data object HomeRoute : NavKey
