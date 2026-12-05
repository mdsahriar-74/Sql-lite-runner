package com.nexus.sqlitestudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.data.db.SqlAnalyzer
import com.nexus.sqlitestudio.data.db.SqlLexer
import com.nexus.sqlitestudio.data.db.SqlTokenType
import com.nexus.sqlitestudio.data.db.SqlSplitter
import com.nexus.sqlitestudio.data.model.TableInfo
import com.nexus.sqlitestudio.ui.tr
import com.nexus.sqlitestudio.ui.theme.CodeColors

/**
 * A real code editor: syntax highlighting, line numbers, no soft wrap, horizontal and
 * vertical scrolling, error-line highlighting and table/column/keyword autocomplete.
 */
@Composable
fun SqlEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    colors: CodeColors,
    modifier: Modifier = Modifier,
    fontSize: Int = 14,
    errorLine: Int? = null,
    tables: List<TableInfo> = emptyList(),
    minHeight: Dp = 220.dp,
    showAutocomplete: Boolean = true,
) {
    val lineHeight = (fontSize * 1.55f).sp
    val codeStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize.sp,
        lineHeight = lineHeight,
        color = colors.text,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val lineCount = SqlSplitter.lineCount(value.text)
    val gutterText = remember(lineCount) { (1..lineCount).joinToString("\n") }
    val transformation = remember(colors, errorLine) { SqlVisualTransformation(colors, errorLine) }
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val word = currentWord(value)
    val suggestions = remember(word, tables) { buildSuggestions(word, tables) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showAutocomplete && suggestions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(suggestions, key = { it }) { suggestion ->
                    SuggestionChip(
                        onClick = { onValueChange(applySuggestion(value, word, suggestion)) },
                        label = { Text(suggestion, fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                    )
                }
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.background)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
        ) {
            val gutterWidth = 46.dp
            val charWidth = fontSize * 0.62f
            val longestLine = remember(value.text) {
                value.text.lineSequence().maxOfOrNull { it.length } ?: 1
            }
            val textWidth = maxOf(maxWidth - gutterWidth, (longestLine * charWidth + 32).dp)
            Row(modifier = Modifier.fillMaxWidth().verticalScroll(vScroll)) {
                Text(
                    text = gutterText,
                    modifier = Modifier
                        .width(gutterWidth)
                        .background(colors.gutter)
                        .padding(top = 12.dp, bottom = 12.dp, end = 8.dp),
                    style = codeStyle.copy(color = colors.comment, textAlign = TextAlign.End),
                    softWrap = false,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll),
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .width(textWidth)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        textStyle = codeStyle,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        visualTransformation = transformation,
                        decorationBox = { inner ->
                            if (value.text.isEmpty()) {
                                Text(
                                    "SELECT * FROM Students;",
                                    style = codeStyle.copy(color = colors.comment.copy(alpha = 0.7f)),
                                )
                            }
                            inner()
                        },
                        onTextLayout = { },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 5.dp, start = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                tr("$lineCount lines", "$lineCount লাইন"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                tr("SQL · SQLite", "SQL · SQLite"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun currentWord(value: TextFieldValue): String {
    val text = value.text
    val cursor = value.selection.start.coerceIn(0, text.length)
    var start = cursor
    while (start > 0 && (text[start - 1].isLetterOrDigit() || text[start - 1] == '_')) start--
    return text.substring(start, cursor)
}

private fun buildSuggestions(word: String, tables: List<TableInfo>): List<String> {
    if (word.length < 2) return emptyList()
    val prefix = word.uppercase()
    val keywords = SqlAnalyzer.autocompleteSuggestions(word, 4)
    val tableNames = tables.map { it.name }.filter { it.uppercase().startsWith(prefix) }.take(3)
    val columnNames = tables.flatMap { table -> table.columns.map { it.name } }
        .distinct()
        .filter { it.uppercase().startsWith(prefix) }
        .take(3)
    return (keywords + tableNames + columnNames).distinct().take(8)
}

private fun applySuggestion(value: TextFieldValue, word: String, suggestion: String): TextFieldValue {
    val text = value.text
    val cursor = value.selection.start.coerceIn(0, text.length)
    val start = (cursor - word.length).coerceAtLeast(0)
    val before = text.substring(0, start)
    val after = text.substring(cursor)
    val replacement = suggestion + if (after.isEmpty() || !after.first().isLetterOrDigit()) " " else ""
    val newText = before + replacement + after
    val newCursor = before.length + replacement.length
    return value.copy(text = newText, selection = androidx.compose.ui.text.TextRange(newCursor))
}

/** Applies SQL token colors and marks the failing line without changing offsets. */
class SqlVisualTransformation(
    private val colors: CodeColors,
    private val errorLine: Int?,
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder(raw)
        builder.addStyle(SpanStyle(color = colors.text), 0, raw.length)
        SqlLexer.tokenize(raw).forEach { token ->
            val color = when (token.type) {
                SqlTokenType.KEYWORD -> colors.keyword
                SqlTokenType.FUNCTION -> colors.function
                SqlTokenType.TYPE -> colors.type
                SqlTokenType.STRING -> colors.string
                SqlTokenType.NUMBER -> colors.number
                SqlTokenType.COMMENT -> colors.comment
                SqlTokenType.OPERATOR -> colors.operator
                else -> null
            }
            if (color != null) {
                builder.addStyle(
                    SpanStyle(
                        color = color,
                        fontWeight = if (token.type == SqlTokenType.KEYWORD) FontWeight.SemiBold else null,
                    ),
                    token.start,
                    token.end,
                )
            }
        }
        if (errorLine != null && errorLine > 0) {
            var line = 1
            var start = 0
            var end = raw.length
            var i = 0
            while (i < raw.length) {
                if (line == errorLine) {
                    val nl = raw.indexOf('\n', i)
                    end = if (nl < 0) raw.length else nl
                    start = i
                    break
                }
                if (raw[i] == '\n') {
                    line++
                    start = i + 1
                }
                i++
            }
            if (line == errorLine && end > start) {
                builder.addStyle(SpanStyle(background = colors.errorLine), start, end)
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}

/** Simple bounded undo/redo history with time-based coalescing. */
class UndoManager {
    private val undo = ArrayDeque<TextFieldValue>()
    private val redo = ArrayDeque<TextFieldValue>()
    private var lastRecordAt = 0L
    private var lastText = ""

    fun record(value: TextFieldValue) {
        val now = System.currentTimeMillis()
        if (value.text == lastText) return
        if (now - lastRecordAt > 500) {
            if (lastText.isNotEmpty()) {
                undo.addLast(TextFieldValue(lastText))
                if (undo.size > 80) undo.removeFirst()
            }
            lastRecordAt = now
            redo.clear()
        }
        lastText = value.text
    }

    fun undo(current: TextFieldValue): TextFieldValue? {
        val previous = undo.removeLastOrNull() ?: return null
        redo.addLast(current)
        lastText = previous.text
        lastRecordAt = 0
        return previous
    }

    fun redo(current: TextFieldValue): TextFieldValue? {
        val next = redo.removeLastOrNull() ?: return null
        undo.addLast(current)
        lastText = next.text
        lastRecordAt = 0
        return next
    }

    fun canUndo(): Boolean = undo.isNotEmpty()
    fun canRedo(): Boolean = redo.isNotEmpty()
}
