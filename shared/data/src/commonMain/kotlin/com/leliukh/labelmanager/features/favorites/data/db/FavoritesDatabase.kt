package com.leliukh.labelmanager.features.favorites.data.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.leliukh.labelmanager.features.favorites.data.db.dao.FavoritesDao
import com.leliukh.labelmanager.features.favorites.data.db.entity.FavoriteEntity

/**
 * The user's favorites on the device. Unlike the label cache it holds changes the server has not
 * seen yet, so a schema change needs a real migration: dropping the tables would lose them.
 *
 * Version 2 adds a listing's price history; see [PriceHistoryMigration].
 */
@Database(
    entities = [FavoriteEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = PriceHistoryMigration::class)],
)
@ConstructedBy(FavoritesDatabaseConstructor::class)
public abstract class FavoritesDatabase : RoomDatabase() {

    public abstract fun favoritesDao(): FavoritesDao
}

/**
 * Creates [FavoritesDatabase] on the targets without reflection. Room generates the implementation for each
 * target.
 */
@Suppress("KotlinNoActualForExpect")
public expect object FavoritesDatabaseConstructor : RoomDatabaseConstructor<FavoritesDatabase> {
    override fun initialize(): FavoritesDatabase
}

/**
 * Version 1 → 2: the price history columns of a listing. A favorite stored before had no price
 * changes the app knew of, so its listing starts as unchanged: the initial price is the asking
 * price and the price may change from the moment of listing. The next refresh from the server
 * replaces it with the real history.
 */
public class PriceHistoryMigration : AutoMigrationSpec {

    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        connection.execSQL(
            "UPDATE favorites SET initialPrice = askingPrice, priceChangeCount = 0, " +
                "priceChangeableAtMillis = listedAtMillis WHERE listingId IS NOT NULL",
        )
    }
}
