package com.nexus.sqlitestudio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexus.sqlitestudio.BuildConfig
import com.nexus.sqlitestudio.data.model.SqliteLimit
import com.nexus.sqlitestudio.data.repository.AppLanguage
import com.nexus.sqlitestudio.data.repository.ThemeMode
import com.nexus.sqlitestudio.ui.AppUiState
import com.nexus.sqlitestudio.ui.AppViewModel
import com.nexus.sqlitestudio.ui.components.AppCard
import com.nexus.sqlitestudio.ui.components.ConfirmDialog
import com.nexus.sqlitestudio.ui.components.DividerLine
import com.nexus.sqlitestudio.ui.components.InfoRow
import com.nexus.sqlitestudio.ui.tr

@Composable
fun SettingsScreen(ui: AppUiState, vm: AppViewModel) {
    val settings by vm.settings.state.collectAsStateWithLifecycle()
    var showResetAll by rememberSaveable { mutableStateOf(false) }
    var showResetLearning by rememberSaveable { mutableStateOf(false) }
    var showResetPractice by rememberSaveable { mutableStateOf(false) }
    var showPurgeTrash by rememberSaveable { mutableStateOf(false) }
    var showLimitations by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    tr("Settings", "সেটিংস"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    tr("Appearance, language, editor and local data", "অ্যাপিয়ারেন্স, ভাষা, এডিটর ও লোকাল ডেটা"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsHeader(Icons.Outlined.Palette, tr("Appearance", "অ্যাপিয়ারেন্স"))
                Spacer(Modifier.height(6.dp))
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.settings.setThemeMode(mode) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = settings.themeMode == mode,
                            onClick = { vm.settings.setThemeMode(mode) },
                        )
                        Text(
                            when (mode) {
                                ThemeMode.SYSTEM -> tr("Follow system", "সিস্টেম অনুসারে")
                                ThemeMode.LIGHT -> tr("Light", "লাইট")
                                ThemeMode.DARK -> tr("Dark", "ডার্ক")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                DividerLine()
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            tr("Dynamic color", "ডাইনামিক কালার"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            if (android.os.Build.VERSION.SDK_INT >= 31) {
                                tr("Use the system wallpaper palette (Material You)", "সিস্টেম ওয়ালপেপার প্যালেট ব্যবহার (Material You)")
                            } else {
                                tr("Requires Android 12 or newer; the brand palette is used here", "Android 12+ প্রয়োজন; এখানে ব্র্যান্ড প্যালেট ব্যবহৃত হয়")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.dynamicColor,
                        onCheckedChange = { vm.settings.setDynamicColor(it) },
                        enabled = android.os.Build.VERSION.SDK_INT >= 31,
                    )
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsHeader(Icons.Outlined.Language, tr("Language", "ভাষা"))
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LanguageOption(
                        label = "English",
                        selected = settings.language == AppLanguage.ENGLISH,
                        modifier = Modifier.weight(1f),
                    ) { vm.settings.setLanguage(AppLanguage.ENGLISH) }
                    LanguageOption(
                        label = "বাংলা",
                        selected = settings.language == AppLanguage.BANGLA,
                        modifier = Modifier.weight(1f),
                    ) { vm.settings.setLanguage(AppLanguage.BANGLA) }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "Lesson content is always available in both languages; this setting changes the interface language.",
                        "পাঠের বিষয়বস্তু সবসময় দুই ভাষায় থাকে; এই সেটিং ইন্টারফেসের ভাষা বদলায়।",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsHeader(Icons.Outlined.Code, tr("Code editor", "কোড এডিটর"))
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(tr("Font size", "ফন্ট সাইজ"), style = MaterialTheme.typography.bodyMedium)
                    Text("${settings.editorFontSize} sp", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = settings.editorFontSize.toFloat(),
                    onValueChange = { vm.settings.setEditorFontSize(it.toInt()) },
                    valueRange = 11f..22f,
                    steps = 10,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "SELECT Name, GPA FROM Students WHERE GPA >= 4.5;",
                        modifier = Modifier.padding(10.dp),
                        fontFamily = FontFamily.Monospace,
                        fontSize = settings.editorFontSize.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsHeader(Icons.Outlined.Storage, tr("Data & storage", "ডেটা ও স্টোরেজ"))
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "All databases live in this app's private storage. No internet permission is requested. Export important databases regularly.",
                        "সব ডেটাবেস এই অ্যাপের প্রাইভেট স্টোরেজে থাকে। ইন্টারনেট অনুমতি চাওয়া হয় না। গুরুত্বপূর্ণ ডেটাবেস নিয়মিত এক্সপোর্ট করুন।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                DataAction(
                    icon = Icons.Outlined.Refresh,
                    title = tr("Reset learning sandbox", "লার্নিং স্যান্ডবক্স রিসেট"),
                    subtitle = tr("Restore sample tables and data", "নমুনা টেবিল ও ডেটা ফিরিয়ে আনুন"),
                ) { showResetLearning = true }
                DataAction(
                    icon = Icons.Outlined.TaskAlt,
                    title = tr("Reset practice progress", "অনুশীলনের অগ্রগতি রিসেট"),
                    subtitle = tr("Clear solved exercise marks", "সমাধান করা অনুশীলনের চিহ্ন মুছুন"),
                ) { showResetPractice = true }
                if (vm.trashCount() > 0) {
                    DataAction(
                        icon = Icons.Outlined.DeleteForever,
                        title = tr("Empty trash", "ট্র্যাশ খালি"),
                        subtitle = tr("${vm.trashCount()} deleted project(s)", "${vm.trashCount()} মুছে ফেলা প্রজেক্ট"),
                    ) { showPurgeTrash = true }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { showResetAll = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("Reset all projects", "সব প্রজেক্ট রিসেট"))
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsHeader(Icons.Outlined.WarningAmber, tr("SQLite notes", "SQLite নোট"))
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "SQLite is not MySQL. These differences matter for HSC practical work:",
                        "SQLite মাইএসকিউএল নয়। HSC ব্যবহারিক কাজে এই পার্থক্যগুলো গুরুত্বপূর্ণ:",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                SqliteLimit.entries.forEach { limit ->
                    Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text("•", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(limit.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            if (showLimitations) {
                                Text(
                                    limit.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                TextButton(onClick = { showLimitations = !showLimitations }) {
                    Text(if (showLimitations) tr("Show less", "কম দেখান") else tr("Explain each limitation", "প্রতিটি সীমাবদ্ধতা ব্যাখ্যা"))
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsHeader(Icons.Outlined.Info, tr("About", "সম্পর্কে"))
                Spacer(Modifier.height(4.dp))
                InfoRow(tr("App", "অ্যাপ"), "SQLite Studio")
                InfoRow(tr("Version", "ভার্সন"), BuildConfig.VERSION_NAME)
                InfoRow(tr("Package", "প্যাকেজ"), BuildConfig.APPLICATION_ID)
                InfoRow("SQLite", ui.sqliteVersion.ifBlank { "—" })
                InfoRow(tr("Databases", "ডেটাবেস"), ui.stats.databases.toString())
                InfoRow(tr("Tables", "টেবিল"), ui.stats.tables.toString())
                InfoRow(tr("License", "লাইসেন্স"), "MIT")
                InfoRow(tr("Internet", "ইন্টারনেট"), tr("Not required", "প্রয়োজন নেই"))
                DividerLine()
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(
                        "SQLite Studio is free and open source. Built with Kotlin, Jetpack Compose and Android's native SQLite engine. Educational content is original and not copied from any textbook.",
                        "SQLite Studio বিনামূল্যে ও ওপেন সোর্স। Kotlin, Jetpack Compose ও Android-এর নেটিভ SQLite ইঞ্জিন দিয়ে তৈরি। শিক্ষামূলক বিষয়বস্তু মৌলিক, কোনো পাঠ্যবই থেকে কপি করা নয়।",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showResetAll) {
        ConfirmDialog(
            title = tr("Reset all projects?", "সব প্রজেক্ট রিসেট করবেন?"),
            message = tr(
                "This permanently deletes every database, saved query, lesson progress and practice score, then recreates the sample project. Export anything important first.",
                "এটি প্রতিটি ডেটাবেস, সংরক্ষিত কোয়েরি, পাঠের অগ্রগতি ও অনুশীলনের স্কোর স্থায়ীভাবে মুছে দেয়, তারপর নমুনা প্রজেক্ট আবার তৈরি করে। গুরুত্বপূর্ণ কিছু আগে এক্সপোর্ট করুন।",
            ),
            destructive = true,
            confirmLabel = tr("Delete everything", "সব মুছুন"),
            onConfirm = {
                showResetAll = false
                vm.resetAllData()
            },
            onDismiss = { showResetAll = false },
        )
    }
    if (showResetLearning) {
        ConfirmDialog(
            title = tr("Reset learning sandbox?", "স্যান্ডবক্স রিসেট?"),
            message = tr(
                "Sample tables are recreated. Other databases are untouched.",
                "নমুনা টেবিল আবার তৈরি হবে। অন্য ডেটাবেস অপরিবর্তিত থাকবে।",
            ),
            destructive = true,
            onConfirm = {
                showResetLearning = false
                vm.resetLearningDatabase()
            },
            onDismiss = { showResetLearning = false },
        )
    }
    if (showResetPractice) {
        ConfirmDialog(
            title = tr("Reset practice progress?", "অনুশীলনের অগ্রগতি রিসেট?"),
            message = tr(
                "All solved marks will be cleared.",
                "সব সমাধান চিহ্ন মুছে যাবে।",
            ),
            destructive = true,
            onConfirm = {
                showResetPractice = false
                vm.resetPracticeProgress()
            },
            onDismiss = { showResetPractice = false },
        )
    }
    if (showPurgeTrash) {
        ConfirmDialog(
            title = tr("Empty trash?", "ট্র্যাশ খালি?"),
            message = tr(
                "Deleted projects will be removed permanently.",
                "মুছে ফেলা প্রজেক্ট স্থায়ীভাবে সরানো হবে।",
            ),
            destructive = true,
            confirmLabel = tr("Delete permanently", "স্থায়ীভাবে মুছুন"),
            onConfirm = {
                showPurgeTrash = false
                vm.purgeTrash()
            },
            onDismiss = { showPurgeTrash = false },
        )
    }
}

@Composable
private fun SettingsHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(7.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LanguageOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            label,
            modifier = Modifier.padding(vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun DataAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
