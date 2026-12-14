package com.leliukh.labelmanager.features.favorites.presentation.mapper

import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.favorites.domain.models.Favorite
import com.leliukh.labelmanager.features.favorites.domain.repository.testAddedAt
import com.leliukh.labelmanager.features.favorites.presentation.models.FavoriteItemVO
import com.leliukh.labelmanager.features.label.domain.repository.testArtist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.leliukh.labelmanager.features.label.domain.repository.testArtistListing

class FavoritesVOMapperTest {

    private val lagos = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG")
    private val listing = testArtistListing("listing-1", 900_000, testAddedAt)
    private val forSale = Favorite(testArtist(id = "a1", listing = listing), lagos, testAddedAt).toItem()
    private val notForSale = Favorite(testArtist(id = "a2"), lagos, testAddedAt).toItem()

    @Test
    fun `a favorite for sale is a market row with its price and the owning label`() {
        val row = (forSale as FavoriteItemVO.OnMarket).listing

        assertEquals("listing-1", row.listingId)
        assertEquals(900_000L, row.askingPrice)
        assertEquals("Lagos Sound", row.sellerName)
        assertTrue(row.isFavorite)
    }

    @Test
    fun `a favorite whose price was changed shows the price history`() {
        val changed = listing.copy(
            askingPrice = 810_000,
            priceChanges = listing.priceChanges.copy(count = 1),
        )
        val item = Favorite(testArtist(id = "a3", listing = changed), lagos, testAddedAt).toItem()

        val history = (item as FavoriteItemVO.OnMarket).listing.priceHistory!!

        assertEquals("10%", history.percent)
        assertEquals(1, history.changeCount)
    }

    @Test
    fun `a favorite with its first price has no price history`() {
        assertNull((forSale as FavoriteItemVO.OnMarket).listing.priceHistory)
    }

    @Test
    fun `a favorite not for sale shows its value and label`() {
        val artist = (notForSale as FavoriteItemVO.OffMarket).artist

        assertEquals(1_000_000L, artist.marketValue)
        assertEquals("Lagos Sound", artist.labelName)
        assertEquals("🇳🇬", artist.labelFlag)
    }

    @Test
    fun `a section header starts the list and each change of section`() {
        assertEquals(FavoriteItemVO.Section(isOnMarket = true), sectionBetween(null, forSale))
        assertNull(sectionBetween(forSale, forSale))
        assertEquals(FavoriteItemVO.Section(isOnMarket = false), sectionBetween(forSale, notForSale))
        assertEquals(FavoriteItemVO.Section(isOnMarket = false), sectionBetween(null, notForSale))
        assertNull(sectionBetween(notForSale, null))
    }
}
