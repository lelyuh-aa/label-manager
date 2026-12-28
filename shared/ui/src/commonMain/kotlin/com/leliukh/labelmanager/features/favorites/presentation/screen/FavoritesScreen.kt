package com.leliukh.labelmanager.features.favorites.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.favorites_empty_message
import com.leliukh.labelmanager.shared.ui.resources.favorites_empty_title
import com.leliukh.labelmanager.shared.ui.resources.favorites_off_market
import com.leliukh.labelmanager.shared.ui.resources.favorites_on_market
import com.leliukh.labelmanager.shared.ui.resources.home_tab_favorites
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.EmptyState
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.SkeletonArtistRow
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupPosition
import com.leliukh.labelmanager.core.design_system.presentation.components.list.SectionHeader
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.AppTopBar
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.LargeTitle
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.ui_utils.presentation.CollectEvents
import com.leliukh.labelmanager.features.deal.presentation.models.DealDoneVO
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteArtistVO
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteItemVO
import com.leliukh.labelmanager.features.favorites.presentation.screen.components.FavoriteArtistRow
import com.leliukh.labelmanager.features.favorites.presentation.viewmodel.FavoritesViewAction
import com.leliukh.labelmanager.features.favorites.presentation.viewmodel.FavoritesViewEvent
import com.leliukh.labelmanager.features.favorites.presentation.viewmodel.FavoritesViewModel
import com.leliukh.labelmanager.features.favorites.presentation.viewmodel.FavoritesViewState
import com.leliukh.labelmanager.features.home.presentation.models.HomeTab
import com.leliukh.labelmanager.features.home.presentation.screen.HomeScreen
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.market.presentation.models.MarketListingVO
import com.leliukh.labelmanager.features.deal.presentation.screen.buy.BuySheet
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO
import com.leliukh.labelmanager.features.market.presentation.screen.components.MarketListingRow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel

private const val SKELETON_ROWS = 4

/**
 * The user's favorites: artists for sale with price and Buy, then the others with their value,
 * each section most recently added first. Shown as a tab, or on its own with a back button when
 * the tab does not fit.
 *
 * @param bottomPadding space the list leaves under its last item
 * @param onOpenArtist called with the id of a tapped artist
 * @param onDealDone called after a purchase with what the deal-done moment shows
 * @param onSellArtist opens the sell flow
 * @param onBack closes the screen when it is shown on its own; null on the tab
 * @param viewModel state holder of the screen
 */
@Composable
internal fun FavoritesScreen(
    bottomPadding: PaddingValues,
    onOpenArtist: (artistId: String) -> Unit,
    onDealDone: (DealDoneVO) -> Unit,
    onSellArtist: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val items = viewModel.items.collectAsLazyPagingItems()

    CollectEvents(viewModel.uiEventsFlow) { event ->
        when (event) {
            is FavoritesViewEvent.OpenArtist -> onOpenArtist(event.artistId)

            is FavoritesViewEvent.OpenDealDone -> onDealDone(event.deal)

            FavoritesViewEvent.OpenSellArtist -> onSellArtist()
        }
    }

    LaunchedEffect(Unit) { viewModel.handleUiAction(FavoritesViewAction.Shown) }

    FavoritesContent(
        state = state,
        items = items,
        onAction = viewModel::handleUiAction,
        bottomPadding = bottomPadding,
        onBack = onBack,
    )

    state.buyOffer?.let { offer ->
        BuySheet(
            offer = offer,
            onDealDone = { viewModel.handleUiAction(FavoritesViewAction.DealDone(it)) },
            onListingChanged = { viewModel.handleUiAction(FavoritesViewAction.ListingChanged) },
            onSell = { viewModel.handleUiAction(FavoritesViewAction.SellClicked) },
            onDismiss = { viewModel.handleUiAction(FavoritesViewAction.DismissBuy) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoritesContent(
    state: FavoritesViewState,
    items: LazyPagingItems<FavoriteItemVO>,
    onAction: (FavoritesViewAction) -> Unit,
    bottomPadding: PaddingValues,
    onBack: (() -> Unit)?,
    now: Instant = Clock.System.now(),
) {
    val pullState = rememberPullToRefreshState()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppThemeWrapper.colors.background),
    ) {
        if (onBack != null) {
            AppTopBar(onBack = onBack, modifier = Modifier.statusBarsPadding())
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(FavoritesViewAction.Refresh) },
            state = pullState,
            modifier = Modifier.weight(1f),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = state.isRefreshing,
                    containerColor = AppThemeWrapper.colors.surface,
                    color = AppThemeWrapper.colors.accent,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .then(if (onBack == null) Modifier.statusBarsPadding() else Modifier),
                )
            },
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = if (onBack == null) statusBar + 12.dp else 4.dp,
                    bottom = bottomPadding.calculateBottomPadding(),
                ),
            ) {
                item(key = "header") {
                    LargeTitle(
                        text = stringResource(Res.string.home_tab_favorites),
                        modifier = Modifier.padding(
                            horizontal = AppThemeWrapper.dimens.screenTitleInset,
                        ),
                    )
                }

                val refresh = items.loadState.refresh
                when {
                    items.itemCount == 0 && refresh is LoadState.Loading ->
                        items(SKELETON_ROWS) { index ->
                            SkeletonArtistRow(
                                position = GroupPosition.of(index, SKELETON_ROWS),
                                modifier = Modifier.padding(top = if (index == 0) 16.dp else 0.dp),
                            )
                        }

                    items.itemCount == 0 -> item(key = "empty") {
                        EmptyState(
                            icon = AppIcons.Star,
                            title = stringResource(Res.string.favorites_empty_title),
                            message = stringResource(Res.string.favorites_empty_message),
                            modifier = Modifier.padding(top = 72.dp),
                        )
                    }

                    else -> items(count = items.itemCount, key = items.itemKey { it.key }) { index ->
                        when (val item = items[index]) {
                            is FavoriteItemVO.Section -> SectionHeader(
                                title = stringResource(
                                    if (item.isOnMarket) {
                                        Res.string.favorites_on_market
                                    } else {
                                        Res.string.favorites_off_market
                                    },
                                ),
                                modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
                            )

                            is FavoriteItemVO.OnMarket -> MarketListingRow(
                                listing = item.listing,
                                position = groupPosition(items, index),
                                now = now,
                                onClick = {
                                    onAction(FavoritesViewAction.ArtistClicked(item.key))
                                },
                                onBuy = { onAction(FavoritesViewAction.BuyClicked(item.listing)) },
                                onFavoriteToggle = {
                                    onAction(FavoritesViewAction.FavoriteRemoved(item.key))
                                },
                                modifier = Modifier.animateItem(),
                            )

                            is FavoriteItemVO.OffMarket -> FavoriteArtistRow(
                                artist = item.artist,
                                position = groupPosition(items, index),
                                onClick = {
                                    onAction(FavoritesViewAction.ArtistClicked(item.key))
                                },
                                onFavoriteToggle = {
                                    onAction(FavoritesViewAction.FavoriteRemoved(item.key))
                                },
                                modifier = Modifier.animateItem(),
                            )

                            null -> Unit
                        }
                    }
                }
            }
        }
    }
}

private fun groupPosition(items: LazyPagingItems<FavoriteItemVO>, index: Int): GroupPosition {
    val isFirst = index == 0 || items.peek(index - 1) is FavoriteItemVO.Section
    val isLast = index == items.itemCount - 1 || items.peek(index + 1) is FavoriteItemVO.Section
    return when {
        isFirst && isLast -> GroupPosition.Single

        isFirst -> GroupPosition.First

        isLast -> GroupPosition.Last

        else -> GroupPosition.Middle
    }
}

@Preview(name = "Favorites", widthDp = 412, heightDp = 917)
@Composable
private fun FavoritesPreview() {
    FavoritesPreviewSurface(items = previewItems, darkTheme = false)
}

@Preview(name = "Favorites, dark", widthDp = 412, heightDp = 917)
@Composable
private fun FavoritesDarkPreview() {
    FavoritesPreviewSurface(items = previewItems, darkTheme = true)
}

@Preview(name = "Favorites, empty", widthDp = 412, heightDp = 917)
@Composable
private fun FavoritesEmptyPreview() {
    FavoritesPreviewSurface(items = emptyList(), darkTheme = false)
}

@Preview(name = "Favorites, opened from Market", widthDp = 360, heightDp = 800)
@Composable
private fun FavoritesStandalonePreview() {
    val items = previewPagingItems(previewItems)
    AppTheme(darkTheme = false) {
        FavoritesContent(
            state = FavoritesViewState(),
            items = items,
            onAction = {},
            bottomPadding = WindowInsets.navigationBars.asPaddingValues(),
            onBack = {},
            now = previewNow,
        )
    }
}

@Composable
private fun FavoritesPreviewSurface(items: List<FavoriteItemVO>, darkTheme: Boolean) {
    val pagingItems = previewPagingItems(items)
    AppTheme(darkTheme = darkTheme) {
        HomeScreen(
            initialTab = HomeTab.Favorites,
            tabContent = { _, bottomPadding ->
                FavoritesContent(
                    state = FavoritesViewState(),
                    items = pagingItems,
                    onAction = {},
                    bottomPadding = bottomPadding,
                    onBack = null,
                    now = previewNow,
                )
            },
        )
    }
}

@Composable
private fun previewPagingItems(items: List<FavoriteItemVO>): LazyPagingItems<FavoriteItemVO> {
    val notLoading = LoadState.NotLoading(endOfPaginationReached = true)
    return flowOf(
        PagingData.from(
            data = items,
            sourceLoadStates = LoadStates(
                refresh = notLoading,
                prepend = notLoading,
                append = notLoading,
            ),
        ),
    ).collectAsLazyPagingItems()
}

private val previewNow = Instant.parse("2026-10-25T12:00:00Z")

private val previewDrop = PriceHistoryVO(
    initialPrice = 1_100_000,
    percent = 11,
    isIncrease = false,
    changeCount = 2,
)

private val previewItems = listOf(
    FavoriteItemVO.Section(isOnMarket = true),
    previewOnMarket("Luca Ferri", Genre.Electronic, "IT", "Tiber Dischi", 2_100_000, 45),
    previewOnMarket("Mateo Silva", Genre.Rock, "BR", "Rio Azul", 980_000, 180, previewDrop),
    FavoriteItemVO.Section(isOnMarket = false),
    previewOffMarket("Aiko Tanaka", Genre.Pop, "JP", "Shibuya Wave", "JP", 1_850_000),
    previewOffMarket("Kwame Mensah", Genre.HipHop, "GH", "Lagos Sound", "NG", 1_200_000),
    previewOffMarket("Sofia Lindqvist", Genre.Pop, "SE", "Göta Musik", "SE", 960_000),
)

private fun previewOnMarket(
    name: String,
    genre: Genre,
    countryCode: String,
    seller: String,
    price: Long,
    minutesAgo: Long,
    priceHistory: PriceHistoryVO? = null,
) = FavoriteItemVO.OnMarket(
    MarketListingVO(
        listingId = name,
        artistId = name,
        fullName = name,
        initials = name.split(' ').joinToString("") { it.take(1) },
        genre = genre,
        countryCode = countryCode,
        age = 24,
        sellerName = seller,
        askingPrice = price,
        listedAt = Instant.fromEpochMilliseconds(
            previewNow.toEpochMilliseconds() - minutesAgo * 60_000,
        ),
        priceHistory = priceHistory,
        isMine = false,
        isFavorite = true,
    ),
)

private fun previewOffMarket(
    name: String,
    genre: Genre,
    countryCode: String,
    label: String,
    labelCountryCode: String,
    value: Long,
) = FavoriteItemVO.OffMarket(
    FavoriteArtistVO(
        artistId = name,
        fullName = name,
        initials = name.split(' ').joinToString("") { it.take(1) },
        genre = genre,
        countryCode = countryCode,
        age = 23,
        labelName = label,
        labelCountryCode = labelCountryCode,
        marketValue = value,
    ),
)
