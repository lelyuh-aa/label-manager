package com.leliukh.labelmanager.features.artist.presentation.screen.details

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val BUTTON = "Change price"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "en")
class ChangePriceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val now = Instant.parse("2026-10-25T12:00:00Z")

    private var changeableAt by mutableStateOf(now)

    @Test
    fun `is disabled again after the price changed`() {
        showButton()
        composeRule.onNodeWithText(BUTTON).assertIsEnabled()

        changeableAt = now + 10.minutes

        composeRule.onNodeWithText(BUTTON).assertIsNotEnabled()
    }

    @Test
    fun `turns itself on when the price may change again`() {
        changeableAt = now + 10.minutes
        showButton()
        composeRule.onNodeWithText(BUTTON).assertIsNotEnabled()

        composeRule.mainClock.advanceTimeBy(10.minutes.inWholeMilliseconds)

        composeRule.onNodeWithText(BUTTON).assertIsEnabled()
    }

    private fun showButton() {
        composeRule.setContent {
            AppTheme {
                ChangePrice(changeableAt = changeableAt, now = now, isEnabled = true, onClick = {})
            }
        }
    }
}
