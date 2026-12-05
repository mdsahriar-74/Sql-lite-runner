package com.nexus.sqlitestudio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.TaskAlt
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.sqlitestudio.practice.PracticeContent
import com.nexus.sqlitestudio.practice.PracticeExercise
import com.nexus.sqlitestudio.practice.PracticeLevel
import com.nexus.sqlitestudio.ui.AppUiState
import com.nexus.sqlitestudio.ui.AppViewModel
import com.nexus.sqlitestudio.ui.components.AppCard
import com.nexus.sqlitestudio.ui.components.ConfirmDialog
import com.nexus.sqlitestudio.ui.components.LabelChip
import com.nexus.sqlitestudio.ui.components.OutlinedPill
import com.nexus.sqlitestudio.ui.components.ResultTable
import com.nexus.sqlitestudio.ui.components.SqlCodeBlock
import com.nexus.sqlitestudio.ui.components.SqlEditor
import com.nexus.sqlitestudio.ui.isBangla
import com.nexus.sqlitestudio.ui.theme.codeColors
import com.nexus.sqlitestudio.ui.tr

@Composable
fun PracticeScreen(
    ui: AppUiState,
    vm: AppViewModel,
    exerciseId: String?,
    onOpenExercise: (String) -> Unit,
    onBack: () -> Unit,
    dark: Boolean,
) {
    val exercise = exerciseId?.let { PracticeContent.exercise(it) }
    if (exercise != null) {
        BackHandler { onBack() }
        ExerciseDetail(ui, vm, exercise, onBack, dark)
        return
    }
    PracticeList(ui, vm, onOpenExercise)
}

@Composable
private fun PracticeList(ui: AppUiState, vm: AppViewModel, onOpenExercise: (String) -> Unit) {
    var level by rememberSaveable { mutableStateOf(PracticeLevel.BEGINNER.name) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    val solved = ui.practiceProgress.values.count { it == "solved" }
    val total = PracticeContent.exercises.size
    val filtered = PracticeContent.exercises.filter { it.level.name == level }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.TaskAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("SQL Practice Lab", "SQL অনুশীলন ল্যাব"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        tr("Your answers are checked against a real database", "আপনার উত্তর আসল ডেটাবেসে যাচাই হয়"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        tr("Score", "স্কোর"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "$solved / $total solved",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF16A34A),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else solved.toFloat() / total },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = Color(0xFF16A34A),
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { showResetDialog = true }) {
                    Text(tr("Reset all progress", "সব অগ্রগতি রিসেট"), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PracticeLevel.entries.forEach { item ->
                    OutlinedPill(
                        text = if (isBangla()) item.labelBn else item.label,
                        selected = level == item.name,
                        onClick = { level = item.name },
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { exercise ->
            val isSolved = ui.practiceProgress[exercise.id] == "solved"
            AppCard(modifier = Modifier.fillMaxWidth(), onClick = {
                vm.openExercise(exercise.id)
                onOpenExercise(exercise.id)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isSolved) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSolved) Color(0xFF16A34A) else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isBangla()) exercise.titleBn else exercise.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (isBangla()) exercise.promptBn else exercise.promptEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    LabelChip(
                        if (isSolved) tr("Solved", "সমাধান") else tr("Open", "খুলুন"),
                        color = if (isSolved) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr("How checking works", "যাচাই কীভাবে হয়"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
                        "Each check creates a fresh isolated SQLite database, runs your SQL, then inspects the real schema or compares real query rows. String matching is never used.",
                        "প্রতিটি যাচাই নতুন আলাদা SQLite ডেটাবেস তৈরি করে, আপনার SQL চালায়, তারপর আসল স্কিমা দেখে বা আসল সারি তুলনা করে। শুধু লেখা মেলানো হয় না।",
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
            title = tr("Reset practice progress?", "অনুশীলনের অগ্রগতি রিসেট?"),
            message = tr(
                "Solved exercise marks will be cleared. Your exercise databases are also recreated on the next check.",
                "সমাধান করা অনুশীলনের চিহ্ন মুছে যাবে। পরের যাচাইয়ে অনুশীলন ডেটাবেস আবার তৈরি হবে।",
            ),
            destructive = true,
            confirmLabel = tr("Reset", "রিসেট"),
            onConfirm = {
                showResetDialog = false
                vm.resetPracticeProgress()
            },
            onDismiss = { showResetDialog = false },
        )
    }
}

@Composable
private fun ExerciseDetail(
    ui: AppUiState,
    vm: AppViewModel,
    exercise: PracticeExercise,
    onBack: () -> Unit,
    dark: Boolean,
) {
    val colors = codeColors(dark)
    var value by rememberSaveable(exercise.id, stateSaver = TextFieldValueSaver) {
        mutableStateOf(TextFieldValue(ui.practiceSql))
    }
    var showSolution by rememberSaveable(exercise.id) { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(ui.practiceSql) {
        if (ui.practiceSql != value.text) value = TextFieldValue(ui.practiceSql)
    }
    val solved = ui.practiceProgress[exercise.id] == "solved"
    val hints = if (isBangla()) exercise.hintsBn else exercise.hintsEn
    val outcome = ui.practiceOutcome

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
                        if (isBangla()) exercise.level.labelBn else exercise.level.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        if (isBangla()) exercise.titleBn else exercise.titleEn,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (solved) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A))
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    tr("Task", "কাজ"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    if (isBangla()) exercise.promptBn else exercise.promptEn,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        tr("Hints", "ইঙ্গিত"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${ui.practiceHintsShown}/${hints.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                hints.take(ui.practiceHintsShown).forEachIndexed { index, hint ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${index + 1}. $hint",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (ui.practiceHintsShown < hints.size) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { vm.showPracticeHint() }) {
                        Text(tr("Show next hint", "পরের ইঙ্গিত"))
                    }
                }
            }
        }

        item {
            SqlEditor(
                value = value,
                onValueChange = {
                    value = it
                    vm.setPracticeSql(it.text)
                },
                colors = colors,
                fontSize = 13,
                minHeight = 180.dp,
                showAutocomplete = true,
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { vm.runPracticeCheck() },
                    enabled = !ui.practiceBusy,
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Run & check", "চালান ও যাচাই"))
                }
                OutlinedButton(onClick = { showResetDialog = true }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Reset DB", "ডেটাবেস রিসেট"))
                }
            }
        }

        if (ui.practiceBusy) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (ui.practiceChecked && outcome != null) {
            item {
                val passed = outcome.passed
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (passed) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (passed) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = if (passed) Color(0xFF15803D) else MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (passed) tr("Correct — well done!", "সঠিক — চমৎকার!")
                                else tr("Not correct yet", "এখনো সঠিক নয়"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (passed) Color(0xFF14532D) else MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        outcome.messages.forEach { message ->
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (passed) Color(0xFF14532D) else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(vertical = 1.dp),
                            )
                        }
                        if (!passed && ui.practiceReport?.fatalError != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                ui.practiceReport.fatalError,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }

        val expected = outcome?.expected
        if (ui.practiceChecked && expected != null && expected.rows.isNotEmpty()) {
            item {
                Column {
                    Text(
                        tr("Expected output", "প্রত্যাশিত আউটপুট"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    ResultTable(result = expected, maxHeight = 260.dp, onMessage = vm::showMessage)
                }
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                if (!showSolution) {
                    OutlinedButton(onClick = {
                        showSolution = true
                        vm.revealPracticeSolution()
                    }) { Text(tr("Show step-by-step solution", "ধাপে ধাপে সমাধান দেখান")) }
                } else {
                    Text(
                        tr("Solution", "সমাধান"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.height(5.dp))
                    SqlCodeBlock(exercise.solutionSql, maxHeight = 260)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isBangla()) exercise.solutionNoteBn else exercise.solutionNoteEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showResetDialog) {
        ConfirmDialog(
            title = tr("Reset exercise database?", "অনুশীলন ডেটাবেস রিসেট?"),
            message = tr(
                "The exercise database is recreated from its setup SQL the next time you check. Your written SQL stays in the editor.",
                "পরেরবার যাচাই করার সময় অনুশীলন ডেটাবেস সেটআপ SQL থেকে আবার তৈরি হবে। আপনার লেখা SQL এডিটরে থাকবে।",
            ),
            destructive = true,
            confirmLabel = tr("Reset", "রিসেট"),
            onConfirm = {
                showResetDialog = false
                vm.resetPracticeDatabase()
            },
            onDismiss = { showResetDialog = false },
        )
    }
}

private val TextFieldValueSaver = androidx.compose.runtime.saveable.Saver<TextFieldValue, String>(
    save = { it.text },
    restore = { TextFieldValue(it) },
)
