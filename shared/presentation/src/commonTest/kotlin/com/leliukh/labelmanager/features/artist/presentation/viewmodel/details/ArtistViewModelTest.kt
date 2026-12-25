package com.leliukh.labelmanager.features.artist.presentation.viewmodel.details

import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import com.leliukh.labelmanager.features.activity.domain.repository.activityInteractor
import com.leliukh.labelmanager.features.artist.domain.interactor.ArtistInteractor
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.artist.domain.repository.FakeArtistRepository
import com.leliukh.labelmanager.features.artist.domain.repository.testDetails
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.favoritesInteractor
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import com.leliukh.labelmanager.features.label.domain.repository.testArtistListing
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.market.domain.repository.FakeMarketRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class ArtistViewModelTest {

    private val sessions = FakeSessionRepository(testSession())
    private val artists = FakeArtistRepository()
    private val labels = FakeLabelRepository()
    private val favorites = FakeFavoritesRepository()
    private val favoritesInteractor = favoritesInteractor(sessions, favorites)
    private val viewModel = ArtistViewModel(
        artistId = "artist-1",
        artistInteractor = ArtistInteractor(sessions, artists, labels),
        marketInteractor = MarketInteractor(
            sessions,
            FakeMarketRepository(),
            labels,
            activityInteractor(labels),
        ),
        labelInteractor = LabelInteractor(sessions, labels),
        favoritesInteractor = favoritesInteractor,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the profile loads when the screen is shown`() {
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)

        val profile = viewModel.viewState.value.profile
        assertEquals("Marchand", profile?.lastName)
        assertTrue(profile?.isMine == true)
    }

    @Test
    fun `a failed reload keeps the shown profile`() {
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)
        artists.details = ApiResult.Failure(ApiError.Network)

        viewModel.handleUiAction(ArtistViewAction.ScreenShown)

        assertFalse(viewModel.viewState.value.isError)
        assertEquals("Marchand", viewModel.viewState.value.profile?.lastName)
    }

    @Test
    fun `a failed first load shows the error and can be retried`() {
        artists.details = ApiResult.Failure(ApiError.Network)
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)
        assertTrue(viewModel.viewState.value.isError)

        artists.details = ApiResult.Success(testDetails())
        viewModel.handleUiAction(ArtistViewAction.Retry)

        assertFalse(viewModel.viewState.value.isError)
        assertEquals(2, artists.loads)
    }

    @Test
    fun `another label's artist can be starred and the star follows the device`() {
        val lagos = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG")
        artists.details = ApiResult.Success(testDetails().copy(label = lagos))
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)
        assertFalse(viewModel.viewState.value.profile?.isFavorite == true)

        viewModel.handleUiAction(ArtistViewAction.FavoriteToggled(isFavorite = true))

        assertTrue(viewModel.viewState.value.profile?.isFavorite == true)
        assertEquals("set ${testDetails().artist.id} true", favorites.calls.first())
    }

    @Test
    fun `the user's own artist is never starred`() {
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)

        viewModel.handleUiAction(ArtistViewAction.FavoriteToggled(isFavorite = true))

        assertFalse(viewModel.viewState.value.profile?.isFavorite == true)
        assertTrue(favorites.calls.isEmpty())
    }

    @Test
    fun `buy opens the sheet with the listed artist`() {
        artists.details = ApiResult.Success(listedByGaronne())
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)

        viewModel.handleUiAction(ArtistViewAction.BuyClicked)

        val offer = viewModel.viewState.value.buyOffer
        assertEquals("listing-1", offer?.listingId)
        assertEquals("Garonne Records", offer?.sellerName)
        assertEquals(900_000L, offer?.askingPrice)
    }

    @Test
    fun `change price opens the price screen for the open listing`() = runTest {
        artists.details = ApiResult.Success(listedByGaronne())
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)

        viewModel.handleUiAction(ArtistViewAction.ChangePriceClicked)

        assertEquals(
            ArtistViewEvent.OpenChangePrice(artistId = "artist-1", listingId = "listing-1"),
            viewModel.uiEventsFlow.first(),
        )
    }

    @Test
    fun `the profile knows when the price may change again`() {
        artists.details = ApiResult.Success(listedByGaronne())

        viewModel.handleUiAction(ArtistViewAction.ScreenShown)

        assertEquals(
            Instant.parse("2026-10-25T11:48:00Z"),
            viewModel.viewState.value.profile?.listing?.priceChangeableAt,
        )
    }

    @Test
    fun `an artist sold to someone else reloads the profile`() {
        artists.details = ApiResult.Success(listedByGaronne())
        viewModel.handleUiAction(ArtistViewAction.ScreenShown)
        viewModel.handleUiAction(ArtistViewAction.BuyClicked)

        viewModel.handleUiAction(ArtistViewAction.ListingChanged)

        assertEquals(2, artists.loads)
    }

    private fun listedByGaronne() = testDetails().copy(
        artist = testArtist(
            listing = testArtistListing("listing-1", 900_000, Instant.parse("2026-10-25T11:48:00Z")),
        ),
        label = LabelSummary(id = "label-2", name = "Garonne Records", countryCode = "FR"),
    )
}
