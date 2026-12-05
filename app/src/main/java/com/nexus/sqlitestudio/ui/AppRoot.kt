package com.nexus.sqlitestudio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexus.sqlitestudio.data.repository.ThemeMode
import com.nexus.sqlitestudio.ui.screens.DatabasesScreen
import com.nexus.sqlitestudio.ui.screens.EditorScreen
import com.nexus.sqlitestudio.ui.screens.HomeScreen
import com.nexus.sqlitestudio.ui.screens.LearnScreen
import com.nexus.sqlitestudio.ui.screens.PracticeScreen
import com.nexus.sqlitestudio.ui.screens.SettingsScreen

enum class AppTab(val labelEn: String, val labelBn: String, val icon: ImageVector) {
    HOME("Home", "হোম", Icons.Outlined.Home),
    EDITOR("Editor", "এডিটর", Icons.Outlined.Code),
    LEARN("Learn", "শিখুন", Icons.Outlined.MenuBook),
    PRACTICE("Practice", "অনুশীলন", Icons.Outlined.PlayCircleOutline),
    DATABASES("Databases", "ডেটাবেস", Icons.Outlined.Storage),
    SETTINGS("Settings", "সেটিংস", Icons.Outlined.Settings),
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    var lessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var exerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    val tab = AppTab.entries.firstOrNull { it.name == tabName } ?: AppTab.HOME
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(ui.message) {
        val message = ui.message
        if (message != null) {
            snackbar.showSnackbar(message)
            vm.consumeMessage()
        }
    }

    BackHandler(enabled = lessonId != null) { lessonId = null }
    BackHandler(enabled = exerciseId != null && tab == AppTab.PRACTICE) {
        vm.closeExercise()
        exerciseId = null
    }
    BackHandler(enabled = ui.explorerTable != null && tab == AppTab.DATABASES) { vm.closeTable() }
    BackHandler(enabled = tab != AppTab.HOME && lessonId == null && exerciseId == null && ui.explorerTable == null) {
        tabName = AppTab.HOME.name
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        Scaffold(
            bottomBar = {
                if (!wide) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { item ->
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tabName = item.name },
                                icon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(21.dp)) },
                                label = {
                                    Text(
                                        tr(item.labelEn, item.labelBn),
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                    )
                                },
                                alwaysShowLabel = true,
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (wide) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(Modifier.height(12.dp))
                        AppTab.entries.forEach { item ->
                            NavigationRailItem(
                                selected = tab == item,
                                onClick = { tabName = item.name },
                                icon = { Icon(item.icon, contentDescription = null) },
                                label = { Text(tr(item.labelEn, item.labelBn), fontSize = 11.sp) },
                            )
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                    if (!ui.initialized) {
                        Splash()
                    } else {
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                ui = ui,
                                vm = vm,
                                onOpenTab = { target ->
                                    tabName = (AppTab.entries.firstOrNull { it.name.equals(target, true) } ?: AppTab.HOME).name
                                },
                                onOpenDatabase = { tabName = AppTab.DATABASES.name },
                            )
                            AppTab.EDITOR -> EditorScreen(
                                ui = ui,
                                vm = vm,
                                dark = dark,
                                onOpenLearn = { tabName = AppTab.LEARN.name },
                            )
                            AppTab.LEARN -> LearnScreen(
                                ui = ui,
                                vm = vm,
                                lessonId = lessonId,
                                onOpenLesson = { lessonId = it },
                                onBack = { lessonId = null },
                            )
                            AppTab.PRACTICE -> PracticeScreen(
                                ui = ui,
                                vm = vm,
                                exerciseId = exerciseId,
                                onOpenExercise = { exerciseId = it },
                                onBack = {
                                    vm.closeExercise()
                                    exerciseId = null
                                },
                                dark = dark,
                            )
                            AppTab.DATABASES -> DatabasesScreen(
                                ui = ui,
                                vm = vm,
                                onOpenEditor = { sql ->
                                    vm.setEditorSql(sql)
                                    tabName = AppTab.EDITOR.name
                                },
                            )
                            AppTab.SETTINGS -> SettingsScreen(ui = ui, vm = vm)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Splash() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .then(Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "SQLite Studio",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(12.dp))
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Preparing your workspace…", "ওয়ার্কস্পেস প্রস্তুত হচ্ছে…"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
