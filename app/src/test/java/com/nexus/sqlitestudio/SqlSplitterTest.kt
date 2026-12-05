package com.nexus.sqlitestudio

import com.nexus.sqlitestudio.data.db.SqlSplitter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlSplitterTest {

    @Test
    fun splitsSimpleStatements() {
        val result = SqlSplitter.split("SELECT 1; SELECT 2;")
        assertEquals(2, result.size)
        assertEquals("SELECT 1;", result[0].sql)
        assertEquals("SELECT 2;", result[1].sql)
    }

    @Test
    fun keepsSemicolonInsideStringLiteral() {
        val result = SqlSplitter.split("INSERT INTO t VALUES ('a;b'); SELECT * FROM t;")
        assertEquals(2, result.size)
        assertTrue(result[0].sql.contains("'a;b'"))
    }

    @Test
    fun ignoresSemicolonInsideLineComment() {
        val result = SqlSplitter.split("SELECT 1; -- comment; not a statement\nSELECT 2;")
        assertEquals(2, result.size)
        assertTrue(result[1].sql.contains("SELECT 2"))
    }

    @Test
    fun ignoresSemicolonInsideBlockComment() {
        val result = SqlSplitter.split("/* a; b; */ SELECT 1;")
        assertEquals(1, result.size)
        assertEquals("SELECT 1;", result[0].sql)
    }

    @Test
    fun handlesQuotedIdentifiers() {
        val result = SqlSplitter.split("SELECT \"a;b\" FROM t; SELECT 2;")
        assertEquals(2, result.size)
    }

    @Test
    fun keepsTriggerBodyTogether() {
        val script = """
            CREATE TRIGGER trg AFTER INSERT ON t
            BEGIN
                UPDATE t SET x = 1;
                INSERT INTO log VALUES (';');
            END;
            SELECT 1;
        """.trimIndent()
        val result = SqlSplitter.split(script)
        assertEquals(2, result.size)
        assertTrue(result[0].sql.startsWith("CREATE TRIGGER"))
        assertTrue(result[0].sql.trimEnd().endsWith("END;"))
        assertEquals("SELECT 1;", result[1].sql)
    }

    @Test
    fun reportsAccurateLineNumbers() {
        val result = SqlSplitter.split("\n\nSELECT 1;\nSELECT 2;")
        assertEquals(2, result.size)
        assertEquals(3, result[0].lineNumber)
        assertEquals(4, result[1].lineNumber)
    }

    @Test
    fun returnsEmptyForBlankScript() {
        assertTrue(SqlSplitter.split("   \n  ").isEmpty())
    }

    @Test
    fun detectsUnclosedString() {
        assertEquals(2, SqlSplitter.unclosedConstructLine("SELECT 1;\nSELECT 'oops;"))
        assertNull(SqlSplitter.unclosedConstructLine("SELECT 'ok';"))
    }

    @Test
    fun countsLogicalLines() {
        assertEquals(1, SqlSplitter.lineCount(""))
        assertEquals(1, SqlSplitter.lineCount("SELECT 1;"))
        assertEquals(3, SqlSplitter.lineCount("a\nb\nc"))
    }

    @Test
    fun doesNotLoseStatementsWithoutTrailingSemicolon() {
        val result = SqlSplitter.split("SELECT 1; SELECT 2")
        assertEquals(2, result.size)
        assertEquals("SELECT 2", result[1].sql)
    }
}
