package com.leliukh.labelmanager.features.favorites.presentation.models

import androidx.annotation.StringRes

/**
 * Why a favorite change was undone, as the banner says it.
 *
 * @property messageRes the explanation, with the artist's name as its only argument
 * @property artistName the artist's full name
 */
data class FavoriteRejectionVO(
    @param:StringRes val messageRes: Int,
    val artistName: String,
)
