package com.leliukh.labelmanager.features.home.presentation.screen

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeBackTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `back on another tab returns to the roster`() {
        showHome()
        rule.onNodeWithText("Market").performClick()
        rule.onNodeWithText("Content of Market").assertIsDisplayed()

        pressBack()

        rule.onNodeWithText("Content of Roster").assertIsDisplayed()
        assertFalse(rule.activity.isFinishing)
    }

    @Test
    fun `back on the roster leaves the screen to the system`() {
        showHome()

        pressBack()

        assertTrue(rule.activity.isFinishing)
    }

    private fun showHome() {
        rule.setContent {
            AppTheme {
                HomeScreen(tabContent = { tab, _ -> Text("Content of ${tab.name}") })
            }
        }
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }
}
