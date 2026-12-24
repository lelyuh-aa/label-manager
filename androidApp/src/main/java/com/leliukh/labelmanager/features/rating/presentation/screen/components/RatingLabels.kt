package com.leliukh.labelmanager.features.rating.presentation.screen.components

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.core.design_system.presentation.components.money.DeltaLabel
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.formatMoneyCompact
import com.leliukh.labelmanager.core.formatting.presentation.maskedMoney
import com.leliukh.labelmanager.features.rating.presentation.models.RatingEntryVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab
import kotlin.math.abs

/** Name of the rating on its chip. */
@get:StringRes
val RatingTab.labelRes: Int
    get() = when (this) {
        RatingTab.Overall -> R.string.rating_overall

        RatingTab.NetWorth -> R.string.rating_net_worth

        RatingTab.TradingProfit -> R.string.rating_trading_profit

        RatingTab.Activity -> R.string.rating_activity
    }

/**
 * What a label is rated by, e.g. "78", "$14.24M", "+$750K" or "6 deals". Screen readers hear the
 * unit of the points too.
 *
 * @param entry the label
 * @param tab the rating, which decides the unit
 * @param style text style
 * @param color text color
 * @param modifier modifier of the text
 */
@Composable
fun RatingValue(
    entry: RatingEntryVO,
    tab: RatingTab,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val count = entry.value.toInt()
    val text = when (tab) {
        RatingTab.Overall -> count.toString()

        RatingTab.NetWorth ->
            if (entry.isMasked) maskedMoney() else formatMoneyCompact(entry.value)

        RatingTab.TradingProfit ->
            (if (entry.value > 0) "+" else "") + formatMoneyCompact(entry.value)

        RatingTab.Activity -> pluralStringResource(R.plurals.rating_deals, count, count)
    }
    val description = when {
        entry.isMasked -> stringResource(R.string.common_amount_hidden)

        tab == RatingTab.Overall -> pluralStringResource(R.plurals.rating_points, count, count)

        else -> text
    }

    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier.semantics { contentDescription = description },
    )
}

/**
 * Places gained or lost in 7 days: an arrow with the number, a dash for none, "New" for a label
 * younger than that.
 *
 * @param change places gained, negative when the label fell; null for a new label
 * @param modifier modifier of the label
 */
@Composable
fun PositionChange(change: Int?, modifier: Modifier = Modifier) {
    val unchanged = stringResource(R.string.rating_unchanged)

    when (change) {
        null -> Text(
            text = stringResource(R.string.rating_new),
            style = AppThemeWrapper.typography.caption,
            color = AppThemeWrapper.colors.accentText,
            modifier = modifier,
        )

        0 -> Text(
            text = "–",
            style = AppThemeWrapper.typography.moneySmall,
            color = AppThemeWrapper.colors.textSecondary,
            modifier = modifier.semantics { contentDescription = unchanged },
        )

        else -> DeltaLabel(
            text = abs(change).toString(),
            isIncrease = change > 0,
            modifier = modifier,
        )
    }
}
