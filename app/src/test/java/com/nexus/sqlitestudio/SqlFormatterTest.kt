package com.nexus.sqlitestudio

import com.nexus.sqlitestudio.data.Csv
import com.nexus.sqlitestudio.data.db.SqlFormatter
import com.nexus.sqlitestudio.data.model.QueryResult
import com.nexus.sqlitestudio.data.model.ResultColumn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlFormatterTest {

    @Test
    fun uppercasesKeywordsAndBreaksClauses() {
        val formatted = SqlFormatter.format("select Name, GPA from Students where GPA >= 4.5 order by GPA desc")
        assertTrue(formatted.contains("SELECT"))
        assertTrue(formatted.contains("\nFROM Students"))
        assertTrue(formatted.contains("\nWHERE GPA >= 4.5"))
        assertTrue(formatted.contains("\nORDER BY GPA DESC"))
    }

    @Test
    fun preservesStringLiteralsExactly() {
        val formatted = SqlFormatter.format("select * from t where name = 'Rahim; Select'")
        assertTrue(formatted.contains("'Rahim; Select'"))
    }

    @Test
    fun preservesComments() {
        val formatted = SqlFormatter.format("-- keep this\nselect 1;")
        assertTrue(formatted.contains("-- keep this"))
    }

    @Test
    fun formatsTwoStatements() {
        val formatted = SqlFormatter.format("select 1; select 2;")
        assertTrue(formatted.contains("SELECT 1;"))
        assertTrue(formatted.contains("SELECT 2;"))
    }

    @Test
    fun doesNotChangeIdentifiers() {
        val formatted = SqlFormatter.format("select studentName from MyTable")
        assertTrue(formatted.contains("studentName"))
        assertTrue(formatted.contains("MyTable"))
    }
}

class CsvTest {

    @Test
    fun escapesCommasQuotesAndNewlines() {
        assertEquals("plain", Csv.escape("plain"))
        assertEquals("\"a,b\"", Csv.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", Csv.escape("say \"hi\""))
        assertEquals("\"line1\nline2\"", Csv.escape("line1\nline2"))
    }

    @Test
    fun serializesResultWithHeaderAndNulls() {
        val result = QueryResult(
            columns = listOf(ResultColumn("ID", "INTEGER"), ResultColumn("Name", "TEXT")),
            rows = listOf(listOf("1", "Rahim"), listOf("2", null)),
        )
        val csv = Csv.from(result)
        assertEquals("ID,Name\r\n1,Rahim\r\n2,\r\n", csv)
    }

    @Test
    fun suggestedFileNameEndsWithCsv() {
        assertTrue(Csv.suggestedFileName().endsWith(".csv"))
    }
}
