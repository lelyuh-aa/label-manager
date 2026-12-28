package com.leliukh.labelmanager.features.deal.presentation.screen.buy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.artist_age
import com.leliukh.labelmanager.shared.ui.resources.market_buy_after
import com.leliukh.labelmanager.shared.ui.resources.market_buy_budget
import com.leliukh.labelmanager.shared.ui.resources.market_buy_cancel
import com.leliukh.labelmanager.shared.ui.resources.market_buy_confirm
import com.leliukh.labelmanager.shared.ui.resources.market_buy_confirm_new_price
import com.leliukh.labelmanager.shared.ui.resources.market_buy_gone
import com.leliukh.labelmanager.shared.ui.resources.market_buy_not_now
import com.leliukh.labelmanager.shared.ui.resources.market_buy_note
import com.leliukh.labelmanager.shared.ui.resources.market_buy_price
import com.leliukh.labelmanager.shared.ui.resources.market_buy_price_changed
import com.leliukh.labelmanager.shared.ui.resources.market_buy_short
import com.leliukh.labelmanager.shared.ui.resources.market_buy_short_label
import com.leliukh.labelmanager.shared.ui.resources.market_sell_artist
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.components.button.AppButton
import com.leliukh.labelmanager.core.design_system.presentation.components.button.AppButtonStyle
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.Banner
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.BannerTone
import com.leliukh.labelmanager.core.design_system.presentation.components.artist.ArtistAvatar
import com.leliukh.labelmanager.core.design_system.presentation.components.sheet.AppBottomSheet
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.core.formatting.presentation.formatMoney
import com.leliukh.labelmanager.core.ui_utils.presentation.CollectEvents
import com.leliukh.labelmanager.core.ui_utils.presentation.messageRes
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.deal.presentation.models.DealDoneVO
import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyError
import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyViewAction
import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyViewEvent
import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyViewModel
import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyViewState
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO
import com.leliukh.labelmanager.features.label.presentation.models.colors
import com.leliukh.labelmanager.features.label.presentation.models.nameRes
import com.leliukh.labelmanager.features.label.presentation.models.shortLabelRes
import com.leliukh.labelmanager.features.label.presentation.screen.components.PriceHistoryLabel
import kotlin.math.abs
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Confirmation before buying another label's artist, with its own [BuyViewModel].
 *
 * The view model is scoped to this sheet: it survives a rotation and is cleared when the sheet
 * leaves the screen, so the next opening, or another offer, starts clean. A screen shows the
 * sheet while an offer is open and closes it on [onDismiss], [onSell] or [onDealDone].
 *
 * @param offer what is being bought
 * @param onDealDone called after the purchase with what the deal-done moment shows
 * @param onListingChanged called when the listing changed under the sheet: its price changed or
 *   another label bought it first; the sheet stays open
 * @param onSell opens the sell flow, when the budget is short
 * @param onDismiss closes the sheet
 */
@Composable
internal fun BuySheet(
    offer: BuyOfferVO,
    onDealDone: (DealDoneVO) -> Unit,
    onListingChanged: () -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit,
) {
    key(offer.listingId) {
        BuySheetHost(offer, onDealDone, onListingChanged, onSell, onDismiss)
    }
}

@Composable
private fun BuySheetHost(
    offer: BuyOfferVO,
    onDealDone: (DealDoneVO) -> Unit,
    onListingChanged: () -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit,
) {
    CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
        val viewModel = koinViewModel<BuyViewModel> { parametersOf(offer) }
        val state by viewModel.viewState.collectAsStateWithLifecycle()

        CollectEvents(viewModel.uiEventsFlow) { event ->
            when (event) {
                is BuyViewEvent.DealDone -> onDealDone(event.deal)

                BuyViewEvent.ListingChanged -> onListingChanged()
            }
        }

        BuySheetContent(
            state = state,
            onConfirm = { viewModel.handleUiAction(BuyViewAction.ConfirmPurchase) },
            onSell = onSell,
            onDismiss = onDismiss,
        )
    }
}

/**
 * The sheet itself; nothing shows until the budget is known.
 *
 * @param state what to show
 * @param onConfirm buys the artist
 * @param onSell opens the sell flow, when the budget is short
 * @param onDismiss closes the sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuySheetContent(
    state: BuyViewState,
    onConfirm: () -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit,
) {
    val budget = state.budget ?: return

    AppBottomSheet(onDismiss = onDismiss) {
        BuySheetBody(
            state = state,
            budget = budget,
            onConfirm = onConfirm,
            onSell = onSell,
            onDismiss = onDismiss,
        )
    }
}

/**
 * The artist, the budget now, the price and the budget after. When the budget is short the sheet
 * says by how much and offers to sell an artist instead. After the seller changed the price it
 * names the old and the new one, and the user confirms the new price.
 *
 * @param state what to show
 * @param budget the user's budget now
 * @param onConfirm buys the artist
 * @param onSell opens the sell flow, when the budget is short
 * @param onDismiss closes the sheet
 */
@Composable
private fun BuySheetBody(
    state: BuyViewState,
    budget: Long,
    onConfirm: () -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit,
) {
    val budgetAfter = budget - state.offer.askingPrice
    val offer = state.offer
    val colors = AppThemeWrapper.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ArtistAvatar(
                initials = offer.initials,
                badge = stringResource(offer.genre.shortLabelRes),
                colors = offer.genre.colors,
                size = 64.dp,
            )

            Text(
                text = offer.fullName,
                style = AppThemeWrapper.typography.title,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 6.dp),
            )

            Text(
                text = "${countryFlagEmoji(offer.countryCode)} ${stringResource(offer.genre.nameRes)} · " +
                    pluralStringResource(Res.plurals.artist_age, offer.age, offer.age) +
                    " · ${offer.sellerName}",
                style = AppThemeWrapper.typography.subhead,
                color = colors.textSecondary,
            )
        }

        Column(
            modifier = Modifier
                .padding(top = 20.dp)
                .fillMaxWidth()
                .background(colors.fill, AppThemeWrapper.shapes.card)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            AmountRow(
                label = stringResource(Res.string.market_buy_budget),
                amount = formatMoney(budget),
            )

            AmountRow(
                label = stringResource(Res.string.market_buy_price),
                amount = "−${formatMoney(offer.askingPrice)}",
                priceHistory = offer.priceHistory,
            )

            HorizontalDivider(thickness = 1.dp, color = colors.separator)

            AmountRow(
                label = stringResource(
                    if (state.canAfford) {
                        Res.string.market_buy_after
                    } else {
                        Res.string.market_buy_short_label
                    },
                ),
                amount = formatMoney(abs(budgetAfter)),
                color = if (state.canAfford) colors.textPrimary else colors.negative,
                isBold = true,
            )
        }

        val previousPrice = state.previousPrice
        if (previousPrice != null) {
            Banner(
                message = stringResource(
                    Res.string.market_buy_price_changed,
                    formatMoney(previousPrice),
                    formatMoney(offer.askingPrice),
                ),
                tone = BannerTone.Warning,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        val error = state.error
        if (error != null) {
            Banner(
                message = stringResource(error.messageRes),
                tone = BannerTone.Error,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        Row(
            modifier = Modifier.padding(top = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (state.canAfford) AppIcons.TrendingUp else AppIcons.Info,
                contentDescription = null,
                tint = if (state.canAfford) colors.positive else colors.negative,
                modifier = Modifier.size(18.dp),
            )

            Text(
                text = if (state.canAfford) {
                    stringResource(Res.string.market_buy_note)
                } else {
                    stringResource(Res.string.market_buy_short, formatMoney(abs(budgetAfter)))
                },
                style = AppThemeWrapper.typography.subhead,
                color = colors.textSecondary,
            )
        }

        Column(
            modifier = Modifier.padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.canAfford) {
                AppButton(
                    text = stringResource(
                        if (state.previousPrice != null) {
                            Res.string.market_buy_confirm_new_price
                        } else {
                            Res.string.market_buy_confirm
                        },
                    ),
                    onClick = onConfirm,
                    isLoading = state.isBuying,
                )

                AppButton(
                    text = stringResource(Res.string.market_buy_cancel),
                    onClick = onDismiss,
                    style = AppButtonStyle.Secondary,
                    enabled = !state.isBuying,
                )
            } else {
                AppButton(text = stringResource(Res.string.market_sell_artist), onClick = onSell)

                AppButton(
                    text = stringResource(Res.string.market_buy_not_now),
                    onClick = onDismiss,
                    style = AppButtonStyle.Secondary,
                )
            }
        }
    }
}

/**
 * A line of the amounts box.
 *
 * @param label what the amount is
 * @param amount the formatted amount
 * @param color color of the amount
 * @param isBold whether the amount is the result, in a larger style
 * @param priceHistory how a listing's price moved, shown under the amount
 */
@Composable
private fun AmountRow(
    label: String,
    amount: String,
    color: Color = AppThemeWrapper.colors.textPrimary,
    isBold: Boolean = false,
    priceHistory: PriceHistoryVO? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = AppThemeWrapper.typography.callout,
            color = AppThemeWrapper.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                style = if (isBold) {
                    AppThemeWrapper.typography.moneyLarge
                } else {
                    AppThemeWrapper.typography.money
                },
                color = color,
            )

            priceHistory?.let { PriceHistoryLabel(history = it) }
        }
    }
}

/** The banner text for this failure. */
private val BuyError.messageRes: StringResource
    get() = when (this) {
        BuyError.ListingGone -> Res.string.market_buy_gone

        is BuyError.Request -> error.messageRes
    }

@ThemePreviews
@Composable
private fun BuySheetPreview() {
    BuySheetPreviewSurface(BuyViewState(offer = previewOffer, budget = 3_000_000))
}

@ThemePreviews
@Composable
private fun BuySheetShortPreview() {
    BuySheetPreviewSurface(BuyViewState(offer = previewOffer, budget = 900_000))
}

@ThemePreviews
@Composable
private fun BuySheetBuyingPreview() {
    BuySheetPreviewSurface(BuyViewState(offer = previewOffer, budget = 3_000_000, isBuying = true))
}

@ThemePreviews
@Composable
private fun BuySheetPriceChangedPreview() {
    BuySheetPreviewSurface(
        BuyViewState(
            offer = previewOffer.copy(
                askingPrice = 1_600_000,
                priceHistory = PriceHistoryVO(
                    initialPrice = 1_450_000,
                    percent = 10,
                    isIncrease = true,
                    changeCount = 1,
                ),
            ),
            budget = 3_000_000,
            previousPrice = 1_450_000,
        ),
    )
}

@ThemePreviews
@Composable
private fun BuySheetGonePreview() {
    BuySheetPreviewSurface(
        BuyViewState(offer = previewOffer, budget = 3_000_000, error = BuyError.ListingGone),
    )
}

@Composable
private fun BuySheetPreviewSurface(state: BuyViewState) {
    PreviewSurface {
        BuySheetBody(
            state = state,
            budget = checkNotNull(state.budget),
            onConfirm = {},
            onSell = {},
            onDismiss = {},
        )
    }
}

private val previewOffer = BuyOfferVO(
    listingId = "p1",
    fullName = "Chidi Okafor",
    initials = "CO",
    genre = Genre.HipHop,
    countryCode = "NG",
    age = 24,
    sellerName = "Lagos Sound",
    askingPrice = 1_450_000,
    priceHistory = null,
)
