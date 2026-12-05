package com.nexus.sqlitestudio

import com.nexus.sqlitestudio.data.db.SqlAnalyzer
import com.nexus.sqlitestudio.data.db.SqlSplitter
import com.nexus.sqlitestudio.data.model.SafetyWarning
import com.nexus.sqlitestudio.data.model.StatementKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlAnalyzerTest {

    private fun analyze(sql: String) = SqlAnalyzer.analyze(SqlSplitter.split(sql))

    @Test
    fun classifiesStatements() {
        assertEquals(StatementKind.QUERY, SqlAnalyzer.kindOf("SELECT * FROM t"))
        assertEquals(StatementKind.INSERT, SqlAnalyzer.kindOf("INSERT INTO t VALUES (1)"))
        assertEquals(StatementKind.UPDATE, SqlAnalyzer.kindOf("UPDATE t SET a = 1"))
        assertEquals(StatementKind.DELETE, SqlAnalyzer.kindOf("DELETE FROM t"))
        assertEquals(StatementKind.CREATE, SqlAnalyzer.kindOf("CREATE TABLE t (id INTEGER)"))
        assertEquals(StatementKind.DROP, SqlAnalyzer.kindOf("DROP TABLE t"))
    }

    @Test
    fun warnsOnDropTable() {
        val analysis = analyze("DROP TABLE Students;")
        assertTrue(analysis.requiresConfirmation)
        assertEquals(SafetyWarning.Severity.DESTRUCTIVE, analysis.warnings.first().severity)
    }

    @Test
    fun warnsOnDeleteWithoutWhere() {
        assertTrue(analyze("DELETE FROM Students;").requiresConfirmation)
    }

    @Test
    fun allowsDeleteWithWhere() {
        assertFalse(analyze("DELETE FROM Students WHERE ID = 3;").requiresConfirmation)
    }

    @Test
    fun warnsOnUpdateWithoutWhere() {
        assertTrue(analyze("UPDATE Students SET GPA = 5.0;").requiresConfirmation)
    }

    @Test
    fun allowsUpdateWithWhere() {
        assertFalse(analyze("UPDATE Students SET GPA = 5.0 WHERE ID = 1;").requiresConfirmation)
    }

    @Test
    fun whereInsideSubqueryDoesNotCountAsTopLevelFilter() {
        // The DELETE itself has no WHERE at depth 0.
        assertFalse(SqlAnalyzer.hasTopLevelWhere("DELETE FROM t"))
        assertTrue(SqlAnalyzer.hasTopLevelWhere("DELETE FROM t WHERE id IN (SELECT id FROM x)"))
    }

    @Test
    fun whereKeywordInsideStringIsIgnored() {
        assertFalse(SqlAnalyzer.hasTopLevelWhere("DELETE FROM t WHERE_TEXT = 'WHERE'") )
    }

    @Test
    fun warnsOnCreateDatabaseAsUnsupported() {
        val analysis = analyze("CREATE DATABASE school;")
        assertTrue(analysis.warnings.any { it.title.contains("CREATE DATABASE") })
        assertFalse(analysis.requiresConfirmation)
    }

    @Test
    fun warnsOnTruncateAsUnsupported() {
        val analysis = analyze("TRUNCATE TABLE Students;")
        assertTrue(analysis.warnings.any { it.title.contains("TRUNCATE") })
    }

    @Test
    fun autocompleteReturnsPrefixMatches() {
        val suggestions = SqlAnalyzer.autocompleteSuggestions("SEL")
        assertTrue(suggestions.contains("SELECT"))
    }
}
