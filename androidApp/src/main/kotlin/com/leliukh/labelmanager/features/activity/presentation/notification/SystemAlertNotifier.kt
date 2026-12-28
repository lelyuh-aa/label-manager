package com.leliukh.labelmanager.features.activity.presentation.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.core.formatting.presentation.formatMoney
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import com.leliukh.labelmanager.features.entry.presentation.view.activity.MainActivity
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_repriced_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_sold_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_favorite_unlisted_subtitle
import com.leliukh.labelmanager.shared.ui.resources.activity_listed_title
import com.leliukh.labelmanager.shared.ui.resources.activity_repriced_title
import com.leliukh.labelmanager.shared.ui.resources.activity_sold_title
import com.leliukh.labelmanager.shared.ui.resources.activity_unlisted_title
import org.jetbrains.compose.resources.getString

/** Request code of every intent here; the intents differ by their data. */
private const val REQUEST_CODE = 0

/** Number of every notification here; the notifications differ by their tag, the event id. */
private const val NOTIFICATION_ID = 0

/**
 * Posts alerts as system notifications, one per event, in two channels the user can set apart.
 *
 * Favorites come first: their channel is of high importance, so they pop up on screen, and tapping
 * one opens the artist. Sales of the user's artists arrive at the default importance and open the
 * app. Nothing is posted while notifications are off or not permitted, or for other events.
 *
 * @param context the application context
 * @param notificationManager posts the notifications and registers the channels
 */
class SystemAlertNotifier(
    private val context: Context,
    private val notificationManager: NotificationManagerCompat,
) : AlertNotifier {

    /** Registers the channels; safe to call on every start and a no-op below Android 8. */
    fun createChannels() {
        notificationManager.createNotificationChannelsCompat(AlertChannel.entries.map(::channel))
    }

    override suspend fun notify(event: ActivityEvent) {
        if (!notificationManager.areNotificationsEnabled()) return
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val content = content(event) ?: return
        val channel = if (event.type.isAboutFavorite) AlertChannel.Favorites else AlertChannel.Sales
        val notification = NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
            .setWhen(event.occurredAt.toEpochMilliseconds())
            .setShowWhen(true)
            .setContentIntent(contentIntent(event))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(channel.priority)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .build()
        notificationManager.notify(event.id, NOTIFICATION_ID, notification)
    }

    private fun channel(channel: AlertChannel): NotificationChannelCompat =
        NotificationChannelCompat.Builder(channel.id, channel.importance)
            .setName(context.getString(channel.nameRes))
            .setDescription(context.getString(channel.descriptionRes))
            .build()

    /** @return the texts, worded like the event's row in the feed; null when it is not announced */
    private suspend fun content(event: ActivityEvent): AlertContent? {
        val labelName = event.counterparty?.name.orEmpty()
        val price = formatMoney(event.amount ?: 0)
        return when (event.type) {
            ActivityType.ArtistSold -> AlertContent(
                title = context.getString(
                    R.string.notification_sale_title,
                    labelName,
                    event.artistName,
                ),
                text = context.getString(R.string.notification_sale_text, price),
            )

            ActivityType.FavoriteListed -> AlertContent(
                title = getString(Res.string.activity_listed_title, event.artistName),
                text = context.getString(
                    R.string.notification_favorite_listed_text,
                    labelName,
                    price,
                ),
            )

            ActivityType.FavoriteSold -> AlertContent(
                title = getString(
                    Res.string.activity_sold_title,
                    labelName,
                    event.artistName,
                ),
                text = getString(Res.string.activity_favorite_sold_subtitle),
            )

            ActivityType.FavoriteUnlisted -> AlertContent(
                title = getString(Res.string.activity_unlisted_title, event.artistName),
                text = getString(Res.string.activity_favorite_unlisted_subtitle, labelName),
            )

            ActivityType.FavoriteRepriced -> AlertContent(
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

    private fun contentIntent(event: ActivityEvent): PendingIntent {
        val intent = if (event.type.isAboutFavorite) {
            OpenedAlert(eventId = event.id, artistId = event.artistId).toIntent(context)
        } else {
            Intent(context, MainActivity::class.java)
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * @property title first line
     * @property text second line
     */
    private data class AlertContent(val title: String, val text: String)

    /**
     * @property id id of the channel, never to be changed: the user's settings hang on it
     * @property importance how much it may interrupt
     * @property priority the same below Android 8, which has no channels
     * @property nameRes name in the system settings
     * @property descriptionRes explanation in the system settings
     */
    private enum class AlertChannel(
        val id: String,
        val importance: Int,
        val priority: Int,
        @param:StringRes val nameRes: Int,
        @param:StringRes val descriptionRes: Int,
    ) {
        Favorites(
            id = "favorites",
            importance = NotificationManagerCompat.IMPORTANCE_HIGH,
            priority = NotificationCompat.PRIORITY_HIGH,
            nameRes = R.string.notification_channel_favorites,
            descriptionRes = R.string.notification_channel_favorites_description,
        ),
        Sales(
            id = "sales",
            importance = NotificationManagerCompat.IMPORTANCE_DEFAULT,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            nameRes = R.string.notification_channel_sales,
            descriptionRes = R.string.notification_channel_sales_description,
        ),
    }
}
