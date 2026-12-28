package com.leliukh.labelmanager.features.entry.presentation.screen

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import com.leliukh.labelmanager.features.artist.presentation.navigation.ArtistRoute
import com.leliukh.labelmanager.features.artist.presentation.navigation.EditArtistRoute
import com.leliukh.labelmanager.features.auth.presentation.navigation.SignInRoute
import com.leliukh.labelmanager.features.auth.presentation.navigation.SignUpRoute
import com.leliukh.labelmanager.features.auth.presentation.navigation.WelcomeRoute
import com.leliukh.labelmanager.features.deal.presentation.navigation.DealDoneRoute
import com.leliukh.labelmanager.features.favorites.presentation.navigation.FavoritesRoute
import com.leliukh.labelmanager.features.home.presentation.navigation.HomeRoute
import com.leliukh.labelmanager.features.label.presentation.navigation.EditLabelRoute
import com.leliukh.labelmanager.features.label.presentation.navigation.LabelReadyRoute
import com.leliukh.labelmanager.features.market.presentation.navigation.CreateListingRoute
import com.leliukh.labelmanager.features.market.presentation.navigation.SelectArtistRoute
import com.leliukh.labelmanager.features.rating.presentation.navigation.RatingRoute
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

/**
 * How the back stack of [AppNavigation] is saved: every route of the app, registered for
 * serialization.
 *
 * Only Android can save a back stack without this list, and [AppNavigation] uses it on Android
 * too, so **a route missing here crashes the app the first time the back stack is saved**, e.g. on
 * rotation or in the background. `NavigationSavedStateTest` finds every route and checks that it is
 * listed.
 */
internal val navigationSavedState = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(WelcomeRoute::class)
            subclass(SignInRoute::class)
            subclass(SignUpRoute::class)
            subclass(LabelReadyRoute::class)
            subclass(HomeRoute::class)
            subclass(FavoritesRoute::class)
            subclass(ArtistRoute::class)
            subclass(EditArtistRoute::class)
            subclass(SelectArtistRoute::class)
            subclass(CreateListingRoute::class)
            subclass(DealDoneRoute::class)
            subclass(EditLabelRoute::class)
            subclass(RatingRoute::class)
        }
    }
}
