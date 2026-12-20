package com.fitplan.app

import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {
    private val all = ExerciseLibrary.builtIn

    @Test
    fun atLeast150Exercises() {
        println("Library size: ${all.size}")
        assertTrue("library has ${all.size} exercises", all.size >= 150)
    }

    @Test
    fun idsAreUnique() {
        val dup = all.groupBy { it.id }.filter { it.value.size > 1 }.keys
        assertEquals(emptySet<String>(), dup)
    }

    @Test
    fun everyExerciseHasHebrewTextAndMuscles() {
        for (e in all) {
            assertTrue(e.id, e.he.isNotBlank() && e.en.isNotBlank())
            assertTrue(e.id, e.setup.isNotBlank() && e.movement.isNotBlank())
            assertTrue(e.id, e.mistakes.isNotBlank() && e.breathing.isNotBlank() && e.safety.isNotBlank())
            assertTrue(e.id, e.primary.isNotEmpty())
            assertTrue(e.id, e.req.isNotEmpty())
        }
    }

    @Test
    fun everyPatternHasABodyweightOption() {
        val bwPatterns = all.filter { it.availableWith(emptySet()) }.map { it.pattern }.toSet()
        val missing = Pattern.entries.toSet() - bwPatterns -
            // Rows need at least a door frame / table; dips need a chair; push-ups cover incline pushing.
            setOf(Pattern.HORIZONTAL_PULL, Pattern.INCLINE_PUSH, Pattern.DIP, Pattern.SHRUG, Pattern.PULLOVER)
        assertEquals(emptySet<Pattern>(), missing)
    }

    @Test
    fun everyMajorGroupIsCovered() {
        for (g in MuscleGroup.entries) assertTrue(g.name, ExerciseLibrary.forGroup(g).size >= 5)
    }
}
