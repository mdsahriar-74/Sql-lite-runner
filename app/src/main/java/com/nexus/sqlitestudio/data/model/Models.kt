package com.nexus.sqlitestudio.data.model

/** A single SQL statement extracted from a script. */
data class SqlStatement(
    val sql: String,
    val startOffset: Int,
    val lineNumber: Int,
)

/** Column metadata for a result set. */
data class ResultColumn(
    val name: String,
    /** Runtime SQLite type observed in the first non-null row: INTEGER, REAL, TEXT, BLOB or NULL. */
    val type: String?,
)

/** Result of a SELECT-like statement. */
data class QueryResult(
    val columns: List<ResultColumn>,
    val rows: List<List<String?>>,
    val truncated: Boolean = false,
    val rowCount: Int = rows.size,
)

enum class StatementKind { QUERY, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, PRAGMA, TRANSACTION, OTHER }

/** Result of one statement in a script. */
data class StatementOutcome(
    val index: Int,
    val sql: String,
    val kind: StatementKind,
    val success: Boolean,
    val result: QueryResult? = null,
    val affectedRows: Int? = null,
    val message: String? = null,
    val error: String? = null,
    val errorLine: Int? = null,
    val durationMs: Long = 0,
)

/** Full report for a script execution. */
data class ExecutionReport(
    val statements: List<StatementOutcome>,
    val totalDurationMs: Long,
    val rolledBack: Boolean = false,
    val fatalError: String? = null,
) {
    val hasResults: Boolean get() = statements.any { it.result != null }
    val lastResult: QueryResult? get() = statements.lastOrNull { it.result != null }?.result
    val anyError: Boolean get() = statements.any { !it.success }
    val totalAffectedRows: Int get() = statements.sumOf { it.affectedRows ?: 0 }
}

/** Safety analysis for a script before execution. */
data class SafetyWarning(
    val statementIndex: Int,
    val title: String,
    val detail: String,
    val severity: Severity,
) {
    enum class Severity { INFO, DESTRUCTIVE }
}

data class SafetyAnalysis(
    val warnings: List<SafetyWarning>,
    val requiresConfirmation: Boolean,
)

// ---- Database / project metadata ----

data class Project(
    val id: String,
    val name: String,
    val dbFileName: String,
    val createdAt: Long,
    val lastModifiedAt: Long,
)

data class TableColumn(
    val name: String,
    val type: String,
    val notNull: Boolean,
    val defaultValue: String?,
    val primaryKey: Boolean,
)

data class TableInfo(
    val name: String,
    val type: String,
    val columns: List<TableColumn>,
    val rowCount: Int?,
    val createSql: String?,
)

data class IndexInfo(
    val name: String,
    val table: String,
    val unique: Boolean,
    val origin: String,
    val columns: List<String>,
)

data class ForeignKeyInfo(
    val id: Int,
    val table: String,
    val fromColumn: String,
    val toTable: String,
    val toColumn: String?,
    val onUpdate: String,
    val onDelete: String,
)

data class SchemaSnapshot(
    val tables: List<TableInfo> = emptyList(),
    val indexes: List<IndexInfo> = emptyList(),
    val foreignKeys: List<ForeignKeyInfo> = emptyList(),
)

data class SavedQuery(
    val id: String,
    val name: String,
    val sql: String,
    val projectId: String,
    val createdAt: Long,
    val favorite: Boolean = false,
)

data class RecentQuery(
    val sql: String,
    val projectId: String,
    val executedAt: Long,
    val durationMs: Long,
    val success: Boolean,
)

data class WorkspaceStats(
    val databases: Int = 0,
    val tables: Int = 0,
    val savedQueries: Int = 0,
    val completedLessons: Int = 0,
    val completedExercises: Int = 0,
    val totalExercises: Int = 0,
)

enum class SqliteLimit(val title: String, val detail: String) {
    NO_CREATE_DATABASE(
        "CREATE DATABASE is not supported",
        "SQLite stores each database as a single file. Create a new database from the Databases screen instead of running CREATE DATABASE.",
    ),
    LIMITED_ALTER(
        "ALTER TABLE is limited",
        "SQLite can RENAME a table, RENAME/ADD/DROP a column, but cannot change a column type or add constraints in place. Rebuild the table with CREATE TABLE ... AS or a new table + INSERT INTO ... SELECT.",
    ),
    NO_RIGHT_JOIN(
        "RIGHT / FULL OUTER JOIN are limited",
        "Android's bundled SQLite may not support RIGHT or FULL OUTER JOIN. Rewrite them with LEFT JOIN and swapped table order.",
    ),
    DYNAMIC_TYPING(
        "Dynamic typing",
        "SQLite does not strictly enforce column types. Declared types guide storage affinity, but values can still be stored with a different type.",
    ),
    NO_STORED_PROCEDURES(
        "No stored procedures",
        "SQLite has no stored procedures or user-defined SQL functions. Use triggers or do the work in application code.",
    ),
    NO_TRUNCATE(
        "TRUNCATE is not supported",
        "Use DELETE FROM table_name; to remove all rows. This keeps the table and its schema.",
    ),
}
