package com.fitplan.app.engine

import com.fitplan.app.data.db.SetWithDate
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Program
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class ExerciseTrend(val exerciseId: String, val name: String, val changePct: Double)

data class WeeklyReport(
    val sessions: Int,
    val planned: Int,
    val totalSets: Int,
    val volumeByGroup: Map<MuscleGroup, Double>,
    val improved: List<ExerciseTrend>,
    val stalled: List<ExerciseTrend>,
    val declined: List<ExerciseTrend>,
    val suggestions: List<String>,
    val deloadSuggested: Boolean,
)

data class ChartPoint(val date: Long, val value: Double)

object Reports {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    /** Start (Sunday) of the week containing [d]. */
    fun weekStart(d: LocalDate): LocalDate = d.minusDays((d.dayOfWeek.value % 7).toLong())

    /** Fractional hard sets per muscle group for the given sets. */
    fun volumeByGroup(sets: List<SetWithDate>): Map<MuscleGroup, Double> {
        val m = MuscleGroup.entries.associateWith { 0.0 }.toMutableMap()
        for (s in sets) {
            val ex = ExerciseLibrary[s.set.exerciseId] ?: continue
            for ((g, c) in ProgramGenerator.contribution(ex)) m[g] = m.getValue(g) + c
        }
        return m.mapValues { (it.value * 10).roundToInt() / 10.0 }
    }

    /** Per-session best performance (e1RM or reps) for an exercise. */
    fun strengthSeries(sets: List<SetWithDate>): List<ChartPoint> =
        sets.groupBy { it.set.sessionId }.map { (_, list) ->
            ChartPoint(list.first().date, list.maxOf { Progression.score(SetPerf(it.set.weightKg, it.set.reps)) })
        }.sortedBy { it.date }

    /** Per-session volume load (kg × reps, or total reps for bodyweight). */
    fun volumeSeries(sets: List<SetWithDate>): List<ChartPoint> =
        sets.groupBy { it.set.sessionId }.map { (_, list) ->
            val load = list.sumOf { if (it.set.weightKg > 0) it.set.weightKg * it.set.reps else it.set.reps.toDouble() }
            ChartPoint(list.first().date, load)
        }.sortedBy { it.date }

    /** Weekly sets per muscle group over the last [weeks] weeks (oldest first). */
    fun weeklyGroupVolume(sets: List<SetWithDate>, now: Long, weeks: Int = 8): List<Pair<LocalDate, Map<MuscleGroup, Double>>> {
        val thisWeek = weekStart(dayOf(now))
        return (weeks - 1 downTo 0).map { i ->
            val start = thisWeek.minusWeeks(i.toLong())
            val inWeek = sets.filter { val d = dayOf(it.date); !d.isBefore(start) && d.isBefore(start.plusWeeks(1)) }
            start to volumeByGroup(inWeek)
        }
    }

    /** Consecutive weeks (ending with the current or previous week) with at least [minSessions] workouts. */
    fun weekStreak(sessionDates: List<Long>, now: Long, minSessions: Int): Int {
        val perWeek = sessionDates.groupingBy { weekStart(dayOf(it)) }.eachCount()
        var week = weekStart(dayOf(now))
        if ((perWeek[week] ?: 0) < minSessions) week = week.minusWeeks(1)
        var streak = 0
        while ((perWeek[week] ?: 0) >= minSessions) {
            streak++
            week = week.minusWeeks(1)
        }
        return streak
    }

    /** Share of planned workouts completed during the last 4 full-or-current weeks. */
    fun consistency(sessionDates: List<Long>, now: Long, perWeek: Int): Int {
        val since = dayOf(now).minusDays(27)
        val count = sessionDates.count { !dayOf(it).isBefore(since) }
        return ((count * 100.0) / (perWeek * 4).coerceAtLeast(1)).roundToInt().coerceAtMost(100)
    }

    fun weekly(allSets: List<SetWithDate>, sessionDates: List<Long>, program: Program?, now: Long): WeeklyReport {
        val today = dayOf(now)
        val weekAgo = today.minusDays(6)
        val recent = allSets.filter { !dayOf(it.date).isBefore(weekAgo) }
        val before = allSets.filter { val d = dayOf(it.date); d.isBefore(weekAgo) && !d.isBefore(today.minusDays(34)) }
        val sessions = sessionDates.count { !dayOf(it).isBefore(weekAgo) }
        val planned = program?.days?.size ?: 0

        val improved = mutableListOf<ExerciseTrend>()
        val stalled = mutableListOf<ExerciseTrend>()
        val declined = mutableListOf<ExerciseTrend>()
        for ((exId, list) in recent.groupBy { it.set.exerciseId }) {
            val name = ExerciseLibrary[exId]?.he ?: continue
            val now1 = list.maxOf { Progression.score(SetPerf(it.set.weightKg, it.set.reps)) }
            val prev = before.filter { it.set.exerciseId == exId }
            if (prev.isEmpty()) continue
            val prevBest = prev.maxOf { Progression.score(SetPerf(it.set.weightKg, it.set.reps)) }
            val lastPrevSession = strengthSeries(prev).lastOrNull()?.value ?: prevBest
            val pct = if (prevBest > 0) (now1 - prevBest) / prevBest * 100 else 0.0
            val pctLast = if (lastPrevSession > 0) (now1 - lastPrevSession) / lastPrevSession * 100 else 0.0
            val t = ExerciseTrend(exId, name, (pct * 10).roundToInt() / 10.0)
            when {
                pct > 0.5 -> improved += t
                pctLast <= -5.0 -> declined += t.copy(changePct = (pctLast * 10).roundToInt() / 10.0)
                prev.map { it.set.sessionId }.distinct().size >= 2 -> stalled += t
            }
        }
        val vol = volumeByGroup(recent)
        val suggestions = mutableListOf<String>()
        if (planned > 0 && sessions < planned)
            suggestions += "השלמת $sessions מתוך $planned אימונים השבוע. עקביות היא הגורם החשוב ביותר – נסה לקבוע את האימונים ביומן."
        if (planned > 0 && sessions >= planned)
            suggestions += "השלמת את כל האימונים השבוע – מצוין! המשך כך."
        val low = program?.volumeTargets?.filter { (g, t) -> g.major && vol.getValue(g) < t * 0.7 }?.keys.orEmpty()
        if (sessions > 0 && low.isNotEmpty())
            suggestions += "נפח נמוך מהיעד השבוע עבור: ${low.joinToString(", ") { it.he }}."
        if (stalled.size >= 2)
            suggestions += "כמה תרגילים לא התקדמו. בדוק שינה (7–9 שעות), חלבון (כ-1.6–2.2 גרם לק\"ג ביום) ושאתה באמת מגיע ל-1–3 חזרות מכשל. אפשר גם להחליף תרגיל תקוע בחלופה."
        val week = program?.let { Progression.weekIndex(it, now) } ?: 0
        val deloadSuggested = declined.size >= 2 ||
            (program != null && declined.isNotEmpty() && stalled.size >= 2 && week >= program.deloadEveryWeeks - 1)
        if (deloadSuggested)
            suggestions += "הביצועים ירדו בכמה תרגילים – זה סימן טוב לשבוע דילואד עכשיו (חצי מהסטים, אותו משקל)."
        if (improved.isNotEmpty())
            suggestions += "השתפרת ב-${improved.size} תרגילים. ההתקדמות הכפולה עובדת!"
        return WeeklyReport(sessions, planned, recent.size, vol, improved.sortedByDescending { it.changePct },
            stalled, declined, suggestions, deloadSuggested)
    }

    fun daysBetween(a: LocalDate, b: LocalDate): Long = ChronoUnit.DAYS.between(a, b)
}
