package com.nexus.sqlitestudio.practice

import android.database.sqlite.SQLiteDatabase
import com.nexus.sqlitestudio.data.db.SqlEngine
import com.nexus.sqlitestudio.data.model.QueryResult
import com.nexus.sqlitestudio.data.model.ResultColumn
import java.math.BigDecimal

/**
 * Validates a practice submission against the real database state.
 *
 * Nothing here inspects the submitted SQL text. Schema checks use PRAGMA table_info,
 * result checks compare actual rows produced by the student's query, and effect checks
 * run a hidden verification query.
 */
object PracticeValidator {

    data class Outcome(
        val passed: Boolean,
        val messages: List<String>,
        val expected: QueryResult? = null,
    )

    fun validate(
        validation: Validation,
        db: SQLiteDatabase,
        lastResult: QueryResult?,
        engine: SqlEngine,
    ): Outcome = when (validation) {
        is Validation.Schema -> validateSchema(validation, db, engine)
        is Validation.ResultMatch -> validateResult(validation, lastResult)
        is Validation.CheckQuery -> validateCheckQuery(validation, db)
    }

    private fun validateSchema(
        validation: Validation.Schema,
        db: SQLiteDatabase,
        engine: SqlEngine,
    ): Outcome {
        val problems = mutableListOf<String>()
        val tableNames = engine.listTableNames(db)
        validation.tables.forEach { required ->
            val actualName = tableNames.firstOrNull { it.equals(required.name, ignoreCase = true) }
            if (actualName == null) {
                problems += "Table \"${required.name}\" was not found. Tables in the database: " +
                    (if (tableNames.isEmpty()) "(none)" else tableNames.joinToString(", "))
                return@forEach
            }
            val columns = engine.tableColumns(db, actualName)
            required.columns.forEach { req ->
                val actual = columns.firstOrNull { it.name.equals(req.name, ignoreCase = true) }
                if (actual == null) {
                    problems += "Column \"${req.name}\" is missing from $actualName. Found: " +
                        columns.joinToString(", ") { it.name }
                } else {
                    if (req.typeContains != null && !actual.type.uppercase().contains(req.typeContains.uppercase())) {
                        problems += "Column \"${actual.name}\" has type \"${actual.type}\", expected a type containing ${req.typeContains}."
                    }
                    if (req.primaryKey == true && !actual.primaryKey) {
                        problems += "Column \"${actual.name}\" must be a PRIMARY KEY."
                    }
                    if (req.notNull == true && !actual.notNull && !actual.primaryKey) {
                        problems += "Column \"${actual.name}\" must be NOT NULL."
                    }
                }
            }
        }
        return if (problems.isEmpty()) {
            Outcome(true, listOf("Schema verified: required tables, columns and constraints exist."))
        } else {
            Outcome(false, problems)
        }
    }

    private fun validateResult(validation: Validation.ResultMatch, actual: QueryResult?): Outcome {
        val expected = QueryResult(
            columns = validation.expectedColumns.map { ResultColumn(it, null) },
            rows = validation.expectedRows,
        )
        if (actual == null) {
            return Outcome(false, listOf("No result rows were returned. Your script must end with a SELECT query."), expected)
        }
        val problems = mutableListOf<String>()
        if (actual.columns.size != validation.expectedColumns.size) {
            problems += "Expected ${validation.expectedColumns.size} columns " +
                "(${validation.expectedColumns.joinToString(", ")}), but the query returned ${actual.columns.size} " +
                "(${actual.columns.joinToString(", ") { it.name }})."
            return Outcome(false, problems, expected)
        }
        if (actual.rowCount != validation.expectedRows.size) {
            problems += "Expected ${validation.expectedRows.size} row(s), but the query returned ${actual.rowCount}."
        }
        val actualRows = actual.rows.map { row -> row.map { normalize(it) } }
        val expectedRows = validation.expectedRows.map { row -> row.map { normalize(it) } }

        if (validation.ordered) {
            val max = minOf(actualRows.size, expectedRows.size)
            for (i in 0 until max) {
                if (actualRows[i] != expectedRows[i]) {
                    problems += "Row ${i + 1} differs. Expected ${formatRow(expectedRows[i])}, got ${formatRow(actualRows[i])}."
                    break
                }
            }
        } else {
            val actualSorted = actualRows.map { it.joinToString("\u0001") }.sorted()
            val expectedSorted = expectedRows.map { it.joinToString("\u0001") }.sorted()
            if (actualSorted != expectedSorted) {
                val missing = expectedSorted - actualSorted.toSet()
                if (missing.isNotEmpty()) {
                    problems += "Missing expected row(s): " + missing.take(3).joinToString("; ") { it.replace("\u0001", " | ") }
                }
                val extra = actualSorted - expectedSorted.toSet()
                if (extra.isNotEmpty()) {
                    problems += "Unexpected row(s): " + extra.take(3).joinToString("; ") { it.replace("\u0001", " | ") }
                }
                if (missing.isEmpty() && extra.isEmpty()) {
                    problems += "The rows are correct but appear a different number of times."
                }
            }
        }
        return if (problems.isEmpty()) {
            Outcome(true, listOf("Correct! The result matches the expected output."), expected)
        } else {
            Outcome(false, problems.distinct(), expected)
        }
    }

    private fun validateCheckQuery(validation: Validation.CheckQuery, db: SQLiteDatabase): Outcome {
        val actual = try {
            db.rawQuery(validation.sql, null).use { cursor ->
                val rows = mutableListOf<List<String?>>()
                while (cursor.moveToNext()) {
                    val row = ArrayList<String?>(cursor.columnCount)
                    for (i in 0 until cursor.columnCount) {
                        row += when (cursor.getType(i)) {
                            android.database.Cursor.FIELD_TYPE_NULL -> null
                            android.database.Cursor.FIELD_TYPE_BLOB -> "<BLOB>"
                            android.database.Cursor.FIELD_TYPE_FLOAT ->
                                BigDecimal(cursor.getDouble(i).toString()).stripTrailingZeros().toPlainString()
                            else -> cursor.getString(i)
                        }
                    }
                    rows += row
                }
                rows
            }
        } catch (e: Exception) {
            return Outcome(false, listOf("The verification query could not run: ${e.message}"))
        }
        val expected = validation.expectedRows
        val actualNormalized = actual.map { it.map { v -> normalize(v) } }
        val expectedNormalized = expected.map { it.map { v -> normalize(v) } }
        val passed = actualNormalized == expectedNormalized
        val messages = if (passed) {
            listOf("Correct! The database now contains exactly the expected data.")
        } else {
            listOf(
                "The database does not match the expected state. " +
                    "Expected ${formatRow(expectedNormalized.firstOrNull() ?: emptyList())}, " +
                    "found ${formatRow(actualNormalized.firstOrNull() ?: emptyList())}.",
            )
        }
        return Outcome(
            passed,
            messages,
            QueryResult(
                columns = expected.firstOrNull()?.indices?.map { ResultColumn("Check ${it + 1}", null) } ?: emptyList(),
                rows = expected,
            ),
        )
    }

    fun normalize(value: String?): String? {
        if (value == null) return null
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return ""
        val numeric = runCatching { BigDecimal(trimmed) }.getOrNull()
        return if (numeric != null) {
            numeric.stripTrailingZeros().toPlainString()
        } else {
            trimmed
        }
    }

    private fun formatRow(row: List<String?>): String =
        row.joinToString(" | ") { it ?: "NULL" }
}
