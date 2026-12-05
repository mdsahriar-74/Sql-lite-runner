package com.nexus.sqlitestudio.data.db

import com.nexus.sqlitestudio.data.model.SafetyAnalysis
import com.nexus.sqlitestudio.data.model.SafetyWarning
import com.nexus.sqlitestudio.data.model.SqlStatement
import com.nexus.sqlitestudio.data.model.StatementKind

/** Classifies statements and detects destructive operations that need confirmation. */
object SqlAnalyzer {

    fun kindOf(statement: String): StatementKind {
        val tokens = SqlLexer.significantTokens(statement)
        val first = tokens.firstOrNull()?.text?.uppercase() ?: return StatementKind.OTHER
        return when (first) {
            "SELECT", "VALUES", "WITH", "EXPLAIN" -> StatementKind.QUERY
            "INSERT", "REPLACE" -> StatementKind.INSERT
            "UPDATE" -> StatementKind.UPDATE
            "DELETE" -> StatementKind.DELETE
            "CREATE" -> StatementKind.CREATE
            "ALTER" -> StatementKind.ALTER
            "DROP" -> StatementKind.DROP
            "PRAGMA" -> StatementKind.PRAGMA
            "BEGIN", "COMMIT", "END", "ROLLBACK", "SAVEPOINT", "RELEASE" -> StatementKind.TRANSACTION
            else -> StatementKind.OTHER
        }
    }

    /** True if the statement has a WHERE keyword at parenthesis depth 0. */
    fun hasTopLevelWhere(statement: String): Boolean {
        val tokens = SqlLexer.significantTokens(statement)
        var depth = 0
        for (token in tokens) {
            when (token.text) {
                "(" -> depth++
                ")" -> if (depth > 0) depth--
                else -> if (depth == 0 && token.type == SqlTokenType.KEYWORD && token.text.equals("WHERE", true)) {
                    return true
                }
            }
        }
        return false
    }

    fun analyze(statements: List<SqlStatement>): SafetyAnalysis {
        val warnings = mutableListOf<SafetyWarning>()
        statements.forEachIndexed { index, statement ->
            val kind = kindOf(statement.sql)
            val upper = statement.sql.uppercase()
            when (kind) {
                StatementKind.DROP -> {
                    val target = when {
                        Regex("\\bDROP\\s+TABLE\\b").containsMatchIn(upper) -> "table"
                        Regex("\\bDROP\\s+INDEX\\b").containsMatchIn(upper) -> "index"
                        Regex("\\bDROP\\s+VIEW\\b").containsMatchIn(upper) -> "view"
                        Regex("\\bDROP\\s+TRIGGER\\b").containsMatchIn(upper) -> "trigger"
                        else -> "database object"
                    }
                    warnings += SafetyWarning(
                        statementIndex = index,
                        title = "DROP $target",
                        detail = "This permanently removes a $target and its data from the project database. " +
                            "This cannot be undone unless the database was exported first.",
                        severity = SafetyWarning.Severity.DESTRUCTIVE,
                    )
                }
                StatementKind.DELETE -> {
                    if (!hasTopLevelWhere(statement.sql)) {
                        warnings += SafetyWarning(
                            statementIndex = index,
                            title = "DELETE without WHERE",
                            detail = "This deletes every row in the table. Add a WHERE clause to limit the rows, " +
                                "or confirm if you really want to empty the table.",
                            severity = SafetyWarning.Severity.DESTRUCTIVE,
                        )
                    }
                }
                StatementKind.UPDATE -> {
                    if (!hasTopLevelWhere(statement.sql)) {
                        warnings += SafetyWarning(
                            statementIndex = index,
                            title = "UPDATE without WHERE",
                            detail = "This updates every row in the table. Add a WHERE clause to target specific rows.",
                            severity = SafetyWarning.Severity.DESTRUCTIVE,
                        )
                    }
                }
                StatementKind.ALTER -> {
                    if (Regex("\\bALTER\\s+TABLE\\b.*\\b(DROP|RENAME)\\b").containsMatchIn(upper)) {
                        warnings += SafetyWarning(
                            statementIndex = index,
                            title = "Destructive schema change",
                            detail = "Dropping or renaming a column can remove data or break saved queries. " +
                                "Export the database before making structural changes.",
                            severity = SafetyWarning.Severity.DESTRUCTIVE,
                        )
                    }
                }
                else -> Unit
            }

            if (Regex("\\bCREATE\\s+DATABASE\\b").containsMatchIn(upper)) {
                warnings += SafetyWarning(
                    statementIndex = index,
                    title = "SQLite has no CREATE DATABASE",
                    detail = "A SQLite database is a single file. Use Databases → New database to create one, " +
                        "then create tables inside it.",
                    severity = SafetyWarning.Severity.INFO,
                )
            }
            if (Regex("\\bTRUNCATE\\s+TABLE\\b").containsMatchIn(upper)) {
                warnings += SafetyWarning(
                    statementIndex = index,
                    title = "TRUNCATE is not supported",
                    detail = "SQLite has no TRUNCATE. Use DELETE FROM table_name; instead. " +
                        "You can reset AUTOINCREMENT with DELETE FROM sqlite_sequence WHERE name='table_name';",
                    severity = SafetyWarning.Severity.INFO,
                )
            }
            if (Regex("\\b(RIGHT|FULL)\\s+(OUTER\\s+)?JOIN\\b").containsMatchIn(upper)) {
                warnings += SafetyWarning(
                    statementIndex = index,
                    title = "RIGHT/FULL JOIN may be unsupported",
                    detail = "Older Android SQLite builds do not support RIGHT or FULL OUTER JOIN. " +
                        "Rewrite using LEFT JOIN with the tables in the opposite order.",
                    severity = SafetyWarning.Severity.INFO,
                )
            }
            if (Regex("\\bALTER\\s+TABLE\\b.*\\bALTER\\s+COLUMN\\b").containsMatchIn(upper)) {
                warnings += SafetyWarning(
                    statementIndex = index,
                    title = "ALTER COLUMN is not supported",
                    detail = "SQLite cannot change a column's type in place. Create a new table with the desired " +
                        "schema, copy rows with INSERT INTO ... SELECT, then rename the tables.",
                    severity = SafetyWarning.Severity.INFO,
                )
            }
        }
        return SafetyAnalysis(
            warnings = warnings,
            requiresConfirmation = warnings.any { it.severity == SafetyWarning.Severity.DESTRUCTIVE },
        )
    }

    /** Returns the keyword suggestions that make sense for the current editor prefix. */
    fun autocompleteSuggestions(prefix: String, limit: Int = 8): List<String> {
        if (prefix.isBlank()) return emptyList()
        val upper = prefix.uppercase()
        val pool = SqlLexer.KEYWORDS + SqlLexer.FUNCTIONS
        return pool.filter { it.startsWith(upper) && it != upper }
            .sortedBy { it.length }
            .take(limit)
    }
}
