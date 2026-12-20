package com.fitplan.app.library

import com.fitplan.app.model.Exercise
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Pattern

/** The built-in exercise library plus any exercises delivered by the remote config. */
object ExerciseLibrary {
    val builtIn: List<Exercise> = legExercises + pushExercises + pullExercises + armCoreExercises

    @Volatile
    private var extra: List<Exercise> = emptyList()

    val all: List<Exercise> get() = if (extra.isEmpty()) builtIn else builtIn + extra
    private var index: Map<String, Exercise> = builtIn.associateBy { it.id }

    /** Adds exercises from remote config (ids that already exist are ignored). */
    fun setRemoteExercises(list: List<Exercise>) {
        val known = builtIn.map { it.id }.toSet()
        extra = list.filter { it.id !in known }
        index = all.associateBy { it.id }
    }

    operator fun get(id: String): Exercise? = index[id]

    fun byPattern(p: Pattern): List<Exercise> = all.filter { it.pattern == p }

    fun forGroup(g: MuscleGroup): List<Exercise> = all.filter { e -> e.primary.any { it.group == g } }
}
