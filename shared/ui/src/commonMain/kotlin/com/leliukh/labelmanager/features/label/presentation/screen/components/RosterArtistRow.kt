package com.leliukh.labelmanager.features.label.presentation.screen.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.artist_age
import com.leliukh.labelmanager.shared.ui.resources.roster_artist_meta
import com.leliukh.labelmanager.shared.ui.resources.roster_for_sale
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.components.chip.StatusBadge
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupPosition
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupedItem
import com.leliukh.labelmanager.core.design_system.presentation.components.list.ListRow
import com.leliukh.labelmanager.core.design_system.presentation.components.money.DeltaLabel
import com.leliukh.labelmanager.core.design_system.presentation.components.money.MoneyText
import com.leliukh.labelmanager.core.design_system.presentation.components.artist.ArtistAvatar
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.countryDisplayName
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.core.formatting.presentation.formatMoneyCompact
import com.leliukh.labelmanager.core.formatting.presentation.formatPercent
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.RosterArtistVO
import com.leliukh.labelmanager.features.label.presentation.models.colors
import com.leliukh.labelmanager.features.label.presentation.models.shortLabelRes

private const val DISABLED_ALPHA = 0.5f

/**
 * An artist of the user's roster in a grouped list: avatar with the genre, name, nationality
 * and age, then the market value with its growth and the asking price while for sale.
 *
 * @param artist the artist
 * @param position where the row sits in its group
 * @param onClick called on tap
 * @param modifier modifier of the row
 * @param enabled whether the row reacts to taps; a disabled row is dimmed
 */
@Composable
internal fun RosterArtistRow(
    artist: RosterArtistVO,
    position: GroupPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AppThemeWrapper.colors

    GroupedItem(
        position = position,
        onClick = if (enabled) onClick else null,
        modifier = modifier,
    ) {
        ListRow(
            modifier = Modifier.alpha(if (enabled) 1f else DISABLED_ALPHA),
            title = artist.fullName,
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
                        Res.string.roster_artist_meta,
                        countryFlagEmoji(artist.countryCode),
                        countryDisplayName(artist.countryCode),
                        pluralStringResource(Res.plurals.artist_age, artist.age, artist.age),
                    ),
                    style = AppThemeWrapper.typography.subhead,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailing = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MoneyText(amount = artist.marketValue)

                    val valueRisePercent = artist.valueRisePercent
                    if (valueRisePercent != null) {
                        DeltaLabel(text = formatPercent(valueRisePercent), isIncrease = true)
                    }

                    val askingPrice = artist.askingPrice
                    if (askingPrice != null) {
                        StatusBadge(
                            text = stringResource(
                                Res.string.roster_for_sale,
                                formatMoneyCompact(askingPrice),
                            ),
                        )
                    }
                }
            },
            showChevron = enabled,
        )
    }
}

@ThemePreviews
@Composable
private fun RosterArtistRowPreview() {
    PreviewSurface {
        Column {
            previewArtists.forEachIndexed { index, artist ->
                RosterArtistRow(
                    artist = artist,
                    position = GroupPosition.of(index, previewArtists.size),
                    onClick = {},
                )
            }
        }
    }
}

private val previewArtists = listOf(
    RosterArtistVO(
        id = "1",
        fullName = "Lukas Brenner",
        initials = "LB",
        genre = Genre.Pop,
        countryCode = "DE",
        age = 27,
        marketValue = 1_000_000,
        valueRisePercent = null,
        askingPrice = null,
    ),
    RosterArtistVO(
        id = "2",
        fullName = "Matteo Ricci",
        initials = "MR",
        genre = Genre.Pop,
        countryCode = "IT",
        age = 31,
        marketValue = 1_300_000,
        valueRisePercent = 30,
        askingPrice = null,
    ),
    RosterArtistVO(
        id = "3",
        fullName = "Jonas Vermeulen",
        initials = "JV",
        genre = Genre.Pop,
        countryCode = "BE",
        age = 19,
        marketValue = 1_000_000,
        valueRisePercent = null,
        askingPrice = 1_600_000,
    ),
)
