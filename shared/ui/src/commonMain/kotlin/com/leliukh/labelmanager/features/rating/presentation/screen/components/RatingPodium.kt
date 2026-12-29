package com.leliukh.labelmanager.features.rating.presentation.screen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.rating_free_place
import com.leliukh.labelmanager.shared.ui.resources.rating_free_place_hint
import com.leliukh.labelmanager.shared.ui.resources.rating_you
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.features.rating.presentation.models.RatingEntryVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab

private val StepOrder = listOf(1, 0, 2)

/**
 * The best three labels on steps, the first in the middle. Labels that share a position stand
 * equally high.
 *
 * The solid accent step is the user's own and carries a "You" tag; first place is told by its
 * height and number. A step nobody has taken invites the user to make a deal.
 *
 * @param entries the labels, best first; at most three
 * @param tab the shown rating
 * @param modifier modifier of the podium
 */
@Composable
internal fun RatingPodium(entries: List<RatingEntryVO>, tab: RatingTab, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true },
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StepOrder.forEach { index ->
            val stepModifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { traversalIndex = index.toFloat() }
            val entry = entries.getOrNull(index)

            if (entry != null) {
                TakenStep(entry = entry, tab = tab, modifier = stepModifier)
            } else {
                FreeStep(position = index + 1, modifier = stepModifier)
            }
        }
    }
}

@Composable
private fun TakenStep(entry: RatingEntryVO, tab: RatingTab, modifier: Modifier = Modifier) {
    val colors = AppThemeWrapper.colors
    val typography = AppThemeWrapper.typography
    val content = if (entry.isMine) colors.onAccent else colors.accentText

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (entry.isMine) {
            Text(
                text = stringResource(Res.string.rating_you),
                style = typography.caption,
                color = colors.onAccent,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .clip(AppThemeWrapper.shapes.pill)
                    .background(colors.accent)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }

        Text(text = countryFlagEmoji(entry.countryCode), fontSize = 28.sp)

        Text(
            text = entry.name,
            style = typography.callout,
            color = if (entry.isMine) colors.accentText else colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        PositionChange(change = entry.positionChange, modifier = Modifier.padding(vertical = 4.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppThemeWrapper.shapes.control)
                .background(if (entry.isMine) colors.accent else colors.accentSoft)
                .heightIn(min = stepHeight(entry.position))
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = entry.position.toString(), style = typography.moneyLarge, color = content)

            RatingValue(entry = entry, tab = tab, style = typography.moneySmall, color = content)
        }
    }
}

@Composable
private fun FreeStep(position: Int, modifier: Modifier = Modifier) {
    val colors = AppThemeWrapper.colors
    val typography = AppThemeWrapper.typography

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(Res.string.rating_free_place),
            style = typography.callout,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )

        Text(
            text = stringResource(Res.string.rating_free_place_hint),
            style = typography.caption,
            color = colors.accentText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 4.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .dashedBorder(colors.textSecondary)
                .heightIn(min = stepHeight(position))
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = position.toString(),
                style = typography.moneyLarge,
                color = colors.textSecondary,
            )
        }
    }
}

private fun stepHeight(position: Int): Dp = when (position) {
    1 -> 108.dp

    2 -> 84.dp

    else -> 64.dp
}

private fun Modifier.dashedBorder(color: Color): Modifier = drawBehind {
    val width = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(16.dp.toPx()),
        style = Stroke(
            width = width,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
        ),
    )
}

@ThemePreviews
@Composable
private fun RatingPodiumPreview() {
    val first = RatingEntryVO(
        labelId = "label-2",
        position = 1,
        name = "Lagos Sound",
        countryCode = "NG",
        value = 8,
        positionChange = 1,
        isMine = false,
        isMasked = false,
        isIdle = false,
    )
    val own = first.copy(
        labelId = "label-1",
        name = "Rhein Valley Records",
        countryCode = "DE",
        isMine = true,
    )

    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            RatingPodium(
                entries = listOf(first, own, first.copy(position = 3, value = 5)),
                tab = RatingTab.Activity,
            )

            RatingPodium(entries = listOf(own), tab = RatingTab.Activity)
        }
    }
}
