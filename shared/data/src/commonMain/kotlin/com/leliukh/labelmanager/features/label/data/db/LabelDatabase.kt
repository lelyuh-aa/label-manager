package com.leliukh.labelmanager.features.label.data.db

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.leliukh.labelmanager.features.label.data.db.dao.LabelDao
import com.leliukh.labelmanager.features.label.data.db.entity.ArtistEntity
import com.leliukh.labelmanager.features.label.data.db.entity.LabelEntity

/**
 * Offline cache of the signed-in user's label. The server stays the source of truth: the cache
 * only lets the roster open instantly and without a connection. A schema change drops and
 * reloads it rather than migrating.
 */
@Database(entities = [LabelEntity::class, ArtistEntity::class], version = 2)
@ConstructedBy(LabelDatabaseConstructor::class)
public abstract class LabelDatabase : RoomDatabase() {

    public abstract fun labelDao(): LabelDao
}

/**
 * Creates [LabelDatabase] on the targets without reflection. Room generates the implementation for each
 * target.
 */
@Suppress("KotlinNoActualForExpect")
public expect object LabelDatabaseConstructor : RoomDatabaseConstructor<LabelDatabase> {
    override fun initialize(): LabelDatabase
}
