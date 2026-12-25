package com.leliukh.labelmanager.features.favorites.presentation.mapper

import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionReason
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionVO

internal fun FavoriteRejection.toVO(): FavoriteRejectionVO = FavoriteRejectionVO(
    reason = when {
        !wasAdding -> FavoriteRejectionReason.NotRemoved

        code == ErrorCodeDto.CANNOT_FAVORITE_OWN_ARTIST -> FavoriteRejectionReason.OwnArtist

        code == ErrorCodeDto.NOT_FOUND -> FavoriteRejectionReason.Gone

        else -> FavoriteRejectionReason.NotAdded
    },
    artistName = artistName,
)
