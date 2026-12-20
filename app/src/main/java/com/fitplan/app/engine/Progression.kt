package com.fitplan.app.engine

import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Exercise
import com.fitplan.app.model.LoadType
import com.fitplan.app.model.Pattern
import com.fitplan.app.model.PlannedExercise
import com.fitplan.app.model.Profile
import com.fitplan.app.model.Program
import com.fitplan.app.model.Units
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A set as seen by the progression logic (kg). */
data class SetPerf(val weightKg: Double, val reps: Int, val rir: Int? = null)

/** What the app suggests for the next session of an exercise. */
data class Target(
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val rir: Int,
    /** Suggested working weight (kg), null when unknown or bodyweight. */
    val weightKg: Double?,
    val headline: String,
    val detail: String? = null,
    /** Next exercise on the bodyweight ladder, when the user is ready to progress. */
    val levelUpTo: String? = null,
)

object Progression {
    const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

    /** Epley estimated one-rep max; reps capped at 15 because estimates degrade beyond that. */
    fun e1rm(weightKg: Double, reps: Int): Double =
        if (weightKg <= 0 || reps <= 0) 0.0 else weightKg * (1 + reps.coerceAtMost(15) / 30.0)

    /** Performance score comparable across sessions: e1RM for loaded sets, reps for bodyweight. */
    fun score(s: SetPerf): Double = if (s.weightKg > 0) e1rm(s.weightKg, s.reps) else s.reps.toDouble()

    fun increment(ex: Exercise, units: Units, currentKg: Double): Double {
        val lower = ex.pattern in setOf(Pattern.SQUAT, Pattern.HINGE, Pattern.LUNGE, Pattern.GLUTE_ISO)
        val kg = when (ex.load) {
            LoadType.BARBELL -> if (lower && ex.isCompound) 5.0 else 2.5
            LoadType.DUMBBELL -> if (currentKg < 10) 1.0 else 2.0
            LoadType.MACHINE, LoadType.CABLE -> if (ex.isCompound) 5.0 else 2.5
            LoadType.KETTLEBELL -> 4.0
            LoadType.BAND, LoadType.BODYWEIGHT -> 2.5
        }
        return if (units == Units.LB) {
            // 5 lb steps (10 lb for heavy lower-body barbell lifts), expressed in kg.
            (if (kg >= 5.0) 10.0 else 5.0) * LB_TO_KG
        } else kg
    }

    fun roundWeight(kg: Double, ex: Exercise, units: Units): Double {
        val step = when {
            units == Units.LB -> 2.5 * LB_TO_KG
            ex.load == LoadType.BARBELL -> 1.25
            else -> 0.5
        }
        return (kg / step).roundToInt() * step
    }

    fun deloadWeek(program: Program, now: Long): Boolean {
        val week = weekIndex(program, now)
        return program.manualDeloadWeek == week || (program.deloadEveryWeeks > 0 && week % program.deloadEveryWeeks == 0)
    }

    fun weekIndex(program: Program, now: Long): Int = ((now - program.startDate).coerceAtLeast(0) / WEEK_MS).toInt() + 1

    /** Next harder exercise on the same ladder that the user can do. */
    fun nextOnLadder(ex: Exercise, profile: Profile): Exercise? {
        val ladder = ex.ladder ?: return null
        return ProgramGenerator.available(profile)
            .filter { it.ladder == ladder && it.level > ex.level }
            .minWithOrNull(compareBy<Exercise> { it.level }.thenByDescending { it.score })
    }

    /** Double progression target for the next session, from the previous session's sets. */
    fun target(pe: PlannedExercise, ex: Exercise, last: List<SetPerf>, profile: Profile, deload: Boolean): Target {
        val units = profile.units
        if (deload) {
            val w = last.filter { it.weightKg > 0 }.maxOfOrNull { it.weightKg }
            return Target(
                sets = ceil(pe.sets / 2.0).toInt().coerceAtLeast(1),
                repMin = pe.repMin, repMax = pe.repMax, rir = 4, weightKg = w,
                headline = "שבוע דילואד: חצי מהסטים, אותו משקל, 4 חזרות לפני כשל",
                detail = "המטרה היא התאוששות – האימון אמור להרגיש קל.",
            )
        }
        val base = Target(pe.sets, pe.repMin, pe.repMax, pe.rir, null, "")
        if (last.isEmpty()) {
            return if (ex.load == LoadType.BODYWEIGHT)
                base.copy(headline = "בצע ${pe.repMin}–${pe.repMax} חזרות, ${pe.rir} חזרות לפני כשל")
            else
                base.copy(headline = "בחר משקל שמאפשר ${pe.repMin}–${pe.repMax} חזרות עם ${pe.rir} חזרות ברזרבה",
                    detail = "בסט הראשון התחל שמרני; התאם את המשקל בסטים הבאים.")
        }
        val working = last.take(pe.sets)
        val allTop = working.size >= pe.sets && working.all { it.reps >= pe.repMax }
        val weight = working.maxOf { it.weightKg }
        val bodyweightOnly = weight <= 0.0

        if (bodyweightOnly) {
            if (allTop) {
                val next = nextOnLadder(ex, profile)
                return if (next != null) base.copy(
                    headline = "מוכן לשלב הבא: ${next.he}",
                    detail = "הגעת לראש טווח החזרות בכל הסטים. החלף לתרגיל הקשה יותר (או המשך כאן עם קצב איטי יותר).",
                    levelUpTo = next.id,
                ) else base.copy(
                    repMax = pe.repMax + 3,
                    headline = "הוסף קושי: ירידה של 4 שניות ועצירה של 2 שניות בתחתית",
                    detail = "אין שלב קשה יותר זמין – הקשה עם קצב, עצירות, טווח עמוק או משקל נוסף (אפוד/תיק).",
                )
            }
            val best = working.maxOf { it.reps }
            return base.copy(headline = "יעד: ${minOf(best + 1, pe.repMax)} חזרות או יותר בכל סט",
                detail = "הוסף חזרה אחת לפחות לסט אחד מהפעם הקודמת.")
        }

        if (allTop) {
            val inc = increment(ex, units, weight)
            val next = roundWeight(weight + inc, ex, units)
            val cap = profile.maxDumbbellKg
            if (ex.load == LoadType.DUMBBELL && cap > 0 && next > cap + 0.01) {
                return base.copy(
                    weightKg = weight, repMax = maxOf(pe.repMax, 20),
                    headline = "הגעת למשקל המקסימלי שלך – הקשה בדרך אחרת",
                    detail = "ירידה של 3–4 שניות, עצירה במתיחה, חזרות עד 20–25, או גרסה חד-צדדית. כשאפשר – משקולות כבדות יותר.",
                )
            }
            return base.copy(
                weightKg = next, repMin = pe.repMin,
                headline = "העלה משקל! ${pe.repMin}+ חזרות במשקל החדש",
                detail = "השלמת ${pe.repMax} חזרות בכל הסטים – התקדמות כפולה: משקל עולה, החזרות מתחילות מחדש.",
            )
        }
        val allBelowMin = working.all { it.reps < pe.repMin - 1 }
        if (allBelowMin) {
            val lower = roundWeight(weight * 0.92, ex, units)
            return base.copy(weightKg = lower, headline = "הורד מעט את המשקל והתמקד בטווח החזרות",
                detail = "הסטים היו מתחת לטווח. משקל קל יותר ייתן יותר חזרות איכותיות וגירוי טוב יותר.")
        }
        val best = working.maxOf { it.reps }
        return base.copy(weightKg = weight, headline = "אותו משקל – נסה להוסיף חזרה (יעד: ${minOf(best + 1, pe.repMax)})",
            detail = "כשתגיע ל-${pe.repMax} חזרות בכל הסטים – נעלה משקל.")
    }

    const val LB_TO_KG = 0.45359237
}

/** Unit conversion and formatting for display (data is stored in kg). */
object UnitFmt {
    fun toDisplay(kg: Double, u: Units): Double = if (u == Units.LB) kg / Progression.LB_TO_KG else kg
    fun toKg(v: Double, u: Units): Double = if (u == Units.LB) v * Progression.LB_TO_KG else v
    fun fmt(kg: Double, u: Units): String {
        val v = toDisplay(kg, u)
        val r = (v * 10).roundToInt() / 10.0
        return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
    }
    fun withUnit(kg: Double, u: Units): String = "${fmt(kg, u)} ${u.short}"
}

/** Convenience lookup used by UI code. */
fun exerciseOf(id: String): Exercise? = ExerciseLibrary[id]
