package com.leliukh.labelmanager.features.label.presentation.mapper

import com.leliukh.labelmanager.core.math.presentation.percentChange
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO

/**
 * The price history as listings show it. A difference under one percent counts as 1 percent.
 *
 * @param askingPrice the current asking price of the listing
 * @return the history, or null while the seller has never changed the price
 */
internal fun PriceChanges.toVO(askingPrice: Long): PriceHistoryVO? {
    if (count == 0) return null
    return PriceHistoryVO(
        initialPrice = initialPrice,
        percent = percentChange(initialPrice, askingPrice, minPercent = 1)
            .takeIf { askingPrice != initialPrice },
        isIncrease = askingPrice > initialPrice,
        changeCount = count,
    )
}
