package com.leliukh.labelmanager.features.favorites.presentation.screen.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.core.design_system.presentation.components.artist.ArtistAvatar
import com.leliukh.labelmanager.core.design_system.presentation.components.button.FavoriteButton
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupPosition
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupedItem
import com.leliukh.labelmanager.core.design_system.presentation.components.list.ListRow
import com.leliukh.labelmanager.core.design_system.presentation.components.money.MoneyText
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteArtistVO
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.colors
import com.leliukh.labelmanager.features.label.presentation.models.shortLabelRes
import com.leliukh.labelmanager.features.market.presentation.screen.components.PriceColumnMinWidth

/**
 * A favorite that is not for sale: the artist with the owning label and age, the star and the
 * market value. The star and the value line up with the market rows above.
 *
 * @param artist the favorite
 * @param position where the row sits in its group
 * @param onClick opens the artist
 * @param onFavoriteToggle called with the new favorite state
 * @param modifier modifier of the row
 */
@Composable
fun FavoriteArtistRow(
    artist: FavoriteArtistVO,
    position: GroupPosition,
    onClick: () -> Unit,
    onFavoriteToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    GroupedItem(position = position, onClick = onClick, modifier = modifier) {
        ListRow(
            title = "${artist.fullName} ${countryFlagEmoji(artist.countryCode)}",
            leading = {
                ArtistAvatar(
                    initials = artist.initials,
                    badge = stringResource(artist.genre.shortLabelRes),
                    colors = artist.genre.colors,
                )
            },
            subtitle = {
                Text(
                    text = stringResource(
                        R.string.favorites_artist_meta,
                        "${countryFlagEmoji(artist.labelCountryCode)} ${artist.labelName}",
                        pluralStringResource(R.plurals.artist_age, artist.age, artist.age),
                    ),
                    style = AppThemeWrapper.typography.subhead,
                    color = AppThemeWrapper.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FavoriteButton(
                        isFavorite = true,
                        onToggle = onFavoriteToggle,
                        label = stringResource(R.string.favorite_toggle),
                    )

                    Box(
                        modifier = Modifier.widthIn(min = PriceColumnMinWidth),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        MoneyText(amount = artist.marketValue)
                    }
                }
            },
        )
    }
}

@ThemePreviews
@Composable
private fun FavoriteArtistRowPreview() {
    PreviewSurface {
        Column {
            FavoriteArtistRow(
                artist = FavoriteArtistVO(
                    artistId = "1",
                    fullName = "Aiko Tanaka",
                    initials = "AT",
                    genre = Genre.Pop,
                    countryCode = "JP",
                    age = 23,
                    labelName = "Shibuya Wave",
                    labelCountryCode = "JP",
                    marketValue = 1_850_000,
                ),
                position = GroupPosition.Single,
                onClick = {},
                onFavoriteToggle = {},
            )
        }
    }
}
