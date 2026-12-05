package com.nexus.sqlitestudio.data.db

/**
 * A conservative SQL formatter for SQLite.
 *
 * It never rewrites literals, comments or identifiers. Keywords and built-in types are
 * upper-cased, major clauses start on a new line, and parentheses are indented. This is
 * intentionally not a "smart" formatter: the output is predictable and safe to run.
 */
object SqlFormatter {

    private val clauseKeywords = setOf(
        "SELECT", "FROM", "WHERE", "GROUP", "HAVING", "ORDER", "LIMIT", "OFFSET", "VALUES",
        "SET", "UNION", "EXCEPT", "INTERSECT", "RETURNING", "WINDOW",
    )
    private val joinStarters = setOf("JOIN", "LEFT", "RIGHT", "FULL", "INNER", "CROSS", "NATURAL", "OUTER")

    fun format(sql: String): String {
        if (sql.isBlank()) return ""
        val tokens = SqlLexer.tokenize(sql)
        val out = StringBuilder()
        var depth = 0
        var pendingSpace = false
        var atLineStart = true
        var lastSignificant: SqlToken? = null

        fun newline() {
            // Trim trailing spaces before a new line.
            while (out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
            if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
            atLineStart = true
            pendingSpace = false
        }

        fun writeIndent(extra: Int = 0) {
            if (atLineStart) {
                repeat((depth + extra).coerceAtLeast(0)) { out.append("  ") }
                atLineStart = false
            }
        }

        fun write(text: String) {
            if (pendingSpace && !atLineStart && out.isNotEmpty() && out.last() != '\n' && out.last() != ' ') {
                out.append(' ')
            }
            writeIndent()
            out.append(text)
            pendingSpace = false
            atLineStart = false
        }

        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            if (token.type == SqlTokenType.WHITESPACE) {
                pendingSpace = true
                i++
                continue
            }
            if (token.type == SqlTokenType.COMMENT) {
                if (token.text.startsWith("--")) {
                    if (!atLineStart) newline()
                    writeIndent()
                    out.append(token.text.trimEnd())
                    newline()
                } else {
                    write(token.text)
                    pendingSpace = true
                }
                i++
                continue
            }

            val upper = token.text.uppercase()
            val isKeyword = token.type == SqlTokenType.KEYWORD || token.type == SqlTokenType.TYPE
            val text = if (isKeyword) upper else token.text

            when {
                token.text == "(" -> {
                    write("(")
                    depth++
                    pendingSpace = false
                }
                token.text == ")" -> {
                    depth = (depth - 1).coerceAtLeast(0)
                    while (out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
                    out.append(")")
                    atLineStart = false
                    pendingSpace = false
                }
                token.text == "," -> {
                    while (out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
                    out.append(",")
                    pendingSpace = true
                }
                token.text == "." -> {
                    while (out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
                    out.append(".")
                    pendingSpace = false
                }
                token.text == ";" -> {
                    while (out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
                    out.append(";")
                    newline()
                    depth = 0
                }
                upper in clauseKeywords && depth == 0 -> {
                    newline()
                    write(text)
                    pendingSpace = true
                }
                upper in joinStarters && depth == 0 -> {
                    val prev = lastSignificant?.text?.uppercase()
                    if (prev in joinStarters && upper == "JOIN") {
                        write(text)
                    } else {
                        newline()
                        write(text)
                    }
                    pendingSpace = true
                }
                upper == "AND" || upper == "OR" -> {
                    write(text)
                    pendingSpace = true
                }
                token.type == SqlTokenType.OPERATOR -> {
                    while (out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
                    if (out.isNotEmpty() && out.last() != '\n') out.append(' ')
                    out.append(token.text)
                    atLineStart = false
                    pendingSpace = true
                }
                else -> {
                    write(text)
                    pendingSpace = true
                }
            }
            lastSignificant = token
            i++
        }

        return out.toString().trim().replace(Regex("\n{3,}"), "\n\n")
    }
}
