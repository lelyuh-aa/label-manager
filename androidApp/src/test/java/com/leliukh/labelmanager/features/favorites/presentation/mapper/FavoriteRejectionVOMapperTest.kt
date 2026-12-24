package com.leliukh.labelmanager.features.favorites.presentation.mapper

import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.features.favorites.domain.models.FavoriteRejection
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteRejectionVOMapperTest {

    @Test
    fun `each refusal gets the message that explains it`() {
        fun message(wasAdding: Boolean, code: ErrorCodeDto) =
            FavoriteRejection("a1", "Chidi Okafor", wasAdding, code).toVO().messageRes

        assertEquals(R.string.favorites_rejected_own, message(true, ErrorCodeDto.CANNOT_FAVORITE_OWN_ARTIST))
        assertEquals(R.string.favorites_rejected_gone, message(true, ErrorCodeDto.NOT_FOUND))
        assertEquals(R.string.favorites_rejected_add, message(true, ErrorCodeDto.VALIDATION_FAILED))
        assertEquals(R.string.favorites_rejected_remove, message(false, ErrorCodeDto.NOT_FOUND))
        assertEquals("Chidi Okafor", FavoriteRejection("a1", "Chidi Okafor", true, ErrorCodeDto.NOT_FOUND).toVO().artistName)
    }
}
