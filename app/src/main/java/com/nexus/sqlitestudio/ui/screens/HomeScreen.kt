package com.nexus.sqlitestudio.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.data.model.RecentQuery
import com.nexus.sqlitestudio.ui.AppUiState
import com.nexus.sqlitestudio.ui.AppViewModel
import com.nexus.sqlitestudio.ui.components.AppCard
import com.nexus.sqlitestudio.ui.components.StatCard
import com.nexus.sqlitestudio.ui.components.SectionTitle
import com.nexus.sqlitestudio.ui.components.ThumbRule
import com.nexus.sqlitestudio.ui.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    ui: AppUiState,
    vm: AppViewModel,
    onOpenTab: (String) -> Unit,
    onOpenDatabase: (String) -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/')
            vm.importDatabase(uri, name) { ok -> if (ok) onOpenDatabase("databases") }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item { BrandHero(ui, onCreate = { showCreateDialog = true }, onImport = { importLauncher.launch(arrayOf("*/*")) }, onOpenTab = onOpenTab) }

        item {
            Column {
                SectionTitle(
                    tr("Workspace at a glance", "এক নজরে ওয়ার্কস্পেস"),
                    subtitle = tr("Live counts from your real databases", "আপনার আসল ডেটাবেস থেকে লাইভ গণনা"),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        ui.stats.databases.toString(),
                        tr("Databases", "ডেটাবেস"),
                        Icons.Outlined.Storage,
                        MaterialTheme.colorScheme.primary,
                        Modifier.weight(1f),
                    )
                    StatCard(
                        ui.stats.tables.toString(),
                        tr("Tables", "টেবিল"),
                        Icons.Outlined.TableChart,
                        MaterialTheme.colorScheme.secondary,
                        Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        ui.stats.savedQueries.toString(),
                        tr("Saved queries", "সংরক্ষিত কোয়েরি"),
                        Icons.Outlined.BookmarkBorder,
                        Color(0xFFD97706),
                        Modifier.weight(1f),
                    )
                    StatCard(
                        "${ui.stats.completedExercises}/${ui.stats.totalExercises}",
                        tr("Practice solved", "সমাধান হয়েছে"),
                        Icons.Outlined.CheckCircle,
                        Color(0xFF16A34A),
                        Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            Column {
                SectionTitle(tr("Start working", "কাজ শুরু করুন"))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTileSmall(
                        Icons.Outlined.Code,
                        tr("SQL Editor", "SQL এডিটর"),
                        tr("Write and run", "লিখুন ও চালান"),
                        Modifier.weight(1f),
                    ) { onOpenTab("editor") }
                    ActionTileSmall(
                        Icons.Outlined.Explore,
                        tr("Database Explorer", "ডেটাবেস এক্সপ্লোরার"),
                        tr("Tables & data", "টেবিল ও ডেটা"),
                        Modifier.weight(1f),
                    ) { onOpenTab("databases") }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTileSmall(
                        Icons.Outlined.School,
                        tr("HSC ICT Learning", "HSC ICT শিক্ষা"),
                        tr("${ui.completedLessons.size} lessons done", "${ui.completedLessons.size} পাঠ সম্পন্ন"),
                        Modifier.weight(1f),
                    ) { onOpenTab("learn") }
                    ActionTileSmall(
                        Icons.Outlined.PlayCircleOutline,
                        tr("SQL Practice", "SQL অনুশীলন"),
                        tr("${ui.stats.completedExercises} solved", "${ui.stats.completedExercises} সমাধান"),
                        Modifier.weight(1f),
                    ) { onOpenTab("practice") }
                }
            }
        }

        item {
            Column {
                SectionTitle(
                    tr("Quick SQL commands", "দ্রুত SQL কমান্ড"),
                    subtitle = tr("Tap to open in the editor", "এডিটরে খুলতে ট্যাপ করুন"),
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickCommands) { command ->
                        AssistChip(
                            onClick = {
                                vm.setEditorSql(command.sql)
                                onOpenTab("editor")
                            },
                            label = { Text(command.label, fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                        )
                    }
                }
            }
        }

        if (ui.recentQueries.isNotEmpty()) {
            item {
                Column {
                    SectionTitle(
                        tr("Recent queries", "সাম্প্রতিক কোয়েরি"),
                        actionLabel = tr("Clear", "মুছুন"),
                        onAction = { vm.clearHistory() },
                    )
                    Spacer(Modifier.height(8.dp))
                    ui.recentQueries.take(3).forEach { recent ->
                        RecentQueryCard(recent) {
                            vm.setEditorSql(recent.sql)
                            onOpenTab("editor")
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }

        item {
            Column {
                SectionTitle(
                    tr("Saved projects", "সংরক্ষিত প্রজেক্ট"),
                    actionLabel = tr("Manage", "ব্যবস্থাপনা"),
                    onAction = { onOpenTab("databases") },
                )
                Spacer(Modifier.height(8.dp))
                if (ui.projects.isEmpty()) {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr("No databases yet. Create one to begin.", "এখনো ডেটাবেস নেই। শুরু করতে একটি তৈরি করুন।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ui.projects, key = { it.id }) { project ->
                            AppCard(
                                modifier = Modifier.width(210.dp),
                                onClick = {
                                    vm.selectProject(project.id)
                                    onOpenDatabase("databases")
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.Storage,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        project.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    project.dbFileName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    formatDate(project.lastModifiedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Functions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            tr("SQLite ${ui.sqliteVersion}", "SQLite ${ui.sqliteVersion}"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            tr(
                                "Real local SQL engine. No internet required.",
                                "আসল লোকাল SQL ইঞ্জিন। ইন্টারনেট লাগে না।",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ThumbRule()
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("SQLite Studio · MIT License · Offline-first", "SQLite Studio · MIT লাইসেন্স · অফলাইন"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateDatabaseDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                showCreateDialog = false
                vm.createProject(name)
                onOpenTab("databases")
            },
        )
    }
}

@Composable
private fun BrandHero(
    ui: AppUiState,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onOpenTab: (String) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f),
                    )
                )
            )
            .padding(20.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "</>",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "SQLite Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        tr("Learn, write, run SQL", "SQL শিখুন, লিখুন, চালান"),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                tr(
                    "A real offline SQL IDE for Android. Every result comes from the native SQLite engine.",
                    "Android-এর জন্য আসল অফলাইন SQL IDE। প্রতিটি ফলাফল নেটিভ SQLite ইঞ্জিন থেকে আসে।",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCreate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("New database", "নতুন ডেটাবেস"))
                }
                OutlinedButton(
                    onClick = onImport,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("Open file", "ফাইল খুলুন"))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr(
                        "${ui.stats.databases} databases · ${ui.stats.tables} tables · ${ui.completedLessons.size} lessons",
                        "${ui.stats.databases} ডেটাবেস · ${ui.stats.tables} টেবিল · ${ui.completedLessons.size} পাঠ",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { onOpenTab("settings") }, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Settings", "সেটিংস"), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ActionTileSmall(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AppCard(modifier = modifier, onClick = onClick) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Open", "খুলুন"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Icon(
                Icons.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun RecentQueryCard(recent: RecentQuery, onClick: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.History,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (recent.success) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                recent.sql.lineSequence().first().take(70),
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

@Composable
fun CreateDatabaseDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("New database", "নতুন ডেটাবেস")) },
        text = {
            Column {
                Text(
                    tr(
                        "Each database is an isolated SQLite file inside this app's private storage.",
                        "প্রতিটি ডেটাবেস এই অ্যাপের প্রাইভেট স্টোরেজে একটি আলাদা SQLite ফাইল।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Project name", "প্রজেক্টের নাম")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.ifBlank { "Untitled project" }) },
            ) { Text(tr("Create", "তৈরি করুন")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel", "বাতিল")) }
        },
    )
}

private data class QuickCommand(val label: String, val sql: String)

private val quickCommands = listOf(
    QuickCommand("SELECT", "SELECT * FROM Students;"),
    QuickCommand("CREATE TABLE", "CREATE TABLE Students (\n    ID INTEGER PRIMARY KEY,\n    Name TEXT NOT NULL,\n    GPA REAL\n);"),
    QuickCommand("INSERT", "INSERT INTO Students (Name, GPA)\nVALUES ('New Student', 4.50);"),
    QuickCommand("UPDATE", "UPDATE Students\nSET GPA = 5.00\nWHERE ID = 1;"),
    QuickCommand("DELETE", "DELETE FROM Students\nWHERE ID = 1;"),
    QuickCommand("JOIN", "SELECT s.Name, m.Mark\nFROM Students s\nJOIN Marks m ON m.StudentID = s.ID;"),
    QuickCommand("GROUP BY", "SELECT \"Group\", COUNT(*) AS Total\nFROM Students\nGROUP BY \"Group\";"),
    QuickCommand("PRAGMA", "PRAGMA table_info(Students);"),
)

private fun formatDate(millis: Long): String =
    if (millis <= 0) "—" else SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))
