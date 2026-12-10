package com.leliukh.labelmanager.contract.routes

import org.junit.Assert.assertEquals
import org.junit.Test

class ApiRoutesTest {

    @Test
    fun `builders fill in the path templates`() {
        assertEquals("/api/v1/artists/a-1", ApiRoutes.artist("a-1"))
        assertEquals("/api/v1/market/listings/l-1", ApiRoutes.listing("l-1"))
        assertEquals("/api/v1/market/listings/l-1/purchase", ApiRoutes.listingPurchase("l-1"))
        assertEquals("/api/v1/activity/e-1/read", ApiRoutes.activityEventRead("e-1"))
    }

    @Test
    fun `favorite builder fills in the artist id`() {
        assertEquals("/api/v1/favorites/a-1", ApiRoutes.favorite("a-1"))
    }
}
