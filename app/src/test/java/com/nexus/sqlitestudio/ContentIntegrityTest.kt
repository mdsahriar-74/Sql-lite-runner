package com.nexus.sqlitestudio

import com.nexus.sqlitestudio.learning.LearningContent
import com.nexus.sqlitestudio.practice.PracticeContent
import com.nexus.sqlitestudio.practice.PracticeLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentIntegrityTest {

    @Test
    fun lessonIdsAreUnique() {
        val ids = LearningContent.lessons.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun everyLessonHasBilingualContent() {
        LearningContent.lessons.forEach { lesson ->
            assertTrue("${lesson.id} titleEn", lesson.titleEn.isNotBlank())
            assertTrue("${lesson.id} titleBn", lesson.titleBn.isNotBlank())
            assertTrue("${lesson.id} introEn", lesson.introEn.isNotBlank())
            assertTrue("${lesson.id} introBn", lesson.introBn.isNotBlank())
            assertTrue("${lesson.id} chapterBn", lesson.chapterBn.isNotBlank())
            assertTrue("${lesson.id} syntax", lesson.syntax.isNotBlank())
            assertTrue("${lesson.id} exampleSql", lesson.exampleSql.isNotBlank())
            assertTrue("${lesson.id} taskEn", lesson.taskEn.isNotBlank())
            assertTrue("${lesson.id} taskBn", lesson.taskBn.isNotBlank())
            assertTrue("${lesson.id} solutionSql", lesson.solutionSql.isNotBlank())
            assertTrue("${lesson.id} mistakesEn", lesson.mistakesEn.isNotEmpty())
            assertTrue("${lesson.id} mistakesBn", lesson.mistakesBn.isNotEmpty())
            assertEquals(
                "${lesson.id} mistake lists must match in length",
                lesson.mistakesEn.size,
                lesson.mistakesBn.size,
            )
        }
    }

    @Test
    fun learningContentHasMultipleChapters() {
        assertTrue(LearningContent.chapters.size >= 5)
        assertTrue(LearningContent.lessons.size >= 18)
    }

    @Test
    fun banglaTextIsActuallyBangla() {
        val bangla = Regex("[\\u0980-\\u09FF]")
        LearningContent.lessons.forEach { lesson ->
            assertTrue(
                "${lesson.id} titleBn should contain Bengali characters",
                bangla.containsMatchIn(lesson.titleBn),
            )
        }
    }

    @Test
    fun practiceIdsAreUnique() {
        val ids = PracticeContent.exercises.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun everyExerciseIsComplete() {
        PracticeContent.exercises.forEach { exercise ->
            assertTrue("${exercise.id} titleEn", exercise.titleEn.isNotBlank())
            assertTrue("${exercise.id} titleBn", exercise.titleBn.isNotBlank())
            assertTrue("${exercise.id} promptEn", exercise.promptEn.isNotBlank())
            assertTrue("${exercise.id} promptBn", exercise.promptBn.isNotBlank())
            assertTrue(
                "${exercise.id} setupSql (only ex_create_table starts without seed data)",
                exercise.setupSql.isNotBlank() || exercise.id == "ex_create_table",
            )
            assertTrue("${exercise.id} starterSql", exercise.starterSql.isNotBlank())
            assertTrue("${exercise.id} hintsEn", exercise.hintsEn.isNotEmpty())
            assertTrue("${exercise.id} hintsBn", exercise.hintsBn.isNotEmpty())
            assertTrue("${exercise.id} solutionSql", exercise.solutionSql.isNotBlank())
            assertTrue("${exercise.id} solutionNoteEn", exercise.solutionNoteEn.isNotBlank())
            assertTrue("${exercise.id} solutionNoteBn", exercise.solutionNoteBn.isNotBlank())
        }
    }

    @Test
    fun everyLevelHasExercises() {
        PracticeLevel.entries.forEach { level ->
            assertTrue(
                "level $level needs at least one exercise",
                PracticeContent.exercisesFor(level).isNotEmpty(),
            )
        }
    }

    @Test
    fun contentContainsNoPlaceholders() {
        val placeholders = listOf("TODO", "FIXME", "Lorem ipsum", "XXX")
        LearningContent.lessons.forEach { lesson ->
            val text = listOf(lesson.introEn, lesson.introBn, lesson.taskEn, lesson.taskBn).joinToString(" ")
            placeholders.forEach { marker ->
                assertTrue("${lesson.id} contains $marker", !text.contains(marker, ignoreCase = true))
            }
        }
        PracticeContent.exercises.forEach { exercise ->
            val text = listOf(exercise.promptEn, exercise.promptBn).joinToString(" ")
            placeholders.forEach { marker ->
                assertTrue("${exercise.id} contains $marker", !text.contains(marker, ignoreCase = true))
            }
        }
    }
}
