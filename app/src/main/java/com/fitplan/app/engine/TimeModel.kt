package com.fitplan.app.engine

import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Exercise
import com.fitplan.app.model.ProgramDay

/** Simple, conservative workout-duration model shared by the generator and the tests. */
object TimeModel {
    /** Moving to a station, setting up weights, first-set preparation. */
    const val SETUP_SEC = 60

    /** Allowance for ramp-up (warm-up) sets of the first compound exercise. */
    const val RAMP_UP_SEC = 150

    fun workSec(ex: Exercise): Int {
        val base = if (ex.isCompound) 45 else 40
        return if (ex.unilateral) (base * 1.8).toInt() else base
    }

    /** Extra time when [n] sets are added to an exercise that currently has [current] sets. */
    fun deltaSec(ex: Exercise, current: Int, n: Int, restSec: Int): Int =
        if (current == 0) SETUP_SEC + n * workSec(ex) + (n - 1) * restSec
        else n * (workSec(ex) + restSec)

    fun exerciseSec(ex: Exercise, sets: Int, restSec: Int): Int = deltaSec(ex, 0, sets, restSec)

    fun warmupSec(rules: Rules): Int = rules.warmupMinutes * 60 + RAMP_UP_SEC

    fun daySec(day: ProgramDay, rules: Rules, lookup: (String) -> Exercise? = { ExerciseLibrary[it] }): Int =
        warmupSec(rules) + day.exercises.sumOf { pe ->
            val ex = lookup(pe.exerciseId) ?: return@sumOf 0
            exerciseSec(ex, pe.sets, pe.restSec)
        }
}
