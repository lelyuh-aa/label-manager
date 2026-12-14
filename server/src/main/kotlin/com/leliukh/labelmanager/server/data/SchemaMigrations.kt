package com.leliukh.labelmanager.server.data

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction

/**
 * Brings a database written by an older server up to [allTables].
 *
 * `SchemaUtils.create` adds missing tables but never a column to a table that exists, so every
 * column added to an existing table is listed here with the value its old rows get. SQLite cannot
 * add a `NOT NULL` column without a default, so such a column gets a placeholder default and an
 * update that fills in the real value. Each step first checks whether the column is there, so the
 * migration runs on every start and does nothing on a current database.
 */
internal object SchemaMigrations {

    /** Adds the missing columns; runs after the missing tables were created. */
    fun JdbcTransaction.migrate() {
        addColumn(
            ListingsTable.initialPrice,
            "BIGINT NOT NULL DEFAULT 0",
            fill = "${ListingsTable.initialPrice.name} = ${ListingsTable.askingPrice.name}",
        )
        addColumn(ListingsTable.priceChangeCount, "INT NOT NULL DEFAULT 0")
        addColumn(ListingsTable.priceChangedAt, "BIGINT NULL")
        addColumn(
            ListingsTable.priceChangeableAt,
            "BIGINT NOT NULL DEFAULT 0",
            fill = "${ListingsTable.priceChangeableAt.name} = ${ListingsTable.listedAt.name}",
        )
        addColumn(ActivityTable.previousAmount, "BIGINT NULL")
    }

    /**
     * @param column the column to add when its table lacks it
     * @param definition SQL type and constraints of the column
     * @param fill `SET` clause that gives the existing rows their value; null keeps the default
     */
    private fun JdbcTransaction.addColumn(
        column: Column<*>,
        definition: String,
        fill: String? = null,
    ) {
        val table = column.table.tableName
        if (column.name in columnsOf(table)) return
        exec("ALTER TABLE $table ADD COLUMN ${column.name} $definition")
        if (fill != null) exec("UPDATE $table SET $fill")
    }

    private fun JdbcTransaction.columnsOf(table: String): Set<String> =
        exec("PRAGMA table_info($table)") { result ->
            buildSet { while (result.next()) add(result.getString("name")) }
        }.orEmpty()
}
