package com.leliukh.labelmanager.features.rating.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.common_back
import com.leliukh.labelmanager.shared.ui.resources.common_retry
import com.leliukh.labelmanager.shared.ui.resources.rating_empty_message
import com.leliukh.labelmanager.shared.ui.resources.rating_empty_title
import com.leliukh.labelmanager.shared.ui.resources.rating_error_title
import com.leliukh.labelmanager.shared.ui.resources.rating_rules_title
import com.leliukh.labelmanager.shared.ui.resources.rating_title
import com.leliukh.labelmanager.shared.ui.resources.rating_updated
import com.leliukh.labelmanager.shared.ui.resources.rating_updated_now
import com.leliukh.labelmanager.shared.ui.resources.roster_error_message
import com.leliukh.labelmanager.core.design_system.presentation.components.button.CircleIconButton
import com.leliukh.labelmanager.core.design_system.presentation.components.chip.SelectableChip
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.Banner
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.BannerTone
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.EmptyState
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.SkeletonArtistRow
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.SkeletonBlock
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupPosition
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupedItem
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppTheme
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.relativeTime
import com.leliukh.labelmanager.core.network.presentation.RequestError
import com.leliukh.labelmanager.core.ui_utils.presentation.CollectEvents
import com.leliukh.labelmanager.core.ui_utils.presentation.messageRes
import com.leliukh.labelmanager.features.rating.presentation.models.RatingEntryVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab
import com.leliukh.labelmanager.features.rating.presentation.models.RatingVO
import com.leliukh.labelmanager.features.rating.presentation.screen.components.RatingPodium
import com.leliukh.labelmanager.features.rating.presentation.screen.components.RatingRow
import com.leliukh.labelmanager.features.rating.presentation.screen.components.labelRes
import com.leliukh.labelmanager.features.rating.presentation.viewmodel.RatingViewAction
import com.leliukh.labelmanager.features.rating.presentation.viewmodel.RatingViewEvent
import com.leliukh.labelmanager.features.rating.presentation.viewmodel.RatingViewModel
import com.leliukh.labelmanager.features.rating.presentation.viewmodel.RatingViewState
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel

private const val SKELETON_ROWS = 5
private val MinHeightForFixedPodium = 460.dp
private val SkeletonSteps = listOf(84.dp, 108.dp, 64.dp)

/**
 * The Rating screen: a chip per rating, the podium, the rest of the top and the place of the
 * user's label.
 *
 * @param onBack called by the back button
 * @param viewModel state holder of the screen
 */
@Composable
internal fun RatingScreen(onBack: () -> Unit, viewModel: RatingViewModel = koinViewModel()) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    CollectEvents(viewModel.uiEventsFlow) { event ->
        when (event) {
            RatingViewEvent.Close -> onBack()
        }
    }

    RatingContent(state = state, onAction = viewModel::handleUiAction)
}

@Composable
private fun RatingContent(
    state: RatingViewState,
    onAction: (RatingViewAction) -> Unit,
    now: Instant = Clock.System.now(),
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppThemeWrapper.colors.background)
            .statusBarsPadding(),
    ) {
        Header(calculatedAt = state.calculatedAt, now = now, onAction = onAction)

        Tabs(selected = state.tab, onAction = onAction)

        val refreshError = state.refreshError
        if (refreshError != null) {
            Banner(
                message = stringResource(refreshError.messageRes),
                tone = BannerTone.Warning,
                actionLabel = stringResource(Res.string.common_retry),
                onAction = { onAction(RatingViewAction.PullToRefresh) },
                modifier = Modifier
                    .padding(horizontal = AppThemeWrapper.dimens.space4)
                    .padding(bottom = 12.dp),
            )
        }

        val rating = state.rating
        when {
            rating != null -> RefreshableRating(
                rating = rating,
                state = state,
                onAction = onAction,
                modifier = Modifier.weight(1f),
            )

            state.isError -> EmptyState(
                icon = AppIcons.WifiOff,
                title = stringResource(Res.string.rating_error_title),
                message = stringResource(Res.string.roster_error_message),
                actionLabel = stringResource(Res.string.common_retry),
                onAction = { onAction(RatingViewAction.Retry) },
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(top = 72.dp),
            )

            else -> Skeleton()
        }
    }

    if (state.isRulesShown) {
        RatingRulesSheet(onDismiss = { onAction(RatingViewAction.RulesDismissed) })
    }
}

/**
 * The back button, the title, when the ratings were calculated and a button that explains the
 * rules. The time moves below the title when both do not fit in one line.
 */
@Composable
private fun Header(
    calculatedAt: Instant?,
    now: Instant,
    onAction: (RatingViewAction) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircleIconButton(
            icon = AppIcons.ChevronLeft,
            contentDescription = stringResource(Res.string.common_back),
            onClick = { onAction(RatingViewAction.Back) },
        )

        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.rating_title),
                style = AppThemeWrapper.typography.title,
                color = AppThemeWrapper.colors.textPrimary,
                modifier = Modifier
                    .alignByBaseline()
                    .semantics { heading() },
            )

            if (calculatedAt != null) {
                Text(
                    text = updatedText(calculatedAt, now),
                    style = AppThemeWrapper.typography.subhead,
                    color = AppThemeWrapper.colors.textSecondary,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }

        CircleIconButton(
            icon = AppIcons.Info,
            contentDescription = stringResource(Res.string.rating_rules_title),
            onClick = { onAction(RatingViewAction.RulesClicked) },
        )
    }
}

@Composable
private fun updatedText(calculatedAt: Instant, now: Instant): String =
    if (now - calculatedAt < 1.minutes) {
        stringResource(Res.string.rating_updated_now)
    } else {
        stringResource(Res.string.rating_updated, relativeTime(calculatedAt, now))
    }

@Composable
private fun Tabs(selected: RatingTab, onAction: (RatingViewAction) -> Unit) {
    LazyRow(
        modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        contentPadding = PaddingValues(horizontal = AppThemeWrapper.dimens.space4),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(RatingTab.entries) { tab ->
            SelectableChip(
                label = stringResource(tab.labelRes),
                isSelected = tab == selected,
                onClick = { onAction(RatingViewAction.TabSelected(tab)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshableRating(
    rating: RatingVO,
    state: RatingViewState,
    onAction: (RatingViewAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onAction(RatingViewAction.PullToRefresh) },
        state = pullState,
        modifier = modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = state.isRefreshing,
                containerColor = AppThemeWrapper.colors.surface,
                color = AppThemeWrapper.colors.accent,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        if (rating.isEmpty) {
            EmptyState(
                icon = AppIcons.Trophy,
                title = stringResource(Res.string.rating_empty_title),
                message = stringResource(Res.string.rating_empty_message),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 72.dp),
            )
        } else {
            key(state.tab) { Rating(rating = rating, tab = state.tab) }
        }
    }
}

/**
 * The podium, the list and the user's row at the bottom when their label is in neither.
 *
 * Only the list scrolls. On a short screen or with a large font the podium would leave it no room,
 * so there the podium scrolls with it.
 */
@Composable
private fun Rating(rating: RatingVO, tab: RatingTab) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val isPodiumFixed = maxHeight >= MinHeightForFixedPodium * fontScale

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            if (isPodiumFixed) {
                FixedPodiumRating(rating = rating, tab = tab, modifier = Modifier.weight(1f))
            } else {
                ScrollingRating(rating = rating, tab = tab, modifier = Modifier.weight(1f))
            }

            val ownBelow = rating.ownBelow
            if (ownBelow != null) {
                OwnRow(entry = ownBelow, tab = tab)
            }
        }
    }
}

/**
 * The podium above a card whose rows scroll inside it. The podium never moves, but it is
 * scrollable so that pull-to-refresh also starts on it.
 */
@Composable
private fun FixedPodiumRating(rating: RatingVO, tab: RatingTab, modifier: Modifier = Modifier) {
    val shape = AppThemeWrapper.shapes.card

    Column(modifier = modifier.padding(horizontal = AppThemeWrapper.dimens.space4)) {
        RatingPodium(
            entries = rating.podium,
            tab = tab,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .clip(shape),
        ) {
            itemsIndexed(rating.list, key = { _, entry -> entry.labelId }) { index, entry ->
                Box {
                    RatingRow(entry = entry, tab = tab)

                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 1.dp,
                            color = AppThemeWrapper.colors.separator,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollingRating(rating: RatingVO, tab: RatingTab, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        item(key = "podium") {
            RatingPodium(
                entries = rating.podium,
                tab = tab,
                modifier = Modifier
                    .padding(horizontal = AppThemeWrapper.dimens.space4)
                    .padding(bottom = 12.dp),
            )
        }

        itemsIndexed(rating.list, key = { _, entry -> entry.labelId }) { index, entry ->
            GroupedItem(
                position = GroupPosition.of(index, rating.list.size),
                separatorInset = 16.dp,
            ) {
                RatingRow(entry = entry, tab = tab)
            }
        }
    }
}

@Composable
private fun OwnRow(entry: RatingEntryVO, tab: RatingTab) {
    val shape = AppThemeWrapper.shapes.card

    RatingRow(
        entry = entry,
        tab = tab,
        modifier = Modifier
            .padding(horizontal = AppThemeWrapper.dimens.space4)
            .padding(top = 10.dp)
            .clip(shape)
            .border(1.dp, AppThemeWrapper.colors.accent, shape),
    )
}

@Composable
private fun Skeleton() {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppThemeWrapper.dimens.space4)
                .padding(top = 64.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkeletonSteps.forEach { height ->
                SkeletonBlock(
                    width = 120.dp,
                    height = height,
                    shape = AppThemeWrapper.shapes.control,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        repeat(SKELETON_ROWS) { index ->
            SkeletonArtistRow(position = GroupPosition.of(index, SKELETON_ROWS))
        }
    }
}

@Preview(name = "Rating, outside the top", widthDp = 412, heightDp = 917)
@Composable
private fun RatingPreview() {
    RatingPreviewSurface(state = previewState(ownIndex = null))
}

@Preview(name = "Rating, in the list, dark", widthDp = 412, heightDp = 917)
@Composable
private fun RatingInListDarkPreview() {
    RatingPreviewSurface(state = previewState(ownIndex = 6), darkTheme = true)
}

@Preview(name = "Rating, on the podium", widthDp = 412, heightDp = 917)
@Composable
private fun RatingOnPodiumPreview() {
    RatingPreviewSurface(state = previewState(ownIndex = 1))
}

@Preview(name = "Rating, first place, dark", widthDp = 412, heightDp = 917)
@Composable
private fun RatingFirstDarkPreview() {
    RatingPreviewSurface(state = previewState(ownIndex = 0), darkTheme = true)
}

@Preview(name = "Rating, hidden net worth", widthDp = 412, heightDp = 917)
@Composable
private fun RatingHiddenNetWorthPreview() {
    RatingPreviewSurface(
        state = previewState(ownIndex = 5, tab = RatingTab.NetWorth) { it * 520_000 },
    )
}

@Preview(name = "Rating, two labels traded", widthDp = 412, heightDp = 917)
@Composable
private fun RatingFreePlacePreview() {
    val state = previewState(ownIndex = null, tab = RatingTab.TradingProfit) { it * 3_600 }
    val rating = state.rating?.let {
        it.copy(
            podium = it.podium.take(2),
            list = emptyList(),
            ownBelow = it.ownBelow?.copy(isIdle = true),
        )
    }
    RatingPreviewSurface(state = state.copy(rating = rating))
}

@Preview(name = "Rating, nobody traded", widthDp = 412, heightDp = 917)
@Composable
private fun RatingEmptyPreview() {
    RatingPreviewSurface(
        state = previewState(ownIndex = null, tab = RatingTab.Activity)
            .copy(rating = RatingVO(podium = emptyList(), list = emptyList(), ownBelow = null)),
    )
}

@Preview(name = "Rating, refresh failed", widthDp = 412, heightDp = 917)
@Composable
private fun RatingRefreshErrorPreview() {
    RatingPreviewSurface(
        state = previewState(ownIndex = null).copy(refreshError = RequestError.Network),
    )
}

@Preview(name = "Rating, loading", widthDp = 412, heightDp = 917)
@Composable
private fun RatingLoadingPreview() {
    RatingPreviewSurface(state = RatingViewState())
}

@Preview(name = "Rating, error", widthDp = 412, heightDp = 917)
@Composable
private fun RatingErrorPreview() {
    RatingPreviewSurface(state = RatingViewState(isLoading = false, isError = true))
}

@Preview(name = "Rating, Russian, 360dp", widthDp = 360, heightDp = 800, locale = "ru")
@Composable
private fun RatingRussianPreview() {
    RatingPreviewSurface(state = previewState(ownIndex = 2, tab = RatingTab.Activity) { it - 60 })
}

@Preview(
    name = "Rating, German, large font",
    widthDp = 360,
    heightDp = 800,
    locale = "de",
    fontScale = 1.5f,
)
@Composable
private fun RatingLargeFontPreview() {
    RatingPreviewSurface(state = previewState(ownIndex = null))
}

@Preview(name = "Rating, short screen", widthDp = 800, heightDp = 360)
@Composable
private fun RatingShortScreenPreview() {
    RatingPreviewSurface(state = previewState(ownIndex = null))
}

@Composable
private fun RatingPreviewSurface(state: RatingViewState, darkTheme: Boolean = false) {
    AppTheme(darkTheme = darkTheme) {
        RatingContent(state = state, onAction = {}, now = previewCalculatedAt + 25.minutes)
    }
}

private val previewCalculatedAt = Instant.parse("2026-10-26T10:00:00Z")

private val previewLabels = listOf(
    "NG" to "Lagos Sound",
    "IT" to "Tiber Dischi",
    "FR" to "Garonne Records",
    "BR" to "Rio Azul",
    "SE" to "Göta Musik",
    "GB" to "Northside Audio",
    "ES" to "Costa Norte",
    "PL" to "Vistula Beats",
    "JP" to "Minato Records",
    "FI" to "Baltic Tone",
)

private val previewChanges = listOf(1, -1, 0, 3, -1, null, -3, 0, 1, 2)

/**
 * @param ownIndex place of the user's label in the top, from 0; null puts it in place 16
 * @param tab the selected rating
 * @param toValue turns points into a value of that rating
 */
private fun previewState(
    ownIndex: Int?,
    tab: RatingTab = RatingTab.Overall,
    toValue: (Long) -> Long = { it },
): RatingViewState {
    val own = RatingEntryVO(
        labelId = "own",
        position = 16,
        name = "Rhein Valley Records",
        countryCode = "DE",
        value = toValue(38),
        positionChange = 2,
        isMine = true,
        isMasked = tab == RatingTab.NetWorth,
        isIdle = false,
    )
    val top = previewLabels.mapIndexed { index, (countryCode, name) ->
        val isOwn = index == ownIndex
        RatingEntryVO(
            labelId = if (isOwn) own.labelId else name,
            position = index + 1,
            name = if (isOwn) own.name else name,
            countryCode = if (isOwn) own.countryCode else countryCode,
            value = toValue(94L - index * 3),
            positionChange = if (isOwn) own.positionChange else previewChanges[index],
            isMine = isOwn,
            isMasked = isOwn && own.isMasked,
            isIdle = false,
        )
    }
    return RatingViewState(
        isLoading = false,
        tab = tab,
        calculatedAt = previewCalculatedAt,
        rating = RatingVO(
            podium = top.take(3),
            list = top.drop(3),
            ownBelow = own.takeIf { ownIndex == null },
        ),
    )
}
