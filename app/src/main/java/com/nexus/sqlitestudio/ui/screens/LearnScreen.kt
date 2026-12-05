package com.nexus.sqlitestudio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.learning.LearningContent
import com.nexus.sqlitestudio.learning.Lesson
import com.nexus.sqlitestudio.ui.AppUiState
import com.nexus.sqlitestudio.ui.AppViewModel
import com.nexus.sqlitestudio.ui.components.AppCard
import com.nexus.sqlitestudio.ui.components.ConfirmDialog
import com.nexus.sqlitestudio.ui.components.LabelChip
import com.nexus.sqlitestudio.ui.components.ResultTable
import com.nexus.sqlitestudio.ui.components.SqlCodeBlock
import com.nexus.sqlitestudio.ui.isBangla
import com.nexus.sqlitestudio.ui.tr

@Composable
fun LearnScreen(
    ui: AppUiState,
    vm: AppViewModel,
    lessonId: String?,
    onOpenLesson: (String) -> Unit,
    onBack: () -> Unit,
) {
    if (lessonId != null) {
        val lesson = LearningContent.lesson(lessonId)
        if (lesson != null) {
            BackHandler { onBack() }
            LessonDetail(ui, vm, lesson, onBack)
            return
        }
    }
    BackHandler(enabled = false) { }
    LearningList(ui, vm, onOpenLesson)
}

@Composable
private fun LearningList(ui: AppUiState, vm: AppViewModel, onOpenLesson: (String) -> Unit) {
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    val total = LearningContent.lessons.size
    val completed = ui.completedLessons.count { id -> LearningContent.lessons.any { it.id == id } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            tr("HSC ICT Learning", "HSC ICT শিক্ষা"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            tr(
                                "Database concepts and SQL in Bangla and English",
                                "বাংলা ও ইংরেজিতে ডেটাবেস ও SQL",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            tr("Your progress", "আপনার অগ্রগতি"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "$completed / $total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (total == 0) 0f else completed.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr(
                            "Every example runs against a real sandbox database. Mistakes are safe here.",
                            "প্রতিটি উদাহরণ আসল স্যান্ডবক্স ডেটাবেসে চলে। এখানে ভুল করলে ক্ষতি নেই।",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { showResetDialog = true }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Reset learning sandbox", "লার্নিং স্যান্ডবক্স রিসেট"))
                    }
                }
            }
        }

        LearningContent.chapters.forEach { (chapter, lessons) ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (isBangla()) lessons.first().chapterBn else chapter,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    LabelChip("${lessons.count { it.id in ui.completedLessons }}/${lessons.size}")
                }
            }
            items(lessons, key = { it.id }) { lesson ->
                val done = lesson.id in ui.completedLessons
                AppCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenLesson(lesson.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (done) Color(0xFF16A34A) else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isBangla()) lesson.titleBn else lesson.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (isBangla()) {
                                Text(
                                    lesson.titleEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    lesson.titleBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            tr("Open", "খুলুন"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr("SQLite limitations", "SQLite-এর সীমাবদ্ধতা"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "CREATE DATABASE, TRUNCATE, stored procedures and ALTER COLUMN do not exist in SQLite. " +
                            "Each database is a single file, and column types are flexible. The app explains a compatible alternative whenever it detects unsupported syntax.",
                        "CREATE DATABASE, TRUNCATE, স্টোরড প্রসিডিউর ও ALTER COLUMN SQLite-এ নেই। " +
                            "প্রতিটি ডেটাবেস একটি ফাইল এবং কলামের টাইপ নমনীয়। অসমর্থিত সিনট্যাক্স পেলে অ্যাপ বিকল্প ব্যাখ্যা করে।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showResetDialog) {
        ConfirmDialog(
            title = tr("Reset learning sandbox?", "লার্নিং স্যান্ডবক্স রিসেট করবেন?"),
            message = tr(
                "This recreates the sample Students, Subjects and Marks tables with their original data. Practice progress is not affected.",
                "এটি Students, Subjects ও Marks টেবিল মূল ডেটাসহ আবার তৈরি করে। অনুশীলনের অগ্রগতি প্রভাবিত হয় না।",
            ),
            confirmLabel = tr("Reset", "রিসেট"),
            destructive = true,
            onConfirm = {
                showResetDialog = false
                vm.resetLearningDatabase()
            },
            onDismiss = { showResetDialog = false },
        )
    }
}

@Composable
private fun LessonDetail(
    ui: AppUiState,
    vm: AppViewModel,
    lesson: Lesson,
    onBack: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var showSolution by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    val done = lesson.id in ui.completedLessons
    val report = if (ui.learningLessonId == lesson.id) ui.learningReport else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Back", "ফিরে যান"))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isBangla()) lesson.chapterBn else lesson.chapter,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        if (isBangla()) lesson.titleBn else lesson.titleEn,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(onClick = { vm.toggleLessonComplete(lesson.id) }) {
                    Icon(
                        if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = tr("Toggle complete", "সম্পন্ন টগল"),
                        tint = if (done) Color(0xFF16A34A) else MaterialTheme.colorScheme.outline,
                    )
                }
            }
            Text(
                if (isBangla()) lesson.titleEn else lesson.titleBn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    tr("Concept", "ধারণা"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isBangla()) lesson.introBn else lesson.introEn,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    tr("Syntax", "সিনট্যাক্স"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.height(6.dp))
                SqlCodeBlock(lesson.syntax, maxHeight = 220)
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tr("Runnable example", "চালানোর উদাহরণ"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(lesson.exampleSql))
                    }) { Text(tr("Copy", "কপি"), fontSize = 12.sp) }
                }
                SqlCodeBlock(lesson.exampleSql, maxHeight = 300)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.runLearningExample(lesson.id, lesson.exampleSql) },
                        enabled = !ui.learningBusy,
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Run example", "উদাহরণ চালান"))
                    }
                    OutlinedButton(onClick = { showResetDialog = true }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Reset data", "ডেটা রিসেট"))
                    }
                }
                if (ui.learningBusy && ui.learningLessonId == lesson.id) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isBangla()) lesson.exampleNoteBn else lesson.exampleNoteEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (report != null) {
            item {
                val lastResult = report.lastResult
                val error = report.statements.firstOrNull { !it.success }
                Column {
                    Text(
                        tr("Actual output", "আসল আউটপুট"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (error != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        tr("Example failed", "উদাহরণ ব্যর্থ"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    error.error ?: report.fatalError ?: "Unknown error",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    } else if (lastResult != null) {
                        ResultTable(
                            result = lastResult,
                            maxHeight = 320.dp,
                            onMessage = vm::showMessage,
                        )
                    } else {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                report.statements.lastOrNull()?.message ?: tr("Executed successfully.", "সফলভাবে চলেছে।"),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                tr(
                                    "Execution time: ${report.totalDurationMs} ms",
                                    "সম্পাদনের সময়: ${report.totalDurationMs} মি.সে.",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        tr("Common mistakes", "সাধারণ ভুল"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                (if (isBangla()) lesson.mistakesBn else lesson.mistakesEn).forEach { mistake ->
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text("•", color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text(mistake, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        tr("Practice task", "অনুশীলন কাজ"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isBangla()) lesson.taskBn else lesson.taskEn,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                if (!showSolution) {
                    OutlinedButton(onClick = { showSolution = true }) {
                        Text(tr("Show solution", "সমাধান দেখান"))
                    }
                } else {
                    Text(
                        tr("Solution", "সমাধান"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    SqlCodeBlock(lesson.solutionSql, maxHeight = 220)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isBangla()) lesson.solutionNoteBn else lesson.solutionNoteEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (lesson.sqliteNote != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            tr("SQLite note", "SQLite নোট"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(lesson.sqliteNote, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Button(
                onClick = { vm.toggleLessonComplete(lesson.id) },
                modifier = Modifier.fillMaxWidth(),
                colors = if (done) ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                else ButtonDefaults.buttonColors(),
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (done) tr("Completed — tap to undo", "সম্পন্ন — বাতিল করতে ট্যাপ করুন")
                    else tr("Mark lesson complete", "পাঠ সম্পন্ন চিহ্নিত করুন")
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showResetDialog) {
        ConfirmDialog(
            title = tr("Reset learning sandbox?", "স্যান্ডবক্স রিসেট করবেন?"),
            message = tr(
                "All example tables are recreated with their original data. Your other projects are untouched.",
                "সব উদাহরণ টেবিল মূল ডেটাসহ আবার তৈরি হবে। আপনার অন্য প্রজেক্ট অপরিবর্তিত থাকবে।",
            ),
            destructive = true,
            confirmLabel = tr("Reset", "রিসেট"),
            onConfirm = {
                showResetDialog = false
                vm.resetLearningDatabase()
            },
            onDismiss = { showResetDialog = false },
        )
    }
}
