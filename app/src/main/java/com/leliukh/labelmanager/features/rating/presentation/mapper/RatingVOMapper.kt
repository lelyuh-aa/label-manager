package com.leliukh.labelmanager.features.rating.presentation.mapper

import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.features.rating.domain.models.Rating
import com.leliukh.labelmanager.features.rating.domain.models.RatingEntry
import com.leliukh.labelmanager.features.rating.domain.models.Ratings
import com.leliukh.labelmanager.features.rating.presentation.models.RatingEntryVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab
import com.leliukh.labelmanager.features.rating.presentation.models.RatingVO

private const val PODIUM_SIZE = 3

/**
 * Splits one rating into the podium, the list and the user's own row.
 *
 * The user's net worth is masked while the budget is hidden: together with the roster value it
 * would give the budget away. An empty rating has no own row, as the screen then says that nobody
 * has made a deal.
 *
 * @param tab the rating to show
 * @param isBudgetHidden whether the user hides the budget
 */
fun Ratings.toRatingVO(tab: RatingTab, isBudgetHidden: Boolean): RatingVO {
    val rating = ratingOf(tab)
    val isOwnMasked = isBudgetHidden && tab == RatingTab.NetWorth
    val isOwnIdle = !hasOwnDeals && (tab == RatingTab.TradingProfit || tab == RatingTab.Activity)
    val top = rating.top.map { it.toRatingEntryVO(isOwnMasked, isOwnIdle) }
    return RatingVO(
        podium = top.take(PODIUM_SIZE),
        list = top.drop(PODIUM_SIZE),
        ownBelow = rating.own
            ?.takeIf { top.isNotEmpty() && top.none { entry -> entry.isMine } }
            ?.toRatingEntryVO(isOwnMasked, isOwnIdle),
    )
}

private fun Ratings.ratingOf(tab: RatingTab): Rating = when (tab) {
    RatingTab.Overall -> overall

    RatingTab.NetWorth -> netWorth

    RatingTab.TradingProfit -> tradingProfit

    RatingTab.Activity -> activity
}

private fun RatingEntry.toRatingEntryVO(isOwnMasked: Boolean, isOwnIdle: Boolean) = RatingEntryVO(
    labelId = label.id,
    position = position,
    name = label.name,
    flag = countryFlagEmoji(label.countryCode),
    value = value,
    positionChange = positionChange,
    isMine = isMine,
    isMasked = isMine && isOwnMasked,
    isIdle = isMine && isOwnIdle,
)
