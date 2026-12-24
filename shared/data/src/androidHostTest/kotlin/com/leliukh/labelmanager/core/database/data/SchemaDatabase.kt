package com.leliukh.labelmanager.core.database.data

import android.database.sqlite.SQLiteDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

private const val TABLE_NAME = "\${TABLE_NAME}"

/**
 * Writes a database file exactly as an older version of the app left it on a device: from Room's
 * exported schema, through the system SQLite that Room 2 used.
 *
 * @param file the database file to create
 * @param schemaPath the exported schema of [version]
 * @param version the version stored in the file
 * @param fill adds the rows the file holds
 */
internal fun createDatabaseFromSchema(
    file: File,
    schemaPath: String,
    version: Int,
    fill: (SQLiteDatabase) -> Unit,
) {
    val schema = Json.parseToJsonElement(File(schemaPath).readText()).jsonObject
        .getValue("database").jsonObject
    file.parentFile?.mkdirs()
    SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
        schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { entity ->
            val table = entity.string("tableName")
            db.execSQL(entity.string("createSql").replace(TABLE_NAME, table))
            entity["indices"]?.jsonArray?.forEach { index ->
                db.execSQL(index.jsonObject.string("createSql").replace(TABLE_NAME, table))
            }
        }
        schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
        db.version = version
        fill(db)
    }
}

private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content
