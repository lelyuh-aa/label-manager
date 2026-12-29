package com.leliukh.labelmanager.features.market.presentation.screen.market

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.market_chip_artist_country
import com.leliukh.labelmanager.shared.ui.resources.market_chip_favorites
import com.leliukh.labelmanager.shared.ui.resources.market_chip_label_country
import com.leliukh.labelmanager.shared.ui.resources.market_chip_price_from
import com.leliukh.labelmanager.shared.ui.resources.market_chip_price_range
import com.leliukh.labelmanager.shared.ui.resources.market_chip_price_up_to
import com.leliukh.labelmanager.shared.ui.resources.market_sort_newest
import com.leliukh.labelmanager.shared.ui.resources.market_sort_price_ascending
import com.leliukh.labelmanager.shared.ui.resources.market_sort_price_descending
import com.leliukh.labelmanager.core.formatting.presentation.countryDisplayName
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.core.formatting.presentation.formatMoneyCompact
import com.leliukh.labelmanager.features.market.domain.models.ListingSort
import com.leliukh.labelmanager.features.market.presentation.models.FilterChipVO
import com.leliukh.labelmanager.features.label.presentation.models.titleRes

/**
 * A price range in words, e.g. "Up to $2M"; null when neither end is set.
 *
 * @param minPrice lowest price
 * @param maxPrice highest price
 */
@Composable
internal fun priceLabel(minPrice: Long?, maxPrice: Long?): String? = when {
    minPrice != null && maxPrice != null -> stringResource(
        Res.string.market_chip_price_range,
        formatMoneyCompact(minPrice),
        formatMoneyCompact(maxPrice),
    )

    minPrice != null ->
        stringResource(Res.string.market_chip_price_from, formatMoneyCompact(minPrice))

    maxPrice != null ->
        stringResource(Res.string.market_chip_price_up_to, formatMoneyCompact(maxPrice))

    else -> null
}

/** Label of an active filter chip. */
@Composable
internal fun FilterChipVO.label(): String = when (this) {
    is FilterChipVO.Price -> priceLabel(minPrice, maxPrice).orEmpty()

    is FilterChipVO.GenreChip -> stringResource(genre.titleRes)

    is FilterChipVO.ArtistCountry ->
        stringResource(
            Res.string.market_chip_artist_country,
            countryFlagEmoji(countryCode),
            countryDisplayName(countryCode),
        )

    is FilterChipVO.LabelCountry ->
        stringResource(
            Res.string.market_chip_label_country,
            countryFlagEmoji(countryCode),
            countryDisplayName(countryCode),
        )

    FilterChipVO.FavoritesOnly -> stringResource(Res.string.market_chip_favorites)
}

/** Label of a sort order. */
@Composable
internal fun ListingSort.label(): String = stringResource(
    when (this) {
        ListingSort.Newest -> Res.string.market_sort_newest

        ListingSort.PriceAscending -> Res.string.market_sort_price_ascending

        ListingSort.PriceDescending -> Res.string.market_sort_price_descending
    },
)
