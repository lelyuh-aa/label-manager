package com.leliukh.labelmanager.features.entry.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import com.leliukh.labelmanager.features.entry.presentation.viewmodel.EntryViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * The whole app on screen, the same on every platform: the theme the user chose on the Profile
 * tab, [StartupPlaceholder] while the stored session is read, then [AppNavigation].
 *
 * The screens are drawn edge to edge. Each screen keeps itself clear of the top and bottom insets;
 * this root keeps all of them clear of the horizontal ones, where the navigation bar and a display
 * cutout sit in landscape.
 *
 * What lies outside the app's window, such as the colour of the status bar icons, is the
 * platform's: [onThemeApplied] tells it the theme whenever the theme changes, starting with the
 * first frame.
 *
 * @param onThemeApplied called with the chosen [ThemeMode] and whether it resolved to dark, for
 *   the system bars; [ThemeMode.System] follows the system's dark mode
 * @param entryViewModel where the app starts and which artist a tapped notification opens; the
 *   platform passes its own instance when it needs it outside the UI, like Android's splash screen
 * @param homePlatformContent shown with Home for what only the platform does there, such as asking
 *   for the notification permission on Android
 */
@Composable
public fun AppRoot(
    onThemeApplied: (themeMode: ThemeMode, isDark: Boolean) -> Unit,
    entryViewModel: EntryViewModel = koinViewModel(),
    homePlatformContent: @Composable () -> Unit = {},
) {
    val state by entryViewModel.viewState.collectAsStateWithLifecycle()
    val isDark = when (state.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()

        ThemeMode.Light -> false

        ThemeMode.Dark -> true
    }

    DisposableEffect(state.themeMode, isDark) {
        onThemeApplied(state.themeMode, isDark)
        onDispose {}
    }

    AppTheme(darkTheme = isDark) {
        if (state.isLoading) {
            StartupPlaceholder()
        } else {
            Box(
                modifier = Modifier
                    .background(AppThemeWrapper.colors.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                AppNavigation(
                    isSignedIn = state.isSignedIn,
                    artistToOpen = state.artistToOpen,
                    onArtistOpened = entryViewModel::onArtistOpened,
                    homePlatformContent = homePlatformContent,
                )
            }
        }
    }
}
