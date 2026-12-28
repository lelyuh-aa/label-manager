package com.leliukh.labelmanager.features.rating.presentation.screen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.rating_idle
import com.leliukh.labelmanager.shared.ui.resources.rating_you
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.features.rating.presentation.models.RatingEntryVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab

/** Room for a two-digit place, so that the flags line up at any font size. */
private val PositionWidth = 22.sp

/**
 * A label's row: its place, name, position change and value. The user's label is tinted with the
 * accent; without deals it says so instead of showing its place.
 *
 * @param entry the label
 * @param tab the shown rating
 * @param modifier modifier of the row
 */
@Composable
internal fun RatingRow(entry: RatingEntryVO, tab: RatingTab, modifier: Modifier = Modifier) {
    val colors = AppThemeWrapper.colors
    val typography = AppThemeWrapper.typography
    val you = stringResource(Res.string.rating_you)
    val positionWidth = with(LocalDensity.current) { PositionWidth.toDp() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .then(if (entry.isMine) Modifier.background(colors.accentSoft) else Modifier)
            .semantics(mergeDescendants = true) { if (entry.isMine) stateDescription = you }
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = if (entry.isIdle) "–" else entry.position.toString(),
            style = typography.money,
            color = if (entry.isMine) colors.accentText else colors.textSecondary,
            modifier = Modifier.widthIn(min = positionWidth),
        )

        Text(text = countryFlagEmoji(entry.countryCode), style = typography.body)

        Text(
            text = entry.name,
            style = typography.bodyMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (entry.isIdle) {
            Text(
                text = stringResource(Res.string.rating_idle),
                style = typography.subhead,
                color = colors.textSecondary,
            )
        } else {
            PositionChange(change = entry.positionChange)

            RatingValue(
                entry = entry,
                tab = tab,
                style = typography.money,
                color = colors.textPrimary,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun RatingRowPreview() {
    val entry = RatingEntryVO(
        labelId = "label-1",
        position = 4,
        name = "Rio Azul",
        countryCode = "BR",
        value = 12_400_000,
        positionChange = 3,
        isMine = false,
        isMasked = false,
        isIdle = false,
    )
    val own = entry.copy(position = 16, name = "Rhein Valley Records", countryCode = "DE", isMine = true)

    val rows = listOf(
        entry to RatingTab.NetWorth,
        entry.copy(positionChange = 0) to RatingTab.TradingProfit,
        entry.copy(value = 1, positionChange = null) to RatingTab.Activity,
        own.copy(isMasked = true, positionChange = -2) to RatingTab.NetWorth,
        own.copy(isIdle = true) to RatingTab.Activity,
    )

    PreviewSurface {
        Column {
            rows.forEach { (row, tab) -> RatingRow(entry = row, tab = tab) }
        }
    }
}
