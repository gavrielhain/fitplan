package com.fitplan.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class SplitType(val he: String, val explain: String) {
    FULL_BODY("גוף מלא", "כל השרירים בכל אימון – מאפשר תדירות של 2–3 פעמים בשבוע לכל שריר גם עם מעט ימי אימון."),
    UPPER_LOWER("עליון / תחתון", "פלג גוף עליון ותחתון לסירוגין – כל שריר מאומן פעמיים בשבוע עם נפח מספיק בכל אימון."),
    HYBRID_UL_PPL("עליון/תחתון + דחיקה/משיכה/רגליים", "שילוב שנותן לכל שריר פעמיים בשבוע ומפזר את הנפח על 5 ימים."),
    PPL("דחיקה / משיכה / רגליים ×2", "כל שריר פעמיים בשבוע, עם אימונים ממוקדים ונפח גבוה לכל קבוצת שרירים."),
}

@Serializable
enum class DayType(val he: String) {
    FULL_A("גוף מלא A"), FULL_B("גוף מלא B"), FULL_C("גוף מלא C"),
    UPPER_A("עליון A"), LOWER_A("תחתון A"), UPPER_B("עליון B"), LOWER_B("תחתון B"),
    PUSH_A("דחיקה A"), PULL_A("משיכה A"), LEGS_A("רגליים A"),
    PUSH_B("דחיקה B"), PULL_B("משיכה B"), LEGS_B("רגליים B"),
}

/** One exercise prescription inside a workout day. */
@Serializable
data class PlannedExercise(
    val exerciseId: String,
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val rir: Int,
    val restSec: Int,
    val pattern: Pattern,
    /** Optional tempo (eccentric-pause-concentric-pause), e.g. "3-1-1-0". */
    val tempo: String? = null,
    val note: String? = null,
    /** Last set may be taken closer to failure (0–1 RIR) on safe exercises. */
    val lastSetToFailure: Boolean = false,
    /** Rep range is per side for unilateral exercises. */
    val perSide: Boolean = false,
)

@Serializable
data class ProgramDay(
    val type: DayType,
    val title: String,
    val focus: String,
    val weekday: WeekDay?,
    val exercises: List<PlannedExercise>,
    val estimatedMinutes: Int,
    val warmup: List<String>,
)

@Serializable
data class Program(
    val createdAt: Long,
    val startDate: Long,
    val split: SplitType,
    val days: List<ProgramDay>,
    /** Weekly hard sets per muscle group (fractional: secondary muscles count as half). */
    val weeklyVolume: Map<MuscleGroup, Double>,
    val volumeTargets: Map<MuscleGroup, Int>,
    val deloadEveryWeeks: Int,
    val notes: List<String>,
    val reasoning: List<String>,
    /** Week index (1-based) at which a deload was manually started, if any. */
    val manualDeloadWeek: Int? = null,
)
