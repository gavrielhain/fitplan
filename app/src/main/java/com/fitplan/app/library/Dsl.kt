package com.fitplan.app.library

import com.fitplan.app.model.Difficulty
import com.fitplan.app.model.Equip
import com.fitplan.app.model.Exercise
import com.fitplan.app.model.Joint
import com.fitplan.app.model.LoadType
import com.fitplan.app.model.Motion
import com.fitplan.app.model.Muscle
import com.fitplan.app.model.Pattern
import com.fitplan.app.model.PatternCues
import com.fitplan.app.model.Prop

// Compact helpers for declaring the exercise library.
internal val NOEQ: List<Set<Equip>> = listOf(emptySet())
internal fun r(vararg e: Equip): Set<Equip> = e.toSet()
internal fun any(vararg s: Set<Equip>): List<Set<Equip>> = s.toList()
internal fun only(vararg e: Equip): List<Set<Equip>> = listOf(e.toSet())
internal fun ms(vararg m: Muscle): List<Muscle> = m.toList()
internal fun js(vararg j: Joint): Set<Joint> = j.toSet()

internal val BEG = Difficulty.BEGINNER
internal val INT = Difficulty.INTERMEDIATE
internal val ADV = Difficulty.ADVANCED

internal fun ex(
    id: String,
    he: String,
    en: String,
    pattern: Pattern,
    primary: List<Muscle>,
    secondary: List<Muscle> = emptyList(),
    req: List<Set<Equip>> = NOEQ,
    diff: Difficulty = BEG,
    load: LoadType,
    motion: Motion,
    prop: Prop = Prop.NONE,
    setup: String,
    move: String,
    mistakes: String? = null,
    breath: String? = null,
    safety: String? = null,
    stress: Set<Joint> = emptySet(),
    uni: Boolean = false,
    stretch: Int = 1,
    ladder: String? = null,
    level: Int = 0,
    failOk: Boolean? = null,
    score: Int = 5,
): Exercise = Exercise(
    id = id,
    he = he,
    en = en,
    pattern = pattern,
    primary = primary,
    secondary = secondary,
    req = req,
    difficulty = diff,
    load = load,
    motion = motion,
    prop = prop,
    setup = setup,
    movement = move,
    mistakes = mistakes ?: PatternCues.mistakes(pattern),
    breathing = breath ?: PatternCues.breathing(pattern),
    safety = safety ?: PatternCues.safety(pattern),
    stress = stress,
    unilateral = uni,
    stretch = stretch,
    ladder = ladder,
    level = level,
    // Heavy free-weight compounds (bar over/on the body, spinal loading) are not taken to failure.
    failureOk = failOk ?: !(load == LoadType.BARBELL && pattern.compound) &&
        pattern !in setOf(Pattern.HINGE, Pattern.SQUAT) || load == LoadType.MACHINE,
    score = score,
)
