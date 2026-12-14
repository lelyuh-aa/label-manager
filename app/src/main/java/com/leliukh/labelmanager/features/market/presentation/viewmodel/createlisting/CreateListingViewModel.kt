package com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.contract.rules.ContractLimits
import com.leliukh.labelmanager.core.formatting.presentation.countryDisplayName
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.core.network.domain.onFailure
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.core.network.domain.serverCode
import com.leliukh.labelmanager.core.ui_utils.presentation.messageRes
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.mapper.initials
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private const val KEY_PRICE = "price"
private const val MAX_PRICE_DIGITS = 10
private const val ARTIST_ID = "artistId"
private const val LISTING_ID = "listingId"

/** Markups offered as quick prices, in percent above the market value. */
private val QUICK_MARKUPS = listOf(0, 10, 25, 50)

/**
 * Sell an artist, step two: the asking price. Starts at the market value; quick prices add a
 * markup; the price is compared with the value as it is typed. Listing closes the sell flow.
 *
 * With a [listingId] it changes the price of the artist's open listing instead: it starts at
 * the current asking price, which cannot be saved again. The screen closes when the artist is
 * not on the market with that listing any more.
 *
 * @param artistId id of the artist
 * @param listingId id of the listing whose price changes; null to list the artist
 * @param marketInteractor creates the listing or changes its price
 * @param labelInteractor the cached roster the artist comes from
 * @param savedStateHandle keeps the typed price
 */
@HiltViewModel(assistedFactory = CreateListingViewModel.Factory::class)
class CreateListingViewModel @AssistedInject constructor(
    @Assisted(ARTIST_ID) private val artistId: String,
    @Assisted(LISTING_ID) private val listingId: String?,
    private val marketInteractor: MarketInteractor,
    private val labelInteractor: LabelInteractor,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val mutableState = MutableStateFlow(CreateListingViewState())
    private val events = Channel<CreateListingViewEvent>(Channel.BUFFERED)

    val viewState: StateFlow<CreateListingViewState> = mutableState.asStateFlow()

    val uiEventsFlow: Flow<CreateListingViewEvent> = events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val artist = labelInteractor.cachedLabel()?.label?.artists?.find { it.id == artistId }
            if (artist == null || artist.listing?.id != listingId) {
                events.trySend(CreateListingViewEvent.Close(isSaved = false))
                return@launch
            }
            val currentPrice = artist.listing?.askingPrice
            val price = savedStateHandle[KEY_PRICE] ?: currentPrice ?: artist.marketValue
            mutableState.value = CreateListingViewState(
                isLoading = false,
                fullName = "${artist.firstName} ${artist.lastName}",
                initials = artist.initials,
                genre = artist.genre,
                flag = countryFlagEmoji(artist.countryCode),
                countryName = countryDisplayName(artist.countryCode),
                age = artist.age,
                birthDate = artist.birthDate,
                marketValue = artist.marketValue,
                currentPrice = currentPrice,
                quickPrices = QUICK_MARKUPS.map { markup ->
                    QuickPriceVO(markup, artist.marketValue * (100 + markup) / 100)
                },
            ).withPrice(price)
        }
    }

    /**
     * @param action what the user did
     */
    fun handleUiAction(action: CreateListingViewAction) {
        when (action) {
            is CreateListingViewAction.PriceTyped -> {
                val digits = action.text.filter(Char::isDigit).take(MAX_PRICE_DIGITS)
                setPrice(digits.toLongOrNull())
            }

            is CreateListingViewAction.QuickPriceChosen -> setPrice(action.price)

            CreateListingViewAction.Submit -> submit()

            CreateListingViewAction.Cancel ->
                events.trySend(CreateListingViewEvent.Close(isSaved = false))
        }
    }

    private fun setPrice(price: Long?) {
        savedStateHandle[KEY_PRICE] = price
        mutableState.update { it.withPrice(price).copy(errorRes = null) }
    }

    private fun submit() {
        val state = mutableState.value
        val price = state.price ?: return
        if (!state.canSubmit || state.isSubmitting) return
        mutableState.update { it.copy(isSubmitting = true, errorRes = null) }
        viewModelScope.launch {
            val result = if (listingId != null) {
                marketInteractor.changePrice(listingId, price)
            } else {
                marketInteractor.createListing(artistId, price)
            }
            result
                .onSuccess { events.trySend(CreateListingViewEvent.Close(isSaved = true)) }
                .onFailure { error ->
                    val errorRes = when (error.serverCode) {
                        ErrorCodeDto.ARTIST_ALREADY_LISTED -> R.string.create_listing_already_listed

                        ErrorCodeDto.PRICE_CHANGE_TOO_SOON -> R.string.change_price_too_soon

                        ErrorCodeDto.LISTING_NOT_AVAILABLE, ErrorCodeDto.NOT_FOUND ->
                            R.string.change_price_gone

                        else -> error.messageRes
                    }
                    mutableState.update { it.copy(isSubmitting = false, errorRes = errorRes) }
                }
        }
    }

    /** Creates the view model for one artist. */
    @AssistedFactory
    interface Factory {

        /**
         * @param artistId id of the artist
         * @param listingId id of the listing whose price changes; null to list the artist
         */
        fun create(
            @Assisted(ARTIST_ID) artistId: String,
            @Assisted(LISTING_ID) listingId: String?,
        ): CreateListingViewModel
    }
}

/**
 * @property isLoading whether the artist is still being read from the cache
 * @property fullName first and last name
 * @property initials letters for the avatar
 * @property genre playing genre
 * @property flag flag emoji of the nationality
 * @property countryName localised nationality
 * @property age age in full years
 * @property birthDate date of birth
 * @property marketValue market value in whole US dollars
 * @property currentPrice asking price of the listing whose price changes; null when listing
 * @property quickPrices prices offered with one tap
 * @property price the asking price; null while the field is empty
 * @property isPriceValid whether [price] is within the limits of the API
 * @property isSubmitting whether the listing request is running
 * @property errorRes why the last attempt failed
 */
data class CreateListingViewState(
    val isLoading: Boolean = true,
    val fullName: String = "",
    val initials: String = "",
    val genre: Genre = Genre.Pop,
    val flag: String = "",
    val countryName: String = "",
    val age: Int = 0,
    val birthDate: LocalDate = LocalDate(2000, 1, 1),
    val marketValue: Long = 0,
    val currentPrice: Long? = null,
    val quickPrices: List<QuickPriceVO> = emptyList(),
    val price: Long? = null,
    val isPriceValid: Boolean = false,
    val isSubmitting: Boolean = false,
    @param:StringRes val errorRes: Int? = null,
) {

    /** The price minus the market value; positive above the value. */
    val difference: Long
        get() = (price ?: 0) - marketValue

    /** Whether the price of an open listing is being changed, not a new listing created. */
    val isChangingPrice: Boolean
        get() = currentPrice != null

    /** Whether [price] can be saved: valid, and new when the price of a listing changes. */
    val canSubmit: Boolean
        get() = isPriceValid && price != currentPrice

    /**
     * @param price the new asking price
     */
    fun withPrice(price: Long?): CreateListingViewState = copy(
        price = price,
        isPriceValid = price != null &&
            price in ContractLimits.MIN_ASKING_PRICE..ContractLimits.MAX_ASKING_PRICE,
    )
}

/**
 * A price offered with one tap.
 *
 * @property markupPercent how far above the market value, in percent; zero for the value itself
 * @property price the price
 */
data class QuickPriceVO(
    val markupPercent: Int,
    val price: Long,
)

/** What the user does when setting the asking price. */
sealed interface CreateListingViewAction {

    /** @property text the new text of the price field */
    data class PriceTyped(val text: String) : CreateListingViewAction

    /** @property price the tapped quick price */
    data class QuickPriceChosen(val price: Long) : CreateListingViewAction

    data object Submit : CreateListingViewAction

    data object Cancel : CreateListingViewAction
}

/** One-off results of setting the asking price. */
sealed interface CreateListingViewEvent {

    /** @property isSaved whether the artist was put on the market or the new price saved */
    data class Close(val isSaved: Boolean) : CreateListingViewEvent
}
