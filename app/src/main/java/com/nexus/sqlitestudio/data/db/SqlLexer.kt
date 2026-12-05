package com.nexus.sqlitestudio.data.db

/** Token types used by the syntax highlighter, formatter and analyzer. */
enum class SqlTokenType {
    KEYWORD, FUNCTION, TYPE, STRING, NUMBER, COMMENT, OPERATOR, IDENTIFIER, PARAMETER, PUNCT, WHITESPACE
}

data class SqlToken(
    val text: String,
    val type: SqlTokenType,
    val start: Int,
    val end: Int,
)

/**
 * A small, dependency-free SQL lexer. It deliberately understands the lexical rules of
 * SQLite: single/double/backtick/bracket quoting, `--` and `/* */` comments, numeric
 * literals (including hex and exponents) and named/numbered parameters.
 */
object SqlLexer {

    val KEYWORDS: Set<String> = setOf(
        "ABORT", "ACTION", "ADD", "AFTER", "ALL", "ALTER", "ALWAYS", "ANALYZE", "AND", "AS",
        "ASC", "ATTACH", "AUTOINCREMENT", "BEFORE", "BEGIN", "BETWEEN", "BY", "CASCADE", "CASE",
        "CAST", "CHECK", "COLLATE", "COLUMN", "COMMIT", "CONFLICT", "CONSTRAINT", "CREATE",
        "CROSS", "CURRENT", "CURRENT_DATE", "CURRENT_TIME", "CURRENT_TIMESTAMP", "DATABASE",
        "DEFAULT", "DEFERRABLE", "DEFERRED", "DELETE", "DESC", "DETACH", "DISTINCT", "DO",
        "DROP", "EACH", "ELSE", "END", "ESCAPE", "EXCEPT", "EXCLUDE", "EXCLUSIVE", "EXISTS",
        "EXPLAIN", "FAIL", "FILTER", "FIRST", "FOLLOWING", "FOR", "FOREIGN", "FROM", "FULL",
        "GENERATED", "GLOB", "GROUP", "GROUPS", "HAVING", "IF", "IGNORE", "IMMEDIATE", "IN",
        "INDEX", "INDEXED", "INITIALLY", "INNER", "INSERT", "INSTEAD", "INTERSECT", "INTO",
        "IS", "ISNULL", "JOIN", "KEY", "LAST", "LEFT", "LIKE", "LIMIT", "MATCH", "MATERIALIZED",
        "NATURAL", "NO", "NOT", "NOTHING", "NOTNULL", "NULL", "NULLS", "OF", "OFFSET", "ON",
        "OR", "ORDER", "OTHERS", "OUTER", "OVER", "PARTITION", "PLAN", "PRAGMA", "PRECEDING",
        "PRIMARY", "QUERY", "RAISE", "RANGE", "RECURSIVE", "REFERENCES", "REGEXP", "REINDEX",
        "RELEASE", "RENAME", "REPLACE", "RESTRICT", "RETURNING", "RIGHT", "ROLLBACK", "ROW",
        "ROWS", "SAVEPOINT", "SELECT", "SET", "TABLE", "TEMP", "TEMPORARY", "THEN", "TIES",
        "TO", "TRANSACTION", "TRIGGER", "UNBOUNDED", "UNION", "UNIQUE", "UPDATE", "USING",
        "VACUUM", "VALUES", "VIEW", "VIRTUAL", "WHEN", "WHERE", "WINDOW", "WITH", "WITHOUT",
    )

    val FUNCTIONS: Set<String> = setOf(
        "ABS", "AVG", "CHANGES", "CHAR", "COALESCE", "CONCAT", "COUNT", "DATE", "DATETIME",
        "GROUP_CONCAT", "HEX", "IFNULL", "IIF", "INSTR", "JULIANDAY", "LENGTH", "LIKELIHOOD",
        "LOWER", "LTRIM", "MAX", "MIN", "NULLIF", "PRINTF", "QUOTE", "RANDOM", "REPLACE",
        "ROUND", "RTRIM", "SIGN", "SQLITE_VERSION", "STRFTIME", "SUBSTR", "SUBSTRING", "SUM",
        "TIME", "TOTAL", "TOTAL_CHANGES", "TRIM", "TYPEOF", "UNICODE", "UPPER", "ZEROBLOB",
    )

    val TYPES: Set<String> = setOf(
        "INTEGER", "INT", "TINYINT", "SMALLINT", "MEDIUMINT", "BIGINT", "UNSIGNED", "REAL",
        "DOUBLE", "FLOAT", "NUMERIC", "DECIMAL", "BOOLEAN", "TEXT", "VARCHAR", "CHARACTER",
        "CLOB", "BLOB", "DATE", "DATETIME", "TIMESTAMP", "JSON",
    )

    fun tokenize(sql: String): List<SqlToken> {
        val tokens = mutableListOf<SqlToken>()
        var i = 0
        while (i < sql.length) {
            val c = sql[i]
            val next = if (i + 1 < sql.length) sql[i + 1] else '\u0000'
            when {
                c.isWhitespace() -> {
                    val start = i
                    while (i < sql.length && sql[i].isWhitespace()) i++
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.WHITESPACE, start, i)
                }
                c == '-' && next == '-' -> {
                    val start = i
                    i += 2
                    while (i < sql.length && sql[i] != '\n') i++
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.COMMENT, start, i)
                }
                c == '/' && next == '*' -> {
                    val start = i
                    i += 2
                    while (i < sql.length && !(sql[i] == '*' && i + 1 < sql.length && sql[i + 1] == '/')) i++
                    i = (i + 2).coerceAtMost(sql.length)
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.COMMENT, start, i)
                }
                c == '\'' || c == '"' || c == '`' -> {
                    val start = i
                    val quote = c
                    i++
                    while (i < sql.length) {
                        if (sql[i] == quote) {
                            if (i + 1 < sql.length && sql[i + 1] == quote) { i += 2; continue }
                            i++
                            break
                        }
                        i++
                    }
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.STRING, start, i)
                }
                c == '[' -> {
                    val start = i
                    i++
                    while (i < sql.length && sql[i] != ']') i++
                    if (i < sql.length) i++
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.STRING, start, i)
                }
                c.isDigit() || (c == '.' && next.isDigit()) -> {
                    val start = i
                    if (c == '0' && (next == 'x' || next == 'X')) {
                        i += 2
                        while (i < sql.length && (sql[i].isLetterOrDigit())) i++
                    } else {
                        while (i < sql.length && (sql[i].isDigit() || sql[i] == '.')) i++
                        if (i < sql.length && (sql[i] == 'e' || sql[i] == 'E')) {
                            i++
                            if (i < sql.length && (sql[i] == '+' || sql[i] == '-')) i++
                            while (i < sql.length && sql[i].isDigit()) i++
                        }
                    }
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.NUMBER, start, i)
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < sql.length && (sql[i].isLetterOrDigit() || sql[i] == '_' || sql[i] == '$')) i++
                    val word = sql.substring(start, i)
                    val upper = word.uppercase()
                    val type = when {
                        upper in KEYWORDS -> SqlTokenType.KEYWORD
                        upper in FUNCTIONS -> SqlTokenType.FUNCTION
                        upper in TYPES -> SqlTokenType.TYPE
                        else -> SqlTokenType.IDENTIFIER
                    }
                    tokens += SqlToken(word, type, start, i)
                }
                c == '?' || c == ':' || c == '@' || c == '$' -> {
                    val start = i
                    i++
                    while (i < sql.length && (sql[i].isLetterOrDigit() || sql[i] == '_')) i++
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.PARAMETER, start, i)
                }
                c.isLetter() -> {
                    val start = i
                    i++
                    tokens += SqlToken(c.toString(), SqlTokenType.IDENTIFIER, start, i)
                }
                c in "+-*/%=<>!|&~" -> {
                    val start = i
                    i++
                    if (i < sql.length && sql[i] == '=') i++
                    tokens += SqlToken(sql.substring(start, i), SqlTokenType.OPERATOR, start, i)
                }
                else -> {
                    tokens += SqlToken(c.toString(), SqlTokenType.PUNCT, i, i + 1)
                    i++
                }
            }
        }
        return tokens
    }

    fun significantTokens(sql: String): List<SqlToken> =
        tokenize(sql).filter { it.type != SqlTokenType.WHITESPACE && it.type != SqlTokenType.COMMENT }
}
