package com.nexus.sqlitestudio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.data.Csv
import com.nexus.sqlitestudio.data.model.ExecutionReport
import com.nexus.sqlitestudio.data.model.SafetyWarning
import com.nexus.sqlitestudio.data.model.StatementKind
import com.nexus.sqlitestudio.data.model.StatementOutcome
import com.nexus.sqlitestudio.ui.AppUiState
import com.nexus.sqlitestudio.ui.AppViewModel
import com.nexus.sqlitestudio.ui.components.AppCard
import com.nexus.sqlitestudio.ui.components.ConfirmDialog
import com.nexus.sqlitestudio.ui.components.LabelChip
import com.nexus.sqlitestudio.ui.components.ProjectSelector
import com.nexus.sqlitestudio.ui.components.ResultTable
import com.nexus.sqlitestudio.ui.components.SqlEditor
import com.nexus.sqlitestudio.ui.components.UndoManager
import com.nexus.sqlitestudio.ui.theme.codeColors
import com.nexus.sqlitestudio.ui.tr

@Composable
fun EditorScreen(
    ui: AppUiState,
    vm: AppViewModel,
    dark: Boolean,
    onOpenLearn: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val colors = codeColors(dark)
    val history = remember { UndoManager() }
    var editorValue by remember { mutableStateOf(TextFieldValue(ui.editorSql)) }
    var selectedStatement by remember { mutableStateOf<Int?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var pendingCsv by remember { mutableStateOf<String?>(null) }
    var showLimitations by remember { mutableStateOf(false) }

    LaunchedEffect(ui.editorSql) {
        if (ui.editorSql != editorValue.text) {
            editorValue = TextFieldValue(ui.editorSql, androidx.compose.ui.text.TextRange(ui.editorSql.length))
        }
    }
    LaunchedEffect(ui.editorReport) {
        selectedStatement = null
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsv
        if (uri != null && content != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("No output stream")
            }.isSuccess
            vm.showMessage(if (ok) "CSV exported." else "Could not write the CSV file.")
        }
        pendingCsv = null
    }

    val report = ui.editorReport
    val errorLine = report?.statements?.firstOrNull { !it.success }?.errorLine
    val selectedOutcome: StatementOutcome? = report?.statements?.let { list ->
        val index = selectedStatement ?: list.indexOfLast { it.result != null }.takeIf { it >= 0 }
            ?: list.indexOfFirst { !it.success }.takeIf { it >= 0 }
            ?: list.lastIndex
        list.getOrNull(index)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("SQL Editor", "SQL এডিটর"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        tr("Write, run and inspect real SQLite queries", "আসল SQLite কোয়েরি লিখুন, চালান ও দেখুন"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ProjectSelector(
                    projects = ui.projects,
                    selected = ui.currentProject,
                    onSelect = { vm.selectProject(it.id) },
                )
            }
            Spacer(Modifier.height(12.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Button(onClick = { vm.requestRun(editorValue.text) }, enabled = !ui.isExecuting) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Run", "চালান"))
                    }
                }
                item {
                    OutlinedButton(onClick = {
                        vm.formatEditorSql()
                        vm.showMessage("SQL formatted.")
                    }) {
                        Icon(Icons.Outlined.FormatAlignLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Format", "ফরম্যাট"))
                    }
                }
                item {
                    OutlinedButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Save", "সংরক্ষণ"))
                    }
                }
                item {
                    OutlinedButton(onClick = { showHistorySheet = true }) {
                        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("History", "ইতিহাস"))
                    }
                }
                item {
                    IconButton(onClick = {
                        val previous = history.undo(editorValue)
                        if (previous != null) {
                            editorValue = previous
                            vm.setEditorSql(previous.text)
                        }
                    }) { Icon(Icons.Outlined.Undo, contentDescription = tr("Undo", "আনডু")) }
                }
                item {
                    IconButton(onClick = {
                        val next = history.redo(editorValue)
                        if (next != null) {
                            editorValue = next
                            vm.setEditorSql(next.text)
                        }
                    }) { Icon(Icons.Outlined.Redo, contentDescription = tr("Redo", "রিডু")) }
                }
                item {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(editorValue.text))
                        vm.showMessage("SQL copied.")
                    }) { Icon(Icons.Outlined.ContentCopy, contentDescription = tr("Copy", "কপি")) }
                }
                item {
                    IconButton(onClick = {
                        vm.clearEditor()
                        editorValue = TextFieldValue("")
                    }) { Icon(Icons.Outlined.Clear, contentDescription = tr("Clear", "মুছুন")) }
                }
            }

            Spacer(Modifier.height(10.dp))
            if (ui.schema.tables.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ui.schema.tables.filter { it.type == "table" }) { table ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(50)),
                            onClick = {
                                val text = editorValue.text
                                val insert = table.name
                                val cursor = editorValue.selection.start.coerceIn(0, text.length)
                                val newText = text.substring(0, cursor) + insert + text.substring(cursor)
                                val newValue = TextFieldValue(
                                    newText,
                                    androidx.compose.ui.text.TextRange(cursor + insert.length),
                                )
                                editorValue = newValue
                                vm.setEditorSql(newText)
                                history.record(newValue)
                            },
                        ) {
                            Text(
                                table.name,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            SqlEditor(
                value = editorValue,
                onValueChange = {
                    editorValue = it
                    history.record(it)
                    vm.setEditorSql(it.text)
                },
                colors = colors,
                errorLine = errorLine,
                tables = ui.schema.tables,
                fontSize = 14,
                minHeight = 240.dp,
            )

            Spacer(Modifier.height(12.dp))

            if (ui.isExecuting) {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("Executing against SQLite…", "SQLite-এ চলছে…"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (report != null) {
                ExecutionSummary(
                    report = report,
                    selected = selectedStatement,
                    onSelect = { selectedStatement = it },
                    onOpenLearn = onOpenLearn,
                )
                Spacer(Modifier.height(10.dp))
                if (report.rolledBack) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr(
                                    "The script failed, so all changes in this batch were rolled back.",
                                    "স্ক্রিপ্ট ব্যর্থ হয়েছে, তাই এই ব্যাচের সব পরিবর্তন রোলব্যাক হয়েছে।",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                val outcome = selectedOutcome
                if (outcome != null) {
                    if (!outcome.success) {
                        ErrorCard(outcome)
                    } else if (outcome.result != null) {
                        val result = outcome.result
                        ResultTable(
                            result = result,
                            maxHeight = 420.dp,
                            onMessage = vm::showMessage,
                            onExportCsv = {
                                pendingCsv = Csv.from(result)
                                csvLauncher.launch(Csv.suggestedFileName())
                            },
                        )
                    } else {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        outcome.message ?: "Statement executed",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        tr(
                                            "Statement ${outcome.index + 1} · ${outcome.durationMs} ms",
                                            "স্টেটমেন্ট ${outcome.index + 1} · ${outcome.durationMs} মি.সে.",
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                tr("Ready to run", "চালানোর জন্য প্রস্তুত"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                tr(
                                    "Results, affected row counts and errors appear here. Multiple statements are supported.",
                                    "ফলাফল, প্রভাবিত সারি ও ত্রুটি এখানে দেখাবে। একাধিক স্টেটমেন্ট সমর্থিত।",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tr("SQLite differences", "SQLite-এর পার্থক্য"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { showLimitations = !showLimitations }) {
                            Text(if (showLimitations) tr("Hide", "লুকান") else tr("Show", "দেখান"), fontSize = 12.sp)
                        }
                    }
                    if (showLimitations) {
                        Text(
                            tr(
                                "• No CREATE DATABASE — databases are files.\n" +
                                    "• No TRUNCATE — use DELETE FROM table;\n" +
                                    "• ALTER TABLE cannot change a column type.\n" +
                                    "• RIGHT/FULL JOIN may be unavailable.\n" +
                                    "• Types are not strictly enforced.",
                                "• CREATE DATABASE নেই — ডেটাবেস হলো ফাইল।\n" +
                                    "• TRUNCATE নেই — DELETE FROM table; ব্যবহার করুন।\n" +
                                    "• ALTER TABLE কলামের টাইপ বদলাতে পারে না।\n" +
                                    "• RIGHT/FULL JOIN নাও থাকতে পারে।\n" +
                                    "• টাইপ কঠোরভাবে প্রয়োগ হয় না।",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showSaveDialog) {
        SaveQueryDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                showSaveDialog = false
                vm.saveCurrentQuery(name)
            },
        )
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }, sheetState = sheetState) {
            HistorySheet(
                ui = ui,
                onPick = { sql ->
                    vm.setEditorSql(sql)
                    showHistorySheet = false
                },
                onDeleteSaved = vm::deleteSavedQuery,
            )
        }
    }

    val pending = ui.pendingRun
    if (pending != null) {
        SafetyDialog(
            warnings = pending.analysis.warnings,
            onConfirm = vm::confirmPendingRun,
            onDismiss = vm::dismissPendingRun,
        )
    }
}

@Composable
private fun ExecutionSummary(
    report: ExecutionReport,
    selected: Int?,
    onSelect: (Int) -> Unit,
    onOpenLearn: () -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (report.anyError) MaterialTheme.colorScheme.error else Color(0xFF16A34A)),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (report.anyError) tr("Finished with errors", "ত্রুটি নিয়ে শেষ") else tr("Executed successfully", "সফলভাবে চলেছে"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                "${report.totalDurationMs} ms",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            items(report.statements, key = { it.index }) { outcome ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        !outcome.success -> MaterialTheme.colorScheme.errorContainer
                        selected == outcome.index -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)),
                    onClick = { onSelect(outcome.index) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${outcome.index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when (outcome.kind) {
                                StatementKind.QUERY -> "SELECT"
                                StatementKind.INSERT -> "INSERT"
                                StatementKind.UPDATE -> "UPDATE"
                                StatementKind.DELETE -> "DELETE"
                                StatementKind.CREATE -> "CREATE"
                                StatementKind.ALTER -> "ALTER"
                                StatementKind.DROP -> "DROP"
                                StatementKind.PRAGMA -> "PRAGMA"
                                StatementKind.TRANSACTION -> "TX"
                                StatementKind.OTHER -> "SQL"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        if (outcome.result != null) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${outcome.result.rowCount}r",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else if (outcome.affectedRows != null) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${outcome.affectedRows}w",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (report.statements.size > 1) {
            Spacer(Modifier.height(6.dp))
            Text(
                tr(
                    "Tap a statement number to inspect its result.",
                    "ফলাফল দেখতে স্টেটমেন্ট নম্বরে ট্যাপ করুন।",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (report.anyError) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("Having trouble? Review SQLite syntax.", "সমস্যা হচ্ছে? SQLite সিনট্যাক্স দেখুন।"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onOpenLearn) { Text(tr("Open lessons", "পাঠ খুলুন"), fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun ErrorCard(outcome: StatementOutcome) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(
                    tr("Statement ${outcome.index + 1} failed", "স্টেটমেন্ট ${outcome.index + 1} ব্যর্থ"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                outcome.error ?: "Unknown error",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                outcome.sql.lineSequence().take(3).joinToString("\n"),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SafetyDialog(
    warnings: List<SafetyWarning>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Confirm destructive SQL", "ধ্বংসাত্মক SQL নিশ্চিত করুন")) },
        text = {
            Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                Text(
                    tr(
                        "This script can permanently remove or change data. Review each warning:",
                        "এই স্ক্রিপ্ট স্থায়ীভাবে ডেটা মুছে বা বদলে দিতে পারে। প্রতিটি সতর্কতা দেখুন:",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                warnings.forEach { warning ->
                    val destructive = warning.severity == SafetyWarning.Severity.DESTRUCTIVE
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (destructive) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Statement ${warning.statementIndex + 1}: ${warning.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                warning.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Text(
                    tr(
                        "Tip: export the database from the Databases screen before large changes.",
                        "পরামর্শ: বড় পরিবর্তনের আগে Databases স্ক্রিন থেকে ডেটাবেস এক্সপোর্ট করুন।",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text(tr("Run anyway", "তবুও চালান")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "বাতিল")) } },
    )
}

@Composable
private fun SaveQueryDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Save query", "কোয়েরি সংরক্ষণ")) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr("Query name", "কোয়েরির নাম")) },
                singleLine = true,
            )
        },
        confirmButton = { Button(onClick = { onSave(name) }) { Text(tr("Save", "সংরক্ষণ")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "বাতিল")) } },
    )
}

@Composable
private fun HistorySheet(
    ui: AppUiState,
    onPick: (String) -> Unit,
    onDeleteSaved: (String) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item {
            Text(
                tr("Saved queries", "সংরক্ষিত কোয়েরি"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
        }
        if (ui.savedQueries.isEmpty()) {
            item {
                Text(
                    tr("No saved queries yet. Use Save in the editor.", "এখনো সংরক্ষিত কোয়েরি নেই। এডিটরে Save ব্যবহার করুন।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
            }
        } else {
            items(ui.savedQueries, key = { it.id }) { query ->
                AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onPick(query.sql) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(query.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                query.sql.lineSequence().first().take(80),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteSaved(query.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = tr("Delete", "মুছুন"), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    tr("Recent queries", "সাম্প্রতিক কোয়েরি"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${ui.recentQueries.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        if (ui.recentQueries.isEmpty()) {
            item {
                Text(
                    tr("Queries you run will appear here.", "আপনার চালানো কোয়েরি এখানে দেখা যাবে।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(ui.recentQueries, key = { it.executedAt.toString() + it.sql.hashCode() }) { recent ->
                AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onPick(recent.sql) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LabelChip(if (recent.success) "OK" else "ERR", color = if (recent.success) Color(0xFF16A34A) else MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            recent.sql.lineSequence().first().take(80),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${recent.durationMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
