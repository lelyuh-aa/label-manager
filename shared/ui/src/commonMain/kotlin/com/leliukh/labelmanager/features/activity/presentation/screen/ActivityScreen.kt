package com.leliukh.labelmanager.features.activity.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import com.leliukh.labelmanager.shared.ui.resources.activity_bought_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_bought_subtitle_short
import com.leliukh.labelmanager.shared.ui.resources.activity_bought_title
import com.leliukh.labelmanager.shared.ui.resources.activity_empty_message
import com.leliukh.labelmanager.shared.ui.resources.activity_empty_title
import com.leliukh.labelmanager.shared.ui.resources.activity_error_title
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_listed_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_repriced_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_sold_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_unlisted_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_filter_all
import com.leliukh.labelmanager.shared.ui.resources.activity_filter_favorites
import com.leliukh.labelmanager.shared.ui.resources.activity_filter_listings
import com.leliukh.labelmanager.shared.ui.resources.activity_filter_purchases
import com.leliukh.labelmanager.shared.ui.resources.activity_filter_sales
import com.leliukh.labelmanager.shared.ui.resources.activity_listed_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_listed_title
import com.leliukh.labelmanager.shared.ui.resources.activity_mark_all_read
import com.leliukh.labelmanager.shared.ui.resources.activity_repriced_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_repriced_title
import com.leliukh.labelmanager.shared.ui.resources.activity_sold_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_sold_title
import com.leliukh.labelmanager.shared.ui.resources.activity_title
import com.leliukh.labelmanager.shared.ui.resources.activity_today
import com.leliukh.labelmanager.shared.ui.resources.activity_unlisted_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_unlisted_title
import com.leliukh.labelmanager.shared.ui.resources.activity_unread
import com.leliukh.labelmanager.shared.ui.resources.activity_yesterday
import com.leliukh.labelmanager.shared.ui.resources.common_retry
import com.leliukh.labelmanager.shared.ui.resources.roster_error_message
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.components.chip.SelectableChip
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.EmptyState
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.SkeletonArtistRow
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupPosition
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupedItem
import com.leliukh.labelmanager.core.design_system.presentation.components.list.SectionHeader
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.LargeTitle
import com.leliukh.labelmanager.core.design_system.presentation.components.navigation.TopBarTextAction
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.design_system.presentation.theme.ColorPair
import com.leliukh.labelmanager.core.formatting.presentation.formatDate
import com.leliukh.labelmanager.core.formatting.presentation.formatTime
import com.leliukh.labelmanager.core.formatting.presentation.formatMoney
import com.leliukh.labelmanager.core.formatting.presentation.formatMoneyCompact
import com.leliukh.labelmanager.core.formatting.presentation.formatPercent
import com.leliukh.labelmanager.core.formatting.presentation.relativeTime
import com.leliukh.labelmanager.core.ui_utils.presentation.CollectEvents
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.presentation.models.ActivityFilter
import com.leliukh.labelmanager.features.activity.presentation.models.ActivityItemVO
import com.leliukh.labelmanager.features.activity.presentation.viewmodel.ActivityViewAction
import com.leliukh.labelmanager.features.activity.presentation.viewmodel.ActivityViewEvent
import com.leliukh.labelmanager.features.activity.presentation.viewmodel.ActivityViewModel
import com.leliukh.labelmanager.features.activity.presentation.viewmodel.ActivityViewState
import com.leliukh.labelmanager.features.home.presentation.models.HomeTab
import com.leliukh.labelmanager.features.home.presentation.screen.HomeScreen
import com.leliukh.labelmanager.features.label.domain.models.Genre
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel

private const val SKELETON_ROWS = 5

/** The arrow between the old and the new price in the texts of a price change. */
private const val PRICE_ARROW = '→'

/**
 * The Activity tab: what happened to the label, newest first, grouped by day, with filter
 * chips and Mark all read.
 *
 * @param bottomPadding space the list leaves under its last item for the navigation bar
 * @param onOpenArtist called with the id of the artist of a tapped event
 * @param viewModel state holder of the screen
 */
@Composable
internal fun ActivityScreen(
    bottomPadding: PaddingValues,
    onOpenArtist: (artistId: String) -> Unit,
    viewModel: ActivityViewModel = koinViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val items = viewModel.items.collectAsLazyPagingItems()

    CollectEvents(viewModel.uiEventsFlow) { event ->
        when (event) {
            is ActivityViewEvent.OpenArtist -> onOpenArtist(event.artistId)

            ActivityViewEvent.Reload -> items.refresh()
        }
    }

    LaunchedEffect(Unit) { viewModel.handleUiAction(ActivityViewAction.Shown) }

    ActivityContent(
        state = state,
        items = items,
        onAction = viewModel::handleUiAction,
        bottomPadding = bottomPadding,
    )
}

@Composable
private fun ActivityContent(
    state: ActivityViewState,
    items: LazyPagingItems<ActivityItemVO>,
    onAction: (ActivityViewAction) -> Unit,
    bottomPadding: PaddingValues,
    now: Instant = Clock.System.now(),
) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = statusBar + 12.dp,
            bottom = bottomPadding.calculateBottomPadding(),
        ),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LargeTitle(
                    text = stringResource(Res.string.activity_title),
                    modifier = Modifier.weight(1f),
                )

                if (state.unreadCount > 0) {
                    TopBarTextAction(
                        text = stringResource(Res.string.activity_mark_all_read),
                        onClick = { onAction(ActivityViewAction.MarkAllRead) },
                        isLoading = state.isMarking,
                    )
                }
            }
        }

        item(key = "filters") {
            LazyRow(
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = AppThemeWrapper.dimens.space4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ActivityFilter.entries) { filter ->
                    SelectableChip(
                        label = stringResource(filter.labelRes),
                        isSelected = filter == state.filter,
                        onClick = { onAction(ActivityViewAction.FilterChosen(filter)) },
                    )
                }
            }
        }

        val refresh = items.loadState.refresh
        when {
            items.itemCount == 0 && refresh is LoadState.Loading -> items(SKELETON_ROWS) { index ->
                SkeletonArtistRow(
                    position = GroupPosition.of(index, SKELETON_ROWS),
                    modifier = Modifier.padding(top = if (index == 0) 16.dp else 0.dp),
                )
            }

            items.itemCount == 0 && refresh is LoadState.Error -> item(key = "error") {
                EmptyState(
                    icon = AppIcons.WifiOff,
                    title = stringResource(Res.string.activity_error_title),
                    message = stringResource(Res.string.roster_error_message),
                    actionLabel = stringResource(Res.string.common_retry),
                    onAction = { items.retry() },
                    modifier = Modifier.padding(top = 72.dp),
                )
            }

            items.itemCount == 0 -> item(key = "empty") {
                EmptyState(
                    icon = AppIcons.Bell,
                    title = stringResource(Res.string.activity_empty_title),
                    message = stringResource(Res.string.activity_empty_message),
                    modifier = Modifier.padding(top = 72.dp),
                )
            }

            else -> items(count = items.itemCount, key = items.itemKey { it.key }) { index ->
                when (val item = items[index]) {
                    is ActivityItemVO.DayHeader -> SectionHeader(
                        title = dayTitle(item.date, now),
                        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
                    )

                    is ActivityItemVO.Event -> EventRow(
                        event = item,
                        position = groupPosition(items, index),
                        now = now,
                        onClick = {
                            onAction(
                                ActivityViewAction.EventClicked(item.id, item.artistId, item.isRead),
                            )
                        },
                    )

                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun EventRow(
    event: ActivityItemVO.Event,
    position: GroupPosition,
    now: Instant,
    onClick: () -> Unit,
) {
    val colors = AppThemeWrapper.colors
    val style = event.type.style()
    val unreadLabel = stringResource(Res.string.activity_unread)

    GroupedItem(position = position, onClick = onClick, separatorInset = 68.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(style.colors.container, AppThemeWrapper.shapes.small),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.colors.content,
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = eventTitle(event),
                    style = AppThemeWrapper.typography.bodyMedium.copy(
                        fontWeight = if (event.isRead) FontWeight.Medium else FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = eventSubtitle(event),
                    style = AppThemeWrapper.typography.subhead,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                eventAmount(event)?.let { amount ->
                    Text(
                        text = amount,
                        style = AppThemeWrapper.typography.money,
                        color = when (event.type) {
                            ActivityType.ArtistSold -> colors.positive

                            ActivityType.ArtistBought -> colors.negative

                            else -> colors.textSecondary
                        },
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!event.isRead) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(colors.accent, CircleShape)
                                .semantics { contentDescription = unreadLabel },
                        )
                    }

                    Text(
                        text = eventTime(event.occurredAt, now),
                        style = AppThemeWrapper.typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

private class EventStyle(val icon: ImageVector, val colors: ColorPair)

@Composable
private fun ActivityType.style(): EventStyle {
    val colors = AppThemeWrapper.colors
    return when (this) {
        ActivityType.ArtistSold ->
            EventStyle(AppIcons.Coins, ColorPair(colors.positive, colors.positiveSoft))

        ActivityType.ArtistBought ->
            EventStyle(AppIcons.Swap, ColorPair(colors.accentText, colors.accentSoft))

        ActivityType.ArtistListed, ActivityType.ArtistRepriced ->
            EventStyle(AppIcons.Tag, ColorPair(colors.textSecondary, colors.fill))

        ActivityType.ArtistUnlisted ->
            EventStyle(AppIcons.Close, ColorPair(colors.textSecondary, colors.fill))

        ActivityType.FavoriteListed, ActivityType.FavoriteRepriced ->
            EventStyle(AppIcons.StarFilled, ColorPair(colors.accentText, colors.accentSoft))

        ActivityType.FavoriteSold, ActivityType.FavoriteUnlisted ->
            EventStyle(AppIcons.Star, ColorPair(colors.textSecondary, colors.fill))
    }
}

@Composable
private fun eventTitle(event: ActivityItemVO.Event): String = when (event.type) {
    ActivityType.ArtistSold, ActivityType.FavoriteSold -> stringResource(
        Res.string.activity_sold_title,
        event.counterpartyName.orEmpty(),
        event.artistName,
    )

    ActivityType.ArtistBought -> stringResource(Res.string.activity_bought_title, event.artistName)

    ActivityType.ArtistListed, ActivityType.FavoriteListed ->
        stringResource(Res.string.activity_listed_title, event.artistName)

    ActivityType.ArtistUnlisted, ActivityType.FavoriteUnlisted ->
        stringResource(Res.string.activity_unlisted_title, event.artistName)

    ActivityType.ArtistRepriced, ActivityType.FavoriteRepriced ->
        stringResource(Res.string.activity_repriced_title, event.artistName)
}

/**
 * The subtitle of an event. A price change reads "Was $X → now $Y", with the arrow green when
 * the price went up and red when it went down.
 */
@Composable
private fun eventSubtitle(event: ActivityItemVO.Event): AnnotatedString = when (event.type) {
    ActivityType.ArtistSold -> AnnotatedString(stringResource(Res.string.activity_sold_subtitle))

    ActivityType.ArtistBought -> {
        val valueAfter = event.valueAfter
        val valueRisePercent = event.valueRisePercent
        AnnotatedString(
            if (valueAfter != null && valueRisePercent != null) {
                stringResource(
                    Res.string.activity_bought_subtitle,
                    event.counterpartyName.orEmpty(),
                    formatMoney(valueAfter),
                    formatPercent(valueRisePercent),
                )
            } else {
                stringResource(
                    Res.string.activity_bought_subtitle_short,
                    event.counterpartyName.orEmpty(),
                )
            },
        )
    }

    ActivityType.ArtistListed -> AnnotatedString(
        stringResource(Res.string.activity_listed_subtitle, formatMoney(event.amount ?: 0)),
    )

    ActivityType.ArtistUnlisted ->
        AnnotatedString(stringResource(Res.string.activity_unlisted_subtitle))

    ActivityType.ArtistRepriced -> withColoredArrow(
        text = stringResource(
            Res.string.activity_repriced_subtitle,
            formatMoney(event.previousAmount ?: 0),
            formatMoney(event.amount ?: 0),
        ),
        isIncrease = event.isPriceIncrease,
    )

    ActivityType.FavoriteListed -> AnnotatedString(
        stringResource(
            Res.string.activity_favorite_listed_subtitle,
            event.counterpartyName.orEmpty(),
            formatMoney(event.amount ?: 0),
        ),
    )

    ActivityType.FavoriteSold ->
        AnnotatedString(stringResource(Res.string.activity_favorite_sold_subtitle))

    ActivityType.FavoriteUnlisted -> AnnotatedString(
        stringResource(
            Res.string.activity_favorite_unlisted_subtitle,
            event.counterpartyName.orEmpty(),
        ),
    )

    ActivityType.FavoriteRepriced -> withColoredArrow(
        text = stringResource(
            Res.string.activity_favorite_repriced_subtitle,
            event.counterpartyName.orEmpty(),
            formatMoney(event.previousAmount ?: 0),
            formatMoney(event.amount ?: 0),
        ),
        isIncrease = event.isPriceIncrease,
    )
}

private val ActivityItemVO.Event.isPriceIncrease: Boolean
    get() = (amount ?: 0) > (previousAmount ?: 0)

/**
 * @param text a price change with a [PRICE_ARROW] between the old and the new price
 * @param isIncrease whether the price went up
 * @return the text with the arrow green for a rise and red for a drop
 */
@Composable
private fun withColoredArrow(text: String, isIncrease: Boolean): AnnotatedString {
    val arrowColor = if (isIncrease) {
        AppThemeWrapper.colors.positive
    } else {
        AppThemeWrapper.colors.negative
    }
    return buildAnnotatedString {
        text.forEach { char ->
            if (char == PRICE_ARROW) {
                withStyle(SpanStyle(color = arrowColor)) { append(char) }
            } else {
                append(char)
            }
        }
    }
}

private fun eventAmount(event: ActivityItemVO.Event): String? {
    val amount = event.amount ?: return null
    return when (event.type) {
        ActivityType.ArtistSold -> "+${formatMoney(amount)}"

        ActivityType.ArtistBought -> "−${formatMoney(amount)}"

        ActivityType.ArtistListed,
        ActivityType.ArtistRepriced,
        ActivityType.FavoriteListed,
        ActivityType.FavoriteRepriced,
        ActivityType.FavoriteSold,
        -> formatMoneyCompact(amount)

        ActivityType.ArtistUnlisted, ActivityType.FavoriteUnlisted -> null
    }
}

@Composable
private fun eventTime(occurredAt: Instant, now: Instant): String {
    val zone = TimeZone.currentSystemDefault()
    val isToday = occurredAt.toLocalDateTime(zone).date == now.toLocalDateTime(zone).date
    return if (isToday) {
        relativeTime(occurredAt, now)
    } else {
        formatTime(occurredAt)
    }
}

@Composable
private fun dayTitle(date: LocalDate, now: Instant): String {
    val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
    return when (date) {
        today -> stringResource(Res.string.activity_today)

        today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.activity_yesterday)

        else -> formatDate(date)
    }
}

private fun groupPosition(items: LazyPagingItems<ActivityItemVO>, index: Int): GroupPosition {
    val isFirst = index == 0 || items.peek(index - 1) is ActivityItemVO.DayHeader
    val isLast = index == items.itemCount - 1 || items.peek(index + 1) is ActivityItemVO.DayHeader
    return when {
        isFirst && isLast -> GroupPosition.Single

        isFirst -> GroupPosition.First

        isLast -> GroupPosition.Last

        else -> GroupPosition.Middle
    }
}

private val ActivityFilter.labelRes: StringResource
    get() = when (this) {
        ActivityFilter.All -> Res.string.activity_filter_all

        ActivityFilter.Favorites -> Res.string.activity_filter_favorites

        ActivityFilter.Sales -> Res.string.activity_filter_sales

        ActivityFilter.Purchases -> Res.string.activity_filter_purchases

        ActivityFilter.Listings -> Res.string.activity_filter_listings
    }

@Preview(name = "Activity", widthDp = 412, heightDp = 917)
@Composable
private fun ActivityPreview() {
    ActivityPreviewSurface(
        state = ActivityViewState(unreadCount = 2),
        items = previewItems,
        darkTheme = false,
    )
}

@Preview(name = "Activity, dark", widthDp = 412, heightDp = 917)
@Composable
private fun ActivityDarkPreview() {
    ActivityPreviewSurface(state = ActivityViewState(), items = previewItems, darkTheme = true)
}

@Preview(name = "Activity, favorites", widthDp = 412, heightDp = 917)
@Composable
private fun ActivityFavoritesPreview() {
    ActivityPreviewSurface(
        state = ActivityViewState(filter = ActivityFilter.Favorites, unreadCount = 1),
        items = previewFavoriteItems,
        darkTheme = false,
    )
}

@Preview(name = "Activity, empty", widthDp = 412, heightDp = 917)
@Composable
private fun ActivityEmptyPreview() {
    ActivityPreviewSurface(state = ActivityViewState(), items = emptyList(), darkTheme = false)
}

@Composable
private fun ActivityPreviewSurface(
    state: ActivityViewState,
    items: List<ActivityItemVO>,
    darkTheme: Boolean,
) {
    val notLoading = LoadState.NotLoading(endOfPaginationReached = true)
    val pagingItems = flowOf(
        PagingData.from(
            data = items,
            sourceLoadStates = LoadStates(
                refresh = notLoading,
                prepend = notLoading,
                append = notLoading,
            ),
        ),
    ).collectAsLazyPagingItems()

    AppTheme(darkTheme = darkTheme) {
        HomeScreen(
            initialTab = HomeTab.Activity,
            badges = mapOf(HomeTab.Activity to state.unreadCount),
            tabContent = { _, bottomPadding ->
                ActivityContent(
                    state = state,
                    items = pagingItems,
                    onAction = {},
                    bottomPadding = bottomPadding,
                    now = previewNow,
                )
            },
        )
    }
}

private val previewNow = Instant.parse("2026-10-25T12:00:00Z")

private val previewItems = listOf(
    ActivityItemVO.DayHeader(LocalDate(2026, 10, 25)),
    previewEvent("1", ActivityType.ArtistSold, "Jonas Vermeulen", "Lagos Sound", 1_600_000, 2)
        .copy(isRead = false),
    previewEvent("2", ActivityType.ArtistBought, "Chidi Okafor", "Lagos Sound", 1_450_000, 14)
        .copy(isRead = false, valueAfter = 1_350_000, valueRisePercent = 35),
    previewEvent("9", ActivityType.ArtistRepriced, "Niklas Weber", null, 1_450_000, 40)
        .copy(previousAmount = 1_600_000),
    previewEvent("3", ActivityType.ArtistListed, "Niklas Weber", null, 1_600_000, 120),
    ActivityItemVO.DayHeader(LocalDate(2026, 10, 24)),
    previewEvent("4", ActivityType.ArtistBought, "Théo Marchand", "Garonne Records", 1_000_000, 1_000)
        .copy(valueAfter = 1_450_000, valueRisePercent = 45),
    previewEvent("5", ActivityType.ArtistUnlisted, "Matteo Ricci", null, null, 1_400),
)

private val previewFavoriteItems = listOf(
    ActivityItemVO.DayHeader(LocalDate(2026, 10, 25)),
    previewEvent("10", ActivityType.FavoriteRepriced, "Luca Ferri", "Tiber Dischi", 2_200_000, 1)
        .copy(isRead = false, previousAmount = 2_100_000),
    previewEvent("6", ActivityType.FavoriteListed, "Aiko Tanaka", "Shibuya Wave", 1_850_000, 3)
        .copy(isRead = false),
    previewEvent("7", ActivityType.FavoriteSold, "Chidi Okafor", "Garonne Records", 1_450_000, 45),
    previewEvent("8", ActivityType.FavoriteUnlisted, "Matteo Ricci", "Lagos Sound", null, 200),
)

private fun previewEvent(
    id: String,
    type: ActivityType,
    artist: String,
    counterparty: String?,
    amount: Long?,
    minutesAgo: Long,
) = ActivityItemVO.Event(
    id = id,
    type = type,
    artistId = "p$id",
    artistName = artist,
    genre = Genre.HipHop,
    counterpartyName = counterparty,
    amount = amount,
    previousAmount = null,
    valueAfter = null,
    valueRisePercent = null,
    occurredAt = Instant.fromEpochMilliseconds(
        previewNow.toEpochMilliseconds() - minutesAgo * 60_000,
    ),
    isRead = true,
)
