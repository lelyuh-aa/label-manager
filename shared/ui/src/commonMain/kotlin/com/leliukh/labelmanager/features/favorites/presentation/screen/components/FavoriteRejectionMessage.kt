package com.leliukh.labelmanager.features.favorites.presentation.screen.components

import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.favorites_rejected_add
import com.leliukh.labelmanager.shared.ui.resources.favorites_rejected_gone
import com.leliukh.labelmanager.shared.ui.resources.favorites_rejected_own
import com.leliukh.labelmanager.shared.ui.resources.favorites_rejected_remove
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionReason

/** The explanation in the banner, with the artist's name as its only argument. */
internal val FavoriteRejectionReason.messageRes: StringResource
    get() = when (this) {
        FavoriteRejectionReason.OwnArtist -> Res.string.favorites_rejected_own

        FavoriteRejectionReason.Gone -> Res.string.favorites_rejected_gone

        FavoriteRejectionReason.NotAdded -> Res.string.favorites_rejected_add

        FavoriteRejectionReason.NotRemoved -> Res.string.favorites_rejected_remove
    }
