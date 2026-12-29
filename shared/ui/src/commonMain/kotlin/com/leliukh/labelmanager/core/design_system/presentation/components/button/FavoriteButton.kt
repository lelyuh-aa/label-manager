package com.leliukh.labelmanager.core.design_system.presentation.components.button

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper

/**
 * Look of a [FavoriteButton].
 */
internal enum class FavoriteButtonStyle {
    /** White disc, for top bars next to other disc buttons. */
    Surface,

    /** No disc, for list rows. */
    Plain,
}

/**
 * Star that adds an artist to the favorites or removes them: outlined when off, filled with the
 * accent when on. A toggle with a 48 dp touch target; screen readers announce [label] with the
 * checked state.
 *
 * @param isFavorite whether the artist is a favorite
 * @param onToggle called with the new state on tap
 * @param label what the toggle is, read by screen readers, e.g. "Favorite"
 * @param modifier modifier of the button
 * @param style visual style
 */
@Composable
internal fun FavoriteButton(
    isFavorite: Boolean,
    onToggle: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    style: FavoriteButtonStyle = FavoriteButtonStyle.Plain,
) {
    val colors = AppThemeWrapper.colors
    val isSurface = style == FavoriteButtonStyle.Surface
    val tint = when {
        isFavorite -> colors.accent

        isSurface -> colors.accentText

        else -> colors.textTertiary
    }

    Box(
        modifier = modifier
            .size(AppThemeWrapper.dimens.minTouchTarget)
            .clip(CircleShape)
            .toggleable(value = isFavorite, role = Role.Checkbox, onValueChange = onToggle)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = if (isSurface) {
                Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = if (colors.isDark) 0.dp else 1.dp,
                        shape = CircleShape,
                        ambientColor = colors.shadow,
                        spotColor = colors.shadow,
                    )
                    .background(colors.surface, CircleShape)
            } else {
                Modifier.size(40.dp)
            },
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = isFavorite, label = "favorite") { isOn ->
                Icon(
                    imageVector = if (isOn) AppIcons.StarFilled else AppIcons.Star,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(if (isSurface) 19.dp else 20.dp),
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun FavoriteButtonPreview() {
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FavoriteButton(
                isFavorite = false,
                onToggle = {},
                label = "Favorite",
                style = FavoriteButtonStyle.Surface,
            )

            FavoriteButton(
                isFavorite = true,
                onToggle = {},
                label = "Favorite",
                style = FavoriteButtonStyle.Surface,
            )

            FavoriteButton(isFavorite = false, onToggle = {}, label = "Favorite")

            FavoriteButton(isFavorite = true, onToggle = {}, label = "Favorite")
        }
    }
}
