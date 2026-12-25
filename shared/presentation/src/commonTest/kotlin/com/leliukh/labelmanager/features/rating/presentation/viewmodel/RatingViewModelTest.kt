package com.leliukh.labelmanager.features.rating.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.presentation.RequestError
import com.leliukh.labelmanager.core.settings.domain.repository.FakeSettingsRepository
import com.leliukh.labelmanager.features.rating.domain.repository.FakeRatingRepository
import com.leliukh.labelmanager.features.rating.domain.repository.testRatings
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RatingViewModelTest {

    private val ratings = FakeRatingRepository()
    private val settings = FakeSettingsRepository()
    private val savedState = SavedStateHandle()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the overall rating is shown first`() = runTest {
        val state = stateOf(viewModel())

        assertFalse(state.isLoading)
        assertEquals(RatingTab.Overall, state.tab)
        assertEquals(testRatings().calculatedAt, state.calculatedAt)
        assertEquals(44L, state.rating?.ownBelow?.value)
    }

    @Test
    fun `switching the rating needs no request and is remembered`() = runTest {
        val viewModel = viewModel()

        viewModel.handleUiAction(RatingViewAction.TabSelected(RatingTab.Activity))

        assertEquals(3L, stateOf(viewModel).rating?.ownBelow?.value)
        assertEquals(1, ratings.loads)
        assertEquals(RatingTab.Activity, stateOf(viewModel()).tab)
    }

    @Test
    fun `hiding the budget masks the own net worth at once`() = runTest {
        val viewModel = viewModel()
        viewModel.handleUiAction(RatingViewAction.TabSelected(RatingTab.NetWorth))
        assertEquals(false, stateOf(viewModel).rating?.ownBelow?.isMasked)

        settings.setBudgetHidden(true)

        assertEquals(true, stateOf(viewModel).rating?.ownBelow?.isMasked)
    }

    @Test
    fun `a failed first load can be retried`() = runTest {
        ratings.ratings = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        assertTrue(stateOf(viewModel).isError)

        ratings.ratings = ApiResult.Success(testRatings())
        viewModel.handleUiAction(RatingViewAction.Retry)
        assertTrue(stateOf(viewModel).isLoading)
        advanceUntilIdle()

        assertFalse(stateOf(viewModel).isError)
        assertNotNull(stateOf(viewModel).rating)
    }

    @Test
    fun `a failed refresh keeps the ratings and a later one clears the message`() = runTest {
        val viewModel = viewModel()

        ratings.ratings = ApiResult.Failure(ApiError.Network)
        viewModel.handleUiAction(RatingViewAction.PullToRefresh)
        val failed = stateOf(viewModel)
        ratings.ratings = ApiResult.Success(testRatings())
        viewModel.handleUiAction(RatingViewAction.PullToRefresh)

        assertNotNull(failed.rating)
        assertFalse(failed.isRefreshing)
        assertEquals(RequestError.Network, failed.refreshError)
        assertNull(stateOf(viewModel).refreshError)
    }

    @Test
    fun `the rules open and close`() = runTest {
        val viewModel = viewModel()

        viewModel.handleUiAction(RatingViewAction.RulesClicked)
        val opened = stateOf(viewModel)
        viewModel.handleUiAction(RatingViewAction.RulesDismissed)

        assertTrue(opened.isRulesShown)
        assertFalse(stateOf(viewModel).isRulesShown)
    }

    @Test
    fun `back closes the screen`() = runTest {
        val viewModel = viewModel()

        viewModel.handleUiAction(RatingViewAction.Back)

        assertEquals(RatingViewEvent.Close, viewModel.uiEventsFlow.first())
    }

    private fun viewModel() = RatingViewModel(ratings, settings, savedState)

    private fun TestScope.stateOf(viewModel: RatingViewModel): RatingViewState {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.viewState.collect {}
        }
        return viewModel.viewState.value
    }
}
