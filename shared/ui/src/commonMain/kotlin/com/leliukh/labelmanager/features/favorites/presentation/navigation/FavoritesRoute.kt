package com.leliukh.labelmanager.features.favorites.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The Favorites screen on its own, opened from Market when the Favorites tab does not fit. */
@Serializable
internal data object FavoritesRoute : NavKey
