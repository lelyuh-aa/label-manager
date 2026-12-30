package com.leliukh.labelmanager.features.entry.presentation.view.activity

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.leliukh.labelmanager.features.activity.presentation.notification.RequestNotificationPermission
import com.leliukh.labelmanager.features.activity.presentation.notification.toOpenedAlert
import com.leliukh.labelmanager.features.entry.presentation.screen.AppRoot
import com.leliukh.labelmanager.features.entry.presentation.viewmodel.EntryViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * The single activity of the app. It shows the shared [AppRoot] and adds what only Android has.
 *
 * The system splash screen stays up until the stored session has been read; [AppRoot] repeats the
 * splash picture underneath, in case the system removes the splash earlier. The system bar icons
 * follow the theme [AppRoot] applies, and Home asks for the notification permission.
 *
 * A tapped notification about a favorite opens the artist, once: a recreated activity keeps the
 * intent it was started with, which is not a new tap. The activity is `singleTop`, so there is only
 * ever one: without it, the launcher icon would open a second one after a start from a notification.
 */
class MainActivity : ComponentActivity() {

    private val entryViewModel: EntryViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { entryViewModel.viewState.value.isLoading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openAlert(intent)
        setContent {
            AppRoot(
                onThemeApplied = { _, isDark -> styleSystemBars(isDark) },
                entryViewModel = entryViewModel,
                homePlatformContent = { RequestNotificationPermission() },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openAlert(intent)
    }

    private fun openAlert(intent: Intent) {
        intent.toOpenedAlert()?.let(entryViewModel::openAlert)
    }

    /** Transparent system bars whose icons are light on a dark theme and dark on a light one. */
    private fun styleSystemBars(isDark: Boolean) {
        val style = SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
            detectDarkMode = { isDark },
        )
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
