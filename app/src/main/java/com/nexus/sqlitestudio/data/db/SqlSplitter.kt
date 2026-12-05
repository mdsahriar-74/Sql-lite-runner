package com.nexus.sqlitestudio.data.db

import com.nexus.sqlitestudio.data.model.SqlStatement

/**
 * Splits a SQL script into individual statements using a real tokenizer.
 *
 * Semicolons inside string literals, quoted identifiers, comments and trigger bodies
 * do not terminate a statement. Line numbers are 1-based and point at the first
 * meaningful token of each statement, which lets the UI highlight the failing line.
 */
object SqlSplitter {

    private enum class TokenType { WORD, STRING, COMMENT, PUNCT }

    private data class Token(
        val text: String,
        val start: Int,
        val end: Int,
        val type: TokenType,
        val line: Int,
    )

    fun split(script: String): List<SqlStatement> {
        if (script.isBlank()) return emptyList()
        val tokens = tokenize(script)
        val statements = mutableListOf<SqlStatement>()
        var statementStartToken: Token? = null
        var inTriggerBody = false
        var caseDepth = 0
        var wordsSinceStart = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            if (token.type == TokenType.COMMENT) { i++; continue }

            if (statementStartToken == null) statementStartToken = token

            if (token.type == TokenType.WORD) {
                val upper = token.text.uppercase()
                wordsSinceStart += upper
                if (inTriggerBody) {
                    if (upper == "CASE") caseDepth++
                    if (upper == "END") {
                        if (caseDepth > 0) caseDepth-- else inTriggerBody = false
                    }
                } else if (upper == "BEGIN" && isTriggerHeader(wordsSinceStart)) {
                    inTriggerBody = true
                    caseDepth = 0
                }
            }

            if (token.type == TokenType.PUNCT && token.text == ";" && !inTriggerBody) {
                val start = statementStartToken
                if (start != null) {
                    val raw = script.substring(start.start, token.end)
                    if (raw.isNotBlank() && raw.trim() != ";") {
                        statements += SqlStatement(
                            sql = raw.trim(),
                            startOffset = start.start,
                            lineNumber = start.line,
                        )
                    }
                }
                statementStartToken = null
                wordsSinceStart = mutableListOf()
            }
            i++
        }

        val start = statementStartToken
        if (start != null) {
            val raw = script.substring(start.start)
            if (raw.isNotBlank()) {
                statements += SqlStatement(
                    sql = raw.trim(),
                    startOffset = start.start,
                    lineNumber = start.line,
                )
            }
        }
        return statements
    }

    private fun isTriggerHeader(words: List<String>): Boolean {
        if (words.size < 2 || words[0] != "CREATE") return false
        if (words[1] == "TRIGGER") return true
        return words.size >= 3 &&
            (words[1] == "TEMP" || words[1] == "TEMPORARY") &&
            words[2] == "TRIGGER"
    }

    private fun tokenize(script: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var line = 1
        var i = 0
        fun add(text: String, start: Int, end: Int, type: TokenType, tokenLine: Int) {
            tokens += Token(text, start, end, type, tokenLine)
        }
        while (i < script.length) {
            val c = script[i]
            val next = if (i + 1 < script.length) script[i + 1] else '\u0000'
            when {
                c.isWhitespace() -> {
                    if (c == '\n') line++
                    i++
                }
                c == '-' && next == '-' -> {
                    val start = i
                    val tokenLine = line
                    i += 2
                    while (i < script.length && script[i] != '\n') i++
                    add(script.substring(start, i), start, i, TokenType.COMMENT, tokenLine)
                }
                c == '/' && next == '*' -> {
                    val start = i
                    val tokenLine = line
                    i += 2
                    while (i < script.length && !(script[i] == '*' && i + 1 < script.length && script[i + 1] == '/')) {
                        if (script[i] == '\n') line++
                        i++
                    }
                    i = (i + 2).coerceAtMost(script.length)
                    add(script.substring(start, i), start, i, TokenType.COMMENT, tokenLine)
                }
                c == '\'' || c == '"' || c == '`' -> {
                    val start = i
                    val tokenLine = line
                    val quote = c
                    i++
                    while (i < script.length) {
                        val ch = script[i]
                        if (ch == '\n') line++
                        if (ch == quote) {
                            if (i + 1 < script.length && script[i + 1] == quote) {
                                i += 2
                                continue
                            }
                            i++
                            break
                        }
                        i++
                    }
                    add(script.substring(start, i), start, i, TokenType.STRING, tokenLine)
                }
                c == '[' -> {
                    val start = i
                    val tokenLine = line
                    i++
                    while (i < script.length && script[i] != ']') {
                        if (script[i] == '\n') line++
                        i++
                    }
                    if (i < script.length) i++
                    add(script.substring(start, i), start, i, TokenType.STRING, tokenLine)
                }
                c.isLetterOrDigit() || c == '_' || c == '$' -> {
                    val start = i
                    val tokenLine = line
                    while (i < script.length) {
                        val ch = script[i]
                        if (ch.isLetterOrDigit() || ch == '_' || ch == '$') i++ else break
                    }
                    add(script.substring(start, i), start, i, TokenType.WORD, tokenLine)
                }
                else -> {
                    add(c.toString(), i, i + 1, TokenType.PUNCT, line)
                    i++
                }
            }
        }
        return tokens
    }

    /** Returns the 1-based line of an unterminated string or block comment, if any. */
    fun unclosedConstructLine(script: String): Int? {
        var line = 1
        var i = 0
        var inSingle = false
        var inDouble = false
        var inBlock = false
        var inLine = false
        while (i < script.length) {
            val c = script[i]
            val next = if (i + 1 < script.length) script[i + 1] else '\u0000'
            if (inLine) {
                if (c == '\n') { inLine = false; line++ }
                i++; continue
            }
            if (inBlock) {
                if (c == '*' && next == '/') { inBlock = false; i += 2; continue }
                if (c == '\n') line++
                i++; continue
            }
            if (inSingle) {
                if (c == '\'' && next == '\'') { i += 2; continue }
                if (c == '\'') inSingle = false
                if (c == '\n') line++
                i++; continue
            }
            if (inDouble) {
                if (c == '"') inDouble = false
                if (c == '\n') line++
                i++; continue
            }
            when {
                c == '-' && next == '-' -> { inLine = true; i += 2; continue }
                c == '/' && next == '*' -> { inBlock = true; i += 2; continue }
                c == '\'' -> inSingle = true
                c == '"' -> inDouble = true
                c == '\n' -> line++
            }
            i++
        }
        return if (inSingle || inDouble || inBlock) line else null
    }

    /** Number of logical lines in a script (used for the editor gutter). */
    fun lineCount(text: String): Int = if (text.isEmpty()) 1 else text.count { it == '\n' } + 1
}
