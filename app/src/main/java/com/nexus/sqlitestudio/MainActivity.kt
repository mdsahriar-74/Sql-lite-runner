package com.nexus.sqlitestudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexus.sqlitestudio.ui.AppRoot
import com.nexus.sqlitestudio.ui.AppViewModel
import com.nexus.sqlitestudio.ui.LocalAppLanguage
import com.nexus.sqlitestudio.ui.theme.SqliteStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppViewModel = viewModel()
            val settings by vm.settings.state.collectAsStateWithLifecycle()
            SqliteStudioTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
            ) {
                CompositionLocalProvider(LocalAppLanguage provides settings.language) {
                    AppRoot(vm)
                }
            }
        }
    }
}
