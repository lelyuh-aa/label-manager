package com.leliukh.labelmanager.features.market.presentation.screen.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.artist_age
import com.leliukh.labelmanager.shared.ui.resources.favorite_toggle
import com.leliukh.labelmanager.shared.ui.resources.market_buy
import com.leliukh.labelmanager.shared.ui.resources.market_listing_meta
import com.leliukh.labelmanager.shared.ui.resources.market_yours
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.components.button.CapsuleButton
import com.leliukh.labelmanager.core.design_system.presentation.components.button.FavoriteButton
import com.leliukh.labelmanager.core.design_system.presentation.components.chip.StatusBadge
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupPosition
import com.leliukh.labelmanager.core.design_system.presentation.components.list.GroupedItem
import com.leliukh.labelmanager.core.design_system.presentation.components.list.ListRow
import com.leliukh.labelmanager.core.design_system.presentation.components.money.MoneyText
import com.leliukh.labelmanager.core.design_system.presentation.components.artist.ArtistAvatar
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.formatting.presentation.countryFlagEmoji
import com.leliukh.labelmanager.core.formatting.presentation.relativeTime
import com.leliukh.labelmanager.features.market.presentation.models.MarketListingVO
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.presentation.models.PriceHistoryVO
import com.leliukh.labelmanager.features.label.presentation.models.colors
import com.leliukh.labelmanager.features.label.presentation.models.shortLabelRes
import com.leliukh.labelmanager.features.label.presentation.screen.components.PriceHistoryLabel
import kotlin.time.Instant

/** Shared by rows with a star before the price, so the stars line up in one column. */
internal val PriceColumnMinWidth = 88.dp

/**
 * A listing in the market list: the artist with the selling label, age and listing time, the
 * asking price with how it moved since listing, and Buy with a favorite star, or a "Yours" mark
 * on the user's own listings.
 *
 * @param listing the listing
 * @param position where the row sits in its group
 * @param now the current moment, for the listing time
 * @param onClick opens the artist
 * @param onBuy opens the buy confirmation
 * @param onFavoriteToggle called with the new favorite state
 * @param modifier modifier of the row
 */
@Composable
internal fun MarketListingRow(
    listing: MarketListingVO,
    position: GroupPosition,
    now: Instant,
    onClick: () -> Unit,
    onBuy: () -> Unit,
    onFavoriteToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    GroupedItem(position = position, onClick = onClick, modifier = modifier) {
        ListRow(
            title = "${listing.fullName} ${countryFlagEmoji(listing.countryCode)}",
            leading = {
                ArtistAvatar(
                    initials = listing.initials,
                    badge = stringResource(listing.genre.shortLabelRes),
                    colors = listing.genre.colors,
                )
            },
            subtitle = {
                Text(
                    text = stringResource(
                        Res.string.market_listing_meta,
                        listing.sellerName,
                        pluralStringResource(Res.plurals.artist_age, listing.age, listing.age),
                        relativeTime(listing.listedAt, now),
                    ),
                    style = AppThemeWrapper.typography.subhead,
                    color = AppThemeWrapper.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!listing.isMine) {
                        FavoriteButton(
                            isFavorite = listing.isFavorite,
                            onToggle = onFavoriteToggle,
                            label = stringResource(Res.string.favorite_toggle),
                        )
                    }

                    // A shared minimum width keeps the stars in one column across rows.
                    Column(
                        modifier = Modifier.widthIn(min = PriceColumnMinWidth),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        MoneyText(amount = listing.askingPrice)

                        listing.priceHistory?.let { PriceHistoryLabel(history = it) }

                        if (listing.isMine) {
                            StatusBadge(
                                text = stringResource(Res.string.market_yours),
                                isAccent = false,
                            )
                        } else {
                            CapsuleButton(
                                text = stringResource(Res.string.market_buy),
                                onClick = onBuy,
                            )
                        }
                    }
                }
            },
        )
    }
}

@ThemePreviews
@Composable
private fun MarketListingRowPreview() {
    PreviewSurface {
        Column {
            MarketListingRow(
                listing = previewListing,
                position = GroupPosition.First,
                now = Instant.parse("2026-10-25T12:00:00Z"),
                onClick = {},
                onBuy = {},
                onFavoriteToggle = {},
            )

            MarketListingRow(
                listing = previewListing.copy(
                    listingId = "3",
                    fullName = "Lena Fischer",
                    isFavorite = true,
                    askingPrice = 1_350_000,
                    priceHistory = PriceHistoryVO(
                        initialPrice = 1_450_000,
                        percent = 7,
                        isIncrease = false,
                        changeCount = 2,
                    ),
                ),
                position = GroupPosition.Middle,
                now = Instant.parse("2026-10-25T12:00:00Z"),
                onClick = {},
                onBuy = {},
                onFavoriteToggle = {},
            )

            MarketListingRow(
                listing = previewListing.copy(
                    listingId = "2",
                    fullName = "Jonas Vermeulen",
                    isMine = true,
                    askingPrice = 1_520_000,
                    priceHistory = PriceHistoryVO(
                        initialPrice = 1_450_000,
                        percent = 5,
                        isIncrease = true,
                        changeCount = 1,
                    ),
                ),
                position = GroupPosition.Last,
                now = Instant.parse("2026-10-25T12:00:00Z"),
                onClick = {},
                onBuy = {},
                onFavoriteToggle = {},
            )
        }
    }
}

private val previewListing = MarketListingVO(
    listingId = "1",
    artistId = "p1",
    fullName = "Chidi Okafor",
    initials = "CO",
    genre = Genre.HipHop,
    countryCode = "NG",
    age = 23,
    sellerName = "Lagos Sound",
    askingPrice = 1_450_000,
    listedAt = Instant.parse("2026-10-25T11:48:00Z"),
    priceHistory = null,
    isMine = false,
    isFavorite = false,
)
