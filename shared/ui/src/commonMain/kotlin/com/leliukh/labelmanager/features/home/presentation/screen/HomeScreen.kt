package com.leliukh.labelmanager.features.home.presentation.screen

import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.Banner
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.BannerTone
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionReason
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionVO
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.common_coming_soon_message
import com.leliukh.labelmanager.shared.ui.resources.common_coming_soon_title
import com.leliukh.labelmanager.shared.ui.resources.common_ok
import com.leliukh.labelmanager.shared.ui.resources.favorites_rejected_title
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.EmptyState
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.BottomFade
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.FloatingNavigationBar
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.LargeTitle
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.NavigationBarTab
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.navigationLabelsFit
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.features.favorites.presentation.screen.components.messageRes
import com.leliukh.labelmanager.features.home.presentation.models.HomeTab
import com.leliukh.labelmanager.features.home.presentation.models.HomeTabScope

private const val TAB_FADE_MS = 180

/**
 * The signed-in home: the selected tab's content under a floating navigation bar.
 *
 * Each tab keeps its saveable state (e.g. scroll genre) while another tab is shown. Back
 * on any tab but Roster returns to Roster before leaving the app.
 *
 * The Favorites tab is shown only while all five labels fit at the normal size, which covers
 * screen width, font scale and language at once. Otherwise the bar has four tabs and Market
 * links to the Favorites screen. When the tab goes away while it is selected (rotation, a font
 * or language change), Market is selected instead.
 *
 * @param tabContent draws a tab; receives the bottom padding its scrolling content needs to
 * clear the navigation bar, and in its scope whether the Favorites tab is shown
 * @param initialTab tab shown first
 * @param badges unread counts per tab
 * @param favoriteRejection a refused favorite change to explain above the navigation bar
 * @param onDismissFavoriteRejection called when the user closes that explanation
 */
@Composable
internal fun HomeScreen(
    tabContent: @Composable HomeTabScope.(tab: HomeTab, bottomPadding: PaddingValues) -> Unit,
    initialTab: HomeTab = HomeTab.Roster,
    badges: Map<HomeTab, Int> = emptyMap(),
    favoriteRejection: FavoriteRejectionVO? = null,
    onDismissFavoriteRejection: () -> Unit = {},
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    val stateHolder = rememberSaveableStateHolder()
    val dimens = AppThemeWrapper.dimens
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentBottomPadding = PaddingValues(
        bottom = navigationBar +
            dimens.navigationBarBottomInset +
            dimens.navigationBarHeight +
            dimens.space4,
    )
    val labels = HomeTab.entries.associateWith { stringResource(it.labelRes) }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = selectedTab != HomeTab.Roster,
        onBackCompleted = { selectedTab = HomeTab.Roster },
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppThemeWrapper.colors.background),
    ) {
        val isFavoritesTabShown = navigationLabelsFit(
            labels = labels.values.toList(),
            barWidth = maxWidth - dimens.space4 * 2,
        )
        val shownTabs = HomeTab.entries.filter { isFavoritesTabShown || it != HomeTab.Favorites }
        val shownTab = if (selectedTab in shownTabs) selectedTab else HomeTab.Market
        val scope = remember(isFavoritesTabShown) { HomeTabScopeImpl(isFavoritesTabShown) }

        LaunchedEffect(shownTab) { selectedTab = shownTab }

        AnimatedContent(
            targetState = shownTab,
            transitionSpec = {
                fadeIn(tween(TAB_FADE_MS)) togetherWith fadeOut(tween(TAB_FADE_MS))
            },
            label = "homeTab",
        ) { tab ->
            stateHolder.SaveableStateProvider(tab.name) {
                scope.tabContent(tab, contentBottomPadding)
            }
        }

        BottomFade(modifier = Modifier.align(Alignment.BottomCenter))

        favoriteRejection?.let { rejection ->
            Banner(
                title = stringResource(Res.string.favorites_rejected_title),
                message = stringResource(rejection.reason.messageRes, rejection.artistName),
                tone = BannerTone.Warning,
                actionLabel = stringResource(Res.string.common_ok),
                onAction = onDismissFavoriteRejection,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(contentBottomPadding)
                    .padding(horizontal = dimens.space4),
            )
        }

        FloatingNavigationBar(
            items = shownTabs.map { tab ->
                NavigationBarTab(
                    label = labels.getValue(tab),
                    icon = tab.icon,
                    badgeCount = badges[tab],
                )
            },
            selectedIndex = shownTabs.indexOf(shownTab),
            onSelect = { index -> selectedTab = shownTabs[index] },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = dimens.space4)
                .padding(bottom = dimens.navigationBarBottomInset),
        )
    }
}

private class HomeTabScopeImpl(override val isFavoritesTabShown: Boolean) : HomeTabScope

/**
 * Stand-in for a tab whose screen is not built yet.
 *
 * @param tab the tab
 */
@Composable
private fun TabPlaceholder(tab: HomeTab) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp),
    ) {
        LargeTitle(
            text = stringResource(tab.labelRes),
            modifier = Modifier.padding(horizontal = AppThemeWrapper.dimens.screenTitleInset),
        )

        EmptyState(
            icon = tab.icon,
            title = stringResource(Res.string.common_coming_soon_title),
            message = stringResource(Res.string.common_coming_soon_message),
            modifier = Modifier.padding(top = 120.dp),
        )
    }
}

@Preview(name = "Home", widthDp = 412, heightDp = 917)
@Composable
private fun HomeScreenPreview() {
    AppTheme(darkTheme = false) {
        HomeScreen(
            tabContent = { tab, _ -> TabPlaceholder(tab) },
            badges = mapOf(HomeTab.Activity to 2),
        )
    }
}

@Preview(name = "Home, dark, Market", widthDp = 412, heightDp = 917)
@Composable
private fun HomeScreenDarkPreview() {
    AppTheme(darkTheme = true) {
        HomeScreen(
            tabContent = { tab, _ -> TabPlaceholder(tab) },
            initialTab = HomeTab.Market,
            badges = mapOf(HomeTab.Activity to 2),
        )
    }
}

@Preview(name = "Home, favorite refused", widthDp = 412, heightDp = 917)
@Composable
private fun HomeScreenFavoriteRefusedPreview() {
    AppTheme(darkTheme = false) {
        HomeScreen(
            tabContent = { tab, _ -> TabPlaceholder(tab) },
            initialTab = HomeTab.Market,
            favoriteRejection = FavoriteRejectionVO(
                reason = FavoriteRejectionReason.OwnArtist,
                artistName = "Chidi Okafor",
            ),
        )
    }
}

@Preview(name = "Home, Russian, 360dp: four tabs", widthDp = 360, heightDp = 800, locale = "ru")
@Composable
private fun HomeScreenNarrowPreview() {
    AppTheme(darkTheme = false) {
        HomeScreen(tabContent = { tab, _ -> TabPlaceholder(tab) })
    }
}

@Preview(name = "Home, French, largest font", widthDp = 360, heightDp = 800, locale = "fr", fontScale = 2f)
@Composable
private fun HomeScreenLargeFontPreview() {
    AppTheme(darkTheme = false) {
        HomeScreen(tabContent = { tab, _ -> TabPlaceholder(tab) })
    }
}
