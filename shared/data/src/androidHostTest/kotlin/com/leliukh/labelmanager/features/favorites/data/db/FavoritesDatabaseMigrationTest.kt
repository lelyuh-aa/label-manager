package com.leliukh.labelmanager.features.favorites.data.db

import com.leliukh.labelmanager.core.database.data.bundledDatabaseBuilder
import com.leliukh.labelmanager.core.database.data.createDatabaseFromSchema
import com.leliukh.labelmanager.features.favorites.data.db.entity.SyncState
import com.leliukh.labelmanager.features.favorites.data.models.toDomain
import com.leliukh.labelmanager.features.label.domain.models.PriceChanges
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * Builds a favorites database exactly as version 1 left it on a device, from Room's exported
 * schema, then opens it with the current [FavoritesDatabase]. Room runs the migrations and
 * checks that the migrated tables match the current entities before the first query.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FavoritesDatabaseMigrationTest {

    private val context = RuntimeEnvironment.getApplication()
    private val file = context.getDatabasePath(DATABASE)
    private var database: FavoritesDatabase? = null

    @After
    fun tearDown() {
        database?.close()
        file.delete()
    }

    @Test
    fun `version 2 keeps every favorite and starts stored listings as never repriced`() = runTest {
        createDatabaseFromSchema(file, SCHEMA_1, version = 1) { db ->
            db.execSQL(insert(artistId = "a1", listing = "'listing-1', 900000, $LISTED_AT"))
            db.execSQL(insert(artistId = "a2", listing = "NULL, NULL, NULL"))
        }

        val dao = bundledDatabaseBuilder<FavoritesDatabase>(context, DATABASE)
            .build()
            .also { database = it }
            .favoritesDao()

        val listed = checkNotNull(dao.find("a1"))
        assertEquals(SyncState.PENDING_ADD, listed.syncState)
        assertEquals(
            PriceChanges(
                initialPrice = 900_000,
                count = 0,
                lastChangedAt = null,
                changeableAt = Instant.fromEpochMilliseconds(LISTED_AT),
            ),
            listed.toDomain().artist.listing?.priceChanges,
        )
        val unlisted = checkNotNull(dao.find("a2"))
        assertNull(unlisted.initialPrice)
        assertNull(unlisted.toDomain().artist.listing)
    }

    @Test
    fun `a version 2 file written by Room 2 opens with its rows`() = runTest {
        createDatabaseFromSchema(file, SCHEMA_2, version = 2) { db ->
            db.execSQL(insertVersion2(artistId = "a1"))
        }

        val dao = bundledDatabaseBuilder<FavoritesDatabase>(context, DATABASE)
            .build()
            .also { database = it }
            .favoritesDao()

        assertEquals(SyncState.PENDING_ADD, dao.find("a1")?.syncState)
    }

    private fun insertVersion2(artistId: String) =
        "INSERT INTO favorites (artistId, firstName, lastName, countryCode, genre, " +
            "birthDateEpochDays, age, marketValue, hits, labelId, labelName, labelCountryCode, " +
            "addedAtMillis, syncState) VALUES ('$artistId', 'Chidi', 'Okafor', 'NG', 'HipHop', " +
            "11747, 24, 1180000, 0, 'label-2', 'Lagos Sound', 'NG', 1761390000000, 'PENDING_ADD')"

    private fun insert(artistId: String, listing: String) =
        "INSERT INTO favorites (artistId, firstName, lastName, countryCode, genre, " +
            "birthDateEpochDays, age, marketValue, hits, listingId, askingPrice, listedAtMillis, " +
            "labelId, labelName, labelCountryCode, addedAtMillis, syncState) VALUES ('$artistId', " +
            "'Chidi', 'Okafor', 'NG', 'HipHop', 11747, 24, 1180000, 0, $listing, 'label-2', " +
            "'Lagos Sound', 'NG', 1761390000000, 'PENDING_ADD')"

    private companion object {
        const val DATABASE = "favorites-migration-test"
        const val LISTED_AT = 1_761_392_880_000L
        const val SCHEMA_1 =
            "schemas/com.leliukh.labelmanager.features.favorites.data.db.FavoritesDatabase/1.json"
        const val SCHEMA_2 =
            "schemas/com.leliukh.labelmanager.features.favorites.data.db.FavoritesDatabase/2.json"
    }
}
