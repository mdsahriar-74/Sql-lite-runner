package com.nexus.sqlitestudio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.nexus.sqlitestudio.data.repository.AppLanguage

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

/** Small helper for bilingual UI labels: tr("Home", "হোম"). */
@Composable
fun tr(english: String, bangla: String): String =
    if (LocalAppLanguage.current == AppLanguage.BANGLA) bangla else english

@Composable
fun isBangla(): Boolean = LocalAppLanguage.current == AppLanguage.BANGLA
