package com.leliukh.labelmanager.features.label.presentation.screen.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.listing_price_changes
import com.leliukh.labelmanager.shared.ui.resources.listing_price_from_initial
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.components.money.DeltaLabel
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.formatMoney
import com.leliukh.labelmanager.core.formatting.presentation.formatPercent
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO

/**
 * How a listing's price moved since listing: the difference from the initial price with an
 * arrow, green up and red down, and the number of changes in a neutral color, e.g.
 * "↓ 7% · 2 changes". The count stays neutral because the changes may have gone either way.
 * Without a difference, when the price is back at the initial one, only the count shows.
 *
 * @param history the price history
 * @param modifier modifier of the label
 * @param showsInitialPrice whether to name the initial price, e.g. "↓ 7% from $1,450,000 ·
 * 2 changes", where there is room for it
 */
@Composable
internal fun PriceHistoryLabel(
    history: PriceHistoryVO,
    modifier: Modifier = Modifier,
    showsInitialPrice: Boolean = false,
) {
    val changes = pluralStringResource(
        Res.plurals.listing_price_changes,
        history.changeCount,
        history.changeCount,
    )
    val details = when {
        history.percent == null -> changes

        showsInitialPrice -> stringResource(
            Res.string.listing_price_from_initial,
            formatMoney(history.initialPrice),
        ) + " · $changes"

        else -> "· $changes"
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val percent = history.percent
        if (percent != null) {
            DeltaLabel(text = formatPercent(percent), isIncrease = history.isIncrease)
        }

        Text(
            text = details,
            style = AppThemeWrapper.typography.moneySmall,
            color = AppThemeWrapper.colors.textSecondary,
            maxLines = 1,
        )
    }
}

@ThemePreviews
@Composable
private fun PriceHistoryLabelPreview() {
    val down = PriceHistoryVO(
        initialPrice = 1_450_000,
        percent = 7,
        isIncrease = false,
        changeCount = 2,
    )

    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PriceHistoryLabel(history = down)

            PriceHistoryLabel(
                history = down.copy(percent = 5, isIncrease = true, changeCount = 1),
            )

            PriceHistoryLabel(history = down.copy(percent = null, changeCount = 3))

            PriceHistoryLabel(history = down, showsInitialPrice = true)
        }
    }
}
