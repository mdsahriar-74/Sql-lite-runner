package com.nexus.sqlitestudio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.data.repository.ThemeMode

private val LightColors = lightColorScheme(
    primary = Indigo40,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = Indigo90,
    onPrimaryContainer = Indigo20,
    secondary = Teal40,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFCCF5EF),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF00332D),
    background = LightBackground,
    onBackground = androidx.compose.ui.graphics.Color(0xFF141724),
    surface = LightSurface,
    onSurface = androidx.compose.ui.graphics.Color(0xFF141724),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF4C5265),
    outline = LightOutline,
    error = androidx.compose.ui.graphics.Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Indigo80,
    onPrimary = Indigo20,
    primaryContainer = Indigo30,
    onPrimaryContainer = Indigo90,
    secondary = Teal80,
    onSecondary = androidx.compose.ui.graphics.Color(0xFF00332D),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF005047),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFCCF5EF),
    background = DarkBackground,
    onBackground = androidx.compose.ui.graphics.Color(0xFFE6E9F2),
    surface = DarkSurface,
    onSurface = androidx.compose.ui.graphics.Color(0xFFE6E9F2),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFB4BAC9),
    outline = DarkOutline,
    error = androidx.compose.ui.graphics.Color(0xFFFFB4AB),
)

val CodeTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 14.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Normal,
)

@Composable
fun SqliteStudioTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

data class CodeColors(
    val background: androidx.compose.ui.graphics.Color,
    val gutter: androidx.compose.ui.graphics.Color,
    val text: androidx.compose.ui.graphics.Color,
    val keyword: androidx.compose.ui.graphics.Color,
    val function: androidx.compose.ui.graphics.Color,
    val type: androidx.compose.ui.graphics.Color,
    val string: androidx.compose.ui.graphics.Color,
    val number: androidx.compose.ui.graphics.Color,
    val comment: androidx.compose.ui.graphics.Color,
    val operator: androidx.compose.ui.graphics.Color,
    val errorLine: androidx.compose.ui.graphics.Color,
)

@Composable
fun codeColors(dark: Boolean): CodeColors = if (dark) {
    CodeColors(
        background = CodeBgDark, gutter = CodeGutterDark, text = CodeTextDark,
        keyword = CodeKeywordDark, function = CodeFunctionDark, type = CodeTypeDark,
        string = CodeStringDark, number = CodeNumberDark, comment = CodeCommentDark,
        operator = CodeOperatorDark, errorLine = CodeErrorLineDark,
    )
} else {
    CodeColors(
        background = CodeBgLight, gutter = CodeGutterLight, text = CodeTextLight,
        keyword = CodeKeywordLight, function = CodeFunctionLight, type = CodeTypeLight,
        string = CodeStringLight, number = CodeNumberLight, comment = CodeCommentLight,
        operator = CodeOperatorLight, errorLine = CodeErrorLineLight,
    )
}
