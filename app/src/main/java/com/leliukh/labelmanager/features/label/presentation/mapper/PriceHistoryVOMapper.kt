package com.leliukh.labelmanager.features.label.presentation.mapper

import com.leliukh.labelmanager.core.formatting.presentation.formatPercentChange
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO

/**
 * The price history as listings show it. A difference under one percent shows as `1%`.
 *
 * @param askingPrice the current asking price of the listing
 * @return the history, or null while the seller has never changed the price
 */
fun PriceChanges.toVO(askingPrice: Long): PriceHistoryVO? {
    if (count == 0) return null
    return PriceHistoryVO(
        initialPrice = initialPrice,
        percent = formatPercentChange(initialPrice, askingPrice, minPercent = 1)
            .takeIf { askingPrice != initialPrice },
        isIncrease = askingPrice > initialPrice,
        changeCount = count,
    )
}
