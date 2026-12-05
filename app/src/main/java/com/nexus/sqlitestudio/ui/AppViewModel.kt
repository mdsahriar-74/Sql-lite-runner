package com.nexus.sqlitestudio.ui

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexus.sqlitestudio.data.db.SqlAnalyzer
import com.nexus.sqlitestudio.data.db.SqlEngine
import com.nexus.sqlitestudio.data.db.SqlFormatter
import com.nexus.sqlitestudio.data.model.ExecutionReport
import com.nexus.sqlitestudio.data.model.Project
import com.nexus.sqlitestudio.data.model.QueryResult
import com.nexus.sqlitestudio.data.model.RecentQuery
import com.nexus.sqlitestudio.data.model.SafetyAnalysis
import com.nexus.sqlitestudio.data.model.SavedQuery
import com.nexus.sqlitestudio.data.model.SchemaSnapshot
import com.nexus.sqlitestudio.data.model.TableInfo
import com.nexus.sqlitestudio.data.model.WorkspaceStats
import com.nexus.sqlitestudio.data.repository.AppSettings
import com.nexus.sqlitestudio.data.repository.WorkspaceRepository
import com.nexus.sqlitestudio.practice.PracticeContent
import com.nexus.sqlitestudio.practice.PracticeExercise
import com.nexus.sqlitestudio.practice.PracticeValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

data class PendingRun(
    val script: String,
    val projectId: String,
    val analysis: SafetyAnalysis,
    val source: RunSource,
)

enum class RunSource { EDITOR, LEARNING, PRACTICE }

data class AppUiState(
    val initialized: Boolean = false,
    val projects: List<Project> = emptyList(),
    val currentProject: Project? = null,
    val stats: WorkspaceStats = WorkspaceStats(),
    val schema: SchemaSnapshot = SchemaSnapshot(),
    val sqliteVersion: String = "",
    val recentQueries: List<RecentQuery> = emptyList(),
    val savedQueries: List<SavedQuery> = emptyList(),
    val completedLessons: Set<String> = emptySet(),
    val practiceProgress: Map<String, String> = emptyMap(),

    val editorSql: String = DEFAULT_SQL,
    val editorReport: ExecutionReport? = null,
    val isExecuting: Boolean = false,
    val pendingRun: PendingRun? = null,

    val learningReport: ExecutionReport? = null,
    val learningLessonId: String? = null,
    val learningBusy: Boolean = false,

    val practiceExerciseId: String? = null,
    val practiceSql: String = "",
    val practiceReport: ExecutionReport? = null,
    val practiceOutcome: PracticeValidator.Outcome? = null,
    val practiceChecked: Boolean = false,
    val practiceBusy: Boolean = false,
    val practiceHintsShown: Int = 0,
    val practiceSolutionShown: Boolean = false,

    val explorerTable: TableInfo? = null,
    val explorerPreview: QueryResult? = null,
    val explorerSearch: String = "",
    val explorerLoading: Boolean = false,

    val message: String? = null,
) {
    companion object {
        val DEFAULT_SQL = "SELECT * FROM Students;"
    }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val repository = WorkspaceRepository(app)
    val settings = AppSettings(app)
    val engine = SqlEngine(app)

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var explorerJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.ensureInitialized()
                repository.ensureLearningDatabase()
            }
            refreshAll(initial = true)
        }
    }

    // ------------------------------------------------------------ loading

    private suspend fun refreshAll(initial: Boolean = false) = withContext(Dispatchers.IO) {
        val projects = repository.projects()
        val currentId = _state.value.currentProject?.id
        val current = projects.firstOrNull { it.id == currentId } ?: projects.firstOrNull()
        val schema = current?.let { runCatching { repository.schema(it) }.getOrDefault(SchemaSnapshot()) }
            ?: SchemaSnapshot()
        val version = current?.let { runCatching { repository.sqliteVersion(it) }.getOrDefault("") } ?: ""
        val stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size)
        _state.update {
            it.copy(
                initialized = true,
                projects = projects,
                currentProject = current,
                schema = schema,
                sqliteVersion = version,
                stats = stats,
                recentQueries = repository.recentQueries(),
                savedQueries = repository.savedQueries(),
                completedLessons = repository.completedLessons(),
                practiceProgress = repository.practiceProgress(),
                explorerTable = it.explorerTable?.let { t -> schema.tables.firstOrNull { x -> x.name == t.name } },
            )
        }
        if (initial && current != null && _state.value.editorSql == AppUiState.DEFAULT_SQL) {
            val firstTable = schema.tables.firstOrNull { it.type == "table" }?.name
            if (firstTable != null) {
                _state.update { it.copy(editorSql = "SELECT * FROM \"$firstTable\";") }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) { refreshAll() }
    }

    fun selectProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val project = repository.project(projectId) ?: return@launch
            val schema = runCatching { repository.schema(project) }.getOrDefault(SchemaSnapshot())
            val version = runCatching { repository.sqliteVersion(project) }.getOrDefault("")
            _state.update {
                it.copy(
                    currentProject = project,
                    schema = schema,
                    sqliteVersion = version,
                    editorReport = null,
                    explorerTable = null,
                    explorerPreview = null,
                )
            }
        }
    }

    // ------------------------------------------------------------ editor

    fun setEditorSql(sql: String) = _state.update { it.copy(editorSql = sql) }

    fun formatEditorSql() {
        val formatted = SqlFormatter.format(_state.value.editorSql)
        if (formatted.isNotBlank()) _state.update { it.copy(editorSql = formatted) }
    }

    fun clearEditor() = _state.update { it.copy(editorSql = "", editorReport = null) }

    fun requestRun(sql: String = _state.value.editorSql) {
        val project = _state.value.currentProject ?: run {
            showMessage("Create or open a database first.")
            return
        }
        if (sql.isBlank()) {
            showMessage("Write a SQL statement first.")
            return
        }
        val analysis = SqlAnalyzer.analyze(
            com.nexus.sqlitestudio.data.db.SqlSplitter.split(sql)
        )
        if (analysis.requiresConfirmation) {
            _state.update {
                it.copy(pendingRun = PendingRun(sql, project.id, analysis, RunSource.EDITOR))
            }
        } else {
            executeEditor(sql, project)
        }
    }

    fun confirmPendingRun() {
        val pending = _state.value.pendingRun ?: return
        _state.update { it.copy(pendingRun = null) }
        val project = repository.project(pending.projectId) ?: _state.value.currentProject ?: return
        when (pending.source) {
            RunSource.EDITOR -> executeEditor(pending.script, project)
            else -> Unit
        }
    }

    fun dismissPendingRun() = _state.update { it.copy(pendingRun = null) }

    private fun executeEditor(sql: String, project: Project) {
        _state.update { it.copy(isExecuting = true, editorReport = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching {
                repository.readDb(project) { db -> engine.executeScript(db, sql) }
            }.getOrElse { e ->
                ExecutionReport(
                    emptyList(), 0,
                    fatalError = "Could not open the database: ${e.message}",
                )
            }
            repository.addRecentQuery(
                sql = sql.take(4000),
                projectId = project.id,
                durationMs = report.totalDurationMs,
                success = !report.anyError,
            )
            val schema = runCatching { repository.schema(project) }.getOrDefault(_state.value.schema)
            val stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size)
            _state.update {
                it.copy(
                    isExecuting = false,
                    editorReport = report,
                    schema = schema,
                    stats = stats,
                    recentQueries = repository.recentQueries(),
                    currentProject = repository.project(project.id) ?: it.currentProject,
                )
            }
            if (report.fatalError != null) showMessage(report.fatalError)
        }
    }

    // ------------------------------------------------------------ saved queries

    fun saveCurrentQuery(name: String) {
        val project = _state.value.currentProject ?: return
        val sql = _state.value.editorSql
        if (sql.isBlank()) {
            showMessage("Nothing to save.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveQuery(name, sql, project.id)
            _state.update {
                it.copy(savedQueries = repository.savedQueries(), stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size))
            }
            showMessage("Query saved.")
        }
    }

    fun loadSavedQuery(query: SavedQuery) {
        _state.update { it.copy(editorSql = query.sql, editorReport = null) }
    }

    fun deleteSavedQuery(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSavedQuery(id)
            _state.update {
                it.copy(
                    savedQueries = repository.savedQueries(),
                    stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size),
                )
            }
        }
    }

    fun toggleSavedQueryFavorite(query: SavedQuery) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSavedQuery(query.copy(favorite = !query.favorite))
            _state.update { it.copy(savedQueries = repository.savedQueries()) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearRecentQueries()
            _state.update { it.copy(recentQueries = emptyList()) }
        }
    }

    // ------------------------------------------------------------ learning

    fun runLearningExample(lessonId: String, sql: String) {
        if (sql.isBlank()) return
        _state.update { it.copy(learningBusy = true, learningLessonId = lessonId, learningReport = null) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureLearningDatabase()
            val db = repository.learningDatabase()
            val report = try {
                engine.executeScript(db, sql)
            } catch (e: Exception) {
                ExecutionReport(emptyList(), 0, fatalError = e.message ?: "Execution failed")
            } finally {
                engine.closeQuietly(db)
            }
            if (!report.anyError) repository.markLessonComplete(lessonId)
            _state.update {
                it.copy(
                    learningBusy = false,
                    learningReport = report,
                    completedLessons = repository.completedLessons(),
                    stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size),
                )
            }
        }
    }

    fun resetLearningDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetLearningDatabase()
            _state.update { it.copy(learningReport = null) }
            showMessage("Learning sandbox reset to its original data.")
        }
    }

    fun toggleLessonComplete(lessonId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleLessonComplete(lessonId)
            _state.update {
                it.copy(
                    completedLessons = repository.completedLessons(),
                    stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size),
                )
            }
        }
    }

    // ------------------------------------------------------------ practice

    fun openExercise(exerciseId: String) {
        val exercise = PracticeContent.exercise(exerciseId) ?: return
        _state.update {
            it.copy(
                practiceExerciseId = exerciseId,
                practiceSql = exercise.starterSql,
                practiceReport = null,
                practiceOutcome = null,
                practiceChecked = false,
                practiceHintsShown = 0,
                practiceSolutionShown = false,
            )
        }
    }

    fun closeExercise() {
        _state.update {
            it.copy(
                practiceExerciseId = null,
                practiceReport = null,
                practiceOutcome = null,
                practiceChecked = false,
            )
        }
    }

    fun setPracticeSql(sql: String) = _state.update { it.copy(practiceSql = sql) }

    fun showPracticeHint() {
        val exercise = PracticeContent.exercise(_state.value.practiceExerciseId ?: return) ?: return
        _state.update {
            it.copy(practiceHintsShown = (it.practiceHintsShown + 1).coerceAtMost(exercise.hintsEn.size))
        }
    }

    fun revealPracticeSolution() = _state.update { it.copy(practiceSolutionShown = true) }

    fun runPracticeCheck() {
        val exercise = PracticeContent.exercise(_state.value.practiceExerciseId ?: return) ?: return
        val sql = _state.value.practiceSql
        if (sql.isBlank()) {
            showMessage("Write a SQL solution first.")
            return
        }
        _state.update { it.copy(practiceBusy = true, practiceOutcome = null, practiceReport = null, practiceChecked = false) }
        viewModelScope.launch(Dispatchers.IO) {
            val db = repository.practiceDatabase(exercise.id, reset = true)
            val result = try {
                if (exercise.setupSql.isNotBlank()) {
                    val setup = engine.executeScript(db, exercise.setupSql)
                    if (setup.anyError) {
                        return@launch finishPractice(
                            exercise, null,
                            PracticeValidator.Outcome(false, listOf("Exercise setup failed: ${setup.fatalError}")),
                        )
                    }
                }
                val report = engine.executeScript(db, sql)
                if (report.anyError) {
                    finishPractice(exercise, report, null)
                } else {
                    val outcome = PracticeValidator.validate(exercise.validation, db, report.lastResult, engine)
                    if (outcome.passed) repository.setPracticeProgress(exercise.id, "solved")
                    finishPractice(exercise, report, outcome)
                }
            } catch (e: Exception) {
                finishPractice(
                    exercise, null,
                    PracticeValidator.Outcome(false, listOf("Execution failed: ${e.message}")),
                )
            } finally {
                engine.closeQuietly(db)
            }
        }
    }

    private fun finishPractice(
        exercise: PracticeExercise,
        report: ExecutionReport?,
        outcome: PracticeValidator.Outcome?,
    ) {
        _state.update {
            it.copy(
                practiceBusy = false,
                practiceReport = report,
                practiceOutcome = outcome,
                practiceChecked = true,
                practiceProgress = repository.practiceProgress(),
                stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size),
            )
        }
    }

    fun resetPracticeDatabase() {
        val id = _state.value.practiceExerciseId ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePracticeDatabase(id)
            _state.update {
                it.copy(
                    practiceReport = null,
                    practiceOutcome = null,
                    practiceChecked = false,
                    practiceHintsShown = 0,
                    practiceSolutionShown = false,
                )
            }
            showMessage("Exercise database reset.")
        }
    }

    fun resetPracticeProgress() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetPracticeProgress()
            _state.update {
                it.copy(
                    practiceProgress = emptyMap(),
                    stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size),
                )
            }
        }
    }

    // ------------------------------------------------------------ projects

    fun createProject(name: String, onCreated: (Project) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val project = repository.createProject(name)
            val schema = repository.schema(project)
            val stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size)
            _state.update {
                it.copy(
                    projects = repository.projects(),
                    currentProject = project,
                    schema = schema,
                    stats = stats,
                    editorSql = "SELECT name FROM sqlite_master WHERE type='table';",
                )
            }
            onCreated(project)
            showMessage("Database created: ${project.name}")
        }
    }

    fun renameProject(projectId: String, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameProject(projectId, newName)
            refreshAll()
            showMessage("Project renamed.")
        }
    }

    fun renameDatabaseFile(projectId: String, newFileName: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repository.renameDatabaseFile(projectId, newFileName)
            refreshAll()
            onResult(updated != null)
            showMessage(if (updated != null) "Database file renamed." else "That file name already exists.")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = repository.deleteProject(projectId)
            val remaining = repository.projects()
            val current = _state.value.currentProject
            val next = if (current?.id == projectId) remaining.firstOrNull() else current
            val schema = next?.let { runCatching { repository.schema(it) }.getOrDefault(SchemaSnapshot()) } ?: SchemaSnapshot()
            _state.update {
                it.copy(
                    projects = remaining,
                    currentProject = next,
                    schema = schema,
                    stats = repository.stats().copy(totalExercises = PracticeContent.exercises.size),
                    savedQueries = repository.savedQueries(),
                    recentQueries = repository.recentQueries(),
                )
            }
            showMessage(if (ok) "Project moved to trash." else "Could not delete the project.")
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.duplicateProject(projectId)
            refreshAll()
            showMessage("Project duplicated.")
        }
    }

    fun importDatabase(uri: Uri, displayName: String?, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.importDatabase(uri, displayName)
            result.onSuccess { project ->
                selectProject(project.id)
                refreshAll()
                showMessage("Imported ${project.name}.")
                onResult(true)
            }.onFailure { e ->
                showMessage(e.message ?: "Import failed.")
                onResult(false)
            }
        }
    }

    fun exportDatabase(projectId: String, uri: Uri, onResult: (Boolean) -> Unit = {}) {
        val project = repository.project(projectId) ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.exportDatabaseTo(project, uri)
            result.onSuccess {
                showMessage("Database exported.")
                onResult(true)
            }.onFailure {
                showMessage("Export failed: ${it.message}")
                onResult(false)
            }
        }
    }

    fun purgeTrash() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.purgeTrash()
            showMessage("$count trashed project(s) permanently removed.")
        }
    }

    fun trashCount(): Int = repository.trashCount()

    fun resetAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetEverything()
            repository.ensureInitialized()
            repository.ensureLearningDatabase()
            _state.update {
                it.copy(
                    editorReport = null,
                    practiceExerciseId = null,
                    explorerTable = null,
                    explorerPreview = null,
                    completedLessons = emptySet(),
                    practiceProgress = emptyMap(),
                )
            }
            refreshAll()
            showMessage("All projects were reset. The sample project was recreated.")
        }
    }

    // ------------------------------------------------------------ explorer

    fun selectTable(table: TableInfo) {
        _state.update { it.copy(explorerTable = table, explorerSearch = "", explorerPreview = null) }
        loadTablePreview(table.name, "")
    }

    fun closeTable() {
        _state.update { it.copy(explorerTable = null, explorerPreview = null, explorerSearch = "") }
    }

    fun setExplorerSearch(query: String) {
        val table = _state.value.explorerTable ?: return
        _state.update { it.copy(explorerSearch = query) }
        explorerJob?.cancel()
        explorerJob = viewModelScope.launch(Dispatchers.IO) {
            delay(250)
            loadTablePreview(table.name, query)
        }
    }

    fun refreshTablePreview() {
        val table = _state.value.explorerTable ?: return
        loadTablePreview(table.name, _state.value.explorerSearch)
    }

    private fun loadTablePreview(tableName: String, search: String) {
        val project = _state.value.currentProject ?: return
        _state.update { it.copy(explorerLoading = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val preview = runCatching {
                repository.readDb(project) { db ->
                    engine.tableData(db, tableName, limit = 200, search = search.takeIf { it.isNotBlank() })
                }
            }.getOrNull()
            _state.update { it.copy(explorerPreview = preview, explorerLoading = false) }
        }
    }

    fun dropTable(tableName: String) {
        val project = _state.value.currentProject ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                repository.readDb(project) { db -> db.execSQL("DROP TABLE ${engine.quote(tableName)}") }
            }.isSuccess
            refreshAll()
            _state.update { it.copy(explorerTable = null, explorerPreview = null) }
            showMessage(if (ok) "Table \"$tableName\" dropped." else "Could not drop the table.")
        }
    }

    fun createTable(sql: String, onResult: (Boolean) -> Unit = {}) {
        val project = _state.value.currentProject ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                repository.readDb(project) { db -> engine.executeScript(db, sql) }
            }.getOrNull()
            refreshAll()
            val ok = result != null && !result.anyError
            onResult(ok)
            showMessage(
                if (ok) "Table created." else "Could not create the table: ${result?.fatalError ?: "unknown error"}"
            )
        }
    }

    // ------------------------------------------------------------ misc

    fun showMessage(message: String) = _state.update { it.copy(message = message) }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    fun databaseFileSize(project: Project): Long = repository.dbFile(project).length()

    fun sqlForTable(table: String): String = "SELECT * FROM ${engine.quote(table)} LIMIT 100;"
}
