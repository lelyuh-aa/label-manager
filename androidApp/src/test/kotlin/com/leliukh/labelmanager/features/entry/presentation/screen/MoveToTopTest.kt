package com.leliukh.labelmanager.features.entry.presentation.screen

import androidx.navigation3.runtime.NavKey
import com.leliukh.labelmanager.features.artist.presentation.navigation.ArtistRoute
import com.leliukh.labelmanager.features.home.presentation.navigation.HomeRoute
import com.leliukh.labelmanager.features.market.presentation.navigation.CreateListingRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class MoveToTopTest {

    @Test
    fun `a new screen opens on top and keeps the ones below`() {
        val stack = mutableListOf<NavKey>(HomeRoute, CreateListingRoute("a1"))

        stack.moveToTop(ArtistRoute("a2"))

        assertEquals(listOf(HomeRoute, CreateListingRoute("a1"), ArtistRoute("a2")), stack)
    }

    @Test
    fun `an open screen is never shown twice`() {
        val stack = mutableListOf<NavKey>(HomeRoute, ArtistRoute("a1"), ArtistRoute("a2"))

        stack.moveToTop(ArtistRoute("a2"))
        assertEquals(listOf(HomeRoute, ArtistRoute("a1"), ArtistRoute("a2")), stack)

        stack.moveToTop(ArtistRoute("a1"))
        assertEquals(listOf(HomeRoute, ArtistRoute("a2"), ArtistRoute("a1")), stack)
    }
}
