package com.leliukh.labelmanager.features.activity.presentation.models

/**
 * A notification about a favorite that the user tapped.
 *
 * @property eventId the event it announced
 * @property artistId the artist to open
 */
public data class OpenedAlert(val eventId: String, val artistId: String)
