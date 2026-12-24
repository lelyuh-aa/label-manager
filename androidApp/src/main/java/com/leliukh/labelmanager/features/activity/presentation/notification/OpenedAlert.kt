package com.leliukh.labelmanager.features.activity.presentation.notification

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.leliukh.labelmanager.features.entry.presentation.view.activity.MainActivity

private const val EXTRA_EVENT_ID = "alertEventId"
private const val EXTRA_ARTIST_ID = "alertArtistId"

/**
 * A notification about a favorite that the user tapped.
 *
 * @property eventId the event it announced
 * @property artistId the artist to open
 */
data class OpenedAlert(val eventId: String, val artistId: String) {

    /**
     * The event is also part of the intent's data: Android treats intents that differ only in
     * their extras as one, and every notification would open the artist of the latest.
     *
     * @param context any context of the app
     * @return the intent that opens the app with this alert
     */
    fun toIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
        .setData("labelmanager:alert/$eventId".toUri())
        .putExtra(EXTRA_EVENT_ID, eventId)
        .putExtra(EXTRA_ARTIST_ID, artistId)

    companion object {

        /**
         * @param intent what the app was opened with
         * @return the tapped alert; null for any other start, and when the app is reopened from the
         *   recent apps, which repeats the intent of an old tap
         */
        fun from(intent: Intent): OpenedAlert? {
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            return OpenedAlert(
                eventId = intent.getStringExtra(EXTRA_EVENT_ID) ?: return null,
                artistId = intent.getStringExtra(EXTRA_ARTIST_ID) ?: return null,
            )
        }
    }
}
