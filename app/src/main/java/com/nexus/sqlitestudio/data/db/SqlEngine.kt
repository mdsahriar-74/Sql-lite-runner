package com.nexus.sqlitestudio.data.db

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import com.nexus.sqlitestudio.data.model.ExecutionReport
import com.nexus.sqlitestudio.data.model.ForeignKeyInfo
import com.nexus.sqlitestudio.data.model.IndexInfo
import com.nexus.sqlitestudio.data.model.QueryResult
import com.nexus.sqlitestudio.data.model.ResultColumn
import com.nexus.sqlitestudio.data.model.SchemaSnapshot
import com.nexus.sqlitestudio.data.model.SqlStatement
import com.nexus.sqlitestudio.data.model.StatementKind
import com.nexus.sqlitestudio.data.model.StatementOutcome
import com.nexus.sqlitestudio.data.model.TableColumn
import com.nexus.sqlitestudio.data.model.TableInfo
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * The real execution engine. All queries run against a user workspace database file via
 * Android's native SQLite engine. The app never executes arbitrary user SQL against its
 * own metadata store.
 */
class SqlEngine(private val context: Context) {

    companion object {
        const val DEFAULT_ROW_LIMIT = 5_000
        const val MAX_IMPORT_BYTES = 128L * 1024L * 1024L
        private const val SQLITE_HEADER = "SQLite format 3\u0000"
    }

    fun open(file: File): SQLiteDatabase {
        file.parentFile?.mkdirs()
        return SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.CREATE_IF_NECESSARY,
        )
    }

    fun closeQuietly(db: SQLiteDatabase?) {
        try { db?.close() } catch (_: Exception) { }
    }

    fun sqliteVersion(db: SQLiteDatabase): String =
        rawQuery(db, "SELECT sqlite_version()") { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) ?: "unknown" else "unknown"
        } ?: "unknown"

    // ---------------------------------------------------------------- execution

    fun executeScript(
        db: SQLiteDatabase,
        script: String,
        rowLimit: Int = DEFAULT_ROW_LIMIT,
    ): ExecutionReport {
        val statements = SqlSplitter.split(script)
        if (statements.isEmpty()) {
            return ExecutionReport(emptyList(), 0, fatalError = "Nothing to run. Write a SQL statement first.")
        }
        val unclosedLine = SqlSplitter.unclosedConstructLine(script)
        if (unclosedLine != null) {
            return ExecutionReport(
                emptyList(), 0,
                fatalError = "Line $unclosedLine has an unterminated string or comment. Close the quote/comment and try again.",
            )
        }

        val kinds = statements.map { SqlAnalyzer.kindOf(it.sql) }
        val explicitTransaction = kinds.any { it == StatementKind.TRANSACTION }
        val nonTransactional = statements.any { s ->
            val first = SqlLexer.significantTokens(s.sql).firstOrNull()?.text?.uppercase()
            first == "VACUUM" || first == "ATTACH" || first == "DETACH"
        }
        val wrap = statements.size > 1 && !explicitTransaction && !nonTransactional

        val outcomes = mutableListOf<StatementOutcome>()
        var fatal: String? = null
        var failureLine: Int? = null
        var transactionOpen = false
        var successful = false
        val startAll = System.nanoTime()

        if (wrap) {
            try {
                db.beginTransaction()
                transactionOpen = true
            } catch (e: Exception) {
                // Non-fatal: fall back to non-transactional execution.
                fatal = null
            }
        }

        try {
            statements.forEachIndexed { index, statement ->
                if (fatal != null) return@forEachIndexed
                val kind = kinds[index]
                val start = System.nanoTime()
                try {
                    val outcome = executeOne(db, index, statement, kind, rowLimit)
                    outcomes += outcome.copy(durationMs = (System.nanoTime() - start) / 1_000_000)
                } catch (e: Exception) {
                    val elapsed = (System.nanoTime() - start) / 1_000_000
                    val message = readableError(e, statement.sql)
                    outcomes += StatementOutcome(
                        index = index,
                        sql = statement.sql,
                        kind = kind,
                        success = false,
                        error = message,
                        errorLine = statement.lineNumber,
                        durationMs = elapsed,
                    )
                    fatal = message
                    failureLine = statement.lineNumber
                }
            }
            successful = fatal == null
        } finally {
            if (transactionOpen) {
                try {
                    if (successful) db.setTransactionSuccessful()
                } finally {
                    try { db.endTransaction() } catch (_: Exception) { }
                }
            }
        }

        val total = (System.nanoTime() - startAll) / 1_000_000
        return ExecutionReport(
            statements = outcomes,
            totalDurationMs = total,
            rolledBack = transactionOpen && !successful,
            fatalError = fatal?.let { if (failureLine != null) "Line $failureLine: $it" else it },
        )
    }

    private fun executeOne(
        db: SQLiteDatabase,
        index: Int,
        statement: SqlStatement,
        kind: StatementKind,
        rowLimit: Int,
    ): StatementOutcome {
        return when (kind) {
            StatementKind.QUERY -> {
                try {
                    val result = runQuery(db, statement.sql, rowLimit)
                    StatementOutcome(
                        index, statement.sql, kind, true,
                        result = result,
                        message = "${result.rowCount} row${if (result.rowCount == 1) "" else "s"} returned" +
                            if (result.truncated) " (display limited to $rowLimit)" else "",
                    )
                } catch (e: SQLiteException) {
                    if (looksLikeNonQuery(e)) {
                        val affected = db.compileStatement(statement.sql).executeUpdateDelete()
                        StatementOutcome(
                            index, statement.sql, kind, true,
                            affectedRows = affected,
                            message = "$affected row${if (affected == 1) "" else "s"} affected",
                        )
                    } else {
                        throw e
                    }
                }
            }
            StatementKind.INSERT, StatementKind.UPDATE, StatementKind.DELETE -> {
                val affected = try {
                    db.compileStatement(statement.sql).executeUpdateDelete()
                } catch (e: SQLiteException) {
                    // Some statements (e.g. INSERT ... RETURNING) return rows instead of
                    // an affected count. Try as a query before reporting the original error.
                    val result = try {
                        runQuery(db, statement.sql, rowLimit)
                    } catch (_: Exception) {
                        throw e
                    }
                    return StatementOutcome(
                        index, statement.sql, kind, true,
                        result = result,
                        message = "${result.rowCount} row${if (result.rowCount == 1) "" else "s"} returned",
                    )
                }
                StatementOutcome(
                    index, statement.sql, kind, true,
                    affectedRows = affected,
                    message = "$affected row${if (affected == 1) "" else "s"} affected",
                )
            }
            StatementKind.PRAGMA -> {
                val result = try {
                    runQuery(db, statement.sql, rowLimit)
                } catch (e: SQLiteException) {
                    db.execSQL(statement.sql)
                    null
                }
                StatementOutcome(
                    index, statement.sql, kind, true,
                    result = result,
                    message = if (result == null) "PRAGMA applied" else "PRAGMA returned ${result.rowCount} row(s)",
                )
            }
            else -> {
                db.execSQL(statement.sql)
                val label = when (kind) {
                    StatementKind.CREATE -> "Object created"
                    StatementKind.ALTER -> "Table altered"
                    StatementKind.DROP -> "Object dropped"
                    StatementKind.TRANSACTION -> "Transaction statement executed"
                    else -> "Statement executed"
                }
                StatementOutcome(index, statement.sql, kind, true, message = label)
            }
        }
    }

    private fun looksLikeNonQuery(e: SQLiteException): Boolean {
        val m = e.message ?: return false
        return m.contains("Queries can be performed", ignoreCase = true) ||
            m.contains("not a query", ignoreCase = true) ||
            m.contains("returning", ignoreCase = true)
    }

    private fun runQuery(db: SQLiteDatabase, sql: String, rowLimit: Int): QueryResult {
        db.rawQuery(sql, null).use { cursor ->
            val names = cursor.columnNames
            val types = arrayOfNulls<String>(names.size)
            val rows = mutableListOf<List<String?>>()
            var truncated = false
            while (cursor.moveToNext()) {
                if (rows.size >= rowLimit) {
                    truncated = true
                    break
                }
                val row = ArrayList<String?>(names.size)
                for (i in names.indices) {
                    val type = cursor.getType(i)
                    val label = typeLabel(type)
                    if (types[i] == null && type != Cursor.FIELD_TYPE_NULL) types[i] = label
                    row += when (type) {
                        Cursor.FIELD_TYPE_NULL -> null
                        Cursor.FIELD_TYPE_BLOB -> {
                            val bytes = cursor.getBlob(i)
                            "<BLOB ${bytes?.size ?: 0} bytes>"
                        }
                        Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i).toString()
                        Cursor.FIELD_TYPE_FLOAT -> formatReal(cursor.getDouble(i))
                        else -> cursor.getString(i)
                    }
                }
                rows += row
            }
            return QueryResult(
                columns = names.mapIndexed { i, name -> ResultColumn(name, types[i]) },
                rows = rows,
                truncated = truncated,
                rowCount = rows.size,
            )
        }
    }

    private fun formatReal(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return value.toString()
        val asLong = value.toLong()
        return if (value == asLong.toDouble() && kotlin.math.abs(value) < 1e15) {
            asLong.toString()
        } else {
            // Trim trailing zeros without losing precision.
            java.math.BigDecimal(value.toString()).stripTrailingZeros().toPlainString()
        }
    }

    private fun typeLabel(type: Int): String = when (type) {
        Cursor.FIELD_TYPE_INTEGER -> "INTEGER"
        Cursor.FIELD_TYPE_FLOAT -> "REAL"
        Cursor.FIELD_TYPE_BLOB -> "BLOB"
        Cursor.FIELD_TYPE_NULL -> "NULL"
        else -> "TEXT"
    }

    private fun readableError(e: Exception, sql: String): String {
        val raw = e.message?.trim().orEmpty()
        val lower = raw.lowercase()
        val hint = when {
            lower.contains("no such table") -> {
                val table = Regex("no such table:?\\s*([\\w.]+)", RegexOption.IGNORE_CASE)
                    .find(raw)?.groupValues?.getOrNull(1)
                "The table${if (table != null) " \"$table\"" else ""} does not exist in this database. " +
                    "Check the name or create it first."
            }
            lower.contains("no such column") -> "That column does not exist. Check the column name and the table's schema in the Explorer."
            lower.contains("syntax error") -> "SQLite could not parse this statement. Check for a missing comma, parenthesis or keyword."
            lower.contains("incomplete input") -> "The statement is incomplete. A quote, parenthesis or keyword is missing."
            lower.contains("unique constraint") -> "A UNIQUE or PRIMARY KEY value already exists. Use a different value or update the existing row."
            lower.contains("not null constraint") -> "A NOT NULL column was given no value. Provide a value for every required column."
            lower.contains("foreign key constraint") -> "The foreign key does not match a row in the referenced table. Insert the parent row first."
            lower.contains("check constraint") -> "A CHECK constraint rejected this value."
            lower.contains("table") && lower.contains("already exists") -> "That table already exists. Use a different name or drop the old table."
            lower.contains("cannot start a transaction") || lower.contains("within a transaction") ->
                "Transaction commands cannot be nested here. Remove the extra BEGIN/COMMIT."
            lower.contains("readonly") || lower.contains("read-only") -> "The database file is read-only."
            lower.contains("database is locked") -> "The database is busy. Close other operations and try again."
            lower.contains("disk i/o") || lower.contains("full") -> "The device could not write the database. Check free storage space."
            lower.contains("no such function") -> "That function is not available in this SQLite build. Check the SQLite limitations list."
            else -> "SQLite reported: ${raw.ifBlank { "unknown error" }}"
        }
        val snippet = sql.lineSequence().firstOrNull()?.trim()?.take(80)
        return if (snippet.isNullOrBlank()) hint else "$hint\nStatement: $snippet"
    }

    // ---------------------------------------------------------------- schema

    fun schema(db: SQLiteDatabase): SchemaSnapshot {
        val tables = mutableListOf<TableInfo>()
        val indexes = mutableListOf<IndexInfo>()
        val foreignKeys = mutableListOf<ForeignKeyInfo>()
        try {
            db.rawQuery(
                "SELECT name, type, sql FROM sqlite_master " +
                    "WHERE type IN ('table','view') AND name NOT LIKE 'sqlite_%' ORDER BY name",
                null,
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(0)
                    val type = cursor.getString(1) ?: "table"
                    val createSql = cursor.getString(2)
                    val columns = tableColumns(db, name)
                    val rowCount = if (type == "table") {
                        try {
                            db.rawQuery("SELECT COUNT(*) FROM ${quote(name)}", null).use { c ->
                                if (c.moveToFirst()) c.getInt(0) else 0
                            }
                        } catch (_: Exception) { null }
                    } else null
                    tables += TableInfo(name, type, columns, rowCount, createSql)
                }
            }
            tables.filter { it.type == "table" }.forEach { table ->
                indexes += indexesFor(db, table.name)
                foreignKeys += foreignKeysFor(db, table.name)
            }
        } catch (_: Exception) {
            // A freshly created or malformed database may have no readable schema.
        }
        return SchemaSnapshot(tables, indexes, foreignKeys)
    }

    fun tableColumns(db: SQLiteDatabase, table: String): List<TableColumn> {
        val columns = mutableListOf<TableColumn>()
        try {
            db.rawQuery("PRAGMA table_info(${quote(table)})", null).use { cursor ->
                while (cursor.moveToNext()) {
                    columns += TableColumn(
                        name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        type = cursor.getString(cursor.getColumnIndexOrThrow("type")) ?: "",
                        notNull = cursor.getInt(cursor.getColumnIndexOrThrow("notnull")) != 0,
                        defaultValue = cursor.getString(cursor.getColumnIndexOrThrow("dflt_value")),
                        primaryKey = cursor.getInt(cursor.getColumnIndexOrThrow("pk")) != 0,
                    )
                }
            }
        } catch (_: Exception) { }
        return columns
    }

    private fun indexesFor(db: SQLiteDatabase, table: String): List<IndexInfo> {
        val result = mutableListOf<IndexInfo>()
        try {
            db.rawQuery("PRAGMA index_list(${quote(table)})", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    val unique = cursor.getInt(cursor.getColumnIndexOrThrow("unique")) != 0
                    val origin = cursor.getString(cursor.getColumnIndexOrThrow("origin")) ?: "c"
                    val cols = mutableListOf<String>()
                    try {
                        db.rawQuery("PRAGMA index_info(${quote(name)})", null).use { info ->
                            while (info.moveToNext()) {
                                cols += info.getString(info.getColumnIndexOrThrow("name")) ?: "(expression)"
                            }
                        }
                    } catch (_: Exception) { }
                    result += IndexInfo(name, table, unique, origin, cols)
                }
            }
        } catch (_: Exception) { }
        return result
    }

    private fun foreignKeysFor(db: SQLiteDatabase, table: String): List<ForeignKeyInfo> {
        val result = mutableListOf<ForeignKeyInfo>()
        try {
            db.rawQuery("PRAGMA foreign_key_list(${quote(table)})", null).use { cursor ->
                while (cursor.moveToNext()) {
                    result += ForeignKeyInfo(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                        table = table,
                        fromColumn = cursor.getString(cursor.getColumnIndexOrThrow("from")),
                        toTable = cursor.getString(cursor.getColumnIndexOrThrow("table")),
                        toColumn = cursor.getString(cursor.getColumnIndexOrThrow("to")),
                        onUpdate = cursor.getString(cursor.getColumnIndexOrThrow("on_update")) ?: "",
                        onDelete = cursor.getString(cursor.getColumnIndexOrThrow("on_delete")) ?: "",
                    )
                }
            }
        } catch (_: Exception) { }
        return result
    }

    fun tableData(db: SQLiteDatabase, table: String, limit: Int = 200, search: String? = null): QueryResult {
        val where = if (!search.isNullOrBlank()) {
            val cols = tableColumns(db, table).map { quote(it.name) }
            if (cols.isEmpty()) "" else " WHERE " + cols.joinToString(" OR ") {
                "CAST($it AS TEXT) LIKE ${literal("%$search%")}"
            }
        } else ""
        return runQuery(db, "SELECT * FROM ${quote(table)}$where LIMIT $limit", limit)
    }

    fun countRows(db: SQLiteDatabase, table: String): Int? = try {
        db.rawQuery("SELECT COUNT(*) FROM ${quote(table)}", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else null
        }
    } catch (_: Exception) { null }

    fun listTableNames(db: SQLiteDatabase): List<String> {
        val names = mutableListOf<String>()
        try {
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name", null).use { c ->
                while (c.moveToNext()) names += c.getString(0)
            }
        } catch (_: Exception) { }
        return names
    }

    /** Reads the first non-null value of a query, if any. */
    fun <T> rawQuery(db: SQLiteDatabase, sql: String, mapper: (Cursor) -> T?): T? {
        return try {
            db.rawQuery(sql, null).use { cursor ->
                if (cursor.moveToFirst()) mapper(cursor) else null
            }
        } catch (_: Exception) { null }
    }

    fun quote(identifier: String): String = "\"" + identifier.replace("\"", "\"\"") + "\""

    private fun literal(value: String): String = "'" + value.replace("'", "''") + "'"

    // ---------------------------------------------------------------- files

    /** Validates that a stream is a SQLite database without importing it. */
    fun validateDatabaseStream(input: InputStream, size: Long): String? {
        if (size > MAX_IMPORT_BYTES) {
            return "The file is larger than ${MAX_IMPORT_BYTES / (1024 * 1024)} MB. Choose a smaller database."
        }
        if (size <= 0) return "The selected file is empty."
        val header = ByteArray(16)
        var read = 0
        while (read < 16) {
            val n = input.read(header, read, 16 - read)
            if (n <= 0) break
            read += n
        }
        if (read < 16) return "The file is too small to be a SQLite database."
        val text = String(header, Charsets.ISO_8859_1)
        if (text != SQLITE_HEADER) return "This is not a SQLite database file (missing \"SQLite format 3\" header)."
        return null
    }

    fun integrityCheck(file: File): String? {
        return try {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val result = rawQuery(db, "PRAGMA quick_check", mapper = { it.getString(0) })
                if (result != null && !result.equals("ok", ignoreCase = true)) {
                    "The database file is damaged: $result"
                } else null
            }
        } catch (e: Exception) {
            "SQLite could not open the imported file: ${e.message}"
        }
    }

    fun exportDatabase(db: SQLiteDatabase, output: java.io.OutputStream): Boolean {
        val path = db.path ?: return false
        try { db.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { } } catch (_: Exception) { }
        File(path).inputStream().use { input -> input.copyTo(output) }
        return true
    }
}
