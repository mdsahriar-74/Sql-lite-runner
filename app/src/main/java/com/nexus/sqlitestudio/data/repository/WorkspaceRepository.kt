package com.nexus.sqlitestudio.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.nexus.sqlitestudio.data.db.SqlEngine
import com.nexus.sqlitestudio.data.model.Project
import com.nexus.sqlitestudio.data.model.QueryResult
import com.nexus.sqlitestudio.data.model.RecentQuery
import com.nexus.sqlitestudio.data.model.SavedQuery
import com.nexus.sqlitestudio.data.model.SchemaSnapshot
import com.nexus.sqlitestudio.data.model.TableInfo
import com.nexus.sqlitestudio.data.model.WorkspaceStats
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Owns every user-visible database and its metadata.
 *
 * Layout on disk (all inside the app's private storage):
 *
 *   files/workspaces/<projectId>/<name>.db        – one isolated database per project
 *   files/workspaces/learning/learning.db         – sandbox used by the HSC lessons
 *   files/workspaces/practice/<exerciseId>.db     – isolated practice databases
 *   files/workspaces/.trash/...                   – soft-deleted projects
 *
 * Project metadata is stored as JSON in SharedPreferences, never in a user database, so
 * executing arbitrary SQL can never damage the app's own state.
 */
class WorkspaceRepository(
    private val context: Context,
    private val engine: SqlEngine = SqlEngine(context),
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("sqlite_studio_workspace", Context.MODE_PRIVATE)

    private val root: File = File(context.filesDir, "workspaces").apply { mkdirs() }
    private val trash: File = File(root, ".trash").apply { mkdirs() }
    private val learningDir: File = File(root, "learning").apply { mkdirs() }
    private val practiceDir: File = File(root, "practice").apply { mkdirs() }

    // ------------------------------------------------------------ projects

    fun projects(): List<Project> {
        val raw = prefs.getString(KEY_PROJECTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                runCatching { projectFromJson(array.getJSONObject(i)) }.getOrNull()
            }.sortedByDescending { it.lastModifiedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun project(id: String): Project? = projects().firstOrNull { it.id == id }

    fun ensureInitialized(): Project {
        projects().firstOrNull()?.let { return it }
        val project = createProject("HSC ICT Practice")
        seedSampleData(project)
        return project
    }

    fun createProject(name: String): Project {
        val clean = name.trim().ifBlank { "Untitled project" }
        val id = "p_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val fileName = sanitizeFileName(clean).ifBlank { "database" } + ".db"
        val dir = File(root, id).apply { mkdirs() }
        val file = File(dir, fileName)
        engine.closeQuietly(engine.open(file))
        val now = System.currentTimeMillis()
        val project = Project(id, clean, fileName, now, now)
        saveProjects(projects() + project)
        return project
    }

    fun renameProject(projectId: String, newName: String): Project? {
        val all = projects()
        val existing = all.firstOrNull { it.id == projectId } ?: return null
        val clean = newName.trim().ifBlank { existing.name }
        val updated = existing.copy(name = clean, lastModifiedAt = System.currentTimeMillis())
        saveProjects(all.map { if (it.id == projectId) updated else it })
        return updated
    }

    /** Renames the underlying database file. Safe because callers only do this when idle. */
    fun renameDatabaseFile(projectId: String, newFileName: String): Project? {
        val all = projects()
        val existing = all.firstOrNull { it.id == projectId } ?: return null
        val clean = sanitizeFileName(newFileName).removeSuffix(".db").ifBlank { "database" } + ".db"
        if (clean == existing.dbFileName) return existing
        val dir = File(root, existing.id)
        val oldFile = File(dir, existing.dbFileName)
        val newFile = File(dir, clean)
        if (newFile.exists()) return null
        val moved = oldFile.renameTo(newFile)
        if (!moved) return null
        val updated = existing.copy(dbFileName = clean, lastModifiedAt = System.currentTimeMillis())
        saveProjects(all.map { if (it.id == projectId) updated else it })
        return updated
    }

    fun touchProject(projectId: String) {
        val all = projects()
        saveProjects(all.map {
            if (it.id == projectId) it.copy(lastModifiedAt = System.currentTimeMillis()) else it
        })
    }

    fun duplicateProject(projectId: String): Project? {
        val source = project(projectId) ?: return null
        val copy = createProject("${source.name} copy")
        val sourceFile = dbFile(source)
        val targetFile = dbFile(copy)
        if (sourceFile.exists()) {
            sourceFile.copyTo(targetFile, overwrite = true)
        }
        // Copy saved queries associated with the source project.
        val copiedQueries = savedQueries().filter { it.projectId == projectId }.map {
            it.copy(
                id = "q_" + UUID.randomUUID().toString().replace("-", "").take(10),
                projectId = copy.id,
                createdAt = System.currentTimeMillis(),
            )
        }
        saveSavedQueries(savedQueries() + copiedQueries)
        return copy
    }

    /** Soft-deletes a project: it is moved to .trash and can be restored until purged. */
    fun deleteProject(projectId: String): Boolean {
        val project = project(projectId) ?: return false
        val dir = File(root, project.id)
        val target = File(trash, "${project.id}_${System.currentTimeMillis()}")
        val moved = if (dir.exists()) dir.renameTo(target) else true
        if (!moved) return false
        saveProjects(projects().filterNot { it.id == projectId })
        saveSavedQueries(savedQueries().filterNot { it.projectId == projectId })
        saveRecentQueries(recentQueries().filterNot { it.projectId == projectId })
        return true
    }

    fun trashCount(): Int = trash.listFiles()?.size ?: 0

    fun purgeTrash(): Int {
        val files = trash.listFiles() ?: return 0
        var count = 0
        files.forEach { if (it.deleteRecursively()) count++ }
        return count
    }

    /** Deletes every workspace and all project/query/progress metadata. */
    fun resetEverything() {
        root.deleteRecursively()
        root.mkdirs()
        trash.mkdirs()
        learningDir.mkdirs()
        practiceDir.mkdirs()
        prefs.edit().clear().apply()
    }

    fun dbFile(project: Project): File = File(File(root, project.id), project.dbFileName)

    fun withDb(project: Project, readOnly: Boolean = false, block: (SQLiteDatabase) -> Unit) {
        val file = dbFile(project)
        val db = if (readOnly) {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        } else {
            engine.open(file)
        }
        try {
            try { db.execSQL("PRAGMA foreign_keys = ON") } catch (_: Exception) { }
            block(db)
        } finally {
            engine.closeQuietly(db)
        }
    }

    fun <T> readDb(project: Project, block: (SQLiteDatabase) -> T): T {
        val db = engine.open(dbFile(project))
        try {
            try { db.execSQL("PRAGMA foreign_keys = ON") } catch (_: Exception) { }
            return block(db)
        } finally {
            engine.closeQuietly(db)
        }
    }

    fun schema(project: Project): SchemaSnapshot = readDb(project) { engine.schema(it) }

    fun tables(project: Project): List<TableInfo> = schema(project).tables

    fun tableData(project: Project, table: String, search: String? = null): QueryResult =
        readDb(project) { engine.tableData(it, table, search = search) }

    fun sqliteVersion(project: Project): String = readDb(project) { engine.sqliteVersion(it) }

    fun createTable(project: Project, sql: String) {
        readDb(project) { db -> db.execSQL(sql) }
        touchProject(project.id)
    }

    fun renameTable(project: Project, oldName: String, newName: String) {
        readDb(project) { db ->
            db.execSQL("ALTER TABLE ${engine.quote(oldName)} RENAME TO ${engine.quote(newName)}")
        }
        touchProject(project.id)
    }

    fun dropTable(project: Project, table: String) {
        readDb(project) { db -> db.execSQL("DROP TABLE ${engine.quote(table)}") }
        touchProject(project.id)
    }

    fun rowCount(project: Project, table: String): Int? =
        readDb(project) { engine.countRows(it, table) }

    // ------------------------------------------------------------ file exchange

    fun exportDatabaseTo(project: Project, uri: Uri): Result<Unit> = runCatching {
        val resolver = context.contentResolver
        resolver.openOutputStream(uri, "wt")?.use { out ->
            readDb(project) { db -> engine.exportDatabase(db, out) }
        } ?: error("Could not open the selected destination file.")
    }

    fun exportDatabaseToFile(project: Project, file: File): Result<Unit> = runCatching {
        file.parentFile?.mkdirs()
        readDb(project) { db ->
            FileOutputStream(file).use { out -> engine.exportDatabase(db, out) }
        }
    }

    fun importDatabase(uri: Uri, displayName: String?): Result<Project> = runCatching {
        val resolver = context.contentResolver
        val name = displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: "Imported database"
        val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        if (size > SqlEngine.MAX_IMPORT_BYTES) {
            error("The file is larger than ${SqlEngine.MAX_IMPORT_BYTES / (1024 * 1024)} MB.")
        }
        resolver.openInputStream(uri)?.use { input ->
            val error = engine.validateDatabaseStream(input, if (size > 0) size else 1)
            if (error != null) error(error)
        } ?: error("Could not read the selected file.")

        val project = createProject(name)
        val target = dbFile(project)
        resolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Could not copy the selected file.")
        val integrity = engine.integrityCheck(target)
        if (integrity != null) {
            File(root, project.id).deleteRecursively()
            saveProjects(projects().filterNot { it.id == project.id })
            error(integrity)
        }
        touchProject(project.id)
        project
    }

    fun validateSqliteUri(uri: Uri, displayName: String?): String? {
        val resolver = context.contentResolver
        return try {
            val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 1L
            resolver.openInputStream(uri)?.use { engine.validateDatabaseStream(it, size) }
                ?: "Could not read the selected file."
        } catch (e: Exception) {
            "Could not read the selected file: ${e.message}"
        }
    }

    // ------------------------------------------------------------ saved & recent queries

    fun savedQueries(): List<SavedQuery> = parseArray(KEY_SAVED) { obj ->
        SavedQuery(
            id = obj.getString("id"),
            name = obj.getString("name"),
            sql = obj.getString("sql"),
            projectId = obj.optString("projectId"),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            favorite = obj.optBoolean("favorite", false),
        )
    }

    fun saveQuery(name: String, sql: String, projectId: String, favorite: Boolean = false): SavedQuery {
        val query = SavedQuery(
            id = "q_" + UUID.randomUUID().toString().replace("-", "").take(10),
            name = name.trim().ifBlank { "Saved query" },
            sql = sql,
            projectId = projectId,
            createdAt = System.currentTimeMillis(),
            favorite = favorite,
        )
        saveSavedQueries(savedQueries() + query)
        return query
    }

    fun updateSavedQuery(query: SavedQuery) {
        saveSavedQueries(savedQueries().map { if (it.id == query.id) query else it })
    }

    fun deleteSavedQuery(id: String) {
        saveSavedQueries(savedQueries().filterNot { it.id == id })
    }

    fun recentQueries(): List<RecentQuery> = parseArray(KEY_RECENT) { obj ->
        RecentQuery(
            sql = obj.getString("sql"),
            projectId = obj.optString("projectId"),
            executedAt = obj.optLong("executedAt"),
            durationMs = obj.optLong("durationMs"),
            success = obj.optBoolean("success", true),
        )
    }

    fun addRecentQuery(sql: String, projectId: String, durationMs: Long, success: Boolean) {
        if (sql.isBlank()) return
        val existing = recentQueries().filterNot { it.sql == sql && it.projectId == projectId }
        val updated = (listOf(
            RecentQuery(sql, projectId, System.currentTimeMillis(), durationMs, success)
        ) + existing).take(60)
        saveRecentQueries(updated)
    }

    fun clearRecentQueries() {
        prefs.edit().remove(KEY_RECENT).apply()
    }

    // ------------------------------------------------------------ learning & practice state

    fun completedLessons(): Set<String> =
        prefs.getStringSet(KEY_COMPLETED_LESSONS, emptySet())?.toSet() ?: emptySet()

    fun toggleLessonComplete(lessonId: String): Boolean {
        val current = completedLessons().toMutableSet()
        val nowComplete = if (!current.add(lessonId)) {
            current.remove(lessonId)
            false
        } else true
        prefs.edit().putStringSet(KEY_COMPLETED_LESSONS, current).apply()
        return nowComplete
    }

    fun markLessonComplete(lessonId: String) {
        val current = completedLessons().toMutableSet()
        if (current.add(lessonId)) {
            prefs.edit().putStringSet(KEY_COMPLETED_LESSONS, current).apply()
        }
    }

    fun practiceProgress(): Map<String, String> {
        val raw = prefs.getString(KEY_PRACTICE, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            obj.keys().asSequence().associateWith { obj.getString(it) }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun setPracticeProgress(exerciseId: String, status: String) {
        val current = practiceProgress().toMutableMap()
        current[exerciseId] = status
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_PRACTICE, obj.toString()).apply()
    }

    fun resetPracticeProgress() {
        prefs.edit().remove(KEY_PRACTICE).apply()
    }

    // ------------------------------------------------------------ stats

    fun stats(): WorkspaceStats {
        val all = projects()
        var tableCount = 0
        all.forEach { project ->
            tableCount += runCatching { tables(project).count { it.type == "table" } }.getOrDefault(0)
        }
        return WorkspaceStats(
            databases = all.size,
            tables = tableCount,
            savedQueries = savedQueries().size,
            completedLessons = completedLessons().size,
            completedExercises = practiceProgress().values.count { it == "solved" },
            totalExercises = 0,
        )
    }

    // ------------------------------------------------------------ learning / practice databases

    fun learningDatabase(): SQLiteDatabase {
        val file = File(learningDir, "learning.db")
        val db = engine.open(file)
        try { db.execSQL("PRAGMA foreign_keys = ON") } catch (_: Exception) { }
        return db
    }

    fun ensureLearningDatabase() {
        val file = File(learningDir, "learning.db")
        if (!file.exists() || file.length() == 0L) {
            val db = learningDatabase()
            try {
                seedLearningSchema(db)
            } finally {
                engine.closeQuietly(db)
            }
        }
    }

    fun resetLearningDatabase() {
        File(learningDir, "learning.db").delete()
        ensureLearningDatabase()
    }

    private fun seedLearningSchema(db: SQLiteDatabase) {
        val statements = listOf(
            """CREATE TABLE Students (
                ID INTEGER PRIMARY KEY,
                Name TEXT NOT NULL,
                "Group" TEXT,
                GPA REAL
            )""",
            "INSERT INTO Students (ID, Name, \"Group\", GPA) VALUES (1, 'Rahim', 'Science', 4.80)",
            "INSERT INTO Students (ID, Name, \"Group\", GPA) VALUES (2, 'Karim', 'Arts', 4.50)",
            "INSERT INTO Students (ID, Name, \"Group\", GPA) VALUES (3, 'Sumaiya', 'Commerce', 5.00)",
            "INSERT INTO Students (ID, Name, \"Group\", GPA) VALUES (4, 'Nusrat', 'Science', 4.65)",
            "INSERT INTO Students (ID, Name, \"Group\", GPA) VALUES (5, 'Tanvir', 'Arts', 3.90)",
            """CREATE TABLE Subjects (
                Code TEXT PRIMARY KEY,
                Title TEXT NOT NULL,
                Teacher TEXT
            )""",
            "INSERT INTO Subjects VALUES ('ICT', 'ICT', 'Mr. Rahman')",
            "INSERT INTO Subjects VALUES ('BAN', 'Bangla', 'Mrs. Sultana')",
            "INSERT INTO Subjects VALUES ('ENG', 'English', 'Mr. Hasan')",
            "INSERT INTO Subjects VALUES ('MAT', 'Mathematics', 'Mrs. Akter')",
            """CREATE TABLE Marks (
                StudentID INTEGER NOT NULL,
                Code TEXT NOT NULL,
                Mark INTEGER CHECK (Mark BETWEEN 0 AND 100),
                PRIMARY KEY (StudentID, Code),
                FOREIGN KEY (StudentID) REFERENCES Students(ID) ON DELETE CASCADE,
                FOREIGN KEY (Code) REFERENCES Subjects(Code)
            )""",
            "INSERT INTO Marks VALUES (1, 'ICT', 92), (1, 'BAN', 85), (1, 'ENG', 78), (1, 'MAT', 88)",
            "INSERT INTO Marks VALUES (2, 'ICT', 74), (2, 'BAN', 81), (2, 'ENG', 69), (2, 'MAT', 72)",
            "INSERT INTO Marks VALUES (3, 'ICT', 98), (3, 'BAN', 90), (3, 'ENG', 95), (3, 'MAT', 97)",
            "INSERT INTO Marks VALUES (4, 'ICT', 88), (4, 'BAN', 84), (4, 'ENG', 91), (4, 'MAT', 86)",
            "INSERT INTO Marks VALUES (5, 'ICT', 65), (5, 'BAN', 70), (5, 'ENG', 60), (5, 'MAT', 68)",
        )
        db.beginTransaction()
        try {
            statements.forEach { db.execSQL(it) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun practiceDatabase(exerciseId: String, reset: Boolean = false): SQLiteDatabase {
        val dir = File(practiceDir, sanitizeFileName(exerciseId)).apply { mkdirs() }
        val file = File(dir, "practice.db")
        if (reset && file.exists()) file.delete()
        return engine.open(file)
    }

    fun deletePracticeDatabase(exerciseId: String) {
        File(practiceDir, sanitizeFileName(exerciseId)).deleteRecursively()
    }

    private fun seedSampleData(project: Project) {
        withDb(project) { db ->
            val sql = """
                CREATE TABLE Students (
                    ID INTEGER PRIMARY KEY,
                    Name TEXT NOT NULL,
                    "Group" TEXT,
                    GPA REAL
                );
                INSERT INTO Students (ID, Name, "Group", GPA) VALUES (1, 'Rahim', 'Science', 4.80);
                INSERT INTO Students (ID, Name, "Group", GPA) VALUES (2, 'Karim', 'Arts', 4.50);
                INSERT INTO Students (ID, Name, "Group", GPA) VALUES (3, 'Sumaiya', 'Commerce', 5.00);
                INSERT INTO Students (ID, Name, "Group", GPA) VALUES (4, 'Nusrat', 'Science', 4.65);
                INSERT INTO Students (ID, Name, "Group", GPA) VALUES (5, 'Tanvir', 'Arts', 3.90);
                CREATE TABLE Subjects (
                    Code TEXT PRIMARY KEY,
                    Title TEXT NOT NULL,
                    Teacher TEXT
                );
                INSERT INTO Subjects VALUES ('ICT', 'ICT', 'Mr. Rahman');
                INSERT INTO Subjects VALUES ('BAN', 'Bangla', 'Mrs. Sultana');
                INSERT INTO Subjects VALUES ('ENG', 'English', 'Mr. Hasan');
                INSERT INTO Subjects VALUES ('MAT', 'Mathematics', 'Mrs. Akter');
                CREATE TABLE Marks (
                    StudentID INTEGER NOT NULL,
                    Code TEXT NOT NULL,
                    Mark INTEGER CHECK (Mark BETWEEN 0 AND 100),
                    PRIMARY KEY (StudentID, Code),
                    FOREIGN KEY (StudentID) REFERENCES Students(ID) ON DELETE CASCADE,
                    FOREIGN KEY (Code) REFERENCES Subjects(Code)
                );
                INSERT INTO Marks VALUES (1, 'ICT', 92), (1, 'BAN', 85), (1, 'ENG', 78), (1, 'MAT', 88);
                INSERT INTO Marks VALUES (2, 'ICT', 74), (2, 'BAN', 81), (2, 'ENG', 69), (2, 'MAT', 72);
                INSERT INTO Marks VALUES (3, 'ICT', 98), (3, 'BAN', 90), (3, 'ENG', 95), (3, 'MAT', 97);
                INSERT INTO Marks VALUES (4, 'ICT', 88), (4, 'BAN', 84), (4, 'ENG', 91), (4, 'MAT', 86);
                INSERT INTO Marks VALUES (5, 'ICT', 65), (5, 'BAN', 70), (5, 'ENG', 60), (5, 'MAT', 68);
            """.trimIndent()
            engine.executeScript(db, sql)
        }
    }

    // ------------------------------------------------------------ JSON helpers

    private fun saveProjects(list: List<Project>) {
        val array = JSONArray()
        list.forEach { p ->
            array.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("dbFileName", p.dbFileName)
                put("createdAt", p.createdAt)
                put("lastModifiedAt", p.lastModifiedAt)
            })
        }
        prefs.edit().putString(KEY_PROJECTS, array.toString()).apply()
    }

    private fun projectFromJson(obj: JSONObject): Project = Project(
        id = obj.getString("id"),
        name = obj.getString("name"),
        dbFileName = obj.getString("dbFileName"),
        createdAt = obj.optLong("createdAt", 0),
        lastModifiedAt = obj.optLong("lastModifiedAt", 0),
    )

    private fun saveSavedQueries(list: List<SavedQuery>) {
        val array = JSONArray()
        list.forEach { q ->
            array.put(JSONObject().apply {
                put("id", q.id)
                put("name", q.name)
                put("sql", q.sql)
                put("projectId", q.projectId)
                put("createdAt", q.createdAt)
                put("favorite", q.favorite)
            })
        }
        prefs.edit().putString(KEY_SAVED, array.toString()).apply()
    }

    private fun saveRecentQueries(list: List<RecentQuery>) {
        val array = JSONArray()
        list.forEach { q ->
            array.put(JSONObject().apply {
                put("sql", q.sql)
                put("projectId", q.projectId)
                put("executedAt", q.executedAt)
                put("durationMs", q.durationMs)
                put("success", q.success)
            })
        }
        prefs.edit().putString(KEY_RECENT, array.toString()).apply()
    }

    private fun <T> parseArray(key: String, mapper: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                runCatching { mapper(array.getJSONObject(i)) }.getOrNull()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val KEY_PROJECTS = "projects"
        private const val KEY_SAVED = "saved_queries"
        private const val KEY_RECENT = "recent_queries"
        private const val KEY_COMPLETED_LESSONS = "completed_lessons"
        private const val KEY_PRACTICE = "practice_progress"

        fun sanitizeFileName(name: String): String =
            name.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().take(48)
    }
}
