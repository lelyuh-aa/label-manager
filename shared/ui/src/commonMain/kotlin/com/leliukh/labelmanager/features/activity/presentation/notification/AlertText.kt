package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.core.formatting.presentation.formatMoney
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_repriced_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_sold_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_unlisted_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_listed_title
import com.leliukh.labelmanager.shared.ui.resources.activity_repriced_title
import com.leliukh.labelmanager.shared.ui.resources.activity_sold_title
import com.leliukh.labelmanager.shared.ui.resources.activity_unlisted_title
import com.leliukh.labelmanager.shared.ui.resources.notification_favorite_listed_text
import com.leliukh.labelmanager.shared.ui.resources.notification_sale_text
import org.jetbrains.compose.resources.getString

/**
 * What a system notification about an event says, the same on every platform.
 *
 * @property title first line
 * @property text second line
 */
public data class AlertText(val title: String, val text: String)

/**
 * Words a notification like the event's row in the Activity feed, in the language of the app.
 *
 * On iOS it must be called on the main thread: outside the UI, Compose resources ask the screen for
 * its properties there.
 *
 * @param event the event to announce
 * @return the texts; null for an event that is not announced, such as the user's own deals
 */
public suspend fun alertText(event: ActivityEvent): AlertText? {
    val labelName = event.counterparty?.name.orEmpty()
    val price = formatMoney(event.amount ?: 0)
    return when (event.type) {
        ActivityType.ArtistSold -> AlertText(
            title = getString(Res.string.activity_sold_title, labelName, event.artistName),
            text = getString(Res.string.notification_sale_text, price),
        )

        ActivityType.FavoriteListed -> AlertText(
            title = getString(Res.string.activity_listed_title, event.artistName),
            text = getString(Res.string.notification_favorite_listed_text, labelName, price),
        )

        ActivityType.FavoriteSold -> AlertText(
            title = getString(Res.string.activity_sold_title, labelName, event.artistName),
            text = getString(Res.string.activity_favorite_sold_subtitle),
        )

        ActivityType.FavoriteUnlisted -> AlertText(
            title = getString(Res.string.activity_unlisted_title, event.artistName),
            text = getString(Res.string.activity_favorite_unlisted_subtitle, labelName),
        )

        ActivityType.FavoriteRepriced -> AlertText(
            title = getString(Res.string.activity_repriced_title, event.artistName),
            text = getString(
                Res.string.activity_favorite_repriced_subtitle,
                labelName,
                formatMoney(event.previousAmount ?: 0),
                price,
            ),
        )

        ActivityType.ArtistBought,
        ActivityType.ArtistListed,
        ActivityType.ArtistUnlisted,
        ActivityType.ArtistRepriced,
        -> null
    }
}
