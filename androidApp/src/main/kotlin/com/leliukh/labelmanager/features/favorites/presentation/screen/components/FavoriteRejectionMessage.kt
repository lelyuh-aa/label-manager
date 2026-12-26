package com.leliukh.labelmanager.features.favorites.presentation.screen.components

import androidx.annotation.StringRes
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionReason

/** The explanation in the banner, with the artist's name as its only argument. */
@get:StringRes
val FavoriteRejectionReason.messageRes: Int
    get() = when (this) {
        FavoriteRejectionReason.OwnArtist -> R.string.favorites_rejected_own

        FavoriteRejectionReason.Gone -> R.string.favorites_rejected_gone

        FavoriteRejectionReason.NotAdded -> R.string.favorites_rejected_add

        FavoriteRejectionReason.NotRemoved -> R.string.favorites_rejected_remove
    }
