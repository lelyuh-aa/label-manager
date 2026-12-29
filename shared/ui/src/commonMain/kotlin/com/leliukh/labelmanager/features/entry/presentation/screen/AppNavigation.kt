package com.leliukh.labelmanager.features.entry.presentation.screen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.leliukh.labelmanager.core.navigation.presentation.popTransition
import com.leliukh.labelmanager.core.navigation.presentation.predictivePopTransition
import com.leliukh.labelmanager.core.navigation.presentation.pushTransition
import com.leliukh.labelmanager.features.activity.presentation.screen.ActivityScreen
import com.leliukh.labelmanager.features.auth.presentation.navigation.SignInRoute
import com.leliukh.labelmanager.features.auth.presentation.navigation.SignUpRoute
import com.leliukh.labelmanager.features.auth.presentation.navigation.WelcomeRoute
import com.leliukh.labelmanager.features.auth.presentation.screen.signin.SignInScreen
import com.leliukh.labelmanager.features.auth.presentation.screen.signup.SignUpScreen
import com.leliukh.labelmanager.features.auth.presentation.screen.welcome.WelcomeScreen
import com.leliukh.labelmanager.features.favorites.presentation.navigation.FavoritesRoute
import com.leliukh.labelmanager.features.favorites.presentation.screen.FavoritesScreen
import com.leliukh.labelmanager.features.home.presentation.models.HomeTab
import com.leliukh.labelmanager.features.home.presentation.navigation.HomeRoute
import com.leliukh.labelmanager.features.home.presentation.screen.HomeScreen
import com.leliukh.labelmanager.features.home.presentation.viewmodel.HomeViewModel
import com.leliukh.labelmanager.features.market.presentation.navigation.CreateListingRoute
import com.leliukh.labelmanager.features.deal.presentation.navigation.DealDoneRoute
import com.leliukh.labelmanager.features.market.presentation.navigation.SelectArtistRoute
import com.leliukh.labelmanager.features.market.presentation.screen.createlisting.CreateListingScreen
import com.leliukh.labelmanager.features.deal.presentation.screen.dealdone.DealDoneScreen
import com.leliukh.labelmanager.features.market.presentation.screen.market.MarketScreen
import com.leliukh.labelmanager.features.market.presentation.screen.selectartist.SelectArtistScreen
import com.leliukh.labelmanager.features.artist.presentation.navigation.EditArtistRoute
import com.leliukh.labelmanager.features.artist.presentation.navigation.ArtistRoute
import com.leliukh.labelmanager.features.artist.presentation.screen.details.ArtistScreen
import com.leliukh.labelmanager.features.artist.presentation.screen.edit.EditArtistScreen
import com.leliukh.labelmanager.features.profile.presentation.screen.ProfileScreen
import com.leliukh.labelmanager.features.label.presentation.navigation.LabelReadyRoute
import com.leliukh.labelmanager.features.label.presentation.navigation.EditLabelRoute
import com.leliukh.labelmanager.features.label.presentation.screen.labelready.LabelReadyScreen
import com.leliukh.labelmanager.features.label.presentation.screen.editlabel.EditLabelScreen
import com.leliukh.labelmanager.features.label.presentation.screen.roster.RosterScreen
import com.leliukh.labelmanager.features.rating.presentation.navigation.RatingRoute
import com.leliukh.labelmanager.features.rating.presentation.screen.RatingScreen
import org.koin.compose.viewmodel.koinViewModel

/**
 * The app's single navigation graph, built on Navigation 3.
 *
 * The back stack starts at [HomeRoute] for a stored session and at [WelcomeRoute] otherwise.
 * When the session ends while signed in (sign-out, or a refresh token the server rejected),
 * the stack is replaced by [WelcomeRoute] so no signed-in screen stays reachable with back.
 * Sign-in and sign-up replace each other instead of stacking, and a finished auth flow
 * replaces the whole stack, so back from Home leaves the app.
 *
 * An artist from a tapped notification opens on top of whatever is on screen, so nothing the user
 * was filling in is lost and back returns to it.
 *
 * The back stack is saved with [navigationSavedState], which lists every route.
 *
 * @param isSignedIn whether a session exists; read once for the start and observed afterwards
 * @param artistToOpen artist of a tapped notification, or null
 * @param onArtistOpened called once the artist is on screen
 * @param homePlatformContent shown with Home for what only the platform does there, such as asking
 * for the notification permission on Android
 */
@Composable
internal fun AppNavigation(
    isSignedIn: Boolean,
    artistToOpen: String?,
    onArtistOpened: () -> Unit,
    homePlatformContent: @Composable () -> Unit = {},
) {
    val backStack = rememberNavBackStack(
        navigationSavedState,
        if (isSignedIn) HomeRoute else WelcomeRoute,
    )

    LaunchedEffect(isSignedIn) {
        if (!isSignedIn && backStack.any { it is HomeRoute }) backStack.replaceAll(WelcomeRoute)
    }

    LaunchedEffect(artistToOpen) {
        if (artistToOpen != null) {
            backStack.moveToTop(ArtistRoute(artistToOpen))
            onArtistOpened()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = pushTransition(),
        popTransitionSpec = popTransition(),
        predictivePopTransitionSpec = predictivePopTransition(),
        entryProvider = entryProvider {
            entry<WelcomeRoute> {
                WelcomeScreen(
                    onCreateAccount = { backStack.add(SignUpRoute) },
                    onSignIn = { backStack.add(SignInRoute) },
                )
            }

            entry<SignInRoute> {
                SignInScreen(
                    onSignedIn = { backStack.replaceAll(HomeRoute) },
                    onOpenSignUp = { backStack.replaceTop(SignUpRoute) },
                    onClose = { backStack.removeLastOrNull() },
                )
            }

            entry<SignUpRoute> {
                SignUpScreen(
                    onSignedUp = { backStack.replaceAll(LabelReadyRoute) },
                    onOpenSignIn = { backStack.replaceTop(SignInRoute) },
                    onClose = { backStack.removeLastOrNull() },
                )
            }

            entry<LabelReadyRoute> {
                LabelReadyScreen(onContinue = { backStack.replaceAll(HomeRoute) })
            }

            entry<HomeRoute> {
                val homeViewModel: HomeViewModel = koinViewModel()
                val homeState by homeViewModel.viewState.collectAsStateWithLifecycle()

                homePlatformContent()

                HomeScreen(
                    badges = mapOf(HomeTab.Activity to homeState.activityBadge),
                    favoriteRejection = homeState.favoriteRejection,
                    onDismissFavoriteRejection = homeViewModel::dismissFavoriteRejection,
                    tabContent = { tab, bottomPadding ->
                        when (tab) {
                            HomeTab.Roster -> RosterScreen(
                                bottomPadding = bottomPadding,
                                onOpenArtist = { backStack.add(ArtistRoute(it)) },
                                onEditLabel = { backStack.add(EditLabelRoute) },
                                onOpenRating = { backStack.moveToTop(RatingRoute) },
                            )

                            HomeTab.Market -> MarketScreen(
                                bottomPadding = bottomPadding,
                                onOpenArtist = { backStack.add(ArtistRoute(it)) },
                                onDealDone = { deal -> backStack.add(DealDoneRoute(deal)) },
                                onSellArtist = { backStack.add(SelectArtistRoute) },
                                onOpenFavorites = if (isFavoritesTabShown) {
                                    null
                                } else {
                                    { backStack.add(FavoritesRoute) }
                                },
                            )

                            HomeTab.Favorites -> FavoritesScreen(
                                bottomPadding = bottomPadding,
                                onOpenArtist = { backStack.add(ArtistRoute(it)) },
                                onDealDone = { deal -> backStack.add(DealDoneRoute(deal)) },
                                onSellArtist = { backStack.add(SelectArtistRoute) },
                            )

                            HomeTab.Activity -> ActivityScreen(
                                bottomPadding = bottomPadding,
                                onOpenArtist = { backStack.add(ArtistRoute(it)) },
                            )

                            HomeTab.Profile -> ProfileScreen(
                                bottomPadding = bottomPadding,
                                onEditLabel = { backStack.add(EditLabelRoute) },
                            )
                        }
                    },
                )
            }

            entry<FavoritesRoute> {
                FavoritesScreen(
                    bottomPadding = WindowInsets.navigationBars.asPaddingValues(),
                    onOpenArtist = { backStack.add(ArtistRoute(it)) },
                    onDealDone = { deal -> backStack.replaceTop(DealDoneRoute(deal)) },
                    onSellArtist = { backStack.add(SelectArtistRoute) },
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<ArtistRoute> { route ->
                ArtistScreen(
                    artistId = route.artistId,
                    onBack = { backStack.removeLastOrNull() },
                    onEdit = { artistId -> backStack.add(EditArtistRoute(artistId)) },
                    onCreateListing = { artistId -> backStack.add(CreateListingRoute(artistId)) },
                    onChangePrice = { artistId, listingId ->
                        backStack.add(CreateListingRoute(artistId, listingId))
                    },
                    onDealDone = { deal -> backStack.replaceTop(DealDoneRoute(deal)) },
                    onSellArtist = { backStack.add(SelectArtistRoute) },
                )
            }

            entry<EditArtistRoute> { route ->
                EditArtistScreen(
                    artistId = route.artistId,
                    onClose = { backStack.removeLastOrNull() },
                )
            }

            entry<SelectArtistRoute> {
                SelectArtistScreen(
                    onPick = { artistId -> backStack.add(CreateListingRoute(artistId)) },
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<CreateListingRoute> { route ->
                CreateListingScreen(
                    artistId = route.artistId,
                    listingId = route.listingId,
                    onClose = { isSaved ->
                        backStack.removeLastOrNull()
                        if (isSaved && backStack.lastOrNull() == SelectArtistRoute) {
                            backStack.removeLastOrNull()
                        }
                    },
                )
            }

            entry<DealDoneRoute> { route ->
                DealDoneScreen(
                    deal = route.deal,
                    onOpenArtist = { backStack.replaceTop(ArtistRoute(route.deal.artistId)) },
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<EditLabelRoute> {
                EditLabelScreen(onClose = { backStack.removeLastOrNull() })
            }

            entry<RatingRoute> {
                RatingScreen(onBack = { backStack.removeLastOrNull() })
            }
        },
    )
}

private fun NavBackStack<NavKey>.replaceAll(route: NavKey) {
    clear()
    add(route)
}

private fun NavBackStack<NavKey>.replaceTop(route: NavKey) {
    removeLastOrNull()
    add(route)
}

/**
 * Shows a screen on top of the others, and only once: when it was already open further down, it
 * moves up instead.
 *
 * @param route the screen
 */
internal fun MutableList<NavKey>.moveToTop(route: NavKey) {
    if (lastOrNull() == route) return
    remove(route)
    add(route)
}
