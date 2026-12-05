package com.nexus.sqlitestudio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.data.model.Project
import com.nexus.sqlitestudio.data.model.SchemaSnapshot
import com.nexus.sqlitestudio.data.model.TableInfo
import com.nexus.sqlitestudio.ui.AppUiState
import com.nexus.sqlitestudio.ui.AppViewModel
import com.nexus.sqlitestudio.ui.components.AppCard
import com.nexus.sqlitestudio.ui.components.ConfirmDialog
import com.nexus.sqlitestudio.ui.components.DividerLine
import com.nexus.sqlitestudio.ui.components.EmptyState
import com.nexus.sqlitestudio.ui.components.LabelChip
import com.nexus.sqlitestudio.ui.components.ProjectSelector
import com.nexus.sqlitestudio.ui.components.ResultTable
import com.nexus.sqlitestudio.ui.components.SqlCodeBlock
import com.nexus.sqlitestudio.ui.tr

@Composable
fun DatabasesScreen(
    ui: AppUiState,
    vm: AppViewModel,
    onOpenEditor: (String) -> Unit,
) {
    val context = LocalContext.current
    var showCreateDb by rememberSaveable { mutableStateOf(false) }
    var showRenameProject by rememberSaveable { mutableStateOf(false) }
    var showRenameFile by rememberSaveable { mutableStateOf(false) }
    var showCreateTable by rememberSaveable { mutableStateOf(false) }
    var showDeleteProject by rememberSaveable { mutableStateOf(false) }
    var showRenameTable by rememberSaveable { mutableStateOf(false) }
    var showDropTable by rememberSaveable { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<Project?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.importDatabase(uri, uri.lastPathSegment?.substringAfterLast('/'))
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val project = pendingExport
        if (uri != null && project != null) {
            vm.exportDatabase(project.id, uri)
        }
        pendingExport = null
    }

    val table = ui.explorerTable
    if (table != null) {
        BackHandler { vm.closeTable() }
        TableDetail(
            ui = ui,
            vm = vm,
            table = table,
            onBack = { vm.closeTable() },
            onOpenEditor = onOpenEditor,
            onRename = { showRenameTable = true },
            onDrop = { showDropTable = true },
        )
    } else {
        DatabaseList(
            ui = ui,
            vm = vm,
            onCreateDatabase = { showCreateDb = true },
            onImport = { importLauncher.launch(arrayOf("*/*")) },
            onExport = { project ->
                pendingExport = project
                exportLauncher.launch(project.dbFileName)
            },
            onRenameProject = { showRenameProject = true },
            onRenameFile = { showRenameFile = true },
            onDeleteProject = { showDeleteProject = true },
            onCreateTable = { showCreateTable = true },
            onOpenEditor = onOpenEditor,
            onSelectTable = { vm.selectTable(it) },
        )
    }

    if (showCreateDb) {
        CreateDatabaseDialog(
            onDismiss = { showCreateDb = false },
            onCreate = { name ->
                showCreateDb = false
                vm.createProject(name)
            },
        )
    }

    val project = ui.currentProject
    if (showRenameProject && project != null) {
        TextInputDialog(
            title = tr("Rename project", "প্রজেক্টের নাম বদলান"),
            label = tr("Project name", "প্রজেক্টের নাম"),
            initial = project.name,
            onConfirm = { name ->
                showRenameProject = false
                vm.renameProject(project.id, name)
            },
            onDismiss = { showRenameProject = false },
        )
    }
    if (showRenameFile && project != null) {
        TextInputDialog(
            title = tr("Rename database file", "ডেটাবেস ফাইলের নাম বদলান"),
            label = tr("File name", "ফাইলের নাম"),
            initial = project.dbFileName.removeSuffix(".db"),
            onConfirm = { name ->
                showRenameFile = false
                vm.renameDatabaseFile(project.id, name)
            },
            onDismiss = { showRenameFile = false },
        )
    }
    if (showCreateTable && project != null) {
        CreateTableDialog(
            onDismiss = { showCreateTable = false },
            onCreate = { sql ->
                vm.createTable(sql) { ok -> if (ok) showCreateTable = false }
            },
        )
    }
    if (showDeleteProject && project != null) {
        ConfirmDialog(
            title = tr("Delete project?", "প্রজেক্ট মুছবেন?"),
            message = tr(
                "\"${project.name}\" and its database file will be moved to the app's trash. You can still export it before deleting. This is not a silent permanent delete.",
                "\"${project.name}\" ও তার ডেটাবেস ফাইল অ্যাপের ট্র্যাশে চলে যাবে। মুছার আগে চাইলে এক্সপোর্ট করতে পারেন। এটি নীরবে স্থায়ী মুছে ফেলা নয়।",
            ),
            destructive = true,
            confirmLabel = tr("Move to trash", "ট্র্যাশে সরান"),
            onConfirm = {
                showDeleteProject = false
                vm.deleteProject(project.id)
            },
            onDismiss = { showDeleteProject = false },
        )
    }
    if (showRenameTable && table != null && project != null) {
        TextInputDialog(
            title = tr("Rename table", "টেবিলের নাম বদলান"),
            label = tr("Table name", "টেবিলের নাম"),
            initial = table.name,
            onConfirm = { newName ->
                showRenameTable = false
                if (newName.isNotBlank() && newName != table.name) {
                    vm.createTable(
                        "ALTER TABLE ${quote(table.name)} RENAME TO ${quote(newName)};",
                    ) { ok ->
                        if (ok) {
                            vm.refresh()
                            vm.showMessage("Table renamed to $newName.")
                        }
                    }
                }
            },
            onDismiss = { showRenameTable = false },
        )
    }
    if (showDropTable && table != null) {
        ConfirmDialog(
            title = tr("Drop table?", "টেবিল ড্রপ করবেন?"),
            message = tr(
                "DROP TABLE \"${table.name}\" permanently deletes the table and all its rows from this project database. Export the database first if you may need it.",
                "DROP TABLE \"${table.name}\" এই প্রজেক্ট ডেটাবেস থেকে টেবিল ও সব সারি স্থায়ীভাবে মুছে ফেলে। প্রয়োজন হতে পারে এমন হলে আগে ডেটাবেস এক্সপোর্ট করুন।",
            ),
            destructive = true,
            confirmLabel = tr("Drop table", "টেবিল ড্রপ"),
            onConfirm = {
                showDropTable = false
                vm.dropTable(table.name)
            },
            onDismiss = { showDropTable = false },
        )
    }
}

@Composable
private fun DatabaseList(
    ui: AppUiState,
    vm: AppViewModel,
    onCreateDatabase: () -> Unit,
    onImport: () -> Unit,
    onExport: (Project) -> Unit,
    onRenameProject: () -> Unit,
    onRenameFile: () -> Unit,
    onDeleteProject: () -> Unit,
    onCreateTable: () -> Unit,
    onOpenEditor: (String) -> Unit,
    onSelectTable: (TableInfo) -> Unit,
) {
    var showTrashDialog by rememberSaveable { mutableStateOf(false) }
    val project = ui.currentProject
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("Databases", "ডেটাবেস"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        tr("Isolated SQLite files and their schema", "আলাদা SQLite ফাইল ও তাদের স্কিমা"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { vm.refresh() }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = tr("Refresh", "রিফ্রেশ"))
                }
            }
        }

        if (project == null) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Storage,
                    title = tr("No database yet", "এখনো ডেটাবেস নেই"),
                    message = tr(
                        "Create an isolated SQLite database or import an existing .db file.",
                        "আলাদা SQLite ডেটাবেস তৈরি করুন অথবা বিদ্যমান .db ফাইল ইমপোর্ট করুন।",
                    ),
                    actionLabel = tr("New database", "নতুন ডেটাবেস"),
                    onAction = onCreateDatabase,
                )
            }
        } else {
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                project.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                project.dbFileName,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ProjectSelector(
                            projects = ui.projects,
                            selected = project,
                            onSelect = { vm.selectProject(it.id) },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Tables", "টেবিল"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                ui.schema.tables.count { it.type == "table" }.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Views", "ভিউ"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                ui.schema.tables.count { it.type == "view" }.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Size", "আকার"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatBytes(vm.databaseFileSize(project)),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SQLite", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                ui.sqliteVersion.ifBlank { "—" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onRenameProject) {
                            Text(tr("Rename", "নাম বদল"), fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onExport(project) }) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Export", "এক্সপোর্ট"), fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { vm.duplicateProject(project.id) }) {
                            Text(tr("Duplicate", "কপি"), fontSize = 12.sp)
                        }
                        IconButton(onClick = onRenameFile) {
                            Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = tr("Rename file", "ফাইল নাম"), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDeleteProject) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = tr("Delete project", "প্রজেক্ট মুছুন"),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onCreateDatabase) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("New database", "নতুন ডেটাবেস"))
                    }
                    OutlinedButton(onClick = onImport) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Import .db", "ইমপোর্ট .db"))
                    }
                    OutlinedButton(onClick = { onOpenEditor(vm.sqlForTable(ui.schema.tables.firstOrNull { it.type == "table" }?.name ?: "sqlite_master")) }) {
                        Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("SQL", "SQL"))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tr("Schema", "স্কিমা"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = onCreateTable) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("New table", "নতুন টেবিল"))
                    }
                }
            }

            if (ui.schema.tables.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.TableChart,
                        title = tr("No tables in this database", "এই ডেটাবেসে কোনো টেবিল নেই"),
                        message = tr(
                            "Create a table with SQL to start storing data.",
                            "ডেটা রাখতে SQL দিয়ে একটি টেবিল তৈরি করুন।",
                        ),
                        actionLabel = tr("Create table", "টেবিল তৈরি"),
                        onAction = onCreateTable,
                    )
                }
            } else {
                items(ui.schema.tables, key = { it.name + it.type }) { table ->
                    AppCard(modifier = Modifier.fillMaxWidth(), onClick = { onSelectTable(table) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (table.type == "view") Icons.Outlined.Visibility else Icons.Outlined.TableChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    table.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                )
                                Text(
                                    "${table.columns.size} columns" +
                                        if (table.rowCount != null) " · ${table.rowCount} rows" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            LabelChip(table.type)
                        }
                    }
                }
            }

            item {
                if (vm.trashCount() > 0) {
                    OutlinedButton(onClick = { showTrashDialog = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Empty trash (${vm.trashCount()})", "ট্র্যাশ খালি (${vm.trashCount()})"))
                    }
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    tr("File-based databases", "ফাইলভিত্তিক ডেটাবেস"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "SQLite has no CREATE DATABASE statement: every database is one file. Import validates the SQLite header and runs PRAGMA quick_check before the file is accepted.",
                        "SQLite-এ CREATE DATABASE নেই: প্রতিটি ডেটাবেস একটি ফাইল। ইমপোর্টে SQLite হেডার যাচাই এবং PRAGMA quick_check চালিয়ে তবেই ফাইল গ্রহণ করা হয়।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showTrashDialog) {
        ConfirmDialog(
            title = tr("Empty trash?", "ট্র্যাশ খালি করবেন?"),
            message = tr(
                "Projects moved to the trash will be permanently deleted. Export anything you still need first.",
                "ট্র্যাশে সরানো প্রজেক্ট স্থায়ীভাবে মুছে যাবে। যা প্রয়োজন তা আগে এক্সপোর্ট করুন।",
            ),
            destructive = true,
            confirmLabel = tr("Delete permanently", "স্থায়ীভাবে মুছুন"),
            onConfirm = {
                showTrashDialog = false
                vm.purgeTrash()
            },
            onDismiss = { showTrashDialog = false },
        )
    }
}

@Composable
private fun TableDetail(
    ui: AppUiState,
    vm: AppViewModel,
    table: TableInfo,
    onBack: () -> Unit,
    onOpenEditor: (String) -> Unit,
    onRename: () -> Unit,
    onDrop: () -> Unit,
) {
    var tab by rememberSaveable(table.name) { mutableStateOf("structure") }
    LaunchedEffect(table.name) {
        if (tab == "data") vm.refreshTablePreview()
    }
    val indexes = ui.schema.indexes.filter { it.table == table.name }
    val foreignKeys = ui.schema.foreignKeys.filter { it.table == table.name }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Back", "ফিরে যান"))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    table.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    "${table.type} · ${table.columns.size} columns" +
                        if (table.rowCount != null) " · ${table.rowCount} rows" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onOpenEditor(vm.sqlForTable(table.name)) }) {
                Icon(Icons.Outlined.Code, contentDescription = tr("Query table", "টেবিল কোয়েরি"))
            }
            IconButton(onClick = onRename) {
                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = tr("Rename", "নাম বদল"))
            }
            IconButton(onClick = onDrop) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = tr("Drop", "ড্রপ"), tint = MaterialTheme.colorScheme.error)
            }
        }
        DividerLine()
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                "structure" to tr("Structure", "গঠন"),
                "data" to tr("Data", "ডেটা"),
                "indexes" to tr("Indexes & keys", "ইনডেক্স ও কী"),
            ).forEach { (key, label) ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (tab == key) MaterialTheme.colorScheme.primary else Color.Transparent,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (tab == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier.clip(RoundedCornerShape(50)),
                    onClick = { tab = key },
                ) {
                    Text(
                        label,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (tab == key) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        when (tab) {
            "structure" -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr("Columns", "কলাম"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        table.columns.forEachIndexed { index, column ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (column.primaryKey) Icons.Outlined.Key else Icons.Outlined.TableChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (column.primaryKey) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    column.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (column.primaryKey) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                LabelChip(column.type.ifBlank { "ANY" })
                                if (column.notNull) {
                                    Spacer(Modifier.width(4.dp))
                                    LabelChip("NOT NULL", color = MaterialTheme.colorScheme.error)
                                }
                                if (column.primaryKey) {
                                    Spacer(Modifier.width(4.dp))
                                    LabelChip("PK", color = Color(0xFFD97706))
                                }
                            }
                            if (column.defaultValue != null) {
                                Text(
                                    "default: ${column.defaultValue}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 21.dp),
                                )
                            }
                            if (index < table.columns.lastIndex) DividerLine()
                        }
                    }
                }
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr("CREATE statement", "CREATE স্টেটমেন্ট"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (table.createSql != null) {
                            SqlCodeBlock(table.createSql, maxHeight = 260)
                        } else {
                            Text(tr("Not available for this object.", "এই অবজেক্টের জন্য নেই।"), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            tab = "data"
                            vm.refreshTablePreview()
                        }) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Browse data", "ডেটা দেখুন"))
                        }
                        OutlinedButton(onClick = { onOpenEditor(vm.sqlForTable(table.name)) }) {
                            Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Query", "কোয়েরি"))
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }

            "data" -> Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = ui.explorerSearch,
                    onValueChange = { vm.setExplorerSearch(it) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(tr("Search table data", "টেবিল ডেটা খুঁজুন")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("Showing up to 200 rows", "সর্বোচ্চ ২০০ সারি দেখানো হচ্ছে"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { vm.refreshTablePreview() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = tr("Refresh", "রিফ্রেশ"), modifier = Modifier.size(18.dp))
                    }
                }
                if (ui.explorerLoading) {
                    LinearProgressIndicatorCompat()
                }
                val preview = ui.explorerPreview
                if (preview != null) {
                    ResultTable(
                        result = preview,
                        maxHeight = 520.dp,
                        onMessage = vm::showMessage,
                    )
                } else {
                    EmptyState(
                        icon = Icons.Outlined.TableChart,
                        title = tr("No data loaded", "ডেটা লোড হয়নি"),
                        message = tr("Tap refresh to read rows from the table.", "টেবিল থেকে সারি পড়তে রিফ্রেশ ট্যাপ করুন।"),
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr("Indexes", "ইনডেক্স"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (indexes.isEmpty()) {
                            Text(
                                tr("No indexes reported for this table.", "এই টেবিলের জন্য কোনো ইনডেক্স পাওয়া যায়নি।"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            indexes.forEach { index ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(index.name, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                        Text(
                                            index.columns.joinToString(", "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (index.unique) LabelChip("UNIQUE", color = Color(0xFF16A34A))
                                    Spacer(Modifier.width(4.dp))
                                    LabelChip(
                                        when (index.origin) {
                                            "pk" -> "PRIMARY"
                                            "u" -> "CONSTRAINT"
                                            else -> "INDEX"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr("Foreign keys", "ফরেন কী"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (foreignKeys.isEmpty()) {
                            Text(
                                tr("No foreign keys reported for this table.", "এই টেবিলের জন্য কোনো ফরেন কী পাওয়া যায়নি।"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            foreignKeys.forEach { fk ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "${fk.fromColumn} → ${fk.toTable}(${fk.toColumn ?: "rowid"})" +
                                            "\nON UPDATE ${fk.onUpdate} · ON DELETE ${fk.onDelete}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        tr(
                            "Foreign key enforcement is enabled for every connection this app opens.",
                            "এই অ্যাপের প্রতিটি সংযোগে ফরেন কী প্রয়োগ চালু থাকে।",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun LinearProgressIndicatorCompat() {
    androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
            )
        },
        confirmButton = { Button(onClick = { onConfirm(value.trim()) }) { Text(tr("Save", "সংরক্ষণ")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "বাতিল")) } },
    )
}

@Composable
private fun CreateTableDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var sql by remember {
        mutableStateOf(
            "CREATE TABLE NewTable (\n" +
                "    ID INTEGER PRIMARY KEY,\n" +
                "    Name TEXT NOT NULL,\n" +
                "    Value REAL\n" +
                ");",
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Create table", "টেবিল তৈরি")) },
        text = {
            Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                Text(
                    tr("Runs on the current database. You can also create tables from the editor.", "বর্তমান ডেটাবেসে চলে। এডিটর থেকেও টেবিল তৈরি করা যায়।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = sql,
                    onValueChange = { sql = it },
                    label = { Text("SQL") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                )
            }
        },
        confirmButton = { Button(onClick = { onCreate(sql) }) { Text(tr("Run", "চালান")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "বাতিল")) } },
    )
}

private fun quote(identifier: String): String = "\"" + identifier.replace("\"", "\"\"") + "\""

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}
