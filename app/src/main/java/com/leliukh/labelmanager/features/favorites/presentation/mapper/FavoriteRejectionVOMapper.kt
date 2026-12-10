package com.leliukh.labelmanager.features.favorites.presentation.mapper

import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionVO

fun FavoriteRejection.toVO(): FavoriteRejectionVO = FavoriteRejectionVO(
    messageRes = when {
        !wasAdding -> R.string.favorites_rejected_remove

        code == ErrorCodeDto.CANNOT_FAVORITE_OWN_ARTIST -> R.string.favorites_rejected_own

        code == ErrorCodeDto.NOT_FOUND -> R.string.favorites_rejected_gone

        else -> R.string.favorites_rejected_add
    },
    artistName = artistName,
)
