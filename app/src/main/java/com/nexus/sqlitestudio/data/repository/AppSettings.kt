package com.nexus.sqlitestudio.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage { ENGLISH, BANGLA }

data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val editorFontSize: Int = 14,
)

/** Small preference store for appearance and language. Kept out of user databases. */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("sqlite_studio_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    private fun load(): AppSettingsState = AppSettingsState(
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM),
        dynamicColor = prefs.getBoolean("dynamic_color", true),
        language = runCatching {
            AppLanguage.valueOf(prefs.getString("language", AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name)
        }.getOrDefault(AppLanguage.ENGLISH),
        editorFontSize = prefs.getInt("editor_font_size", 14).coerceIn(11, 22),
    )

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme", mode.name).apply()
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean("dynamic_color", enabled).apply()
        _state.value = _state.value.copy(dynamicColor = enabled)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString("language", language.name).apply()
        _state.value = _state.value.copy(language = language)
    }

    fun setEditorFontSize(size: Int) {
        val clamped = size.coerceIn(11, 22)
        prefs.edit().putInt("editor_font_size", clamped).apply()
        _state.value = _state.value.copy(editorFontSize = clamped)
    }
}
