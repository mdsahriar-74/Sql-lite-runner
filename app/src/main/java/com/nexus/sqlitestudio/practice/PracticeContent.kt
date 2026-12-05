package com.nexus.sqlitestudio.practice

enum class PracticeLevel(val label: String, val labelBn: String) {
    BEGINNER("Beginner", "শুরুর স্তর"),
    INTERMEDIATE("Intermediate", "মধ্যম স্তর"),
    ADVANCED("Advanced", "উচ্চ স্তর"),
}

data class RequiredColumn(
    val name: String,
    val typeContains: String? = null,
    val primaryKey: Boolean? = null,
    val notNull: Boolean? = null,
)

data class RequiredTable(
    val name: String,
    val columns: List<RequiredColumn>,
)

sealed interface Validation {
    /** Verifies the real schema after the student's script has run. */
    data class Schema(val tables: List<RequiredTable>) : Validation

    /** Compares the student's last SELECT result with expected rows. */
    data class ResultMatch(
        val expectedColumns: List<String>,
        val expectedRows: List<List<String?>>,
        val ordered: Boolean = false,
    ) : Validation

    /** Runs a hidden verification query against the student's database. */
    data class CheckQuery(
        val sql: String,
        val expectedRows: List<List<String?>>,
    ) : Validation
}

data class PracticeExercise(
    val id: String,
    val level: PracticeLevel,
    val titleEn: String,
    val titleBn: String,
    val promptEn: String,
    val promptBn: String,
    /** Seed script; empty when an exercise intentionally starts with a blank database. */
    val setupSql: String,
    val starterSql: String,
    val validation: Validation,
    val hintsEn: List<String>,
    val hintsBn: List<String>,
    val solutionSql: String,
    val solutionNoteEn: String,
    val solutionNoteBn: String,
)

/**
 * Practice lab content. Every exercise is checked against a real, freshly created
 * SQLite database — never by matching strings in the submitted SQL.
 */
object PracticeContent {

    private const val STUDENTS_SETUP = """
        CREATE TABLE Students (
            ID INTEGER PRIMARY KEY,
            Name TEXT NOT NULL,
            "Group" TEXT,
            GPA REAL
        );
        INSERT INTO Students VALUES (1, 'Rahim', 'Science', 4.80);
        INSERT INTO Students VALUES (2, 'Karim', 'Arts', 4.50);
        INSERT INTO Students VALUES (3, 'Sumaiya', 'Commerce', 5.00);
        INSERT INTO Students VALUES (4, 'Nusrat', 'Science', 4.65);
        INSERT INTO Students VALUES (5, 'Tanvir', 'Arts', 3.90);
    """

    private const val MARKS_SETUP = STUDENTS_SETUP + """
        CREATE TABLE Subjects (
            Code TEXT PRIMARY KEY,
            Title TEXT NOT NULL
        );
        INSERT INTO Subjects VALUES ('ICT', 'ICT');
        INSERT INTO Subjects VALUES ('BAN', 'Bangla');
        INSERT INTO Subjects VALUES ('ENG', 'English');
        INSERT INTO Subjects VALUES ('MAT', 'Mathematics');
        CREATE TABLE Marks (
            StudentID INTEGER NOT NULL,
            Code TEXT NOT NULL,
            Mark INTEGER,
            PRIMARY KEY (StudentID, Code),
            FOREIGN KEY (StudentID) REFERENCES Students(ID)
        );
        INSERT INTO Marks VALUES (1, 'ICT', 92), (1, 'BAN', 85), (1, 'ENG', 78), (1, 'MAT', 88);
        INSERT INTO Marks VALUES (2, 'ICT', 74), (2, 'BAN', 81), (2, 'ENG', 69), (2, 'MAT', 72);
        INSERT INTO Marks VALUES (3, 'ICT', 98), (3, 'BAN', 90), (3, 'ENG', 95), (3, 'MAT', 97);
        INSERT INTO Marks VALUES (4, 'ICT', 88), (4, 'BAN', 84), (4, 'ENG', 91), (4, 'MAT', 86);
        INSERT INTO Marks VALUES (5, 'ICT', 65), (5, 'BAN', 70), (5, 'ENG', 60), (5, 'MAT', 68);
    """

    val exercises: List<PracticeExercise> = listOf(
        PracticeExercise(
            id = "ex_create_table",
            level = PracticeLevel.BEGINNER,
            titleEn = "Create a Students table",
            titleBn = "Students টেবিল তৈরি",
            promptEn = "Create a table named Students with ID (INTEGER, primary key), Name (TEXT, not null) and GPA (REAL).",
            promptBn = "ID (INTEGER, প্রাইমারি কী), Name (TEXT, not null) ও GPA (REAL) কলাম নিয়ে Students নামের টেবিল তৈরি করুন।",
            setupSql = "",
            starterSql = "CREATE TABLE Students (\n    \n);",
            validation = Validation.Schema(
                listOf(
                    RequiredTable(
                        "Students",
                        listOf(
                            RequiredColumn("ID", "INT", primaryKey = true),
                            RequiredColumn("Name", "TEXT", notNull = true),
                            RequiredColumn("GPA", "REAL"),
                        ),
                    ),
                ),
            ),
            hintsEn = listOf(
                "The column list goes inside parentheses and each definition is separated by a comma.",
                "Use INTEGER PRIMARY KEY for ID and TEXT NOT NULL for Name.",
            ),
            hintsBn = listOf(
                "কলাম তালিকা বন্ধনীর ভেতরে থাকে এবং প্রতিটি সংজ্ঞা কমা দিয়ে আলাদা করা হয়।",
                "ID-এর জন্য INTEGER PRIMARY KEY এবং Name-এর জন্য TEXT NOT NULL ব্যবহার করুন।",
            ),
            solutionSql = "CREATE TABLE Students (\n    ID INTEGER PRIMARY KEY,\n    Name TEXT NOT NULL,\n    GPA REAL\n);",
            solutionNoteEn = "The validator reads PRAGMA table_info and checks the real columns, types and primary key.",
            solutionNoteBn = "ভ্যালিডেটর PRAGMA table_info পড়ে আসল কলাম, টাইপ ও প্রাইমারি কী যাচাই করে।",
        ),
        PracticeExercise(
            id = "ex_insert",
            level = PracticeLevel.BEGINNER,
            titleEn = "Insert three rows",
            titleBn = "তিনটি সারি যোগ করুন",
            promptEn = "Insert exactly three students into the existing Students table: (1, 'Rahim', 4.80), (2, 'Karim', 4.50) and (3, 'Sumaiya', 5.00).",
            promptBn = "বিদ্যমান Students টেবিলে ঠিক তিনজন শিক্ষার্থী যোগ করুন: (1, 'Rahim', 4.80), (2, 'Karim', 4.50) এবং (3, 'Sumaiya', 5.00)।",
            setupSql = """
                CREATE TABLE Students (
                    ID INTEGER PRIMARY KEY,
                    Name TEXT NOT NULL,
                    "Group" TEXT,
                    GPA REAL
                );
            """,
            starterSql = "INSERT INTO Students (ID, Name, \"Group\", GPA)\nVALUES ",
            validation = Validation.CheckQuery(
                sql = "SELECT COUNT(*), MIN(Name), MAX(GPA) FROM Students",
                expectedRows = listOf(listOf("3", "Karim", "5")),
            ),
            hintsEn = listOf(
                "One INSERT can add several rows when each row is wrapped in parentheses.",
                "The Group column is optional in this exercise; give it a value or use NULL.",
            ),
            hintsBn = listOf(
                "প্রতিটি সারি বন্ধনীতে রাখলে একটি INSERT দিয়েই কয়েকটি সারি যোগ করা যায়।",
                "এই অনুশীলনে Group কলাম ঐচ্ছিক; মান দিন বা NULL ব্যবহার করুন।",
            ),
            solutionSql = "INSERT INTO Students (ID, Name, \"Group\", GPA) VALUES\n(1, 'Rahim', 'Science', 4.80),\n(2, 'Karim', 'Arts', 4.50),\n(3, 'Sumaiya', 'Commerce', 5.00);",
            solutionNoteEn = "The check query counts rows and inspects names and GPA, so the data itself is verified.",
            solutionNoteBn = "চেক কোয়েরি সারি গণনা করে নাম ও GPA যাচাই করে, তাই আসল ডেটাই পরীক্ষা হয়।",
        ),
        PracticeExercise(
            id = "ex_select_all",
            level = PracticeLevel.BEGINNER,
            titleEn = "Select all students",
            titleBn = "সব শিক্ষার্থী নির্বাচন",
            promptEn = "Select the Name and GPA of every student, ordered by ID ascending.",
            promptBn = "প্রতিটি শিক্ষার্থীর Name ও GPA নির্বাচন করুন, ID ঊর্ধ্বক্রমে সাজিয়ে।",
            setupSql = STUDENTS_SETUP,
            starterSql = "SELECT \nFROM Students\nORDER BY ;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Name", "GPA"),
                expectedRows = listOf(
                    listOf("Rahim", "4.8"),
                    listOf("Karim", "4.5"),
                    listOf("Sumaiya", "5"),
                    listOf("Nusrat", "4.65"),
                    listOf("Tanvir", "3.9"),
                ),
                ordered = true,
            ),
            hintsEn = listOf("List the columns after SELECT and sort with ORDER BY ID."),
            hintsBn = listOf("SELECT-এর পরে কলাম লিখুন এবং ORDER BY ID দিয়ে সাজান।"),
            solutionSql = "SELECT Name, GPA FROM Students ORDER BY ID ASC;",
            solutionNoteEn = "ORDER BY ID keeps the original insertion order.",
            solutionNoteBn = "ORDER BY ID মূল যোগ করার ক্রম বজায় রাখে।",
        ),
        PracticeExercise(
            id = "ex_where",
            level = PracticeLevel.BEGINNER,
            titleEn = "Filter with WHERE",
            titleBn = "WHERE দিয়ে ফিল্টার",
            promptEn = "Return the Name and GPA of students whose GPA is 4.5 or higher, highest first.",
            promptBn = "যাদের GPA 4.5 বা বেশি তাদের Name ও GPA ফেরত দিন, সর্বোচ্চ আগে।",
            setupSql = STUDENTS_SETUP,
            starterSql = "SELECT Name, GPA\nFROM Students\nWHERE \nORDER BY ;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Name", "GPA"),
                expectedRows = listOf(
                    listOf("Sumaiya", "5"),
                    listOf("Rahim", "4.8"),
                    listOf("Nusrat", "4.65"),
                    listOf("Karim", "4.5"),
                ),
                ordered = true,
            ),
            hintsEn = listOf(
                "'4.5 or higher' means >= 4.5.",
                "ORDER BY GPA DESC puts the highest first.",
            ),
            hintsBn = listOf(
                "'4.5 বা বেশি' মানে >= 4.5।",
                "ORDER BY GPA DESC সর্বোচ্চকে আগে আনে।",
            ),
            solutionSql = "SELECT Name, GPA FROM Students WHERE GPA >= 4.5 ORDER BY GPA DESC;",
            solutionNoteEn = "The result is compared as a set of rows in the requested order.",
            solutionNoteBn = "ফলাফল অনুরোধকৃত ক্রমে সারির সেট হিসেবে তুলনা করা হয়।",
        ),
        PracticeExercise(
            id = "ex_update",
            level = PracticeLevel.INTERMEDIATE,
            titleEn = "Update one student",
            titleBn = "একজন শিক্ষার্থী আপডেট",
            promptEn = "Change Karim's GPA to 4.75. Do not change any other row.",
            promptBn = "Karim-এর GPA 4.75 করুন। অন্য কোনো সারি বদলাবেন না।",
            setupSql = STUDENTS_SETUP,
            starterSql = "UPDATE Students\nSET \nWHERE ;",
            validation = Validation.CheckQuery(
                sql = "SELECT GPA FROM Students WHERE ID = 2",
                expectedRows = listOf(listOf("4.75")),
            ),
            hintsEn = listOf(
                "Use a WHERE clause that matches only Karim.",
                "The primary key ID is the safest way to target one row.",
            ),
            hintsBn = listOf(
                "শুধু Karim-কে মেলে এমন WHERE ধারা ব্যবহার করুন।",
                "প্রাইমারি কী ID একটি সারি লক্ষ্য করার সবচেয়ে নিরাপদ উপায়।",
            ),
            solutionSql = "UPDATE Students SET GPA = 4.75 WHERE ID = 2;",
            solutionNoteEn = "The hidden check reads Karim's GPA directly from the table.",
            solutionNoteBn = "লুকানো চেক সরাসরি টেবিল থেকে Karim-এর GPA পড়ে।",
        ),
        PracticeExercise(
            id = "ex_delete",
            level = PracticeLevel.INTERMEDIATE,
            titleEn = "Delete one student",
            titleBn = "একজন শিক্ষার্থী মুছুন",
            promptEn = "Delete only the student with ID 5. Keep the table and all other rows.",
            promptBn = "শুধু ID 5 শিক্ষার্থী মুছুন। টেবিল ও অন্য সব সারি রাখুন।",
            setupSql = STUDENTS_SETUP,
            starterSql = "DELETE FROM Students\nWHERE ;",
            validation = Validation.CheckQuery(
                sql = "SELECT COUNT(*), SUM(CASE WHEN ID = 5 THEN 1 ELSE 0 END) FROM Students",
                expectedRows = listOf(listOf("4", "0")),
            ),
            hintsEn = listOf(
                "A DELETE without WHERE removes every row — always target an ID.",
                "The remaining row count should be 4.",
            ),
            hintsBn = listOf(
                "WHERE ছাড়া DELETE সব সারি মুছে ফেলে — সবসময় ID লক্ষ্য করুন।",
                "অবশিষ্ট সারির সংখ্যা ৪ হওয়া উচিত।",
            ),
            solutionSql = "DELETE FROM Students WHERE ID = 5;",
            solutionNoteEn = "The check verifies both the count and that ID 5 is gone.",
            solutionNoteBn = "চেক সারি সংখ্যা এবং ID 5 অনুপস্থিত—দুটোই যাচাই করে।",
        ),
        PracticeExercise(
            id = "ex_aggregate",
            level = PracticeLevel.INTERMEDIATE,
            titleEn = "Aggregate statistics",
            titleBn = "অ্যাগ্রিগেট পরিসংখ্যান",
            promptEn = "Return one row with the total number of students (alias Total), the average GPA rounded to 2 decimals (alias AvgGPA) and the highest GPA (alias Best).",
            promptBn = "এক সারিতে মোট শিক্ষার্থী (alias Total), ২ দশমিক স্থানে গড় GPA (alias AvgGPA) এবং সর্বোচ্চ GPA (alias Best) ফেরত দিন।",
            setupSql = STUDENTS_SETUP,
            starterSql = "SELECT COUNT(*) AS Total,\n       \nFROM Students;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Total", "AvgGPA", "Best"),
                expectedRows = listOf(listOf("5", "4.57", "5")),
            ),
            hintsEn = listOf(
                "Use AVG(GPA) inside ROUND(value, 2).",
                "MAX(GPA) returns the highest GPA.",
            ),
            hintsBn = listOf(
                "ROUND(value, 2)-এর ভেতরে AVG(GPA) ব্যবহার করুন।",
                "MAX(GPA) সর্বোচ্চ GPA দেয়।",
            ),
            solutionSql = "SELECT COUNT(*) AS Total,\n       ROUND(AVG(GPA), 2) AS AvgGPA,\n       MAX(GPA) AS Best\nFROM Students;",
            solutionNoteEn = "Numeric comparison treats 4.57 and 4.570 as equal.",
            solutionNoteBn = "সংখ্যাগত তুলনা 4.57 ও 4.570-কে সমান ধরে।",
        ),
        PracticeExercise(
            id = "ex_group",
            level = PracticeLevel.INTERMEDIATE,
            titleEn = "Group by study group",
            titleBn = "গ্রুপ অনুসারে গণনা",
            promptEn = "Show each Group and the number of students in it (alias Total), ordered by Total descending then Group ascending.",
            promptBn = "প্রতিটি Group এবং তাতে শিক্ষার্থী সংখ্যা (alias Total) দেখান, Total নিম্নক্রমে তারপর Group ঊর্ধ্বক্রমে সাজিয়ে।",
            setupSql = STUDENTS_SETUP,
            starterSql = "SELECT \"Group\", COUNT(*) AS Total\nFROM Students\nGROUP BY \nORDER BY ;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Group", "Total"),
                expectedRows = listOf(
                    listOf("Science", "2"),
                    listOf("Arts", "2"),
                    listOf("Commerce", "1"),
                ),
                ordered = true,
            ),
            hintsEn = listOf(
                "GROUP BY \"Group\" creates one result row per group.",
                "ORDER BY Total DESC, \"Group\" ASC applies both sort keys.",
            ),
            hintsBn = listOf(
                "GROUP BY \"Group\" প্রতি গ্রুপে একটি ফলাফল সারি তৈরি করে।",
                "ORDER BY Total DESC, \"Group\" ASC দুই সাজানোর কী প্রয়োগ করে।",
            ),
            solutionSql = "SELECT \"Group\", COUNT(*) AS Total\nFROM Students\nGROUP BY \"Group\"\nORDER BY Total DESC, \"Group\" ASC;",
            solutionNoteEn = "Group is a keyword-like name, so it must be quoted.",
            solutionNoteBn = "Group সংরক্ষিত শব্দের মতো, তাই কোট করতে হবে।",
        ),
        PracticeExercise(
            id = "ex_like",
            level = PracticeLevel.INTERMEDIATE,
            titleEn = "Pattern matching with LIKE",
            titleBn = "LIKE দিয়ে প্যাটার্ন",
            promptEn = "Return the Name and Group of students whose name starts with 'R' or 'N', ordered by Name.",
            promptBn = "যাদের নাম 'R' বা 'N' দিয়ে শুরু তাদের Name ও Group ফেরত দিন, Name অনুসারে সাজিয়ে।",
            setupSql = STUDENTS_SETUP,
            starterSql = "SELECT Name, \"Group\"\nFROM Students\nWHERE \nORDER BY Name;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Name", "Group"),
                expectedRows = listOf(
                    listOf("Nusrat", "Science"),
                    listOf("Rahim", "Science"),
                ),
                ordered = true,
            ),
            hintsEn = listOf(
                "LIKE 'R%' matches any name starting with R.",
                "Combine the two patterns with OR, or use two LIKE conditions.",
            ),
            hintsBn = listOf(
                "LIKE 'R%' R দিয়ে শুরু হওয়া যেকোনো নাম মেলায়।",
                "দুটি প্যাটার্ন OR দিয়ে মিলান, অথবা দুটি LIKE শর্ত ব্যবহার করুন।",
            ),
            solutionSql = "SELECT Name, \"Group\"\nFROM Students\nWHERE Name LIKE 'R%' OR Name LIKE 'N%'\nORDER BY Name;",
            solutionNoteEn = "% matches zero or more characters after the prefix.",
            solutionNoteBn = "% প্রিফিক্সের পরে শূন্য বা তার বেশি অক্ষর মেলায়।",
        ),
        PracticeExercise(
            id = "ex_join",
            level = PracticeLevel.ADVANCED,
            titleEn = "Join students and marks",
            titleBn = "শিক্ষার্থী ও নম্বর জোড়া",
            promptEn = "Show each student's Name and their ICT mark (alias Mark). Order by Mark descending.",
            promptBn = "প্রতিটি শিক্ষার্থীর Name ও ICT নম্বর (alias Mark) দেখান। Mark নিম্নক্রমে সাজান।",
            setupSql = MARKS_SETUP,
            starterSql = "SELECT s.Name, \nFROM Students s\nJOIN Marks m ON \nWHERE \nORDER BY ;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Name", "Mark"),
                expectedRows = listOf(
                    listOf("Sumaiya", "98"),
                    listOf("Rahim", "92"),
                    listOf("Nusrat", "88"),
                    listOf("Karim", "74"),
                    listOf("Tanvir", "65"),
                ),
                ordered = true,
            ),
            hintsEn = listOf(
                "Join condition: m.StudentID = s.ID.",
                "Filter with m.Code = 'ICT' before sorting.",
            ),
            hintsBn = listOf(
                "জয়েন শর্ত: m.StudentID = s.ID।",
                "সাজানোর আগে m.Code = 'ICT' দিয়ে ফিল্টার করুন।",
            ),
            solutionSql = "SELECT s.Name, m.Mark\nFROM Students s\nJOIN Marks m ON m.StudentID = s.ID\nWHERE m.Code = 'ICT'\nORDER BY m.Mark DESC;",
            solutionNoteEn = "The join links the foreign key to the primary key, and WHERE keeps one subject.",
            solutionNoteBn = "জয়েন ফরেন কীকে প্রাইমারি কী-এর সাথে যুক্ত করে, WHERE একটি বিষয় রাখে।",
        ),
        PracticeExercise(
            id = "ex_having",
            level = PracticeLevel.ADVANCED,
            titleEn = "HAVING with aggregates",
            titleBn = "অ্যাগ্রিগেটসহ HAVING",
            promptEn = "Show the Name and average mark (alias AvgMark, rounded to 2 decimals) of students whose average is above 80. Order by AvgMark descending.",
            promptBn = "যাদের গড় ৮০-এর বেশি তাদের Name ও গড় নম্বর (alias AvgMark, ২ দশমিক) দেখান। AvgMark নিম্নক্রমে সাজান।",
            setupSql = MARKS_SETUP,
            starterSql = "SELECT s.Name, ROUND(AVG(m.Mark), 2) AS AvgMark\nFROM Students s\nJOIN Marks m ON m.StudentID = s.ID\nGROUP BY \nHAVING \nORDER BY ;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Name", "AvgMark"),
                expectedRows = listOf(
                    listOf("Sumaiya", "95"),
                    listOf("Nusrat", "87.25"),
                    listOf("Rahim", "85.75"),
                ),
                ordered = true,
            ),
            hintsEn = listOf(
                "Group by the student's ID and name.",
                "HAVING AVG(m.Mark) > 80 filters groups, not rows.",
            ),
            hintsBn = listOf(
                "শিক্ষার্থীর ID ও নাম দিয়ে গ্রুপ করুন।",
                "HAVING AVG(m.Mark) > 80 সারি নয়, গ্রুপ ফিল্টার করে।",
            ),
            solutionSql = "SELECT s.Name, ROUND(AVG(m.Mark), 2) AS AvgMark\nFROM Students s\nJOIN Marks m ON m.StudentID = s.ID\nGROUP BY s.ID, s.Name\nHAVING AVG(m.Mark) > 80\nORDER BY AvgMark DESC;",
            solutionNoteEn = "GROUP BY forms one group per student, then HAVING removes low averages.",
            solutionNoteBn = "GROUP BY প্রতি শিক্ষার্থীতে একটি গ্রুপ তৈরি করে, তারপর HAVING কম গড় সরায়।",
        ),
        PracticeExercise(
            id = "ex_subquery",
            level = PracticeLevel.ADVANCED,
            titleEn = "Subquery above average",
            titleBn = "গড়ের উপরে সাবকোয়েরি",
            promptEn = "Return the Name and GPA of students whose GPA is strictly greater than the average GPA of all students. Order by GPA descending.",
            promptBn = "যাদের GPA সব শিক্ষার্থীর গড় GPA-এর চেয়ে strictly বেশি তাদের Name ও GPA ফেরত দিন। GPA নিম্নক্রমে সাজান।",
            setupSql = STUDENTS_SETUP,
            starterSql = "SELECT Name, GPA\nFROM Students\nWHERE GPA > (\n    \n)\nORDER BY GPA DESC;",
            validation = Validation.ResultMatch(
                expectedColumns = listOf("Name", "GPA"),
                expectedRows = listOf(
                    listOf("Sumaiya", "5"),
                    listOf("Rahim", "4.8"),
                    listOf("Nusrat", "4.65"),
                ),
                ordered = true,
            ),
            hintsEn = listOf(
                "A subquery is a SELECT inside parentheses.",
                "The inner query is SELECT AVG(GPA) FROM Students.",
            ),
            hintsBn = listOf(
                "সাবকোয়েরি হলো বন্ধনীর ভেতরে একটি SELECT।",
                "ভেতরের কোয়েরি হলো SELECT AVG(GPA) FROM Students।",
            ),
            solutionSql = "SELECT Name, GPA\nFROM Students\nWHERE GPA > (SELECT AVG(GPA) FROM Students)\nORDER BY GPA DESC;",
            solutionNoteEn = "The subquery computes the average once and the outer query compares each row to it.",
            solutionNoteBn = "সাবকোয়েরি একবার গড় গণনা করে এবং বাইরের কোয়েরি প্রতিটি সারিকে তার সাথে তুলনা করে।",
        ),
        PracticeExercise(
            id = "ex_alter",
            level = PracticeLevel.ADVANCED,
            titleEn = "Alter a table safely",
            titleBn = "নিরাপদে টেবিল পরিবর্তন",
            promptEn = "Add a new nullable TEXT column named Email to the Students table, then verify it exists.",
            promptBn = "Students টেবিলে Email নামের nullable TEXT কলাম যোগ করুন, তারপর তা বিদ্যমান কিনা যাচাই করুন।",
            setupSql = STUDENTS_SETUP,
            starterSql = "ALTER TABLE Students\nADD COLUMN ;",
            validation = Validation.Schema(
                listOf(
                    RequiredTable(
                        "Students",
                        listOf(
                            RequiredColumn("ID", "INT", primaryKey = true),
                            RequiredColumn("Name", "TEXT", notNull = true),
                            RequiredColumn("GPA", "REAL"),
                            RequiredColumn("Email", "TEXT"),
                        ),
                    ),
                ),
            ),
            hintsEn = listOf(
                "SQLite syntax is ALTER TABLE Students ADD COLUMN Email TEXT;",
                "A nullable column needs no DEFAULT, so existing rows keep NULL.",
            ),
            hintsBn = listOf(
                "SQLite সিনট্যাক্স: ALTER TABLE Students ADD COLUMN Email TEXT;",
                "nullable কলামে DEFAULT লাগে না, তাই পুরনো সারিতে NULL থাকে।",
            ),
            solutionSql = "ALTER TABLE Students ADD COLUMN Email TEXT;",
            solutionNoteEn = "SQLite supports ADD COLUMN, but not changing a column's type in place.",
            solutionNoteBn = "SQLite ADD COLUMN সমর্থন করে, তবে জায়গায় বসে কলামের টাইপ বদলাতে পারে না।",
        ),
    )

    fun exercisesFor(level: PracticeLevel): List<PracticeExercise> =
        exercises.filter { it.level == level }

    fun exercise(id: String): PracticeExercise? = exercises.firstOrNull { it.id == id }
}
