package com.nexus.sqlitestudio.data

import com.nexus.sqlitestudio.data.model.QueryResult

/** CSV serialisation for result sets, following RFC 4180 quoting rules. */
object Csv {

    fun from(result: QueryResult): String {
        val sb = StringBuilder()
        sb.append(result.columns.joinToString(",") { escape(it.name) }).append("\r\n")
        result.rows.forEach { row ->
            sb.append(row.joinToString(",") { escape(it ?: "") }).append("\r\n")
        }
        return sb.toString()
    }

    fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun suggestedFileName(prefix: String = "sqlite-studio-result"): String {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        return "$prefix-$stamp.csv"
    }
}
