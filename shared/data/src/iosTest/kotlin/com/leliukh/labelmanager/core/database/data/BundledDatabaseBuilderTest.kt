package com.leliukh.labelmanager.core.database.data

import kotlin.test.Test
import kotlin.test.assertTrue

class BundledDatabaseBuilderTest {

    @Test
    fun `databases are kept in Application Support`() {
        val path = databaseFile("favorites.db")

        assertTrue(path.endsWith("/Application Support/databases/favorites.db"), path)
    }
}
