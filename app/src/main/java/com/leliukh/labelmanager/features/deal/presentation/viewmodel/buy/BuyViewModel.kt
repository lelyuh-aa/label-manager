package com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.domain.serverCode
import com.leliukh.labelmanager.core.ui_utils.presentation.messageRes
import com.leliukh.labelmanager.features.deal.domain.interactor.DealInteractor
import com.leliukh.labelmanager.features.deal.presentation.mapper.toRoute
import com.leliukh.labelmanager.features.deal.presentation.models.BuyOfferVO
import com.leliukh.labelmanager.features.deal.presentation.navigation.DealDoneRoute
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.presentation.mapper.toVO
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The buy sheet: one offer against the user's budget, bought on confirmation.
 *
 * It lives as long as the sheet is open, so every opening starts clean. The budget follows the
 * cached label. A confirmation while a purchase is running, or with a budget that is short, is
 * ignored, so a double tap never buys twice.
 *
 * The purchase is sent with the price the user saw. When the seller changed it in the meantime,
 * the server refuses, the listing is loaded again and the sheet shows the old and the new price
 * with the budget after the new one; the user confirms again or cancels. A listing that another
 * label bought first keeps the sheet open with an explanation. Either way the screen underneath
 * is told, so it reloads what it shows.
 *
 * @param offer what is being bought
 * @param dealInteractor buys the artist
 * @param labelInteractor the user's label, for the budget
 */
@HiltViewModel(assistedFactory = BuyViewModel.Factory::class)
class BuyViewModel @AssistedInject constructor(
    @Assisted offer: BuyOfferVO,
    private val dealInteractor: DealInteractor,
    labelInteractor: LabelInteractor,
) : ViewModel() {

    private val mutableState = MutableStateFlow(BuyViewState(offer = offer))
    private val events = Channel<BuyViewEvent>(Channel.BUFFERED)

    val viewState: StateFlow<BuyViewState> = mutableState.asStateFlow()

    val uiEventsFlow: Flow<BuyViewEvent> = events.receiveAsFlow()

    init {
        viewModelScope.launch {
            labelInteractor.observeLabel().filterNotNull().collect { cached ->
                mutableState.update { it.copy(budget = cached.label.budget) }
            }
        }
    }

    /**
     * @param action what the user did
     */
    fun handleUiAction(action: BuyViewAction) {
        when (action) {
            BuyViewAction.ConfirmPurchase -> purchase()
        }
    }

    private fun purchase() {
        val state = mutableState.value
        if (state.isBuying || !state.canAfford) return
        val seen = state.offer
        mutableState.update { it.copy(isBuying = true, errorRes = null) }
        viewModelScope.launch {
            when (val result = dealInteractor.purchase(seen.listingId, seen.askingPrice)) {
                is ApiResult.Success -> events.send(BuyViewEvent.DealDone(result.data.toRoute()))

                is ApiResult.Failure -> when (result.error.serverCode) {
                    ErrorCodeDto.PRICE_CHANGED -> reloadPrice(seen)

                    ErrorCodeDto.LISTING_NOT_AVAILABLE -> listingGone()

                    else -> fail(result.error.messageRes)
                }
            }
        }
    }

    private suspend fun reloadPrice(seen: BuyOfferVO) {
        when (val result = dealInteractor.listingPrice(seen.listingId)) {
            is ApiResult.Success -> {
                val newPrice = result.data.askingPrice
                mutableState.update {
                    it.copy(
                        offer = it.offer.copy(
                            askingPrice = newPrice,
                            priceHistory = result.data.priceChanges.toVO(newPrice),
                        ),
                        previousPrice = seen.askingPrice.takeIf { old -> old != newPrice },
                        isBuying = false,
                    )
                }
                events.send(BuyViewEvent.ListingChanged)
            }

            is ApiResult.Failure -> when (result.error.serverCode) {
                ErrorCodeDto.NOT_FOUND, ErrorCodeDto.LISTING_NOT_AVAILABLE -> listingGone()

                else -> fail(result.error.messageRes)
            }
        }
    }

    private suspend fun listingGone() {
        fail(R.string.market_buy_gone)
        events.send(BuyViewEvent.ListingChanged)
    }

    private fun fail(@StringRes errorRes: Int) {
        mutableState.update { it.copy(isBuying = false, errorRes = errorRes) }
    }

    /** Creates the view model for one offer. */
    @AssistedFactory
    interface Factory {

        /** @param offer what is being bought */
        fun create(offer: BuyOfferVO): BuyViewModel
    }
}

/**
 * @property offer what is being bought, with the asking price as last loaded
 * @property budget the user's budget now; null until the label is loaded
 * @property previousPrice the price the user saw before the seller last changed it; null while
 *   the price is the one the sheet opened with
 * @property isBuying whether the purchase, or the reload after a price change, is running
 * @property errorRes why the last attempt failed
 */
data class BuyViewState(
    val offer: BuyOfferVO,
    val budget: Long? = null,
    val previousPrice: Long? = null,
    val isBuying: Boolean = false,
    @param:StringRes val errorRes: Int? = null,
) {

    /** Budget left after paying; negative when the budget is short, null while it is unknown. */
    val budgetAfter: Long?
        get() = budget?.minus(offer.askingPrice)

    /** Whether the budget is known and covers the asking price. */
    val canAfford: Boolean
        get() = budgetAfter?.let { it >= 0 } == true
}

/** What the user did on the buy sheet. */
sealed interface BuyViewAction {

    data object ConfirmPurchase : BuyViewAction
}

/** One-off results of the buy sheet for the screen underneath. */
sealed interface BuyViewEvent {

    /** @property route what the deal-done moment shows */
    data class DealDone(val route: DealDoneRoute) : BuyViewEvent

    /** The listing changed under the sheet: its price changed, or another label bought it first. */
    data object ListingChanged : BuyViewEvent
}
