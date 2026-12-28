package com.leliukh.labelmanager.features.market.presentation.screen.market

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.leliukh.labelmanager.shared.ui.resources.common_retry
import com.leliukh.labelmanager.shared.ui.resources.favorites_open
import com.leliukh.labelmanager.shared.ui.resources.market_clear
import com.leliukh.labelmanager.shared.ui.resources.market_clear_filters
import com.leliukh.labelmanager.shared.ui.resources.market_empty_message
import com.leliukh.labelmanager.shared.ui.resources.market_empty_title
import com.leliukh.labelmanager.shared.ui.resources.market_error_message
import com.leliukh.labelmanager.shared.ui.resources.market_error_title
import com.leliukh.labelmanager.shared.ui.resources.market_filters
import com.leliukh.labelmanager.shared.ui.resources.market_filters_active
import com.leliukh.labelmanager.shared.ui.resources.market_listings
import com.leliukh.labelmanager.shared.ui.resources.market_load_more_failed
import com.leliukh.labelmanager.shared.ui.resources.market_no_results_message
import com.leliukh.labelmanager.shared.ui.resources.market_no_results_title
import com.leliukh.labelmanager.shared.ui.resources.market_scope_artists
import com.leliukh.labelmanager.shared.ui.resources.market_scope_labels
import com.leliukh.labelmanager.shared.ui.resources.market_search_artists
import com.leliukh.labelmanager.shared.ui.resources.market_search_labels
import com.leliukh.labelmanager.shared.ui.resources.market_sell_artist
import com.leliukh.labelmanager.shared.ui.resources.market_title
import com.leliukh.labelmanager.core.design_system.presentation.components.chip.RemovableChip
import com.leliukh.labelmanager.core.design_system.presentation.components.chip.SegmentedControl
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.EmptyState
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.SkeletonArtistRow
import com.leliukh.labelmanager.core.design_system.presentation.components.field.SearchField
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupPosition
import com.leliukh.labelmanager.core.design_system.presentation.components.list.SectionHeader
import com.leliukh.labelmanager.core.design_system.presentation.components.money.BudgetPill
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.ExtendedFab
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.LargeTitle
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.ui_utils.presentation.CollectEvents
import com.leliukh.labelmanager.features.deal.presentation.models.DealDoneVO
import com.leliukh.labelmanager.features.home.presentation.models.HomeTab
import com.leliukh.labelmanager.features.home.presentation.screen.HomeScreen
import com.leliukh.labelmanager.features.market.domain.models.ListingFilter
import com.leliukh.labelmanager.features.market.domain.models.ListingSort
import com.leliukh.labelmanager.features.market.domain.models.SearchScope
import com.leliukh.labelmanager.features.market.presentation.models.MarketListingVO
import com.leliukh.labelmanager.features.deal.presentation.screen.buy.BuySheet
import com.leliukh.labelmanager.features.market.presentation.screen.components.MarketListingRow
import com.leliukh.labelmanager.features.market.presentation.viewmodel.market.MarketViewAction
import com.leliukh.labelmanager.features.market.presentation.viewmodel.market.MarketViewEvent
import com.leliukh.labelmanager.features.market.presentation.viewmodel.market.MarketViewModel
import com.leliukh.labelmanager.features.market.presentation.viewmodel.market.MarketViewState
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel

private const val MAX_BADGE = 99
private const val SKELETON_ROWS = 6
private val FabSpace = 72.dp

/**
 * The Market tab: search by artist or label, filters with chips, the paged market with
 * Buy, and Sell artist.
 *
 * @param bottomPadding space the list leaves under its last item for the navigation bar
 * @param onOpenArtist called with the id of a tapped artist
 * @param onDealDone called after a purchase with what the deal-done moment shows
 * @param onSellArtist opens the sell flow
 * @param onOpenFavorites opens the Favorites screen; null hides its button, while the Favorites
 *   tab is shown
 * @param viewModel state holder of the screen
 */
@Composable
internal fun MarketScreen(
    bottomPadding: PaddingValues,
    onOpenArtist: (artistId: String) -> Unit,
    onDealDone: (DealDoneVO) -> Unit,
    onSellArtist: () -> Unit,
    onOpenFavorites: (() -> Unit)? = null,
    viewModel: MarketViewModel = koinViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val listings = viewModel.listings.collectAsLazyPagingItems()

    CollectEvents(viewModel.uiEventsFlow) { event ->
        when (event) {
            is MarketViewEvent.OpenArtist -> onOpenArtist(event.artistId)

            is MarketViewEvent.OpenDealDone -> onDealDone(event.deal)

            MarketViewEvent.OpenSellArtist -> onSellArtist()

            MarketViewEvent.ListingsChanged -> listings.refresh()
        }
    }

    MarketContent(
        state = state,
        listings = listings,
        onAction = viewModel::handleUiAction,
        bottomPadding = bottomPadding,
        onOpenFavorites = onOpenFavorites,
    )

    state.buyOffer?.let { offer ->
        BuySheet(
            offer = offer,
            onDealDone = { viewModel.handleUiAction(MarketViewAction.DealDone(it)) },
            onListingChanged = { viewModel.handleUiAction(MarketViewAction.ListingChanged) },
            onSell = { viewModel.handleUiAction(MarketViewAction.SellClicked) },
            onDismiss = { viewModel.handleUiAction(MarketViewAction.DismissBuy) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketContent(
    state: MarketViewState,
    listings: LazyPagingItems<MarketListingVO>,
    onAction: (MarketViewAction) -> Unit,
    bottomPadding: PaddingValues,
    onOpenFavorites: (() -> Unit)? = null,
    now: Instant = Clock.System.now(),
) {
    val pullState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isRefreshing = listings.loadState.refresh is LoadState.Loading && listings.itemCount > 0

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { listings.refresh() },
            state = pullState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = isRefreshing,
                    containerColor = AppThemeWrapper.colors.surface,
                    color = AppThemeWrapper.colors.accent,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding(),
                )
            },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = statusBar + 12.dp,
                    bottom = bottomPadding.calculateBottomPadding() + FabSpace,
                ),
            ) {
                item(key = "header") { Header(state = state, onAction = onAction) }

                item(key = "search") {
                    SearchRow(state = state, onAction = onAction, onOpenFavorites = onOpenFavorites)
                }

                item(key = "scope") {
                    SegmentedControl(
                        options = listOf(
                            stringResource(Res.string.market_scope_artists),
                            stringResource(Res.string.market_scope_labels),
                        ),
                        selectedIndex = state.scope.ordinal,
                        onSelect = { index ->
                            onAction(MarketViewAction.ScopeChanged(SearchScope.entries[index]))
                        },
                        modifier = Modifier
                            .padding(horizontal = AppThemeWrapper.dimens.space4)
                            .padding(top = 12.dp),
                    )
                }

                if (state.chips.isNotEmpty()) {
                    item(key = "chips") { Chips(state = state, onAction = onAction) }
                }

                item(key = "title") {
                    SectionHeader(
                        title = stringResource(Res.string.market_listings),
                        count = state.totalCount?.toString(),
                        trailing = { SortMenu(sort = state.filter.sort, onAction = onAction) },
                        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
                    )
                }

                listingItems(state = state, listings = listings, onAction = onAction, now = now)
            }
        }

        ExtendedFab(
            text = stringResource(Res.string.market_sell_artist),
            icon = AppIcons.Plus,
            onClick = { onAction(MarketViewAction.SellClicked) },
            isExpanded = listState.firstVisibleItemIndex == 0,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = bottomPadding.calculateBottomPadding()),
        )
    }

    state.draft?.let { draft ->
        FiltersSheet(
            draft = draft,
            matchCount = state.draftCount,
            onChange = { onAction(MarketViewAction.DraftChanged(it)) },
            onReset = { onAction(MarketViewAction.ResetDraft) },
            onApply = { onAction(MarketViewAction.ApplyDraft) },
            onDismiss = { onAction(MarketViewAction.CloseFilters) },
        )
    }
}

private fun LazyListScope.listingItems(
    state: MarketViewState,
    listings: LazyPagingItems<MarketListingVO>,
    onAction: (MarketViewAction) -> Unit,
    now: Instant,
) {
    val refresh = listings.loadState.refresh
    when {
        listings.itemCount == 0 && refresh is LoadState.Loading -> items(SKELETON_ROWS) { index ->
            SkeletonArtistRow(position = GroupPosition.of(index, SKELETON_ROWS))
        }

        listings.itemCount == 0 && refresh is LoadState.Error -> item(key = "error") {
            EmptyState(
                icon = AppIcons.WifiOff,
                title = stringResource(Res.string.market_error_title),
                message = stringResource(Res.string.market_error_message),
                actionLabel = stringResource(Res.string.common_retry),
                onAction = { listings.retry() },
                modifier = Modifier.padding(top = 48.dp),
            )
        }

        listings.itemCount == 0 -> item(key = "empty") {
            val isFiltered = state.chips.isNotEmpty() || state.query.isNotBlank()
            EmptyState(
                icon = if (isFiltered) AppIcons.Search else AppIcons.Swap,
                title = stringResource(
                    if (isFiltered) {
                        Res.string.market_no_results_title
                    } else {
                        Res.string.market_empty_title
                    },
                ),
                message = stringResource(
                    if (isFiltered) {
                        Res.string.market_no_results_message
                    } else {
                        Res.string.market_empty_message
                    },
                ),
                actionLabel = stringResource(Res.string.market_clear_filters).takeIf { isFiltered },
                onAction = {
                    onAction(MarketViewAction.QueryChanged(""))
                    onAction(MarketViewAction.ClearFilters)
                },
                modifier = Modifier.padding(top = 48.dp),
            )
        }

        else -> {
            items(count = listings.itemCount, key = listings.itemKey { it.listingId }) { index ->
                val listing = listings[index] ?: return@items
                MarketListingRow(
                    listing = listing,
                    position = GroupPosition.of(index, listings.itemCount),
                    now = now,
                    onClick = { onAction(MarketViewAction.ListingClicked(listing)) },
                    onBuy = { onAction(MarketViewAction.BuyClicked(listing)) },
                    onFavoriteToggle = {
                        onAction(MarketViewAction.FavoriteToggled(listing, it))
                    },
                    modifier = Modifier.animateItem(),
                )
            }

            appendFooter(listings)
        }
    }
}

private fun LazyListScope.appendFooter(listings: LazyPagingItems<MarketListingVO>) {
    when (listings.loadState.append) {
        is LoadState.Loading -> item(key = "appendLoading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = AppThemeWrapper.colors.accent,
                    strokeWidth = 2.5.dp,
                )
            }
        }

        is LoadState.Error -> item(key = "appendError") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { listings.retry() }
                    .padding(vertical = 16.dp, horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.market_load_more_failed),
                    style = AppThemeWrapper.typography.callout,
                    color = AppThemeWrapper.colors.textSecondary,
                )

                Text(
                    text = " · " + stringResource(Res.string.common_retry),
                    style = AppThemeWrapper.typography.callout,
                    color = AppThemeWrapper.colors.accentText,
                )
            }
        }

        is LoadState.NotLoading -> Unit
    }
}

@Composable
private fun Header(state: MarketViewState, onAction: (MarketViewAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LargeTitle(text = stringResource(Res.string.market_title), modifier = Modifier.weight(1f))

        val budget = state.budget
        if (budget != null) {
            BudgetPill(
                amount = budget,
                isMasked = state.isBudgetHidden,
                onToggleMask = { onAction(MarketViewAction.ToggleBudget) },
            )
        }
    }
}

@Composable
private fun SearchRow(
    state: MarketViewState,
    onAction: (MarketViewAction) -> Unit,
    onOpenFavorites: (() -> Unit)?,
) {
    val filterCount = state.chips.size
    val filtersLabel = if (filterCount > 0) {
        stringResource(Res.string.market_filters_active, filterCount)
    } else {
        stringResource(Res.string.market_filters)
    }

    Row(
        modifier = Modifier
            .padding(horizontal = AppThemeWrapper.dimens.space4)
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchField(
            query = state.query,
            onQueryChange = { onAction(MarketViewAction.QueryChanged(it)) },
            placeholder = stringResource(
                if (state.scope == SearchScope.Artists) {
                    Res.string.market_search_artists
                } else {
                    Res.string.market_search_labels
                },
            ),
            modifier = Modifier.weight(1f),
        )

        if (onOpenFavorites != null) {
            ControlButton(
                icon = AppIcons.Star,
                label = stringResource(Res.string.favorites_open),
                badgeCount = state.favoritesCount,
                onClick = onOpenFavorites,
            )
        }

        ControlButton(
            icon = AppIcons.Sliders,
            label = filtersLabel,
            badgeCount = filterCount,
            onClick = { onAction(MarketViewAction.OpenFilters) },
        )
    }
}

/** A square button beside the search field with a count badge; zero hides the badge. */
@Composable
private fun ControlButton(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    onClick: () -> Unit,
) {
    val colors = AppThemeWrapper.colors

    Box {
        Box(
            modifier = Modifier
                .size(AppThemeWrapper.dimens.controlHeight)
                .clip(AppThemeWrapper.shapes.control)
                .background(colors.accentSoft)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(20.dp),
            )
        }

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
                    .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                    .background(colors.background, CircleShape)
                    .padding(2.dp)
                    .background(colors.accent, CircleShape)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (badgeCount > MAX_BADGE) "$MAX_BADGE+" else badgeCount.toString(),
                    style = AppThemeWrapper.typography.micro,
                    color = colors.onAccent,
                )
            }
        }
    }
}

@Composable
private fun Chips(state: MarketViewState, onAction: (MarketViewAction) -> Unit) {
    LazyRow(
        modifier = Modifier.padding(top = 12.dp),
        contentPadding = PaddingValues(horizontal = AppThemeWrapper.dimens.space4),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(state.chips) { chip ->
            RemovableChip(
                label = chip.label(),
                onRemove = { onAction(MarketViewAction.ChipRemoved(chip)) },
            )
        }

        item {
            Text(
                text = stringResource(Res.string.market_clear),
                style = AppThemeWrapper.typography.callout,
                color = AppThemeWrapper.colors.accentText,
                modifier = Modifier
                    .clip(AppThemeWrapper.shapes.pill)
                    .clickable(role = Role.Button) { onAction(MarketViewAction.ClearFilters) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun SortMenu(sort: ListingSort, onAction: (MarketViewAction) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(AppThemeWrapper.shapes.pill)
                .clickable(role = Role.DropdownList) { isOpen = true }
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = sort.label(),
                style = AppThemeWrapper.typography.subheadMedium,
                color = AppThemeWrapper.colors.textSecondary,
            )

            Icon(
                imageVector = AppIcons.ChevronDown,
                contentDescription = null,
                tint = AppThemeWrapper.colors.textSecondary,
                modifier = Modifier.size(14.dp),
            )
        }

        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            containerColor = AppThemeWrapper.colors.surface,
        ) {
            ListingSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label(),
                            style = if (option == sort) {
                                AppThemeWrapper.typography.bodySemibold
                            } else {
                                AppThemeWrapper.typography.body
                            },
                            color = AppThemeWrapper.colors.textPrimary,
                        )
                    },
                    trailingIcon = if (option == sort) {
                        {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = AppThemeWrapper.colors.accentText,
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        isOpen = false
                        onAction(MarketViewAction.SortChosen(option))
                    },
                )
            }
        }
    }
}

@Preview(name = "Market", widthDp = 412, heightDp = 917)
@Composable
private fun MarketPreview() {
    MarketPreviewSurface(state = previewState, listings = previewListings, darkTheme = false)
}

@Preview(name = "Market, filtered, dark", widthDp = 412, heightDp = 917)
@Composable
private fun MarketFilteredPreview() {
    MarketPreviewSurface(
        state = previewState.copy(
            filter = ListingFilter(maxPrice = 2_000_000, genres = setOf(Genre.HipHop)),
            totalCount = 3,
            isBudgetHidden = true,
        ),
        listings = previewListings.take(3),
        darkTheme = true,
    )
}

@Preview(name = "Market, no results", widthDp = 412, heightDp = 917)
@Composable
private fun MarketNoResultsPreview() {
    MarketPreviewSurface(
        state = previewState.copy(
            filter = ListingFilter(maxPrice = 500_000, artistCountry = "IT"),
            totalCount = 0,
        ),
        listings = emptyList(),
        darkTheme = false,
    )
}

@Preview(name = "Market, loading", widthDp = 412, heightDp = 917)
@Composable
private fun MarketLoadingPreview() {
    MarketPreviewSurface(
        state = previewState.copy(totalCount = null),
        listings = emptyList(),
        darkTheme = false,
        refresh = LoadState.Loading,
    )
}

@Preview(name = "Market, four tabs, Favorites button", widthDp = 360, heightDp = 800, locale = "ru")
@Composable
private fun MarketFavoritesButtonPreview() {
    MarketPreviewSurface(
        state = previewState.copy(favoritesCount = 3),
        listings = previewListings,
        darkTheme = false,
        hasFavoritesButton = true,
    )
}

@Composable
private fun MarketPreviewSurface(
    state: MarketViewState,
    listings: List<MarketListingVO>,
    darkTheme: Boolean,
    refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
    hasFavoritesButton: Boolean = false,
) {
    val notLoading = LoadState.NotLoading(endOfPaginationReached = true)
    val items = flowOf(
        PagingData.from(
            data = listings,
            sourceLoadStates = LoadStates(
                refresh = refresh,
                prepend = notLoading,
                append = notLoading,
            ),
        ),
    ).collectAsLazyPagingItems()

    AppTheme(darkTheme = darkTheme) {
        HomeScreen(
            initialTab = HomeTab.Market,
            tabContent = { _, bottomPadding ->
                MarketContent(
                    state = state,
                    listings = items,
                    onAction = {},
                    bottomPadding = bottomPadding,
                    onOpenFavorites = {}.takeIf { hasFavoritesButton },
                    now = previewNow,
                )
            },
        )
    }
}

private val previewNow = Instant.parse("2026-10-25T12:00:00Z")

private val previewState = MarketViewState(budget = 3_000_000, totalCount = 24)

private val previewListings = listOf(
    previewListing("Chidi Okafor", Genre.HipHop, "NG", "Lagos Sound", 1_450_000, 12),
    previewListing("Luca Ferri", Genre.Electronic, "IT", "Tiber Dischi", 2_100_000, 45)
        .copy(isFavorite = true, priceHistory = previewPriceHistory(5, true, 1)),
    previewListing("Jonas Vermeulen", Genre.Pop, "BE", "Rhein Valley Records", 1_600_000, 120)
        .copy(isMine = true),
    previewListing("Mateo Silva", Genre.Rock, "BR", "Rio Azul", 980_000, 180)
        .copy(priceHistory = previewPriceHistory(12, false, 2)),
    previewListing("Erik Lund", Genre.HipHop, "SE", "Göta Musik", 1_250_000, 300),
    previewListing("Pierre Dubois", Genre.Electronic, "FR", "Garonne Records", 3_400_000, 600),
)

private fun previewListing(
    name: String,
    genre: Genre,
    countryCode: String,
    seller: String,
    price: Long,
    minutesAgo: Long,
) = MarketListingVO(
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
    priceHistory = null,
    isMine = false,
    isFavorite = false,
)

private fun previewPriceHistory(percent: Int, isIncrease: Boolean, count: Int) =
    PriceHistoryVO(
        initialPrice = 1_000_000,
        percent = percent,
        isIncrease = isIncrease,
        changeCount = count,
    )
