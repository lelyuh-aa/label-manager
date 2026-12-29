package com.leliukh.labelmanager.features.rating.presentation.screen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.rating_card_best
import com.leliukh.labelmanager.shared.ui.resources.rating_card_hint
import com.leliukh.labelmanager.shared.ui.resources.rating_card_idle
import com.leliukh.labelmanager.shared.ui.resources.rating_card_label_count
import com.leliukh.labelmanager.shared.ui.resources.rating_card_position
import com.leliukh.labelmanager.shared.ui.resources.rating_title
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.components.feedback.SkeletonBlock
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.features.rating.presentation.models.BestRatingVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingCardVO
import com.leliukh.labelmanager.features.rating.presentation.models.RatingTab

/**
 * The way to the ratings: the user's overall place with the rating they do best in, or a call to
 * trade when they made no deals this week. Without a known place it only names the ratings, so it
 * still opens them.
 *
 * @param rating the user's place; null when it is not known
 * @param isLoading whether the place is being loaded for the first time
 * @param onClick opens the ratings
 * @param modifier modifier of the card
 */
@Composable
internal fun RatingCard(
    rating: RatingCardVO?,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeWrapper.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppThemeWrapper.shapes.card)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(colors.accentSoft, AppThemeWrapper.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Trophy,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            when {
                rating != null -> Place(rating = rating)

                isLoading -> {
                    SkeletonBlock(
                        width = 130.dp,
                        height = 18.dp,
                        modifier = Modifier.padding(vertical = 5.dp),
                    )

                    SkeletonBlock(width = 160.dp, height = 12.dp)
                }

                else -> {
                    Text(
                        text = stringResource(Res.string.rating_title),
                        style = AppThemeWrapper.typography.bodySemibold,
                        color = colors.textPrimary,
                    )

                    Hint(text = stringResource(Res.string.rating_card_hint))
                }
            }
        }

        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun Place(rating: RatingCardVO) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(Res.string.rating_card_position, rating.position),
            style = AppThemeWrapper.typography.moneyLarge,
            color = AppThemeWrapper.colors.textPrimary,
            modifier = Modifier.alignByBaseline(),
        )

        Text(
            text = pluralStringResource(
                Res.plurals.rating_card_label_count,
                rating.labelCount,
                rating.labelCount,
            ),
            style = AppThemeWrapper.typography.callout,
            color = AppThemeWrapper.colors.textSecondary,
            modifier = Modifier.alignByBaseline(),
        )

        PositionChange(change = rating.positionChange, modifier = Modifier.alignByBaseline())
    }

    val best = rating.best
    Hint(
        text = if (best != null) {
            stringResource(
                Res.string.rating_card_best,
                stringResource(best.tab.labelRes),
                best.position,
            )
        } else {
            stringResource(Res.string.rating_card_idle)
        },
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = AppThemeWrapper.typography.subhead,
        color = AppThemeWrapper.colors.textSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@ThemePreviews
@Composable
private fun RatingCardPreview() {
    val rating = RatingCardVO(
        position = 7,
        labelCount = 25,
        positionChange = 2,
        best = BestRatingVO(tab = RatingTab.Activity, position = 4),
    )

    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RatingCard(rating = rating, isLoading = false, onClick = {})

            RatingCard(
                rating = rating.copy(position = 16, positionChange = null, best = null),
                isLoading = false,
                onClick = {},
            )

            RatingCard(rating = null, isLoading = true, onClick = {})

            RatingCard(rating = null, isLoading = false, onClick = {})
        }
    }
}
