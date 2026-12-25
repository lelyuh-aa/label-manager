package com.leliukh.labelmanager.features.favorites.presentation.mapper

import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteRejectionReason
import kotlin.test.Test
import kotlin.test.assertEquals

class FavoriteRejectionVOMapperTest {

    @Test
    fun `each refusal gets the reason that explains it`() {
        fun reason(wasAdding: Boolean, code: ErrorCodeDto) =
            FavoriteRejection("a1", "Chidi Okafor", wasAdding, code).toVO().reason

        assertEquals(FavoriteRejectionReason.OwnArtist, reason(true, ErrorCodeDto.CANNOT_FAVORITE_OWN_ARTIST))
        assertEquals(FavoriteRejectionReason.Gone, reason(true, ErrorCodeDto.NOT_FOUND))
        assertEquals(FavoriteRejectionReason.NotAdded, reason(true, ErrorCodeDto.VALIDATION_FAILED))
        assertEquals(FavoriteRejectionReason.NotRemoved, reason(false, ErrorCodeDto.NOT_FOUND))
        assertEquals("Chidi Okafor", FavoriteRejection("a1", "Chidi Okafor", true, ErrorCodeDto.NOT_FOUND).toVO().artistName)
    }
}
