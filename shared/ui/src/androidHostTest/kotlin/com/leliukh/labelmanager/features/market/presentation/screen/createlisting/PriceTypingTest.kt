package com.leliukh.labelmanager.features.market.presentation.screen.createlisting

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting.CreateListingViewAction
import com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting.CreateListingViewState
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "en")
class PriceTypingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var state by mutableStateOf(CreateListingViewState(isLoading = false, marketValue = 550_000))

    private val field get() = composeRule.onNode(hasSetTextAction())

    @Before
    fun showScreen() {
        composeRule.setContent {
            AppTheme { CreateListingContent(state = state, onAction = ::onAction) }
        }
    }

    @Test
    fun `digits typed one by one stay in order`() {
        type("6123450")

        assertEquals(6_123_450L, state.price)
        field.assertTextContains("$6,123,450")
    }

    @Test
    fun `typing goes on in the middle of the price`() {
        type("612345")
        field.performTextInputSelection(TextRange(2))

        type("78")

        assertEquals(61_782_345L, state.price)
    }

    @Test
    fun `a cleared price can be typed again`() {
        type("5000")
        field.performTextClearance()

        type("1200")

        assertEquals(1_200L, state.price)
    }

    private fun type(digits: String) {
        digits.forEach { field.performTextInput(it.toString()) }
    }

    private fun onAction(action: CreateListingViewAction) {
        if (action is CreateListingViewAction.PriceTyped) {
            state = state.withPrice(action.text.filter(Char::isDigit).toLongOrNull())
        }
    }
}
