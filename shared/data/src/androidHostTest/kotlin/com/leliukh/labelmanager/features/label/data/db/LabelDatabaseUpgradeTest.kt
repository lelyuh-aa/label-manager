package com.leliukh.labelmanager.features.label.data.db

import com.leliukh.labelmanager.core.database.data.bundledDatabaseBuilder
import com.leliukh.labelmanager.core.database.data.createDatabaseFromSchema
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The cache drops its tables when a schema does not match, so a file of the same version must keep
 * matching across Room versions, or every user would lose the roster that opens offline on update.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LabelDatabaseUpgradeTest {

    private val context = RuntimeEnvironment.getApplication()
    private val file = context.getDatabasePath(DATABASE)
    private var database: LabelDatabase? = null

    @After
    fun tearDown() {
        database?.close()
        file.delete()
    }

    @Test
    fun `a version 2 file written by Room 2 keeps the cached label`() = runTest {
        createDatabaseFromSchema(file, SCHEMA_2, version = 2) { db ->
            db.execSQL(
                "INSERT INTO labels (id, name, countryCode, budget, value, syncedAtMillis) " +
                    "VALUES ('label-1', 'Lagos Sound', 'NG', 5000000, 1180000, 1761390000000)",
            )
            db.execSQL(
                "INSERT INTO artists (id, labelId, firstName, lastName, countryCode, genre, " +
                    "birthDateEpochDays, age, marketValue, hits) VALUES ('a1', 'label-1', 'Chidi', " +
                    "'Okafor', 'NG', 'HipHop', 11747, 24, 1180000, 0)",
            )
        }

        val dao = bundledDatabaseBuilder<LabelDatabase>(context, DATABASE)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
            .also { database = it }
            .labelDao()

        val cached = checkNotNull(dao.observeLabel("label-1").first())
        assertEquals("Lagos Sound", cached.label.name)
        assertEquals(listOf("a1"), cached.artists.map { it.id })
    }

    private companion object {
        const val DATABASE = "label-upgrade-test"
        const val SCHEMA_2 =
            "schemas/com.leliukh.labelmanager.features.label.data.db.LabelDatabase/2.json"
    }
}
