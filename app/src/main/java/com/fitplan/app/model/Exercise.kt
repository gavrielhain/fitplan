package com.fitplan.app.model

import kotlinx.serialization.Serializable

/** Motion archetype used by the code-drawn demonstration animation. */
@Serializable
enum class Motion {
    SQUAT, DEADLIFT, HINGE, LUNGE, SPLIT_SQUAT, STEP_UP, PISTOL, HIP_THRUST, GLUTE_BRIDGE, LEG_PRESS,
    LEG_EXTENSION, LEG_CURL, NORDIC, CALF_RAISE, WALL_SIT, KICKBACK_GLUTE, ABDUCTION,
    BENCH_PRESS, INCLINE_PRESS, PUSH_UP, DIP, BENCH_DIP, OVERHEAD_PRESS, PIKE_PUSH_UP, HANDSTAND_PUSH_UP,
    FLY, CABLE_FLY, BENT_ROW, SEATED_ROW, INVERTED_ROW, PULL_UP, PULLDOWN, PULLOVER,
    LATERAL_RAISE, REAR_FLY, FACE_PULL, CURL, OVERHEAD_TRICEPS, PUSHDOWN, SKULL_CRUSHER, KICKBACK_TRICEPS,
    CRUNCH, HANGING_RAISE, LEG_RAISE, PLANK, SIDE_PLANK, DEAD_BUG, AB_ROLLOUT, PALLOF, CARRY, SHRUG, SWING, BIRD_DOG,
}

/** Equipment drawn in the animation. */
@Serializable
enum class Prop { NONE, BARBELL, DUMBBELL, KETTLEBELL, CABLE, BAND, MACHINE, BAR, BENCH, RINGS, CHAIR }

@Serializable
data class Exercise(
    val id: String,
    val he: String,
    val en: String,
    val pattern: Pattern,
    val primary: List<Muscle>,
    val secondary: List<Muscle> = emptyList(),
    /** Alternative equipment requirement sets; available if ANY set is fully owned. `[[]]` = no equipment. */
    val req: List<Set<Equip>> = listOf(emptySet()),
    val difficulty: Difficulty = Difficulty.BEGINNER,
    val load: LoadType,
    val motion: Motion,
    val prop: Prop = Prop.NONE,
    val setup: String,
    val movement: String,
    val mistakes: String,
    val breathing: String,
    val safety: String,
    /** Joints this exercise loads significantly; excluded when the user protects that joint. */
    val stress: Set<Joint> = emptySet(),
    val unilateral: Boolean = false,
    /** 0–2: how much the exercise loads the muscle in a lengthened (stretched) position. */
    val stretch: Int = 1,
    /** Bodyweight progression ladder id and level (higher = harder). */
    val ladder: String? = null,
    val level: Int = 0,
    /** Safe to take close to failure (no heavy bar over the body, easy to bail). */
    val failureOk: Boolean = true,
    /** Generator preference, 1–10. */
    val score: Int = 5,
) {
    fun availableWith(owned: Set<Equip>): Boolean = req.any { owned.containsAll(it) }
    val isCompound: Boolean get() = pattern.compound
    val muscles: List<Muscle> get() = primary + secondary
}
