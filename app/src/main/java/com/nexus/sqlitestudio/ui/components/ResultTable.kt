package com.nexus.sqlitestudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.data.model.QueryResult
import com.nexus.sqlitestudio.ui.tr

/**
 * Spreadsheet-style result viewer with row numbers, horizontal scrolling, cell/row/all
 * copy actions and CSV export.
 */
@Composable
fun ResultTable(
    result: QueryResult,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 420.dp,
    onExportCsv: (() -> Unit)? = null,
    onMessage: (String) -> Unit = {},
) {
    val clipboard = LocalClipboardManager.current
    val allResultsCopiedMessage = tr("All results copied", "সব ফলাফল কপি হয়েছে")
    val cellCopiedMessage = tr("Cell copied", "সেল কপি হয়েছে")
    val hScroll = rememberScrollState()
    val rowNumberWidth = 46.dp
    val widths = remember(result) {
        result.columns.mapIndexed { index, column ->
            val maxLen = maxOf(
                column.name.length,
                result.rows.take(80).maxOfOrNull { row -> row.getOrNull(index)?.length ?: 4 } ?: 4,
            )
            (maxLen.coerceIn(7, 32) * 7.4f + 24).dp
        }
    }
    val totalWidth = widths.fold(rowNumberWidth) { acc, w -> acc + w }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.TableChart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    tr(
                        "${result.rowCount} row${if (result.rowCount == 1) "" else "s"}",
                        "${result.rowCount} সারি",
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (result.truncated) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        tr("(display limited)", "(প্রদর্শন সীমিত)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Row {
                TextButton(onClick = {
                    val text = buildString {
                        appendLine(result.columns.joinToString("\t") { it.name })
                        result.rows.forEach { row ->
                            appendLine(row.joinToString("\t") { it ?: "NULL" })
                        }
                    }
                    clipboard.setText(AnnotatedString(text))
                    onMessage(allResultsCopiedMessage)
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Copy all", "সব কপি"), fontSize = 12.sp)
                }
                if (onExportCsv != null) {
                    TextButton(onClick = onExportCsv) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV", fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    RoundedCornerShape(12.dp),
                )
                .background(MaterialTheme.colorScheme.surface),
        ) {
            if (result.columns.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.TableChart,
                    title = tr("No columns", "কোনো কলাম নেই"),
                    message = tr("The statement did not return a result set.", "স্টেটমেন্টটি কোনো ফলাফল সেট দেয়নি।"),
                )
            } else if (result.rows.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.TableChart,
                    title = tr("Query returned no rows", "কোয়েরি কোনো সারি ফেরত দেয়নি"),
                    message = tr(
                        "The query ran successfully, but no rows matched. Check your WHERE clause.",
                        "কোয়েরি সফলভাবে চলেছে, কিন্তু কোনো সারি মেলেনি। WHERE শর্তটি দেখুন।",
                    ),
                )
            } else {
                Column(modifier = Modifier.horizontalScroll(hScroll).width(totalWidth)) {
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .heightIn(min = 46.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.width(rowNumberWidth).padding(horizontal = 8.dp)) {
                            Text("#", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        result.columns.forEachIndexed { index, column ->
                            Column(
                                modifier = Modifier
                                    .width(widths[index])
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    column.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    column.type ?: tr("any", "যেকোনো"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                )
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.width(totalWidth)) {
                        itemsIndexed(result.rows) { rowIndex, row ->
                            Row(
                                modifier = Modifier
                                    .background(
                                        if (rowIndex % 2 == 0) Color.Transparent
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    )
                                    .heightIn(min = 36.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.width(rowNumberWidth).padding(horizontal = 8.dp)) {
                                    Text(
                                        (rowIndex + 1).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                row.forEachIndexed { colIndex, cell ->
                                    val isNull = cell == null
                                    Box(
                                        modifier = Modifier
                                            .width(widths.getOrElse(colIndex) { 120.dp })
                                            .clickable {
                                                clipboard.setText(AnnotatedString(cell ?: "NULL"))
                                                onMessage(cellCopiedMessage)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            cell ?: "NULL",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            fontStyle = if (isNull) FontStyle.Italic else FontStyle.Normal,
                                            color = if (isNull) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (rowIndex < result.rows.lastIndex) {
                                DividerLine()
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                tr("Tap a cell to copy it", "কপি করতে সেলে ট্যাপ করুন"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (result.truncated) {
                Text(
                    tr("Only the first rows are shown", "শুধু প্রথম সারিগুলো দেখানো হচ্ছে"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
fun RowCopyHint(modifier: Modifier = Modifier) {
    Text(
        tr("Long-press is not required: tap a cell to copy", "কপি করতে সেলে ট্যাপ করুন"),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
    )
}
