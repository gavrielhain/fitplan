package com.fitplan.app.engine

import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.AgeRange
import com.fitplan.app.model.DayType
import com.fitplan.app.model.Difficulty
import com.fitplan.app.model.Equip
import com.fitplan.app.model.Exercise
import com.fitplan.app.model.Experience
import com.fitplan.app.model.Goal
import com.fitplan.app.model.LoadType
import com.fitplan.app.model.Muscle
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Pattern
import com.fitplan.app.model.Pattern.*
import com.fitplan.app.model.PlannedExercise
import com.fitplan.app.model.Profile
import com.fitplan.app.model.Program
import com.fitplan.app.model.ProgramDay
import com.fitplan.app.model.SplitType
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Rule-based, offline hypertrophy program generator.
 *
 * Steps:
 *  1. Choose a split from the number of training days (full body / upper-lower / hybrid / PPL).
 *  2. Each day type has an ordered list of movement-pattern slots (compounds first).
 *  3. Pick the best available exercise per slot (equipment, joint limitations, ability level, variety).
 *  4. Distribute sets greedily to reach weekly per-muscle volume targets (fractional: secondary = 0.5),
 *     while respecting the session time budget, per-exercise and per-session caps, and ≥2×/week frequency.
 *  5. Prescribe reps, RIR, rest and tempo per exercise from goal, experience and age.
 */
object ProgramGenerator {

    private val templates: Map<DayType, List<Pattern>> = mapOf(
        DayType.FULL_A to listOf(SQUAT, HORIZONTAL_PUSH, VERTICAL_PULL, HAM_CURL, LATERAL_RAISE, TRICEPS_EXT, BICEPS_CURL, CALF_RAISE, CORE_FLEX),
        DayType.FULL_B to listOf(HINGE, INCLINE_PUSH, HORIZONTAL_PULL, LUNGE, LATERAL_RAISE, BICEPS_CURL, TRICEPS_EXT, GLUTE_ISO, CORE_STABILITY),
        DayType.FULL_C to listOf(LUNGE, VERTICAL_PUSH, VERTICAL_PULL, HINGE, CHEST_FLY, REAR_DELT, TRICEPS_EXT, BICEPS_CURL, CALF_RAISE, CORE_FLEX),
        DayType.UPPER_A to listOf(HORIZONTAL_PUSH, HORIZONTAL_PULL, VERTICAL_PUSH, VERTICAL_PULL, LATERAL_RAISE, TRICEPS_EXT, BICEPS_CURL, REAR_DELT),
        DayType.LOWER_A to listOf(SQUAT, HINGE, LUNGE, QUAD_ISO, HAM_CURL, CALF_RAISE, CORE_FLEX),
        DayType.UPPER_B to listOf(INCLINE_PUSH, VERTICAL_PULL, HORIZONTAL_PULL, DIP, CHEST_FLY, LATERAL_RAISE, BICEPS_CURL, TRICEPS_EXT),
        DayType.LOWER_B to listOf(HINGE, LUNGE, SQUAT, HAM_CURL, GLUTE_ISO, QUAD_ISO, CALF_RAISE, CORE_STABILITY),
        DayType.PUSH_A to listOf(HORIZONTAL_PUSH, VERTICAL_PUSH, INCLINE_PUSH, CHEST_FLY, LATERAL_RAISE, TRICEPS_EXT, TRICEPS_EXT),
        DayType.PULL_A to listOf(VERTICAL_PULL, HORIZONTAL_PULL, PULLOVER, REAR_DELT, BICEPS_CURL, BICEPS_CURL, SHRUG),
        DayType.LEGS_A to listOf(SQUAT, HINGE, LUNGE, QUAD_ISO, HAM_CURL, CALF_RAISE, CORE_FLEX),
        DayType.PUSH_B to listOf(INCLINE_PUSH, DIP, VERTICAL_PUSH, CHEST_FLY, LATERAL_RAISE, TRICEPS_EXT),
        DayType.PULL_B to listOf(HORIZONTAL_PULL, VERTICAL_PULL, REAR_DELT, BICEPS_CURL, BICEPS_CURL, CORE_STABILITY),
        DayType.LEGS_B to listOf(HINGE, SQUAT, LUNGE, HAM_CURL, GLUTE_ISO, QUAD_ISO, CALF_RAISE, CORE_FLEX),
    )

    private val focus: Map<DayType, String> = mapOf(
        DayType.FULL_A to "כל הגוף – דגש סקוואט ודחיקה",
        DayType.FULL_B to "כל הגוף – דגש ציר ירך ומשיכה",
        DayType.FULL_C to "כל הגוף – רגל אחת וכתפיים",
        DayType.UPPER_A to "חזה, גב, כתפיים וידיים",
        DayType.LOWER_A to "ארבע ראשי, המסטרינג, ישבן ושוקיים",
        DayType.UPPER_B to "חזה עליון, גב רחב, ידיים",
        DayType.LOWER_B to "ציר ירך, ישבן ורגל אחת",
        DayType.PUSH_A to "חזה, כתפיים ויד אחורית",
        DayType.PULL_A to "גב, כתף אחורית ויד קדמית",
        DayType.LEGS_A to "רגליים ובטן",
        DayType.PUSH_B to "חזה עליון, כתפיים ויד אחורית",
        DayType.PULL_B to "גב, כתף אחורית ויד קדמית",
        DayType.LEGS_B to "רגליים, ישבן ובטן",
    )

    /** Alternative patterns when no exercise is available for a slot. */
    private val fallback: Map<Pattern, List<Pattern>> = mapOf(
        VERTICAL_PULL to listOf(HORIZONTAL_PULL, PULLOVER),
        HORIZONTAL_PULL to listOf(VERTICAL_PULL),
        INCLINE_PUSH to listOf(HORIZONTAL_PUSH),
        HORIZONTAL_PUSH to listOf(INCLINE_PUSH, DIP),
        VERTICAL_PUSH to listOf(INCLINE_PUSH),
        DIP to listOf(HORIZONTAL_PUSH, TRICEPS_EXT),
        SQUAT to listOf(LUNGE, QUAD_ISO),
        LUNGE to listOf(SQUAT, QUAD_ISO),
        HINGE to listOf(HAM_CURL, GLUTE_ISO),
        HAM_CURL to listOf(HINGE),
        GLUTE_ISO to listOf(HINGE),
        QUAD_ISO to listOf(LUNGE, SQUAT),
        PULLOVER to listOf(VERTICAL_PULL),
        CORE_FLEX to listOf(CORE_STABILITY),
        CORE_STABILITY to listOf(CORE_FLEX),
    )

    fun splitFor(days: Int): Pair<SplitType, List<DayType>> = when {
        days <= 2 -> SplitType.FULL_BODY to listOf(DayType.FULL_A, DayType.FULL_B)
        days == 3 -> SplitType.FULL_BODY to listOf(DayType.FULL_A, DayType.FULL_B, DayType.FULL_C)
        days == 4 -> SplitType.UPPER_LOWER to listOf(DayType.UPPER_A, DayType.LOWER_A, DayType.UPPER_B, DayType.LOWER_B)
        days == 5 -> SplitType.HYBRID_UL_PPL to listOf(DayType.UPPER_A, DayType.LOWER_A, DayType.PUSH_A, DayType.PULL_A, DayType.LEGS_A)
        else -> SplitType.PPL to listOf(DayType.PUSH_A, DayType.PULL_A, DayType.LEGS_A, DayType.PUSH_B, DayType.PULL_B, DayType.LEGS_B)
    }

    /** Weekly fractional hard-set targets per muscle group. */
    fun targets(p: Profile, rules: Rules): Map<MuscleGroup, Int> {
        var base = when (p.experience) {
            Experience.BEGINNER -> rules.volumeBeginner
            Experience.INTERMEDIATE -> rules.volumeIntermediate
            Experience.ADVANCED -> rules.volumeAdvanced
        }
        if (p.age == AgeRange.UNDER_18) base = minOf(base, rules.volumeIntermediate)
        val minor = if (p.experience == Experience.BEGINNER) rules.minorTargetBeginner else rules.minorTarget
        return MuscleGroup.entries.associateWith { g ->
            val t = if (g.major) base else minor
            val bonus = if (g in p.emphasis) rules.emphasisBonus else 0
            (t + bonus).coerceAtMost(rules.maxWeeklySets)
        }
    }

    /** Fractional contribution of one set: primary muscle groups 1.0, secondary 0.5. */
    fun contribution(ex: Exercise): Map<MuscleGroup, Double> {
        val m = HashMap<MuscleGroup, Double>()
        // Front delts get plenty of work from all pressing, so they count half toward shoulder volume
        // (secondary front-delt work is ignored); this keeps room for direct side/rear delt work.
        fun value(mu: Muscle, primary: Boolean): Double = when {
            mu == Muscle.FRONT_DELTS -> if (primary) 0.5 else 0.0
            primary -> 1.0
            else -> 0.5
        }
        for (mu in ex.secondary) mu.group?.let { g -> m[g] = maxOf(m[g] ?: 0.0, value(mu, false)) }
        for (mu in ex.primary) mu.group?.let { g -> m[g] = maxOf(m[g] ?: 0.0, value(mu, true)) }
        return m.filterValues { it > 0.0 }
    }

    /** Ability-based target level on a bodyweight progression ladder. */
    fun ladderTarget(ladder: String, p: Profile): Int {
        val band = Equip.BAND in p.equipment
        return when (ladder) {
            "push", "push_incline" -> when {
                p.maxPushUps < 3 -> 1; p.maxPushUps < 13 -> 2; p.maxPushUps < 26 -> 3; p.maxPushUps < 41 -> 4; else -> 5
            }
            "pull" -> when {
                p.maxPullUps == 0 -> if (band) 2 else 1
                p.maxPullUps < 5 -> if (band) 2 else 1
                p.maxPullUps < 13 -> 3
                p.maxPullUps < 20 -> 4
                else -> 5
            }
            "row" -> when { p.maxPullUps >= 12 -> 4; p.maxPullUps >= 5 -> 3; else -> 2 }
            "squat" -> when { p.maxSquats < 15 -> 1; p.maxSquats < 31 -> 2; p.maxSquats < 51 -> 3; else -> 4 }
            "single_leg" -> when {
                p.maxSquats < 15 -> 1; p.maxSquats < 31 -> 2; p.maxSquats < 51 -> 3
                p.experience == Experience.ADVANCED -> 5; else -> 4
            }
            "ham" -> when (p.experience) { Experience.BEGINNER -> 1; Experience.INTERMEDIATE -> 2; else -> 3 }
            "glute", "calf" -> if (p.maxSquats < 30) 1 else 2
            "dip" -> when {
                p.maxDips == 0 -> if (p.maxPushUps >= 15) 2 else 1
                p.maxDips <= 5 -> 2; p.maxDips <= 15 -> 3; p.maxDips <= 25 -> 4; else -> 5
            }
            "vpush" -> when {
                p.maxPushUps < 15 -> 1
                p.maxPushUps >= 45 && p.experience == Experience.ADVANCED -> 4
                p.maxPushUps >= 30 && p.experience == Experience.ADVANCED -> 3
                else -> 2
            }
            "curl" -> if (p.experience == Experience.BEGINNER) 1 else 2
            "tri" -> when { p.maxPushUps < 10 -> 1; p.maxPushUps < 25 -> 2; else -> 3 }
            "hang" -> when { p.maxPullUps == 0 -> 1; p.maxPullUps < 10 -> 2; else -> 3 }
            "fly" -> if (p.maxPushUps >= 15) 2 else 1
            "hinge" -> 1
            else -> 1
        }
    }

    /** Exercises the user can do: equipment owned and no stress on protected joints. */
    fun available(p: Profile, library: List<Exercise> = ExerciseLibrary.all): List<Exercise> =
        library.filter { it.availableWith(p.equipment) && it.stress.none { j -> j in p.limitations } }

    private fun isLightDumbbell(ex: Exercise, p: Profile): Boolean {
        if (ex.load != LoadType.DUMBBELL || p.maxDumbbellKg <= 0.0) return false
        val lower = ex.pattern in setOf(SQUAT, HINGE, LUNGE, GLUTE_ISO, HAM_CURL, CALF_RAISE)
        val big = ex.isCompound
        val threshold = when (p.experience) {
            Experience.BEGINNER -> if (lower) 12.0 else if (big) 10.0 else 6.0
            Experience.INTERMEDIATE -> if (lower) 20.0 else if (big) 16.0 else 8.0
            Experience.ADVANCED -> if (lower) 28.0 else if (big) 22.0 else 10.0
        }
        return p.maxDumbbellKg < threshold
    }

    /** Selection score for an exercise in a slot (higher is better). */
    fun selectionScore(ex: Exercise, p: Profile, slotPattern: Pattern, usedCount: Int): Double {
        var s = ex.score + ex.stretch.toDouble()
        val ladder = ex.ladder
        if (ladder != null) {
            val d = ex.level - ladderTarget(ladder, p)
            s -= if (d > 0) 6.0 * d else 1.5 * -d
        } else {
            if (p.experience == Experience.BEGINNER && ex.difficulty == Difficulty.ADVANCED) s -= 4
            if (p.experience == Experience.BEGINNER && ex.difficulty == Difficulty.INTERMEDIATE) s -= 1
            if (p.experience == Experience.INTERMEDIATE && ex.difficulty == Difficulty.ADVANCED) s -= 2
        }
        if (p.age == AgeRange.UNDER_18 && ex.difficulty == Difficulty.ADVANCED) s -= 3
        if (isLightDumbbell(ex, p) && ex.unilateral) s += 2.5
        if (ex.pattern != slotPattern) s -= 3
        s -= 2.5 * usedCount
        return s
    }

    /** Alternatives for swapping: same pattern first, then exercises training the same primary groups. */
    fun alternatives(current: Exercise, p: Profile, library: List<Exercise> = ExerciseLibrary.all): List<Exercise> {
        val avail = available(p, library).filter { it.id != current.id }
        val groups = current.primary.mapNotNull { it.group }.toSet()
        val samePattern = avail.filter { it.pattern == current.pattern }
        val sameGroup = avail.filter { e -> e.pattern != current.pattern && e.primary.any { it.group in groups } }
        return samePattern.sortedByDescending { selectionScore(it, p, current.pattern, 0) } +
            sameGroup.sortedByDescending { selectionScore(it, p, it.pattern, 0) }
    }

    private class Slot(val day: Int, val order: Int, val pattern: Pattern, val ex: Exercise, val rest: Int, val main: Boolean) {
        var sets = 0
        val contrib = contribution(ex)
        val maxSets get() = if (ex.isCompound) 5 else 4
    }

    fun generate(
        profile: Profile,
        rules: Rules = Rules(),
        library: List<Exercise> = ExerciseLibrary.all,
        now: Long = System.currentTimeMillis(),
    ): Program {
        val r = rules.sanitized()
        val nDays = profile.daysPerWeek.coerceIn(2, 6)
        val (split, dayTypes) = splitFor(nDays)
        val avail = available(profile, library)
        val targets = targets(profile, r)
        val budget = profile.minutes * 60
        val short = profile.minutes <= 45
        val fitness = profile.goal == Goal.MUSCLE_FITNESS

        fun restFor(ex: Exercise, main: Boolean): Int = when {
            ex.isCompound && fitness -> 105
            ex.isCompound && main && profile.goal == Goal.MUSCLE_STRENGTH -> if (short) 150 else 180
            ex.isCompound -> if (short) r.restCompoundShortSec else r.restCompoundSec
            fitness -> 60
            short -> r.restIsolationShortSec
            else -> r.restIsolationSec
        }

        // ---- 3. Exercise selection ----
        val used = HashMap<String, Int>()
        val slots = ArrayList<Slot>()
        dayTypes.forEachIndexed { d, type ->
            val usedToday = HashSet<String>()
            var firstCompound = true
            templates.getValue(type).forEachIndexed { i, pattern ->
                val patterns = listOf(pattern) + (fallback[pattern] ?: emptyList())
                val best = avail.asSequence()
                    .filter { it.pattern in patterns && it.id !in usedToday }
                    .maxWithOrNull(compareBy<Exercise> { selectionScore(it, profile, pattern, used[it.id] ?: 0) }.thenBy { it.id })
                if (best != null) {
                    usedToday += best.id
                    used[best.id] = (used[best.id] ?: 0) + 1
                    val main = best.isCompound && firstCompound
                    if (best.isCompound) firstCompound = false
                    slots += Slot(d, i, pattern, best, restFor(best, main), main)
                }
            }
        }

        // ---- 4. Set allocation ----
        val vol = MuscleGroup.entries.associateWith { 0.0 }.toMutableMap()
        val sessionVol = Array(dayTypes.size) { MuscleGroup.entries.associateWith { 0.0 }.toMutableMap() }
        val daySec = IntArray(dayTypes.size) { TimeModel.warmupSec(r) }

        fun canAdd(s: Slot, n: Int): Boolean {
            if (s.sets + n > minOf(s.maxSets, r.maxSetsPerExercise)) return false
            if (daySec[s.day] + TimeModel.deltaSec(s.ex, s.sets, n, s.rest) > budget) return false
            for ((g, c) in s.contrib) {
                if (vol.getValue(g) + c * n > r.maxWeeklySets + 1e-9) return false
                if (c >= 0.5 && s.ex.primary.any { it.group == g } && sessionVol[s.day].getValue(g) + c * n > r.maxSetsPerGroupPerSession + 1e-9) return false
            }
            return true
        }

        fun benefit(s: Slot, n: Int): Double {
            var b = 0.0
            for ((g, c) in s.contrib) {
                val t = targets.getValue(g).toDouble()
                if (t <= 0) continue
                // Concave utility: lagging muscle groups get priority, benefit fades toward the target.
                val after = vol.getValue(g) + c * n / 2.0
                // Past the target a little extra volume still helps (small benefit, up to target + 3).
                val remaining = if (after < t) 1.0 - after / t else if (after < t + 3) -0.15 else -1.0
                if (remaining <= -1.0) continue
                val w = when {
                    g in profile.emphasis -> 1.3
                    g.major -> 1.0
                    else -> 0.6
                }
                val spread = 1.0 - sessionVol[s.day].getValue(g) / (r.maxSetsPerGroupPerSession + 4.0)
                b += c * n / t * (0.25 + remaining) * w * spread
            }
            if (s.ex.isCompound) b *= if (s.main) 1.4 else 1.2
            if (s.sets >= 3) b *= Math.pow(0.8, (s.sets - 2).toDouble())
            return b
        }

        fun add(s: Slot, n: Int) {
            daySec[s.day] += TimeModel.deltaSec(s.ex, s.sets, n, s.rest)
            s.sets += n
            for ((g, c) in s.contrib) {
                vol[g] = vol.getValue(g) + c * n
                sessionVol[s.day][g] = sessionVol[s.day].getValue(g) + c * n
            }
        }

        // Phase 1: two working sets on each compound, in priority order.
        // A compound is skipped here when all its primary groups already got two sets that session.
        for (s in slots.sortedWith(compareBy({ it.day }, { it.order }))) {
            if (!s.ex.isCompound) continue
            val covered = s.contrib.filterValues { it >= 1.0 }.keys.all { sessionVol[s.day].getValue(it) >= 2.0 }
            if (!covered && canAdd(s, 2) && benefit(s, 2) > 0) add(s, 2)
        }
        // Phase 2: frequency – each major group trained in at least two sessions when possible.
        val freqGoal = minOf(2, dayTypes.size)
        for (g in MuscleGroup.entries.filter { it.major }) {
            var guard = 0
            while (guard++ < 6) {
                val daysHit = (dayTypes.indices).count { sessionVol[it].getValue(g) > 0 }
                if (daysHit >= freqGoal) break
                val cand = slots.filter { s -> sessionVol[s.day].getValue(g) == 0.0 && (s.contrib[g] ?: 0.0) >= 1.0 }
                    .filter { canAdd(it, if (it.sets == 0) 2 else 1) }
                    .maxByOrNull { benefit(it, 2) / TimeModel.deltaSec(it.ex, it.sets, 2, it.rest) } ?: break
                add(cand, if (cand.sets == 0) 2 else 1)
            }
        }
        // Phase 3: greedy fill by benefit per second.
        while (true) {
            var bestSlot: Slot? = null
            var bestN = 0
            var bestScore = 0.0
            for (s in slots) {
                val n = if (s.sets == 0) 2 else 1
                if (!canAdd(s, n)) continue
                // Starting a new exercise costs set-up time and focus: prefer adding sets to existing ones.
                val b = benefit(s, n) * (if (s.sets == 0) 0.85 else 1.0)
                if (b <= 1e-9) continue
                val score = b / TimeModel.deltaSec(s.ex, s.sets, n, s.rest)
                if (score > bestScore) {
                    bestScore = score; bestSlot = s; bestN = n
                }
            }
            val s = bestSlot ?: break
            add(s, bestN)
        }

        // ---- 5. Prescription ----
        val days = dayTypes.mapIndexed { d, type ->
            val daySlots = slots.filter { it.day == d && it.sets > 0 }
                .sortedWith(compareBy({ !it.ex.isCompound }, { it.order }))
            var mainAssigned = false
            val planned = daySlots.map { s ->
                val main = s.ex.isCompound && !mainAssigned
                if (main) mainAssigned = true
                prescribe(s.ex, s.sets, s.rest, main, profile)
            }
            val dayObj = ProgramDay(
                type = type,
                title = "אימון ${type.he}",
                focus = focus.getValue(type),
                weekday = profile.days.sortedBy { it.ordinal }.getOrNull(d),
                exercises = planned,
                estimatedMinutes = 0,
                warmup = warmup(planned, profile),
            )
            dayObj.copy(estimatedMinutes = ceil(TimeModel.daySec(dayObj, r) { id -> library.firstOrNull { it.id == id } } / 60.0).toInt())
        }

        val deload = when (profile.experience) {
            Experience.BEGINNER -> r.deloadBeginner
            Experience.INTERMEDIATE -> r.deloadIntermediate
            Experience.ADVANCED -> r.deloadAdvanced
        }

        return Program(
            createdAt = now,
            startDate = now,
            split = split,
            days = days,
            weeklyVolume = vol.mapValues { (it.value * 10).roundToInt() / 10.0 },
            volumeTargets = targets,
            deloadEveryWeeks = deload,
            notes = notes(profile, vol, targets, avail),
            reasoning = reasoning(profile, split, targets, deload),
        )
    }

    /** Reps / RIR / tempo for one exercise. */
    fun prescribe(ex: Exercise, sets: Int, rest: Int, main: Boolean, p: Profile): PlannedExercise {
        val goal = p.goal
        val highRepIso = ex.pattern in setOf(LATERAL_RAISE, REAR_DELT, CALF_RAISE, CORE_FLEX, CORE_STABILITY, GLUTE_ISO)
        var (lo, hi) = when {
            ex.isCompound && main && goal == Goal.MUSCLE_STRENGTH -> 5 to 8
            ex.isCompound && main -> 6 to 10
            ex.isCompound && goal == Goal.MUSCLE_FITNESS -> 10 to 15
            ex.isCompound -> 8 to 12
            highRepIso -> 12 to 20
            goal == Goal.MUSCLE_FITNESS -> 12 to 20
            else -> 10 to 15
        }
        var tempo: String? = null
        var note: String? = null
        val ladder = ex.ladder
        if (ex.load == LoadType.BODYWEIGHT && ladder != null) {
            val target = ladderTarget(ladder, p)
            when {
                target > ex.level -> {
                    lo = 12; hi = 25; tempo = "3-1-1-0"
                    note = "התרגיל קל לך יחסית: ירידה של 3 שניות, עצירה בתחתית, וסטים ארוכים קרוב לכשל."
                }
                ex.difficulty == Difficulty.ADVANCED -> { lo = 5; hi = 10 }
                else -> { lo = maxOf(lo, 8); hi = maxOf(hi, 15) }
            }
        }
        if (ex.load == LoadType.BODYWEIGHT && ex.pattern == CORE_STABILITY || ex.id == "wall_sit") {
            lo = 6; hi = 12
            note = "כל \"חזרה\" = 5 שניות החזקה."
        }
        if (isLightDumbbell(ex, p)) {
            hi = maxOf(hi, 20); lo = maxOf(lo, 10); tempo = tempo ?: "3-0-1-0"
            note = "משקולות קלות יחסית: ירידה איטית וסטים ארוכים עד 1–2 חזרות לפני כשל. כשמגיעים ל-20 חזרות – עבור לגרסה חד-צדדית או הוסף עצירות."
        }
        if (p.age == AgeRange.UNDER_18) {
            lo = maxOf(lo, 8)
            hi = maxOf(hi, lo + 4)
        }
        val rir = when {
            p.age == AgeRange.UNDER_18 -> if (ex.isCompound) 3 else 2
            p.experience == Experience.BEGINNER -> if (ex.isCompound) 3 else 2
            ex.isCompound -> 2
            else -> 1
        }
        val toFailure = ex.failureOk && !ex.isCompound && p.experience != Experience.BEGINNER && p.age != AgeRange.UNDER_18
        return PlannedExercise(
            exerciseId = ex.id,
            sets = sets,
            repMin = lo,
            repMax = hi,
            rir = rir,
            restSec = rest,
            pattern = ex.pattern,
            tempo = tempo,
            note = note,
            lastSetToFailure = toFailure,
            perSide = ex.unilateral,
        )
    }

    private fun warmup(planned: List<PlannedExercise>, p: Profile): List<String> {
        val first = planned.firstOrNull { it.pattern.compound }?.let { ExerciseLibrary[it.exerciseId] }
        val lower = planned.any { it.pattern in setOf(SQUAT, HINGE, LUNGE) }
        val upper = planned.any { it.pattern in setOf(HORIZONTAL_PUSH, INCLINE_PUSH, VERTICAL_PUSH, VERTICAL_PULL, HORIZONTAL_PULL, DIP) }
        val list = mutableListOf("3–5 דקות פעילות קלה להעלאת דופק: הליכה מהירה, אופניים או קפיצות קלות.")
        if (lower) list += "ניעות לרגליים: 10 סקוואטים איטיים, 10 נדנודי רגל לכל צד, 10 גשרי ישבן."
        if (upper) list += "ניעות לפלג גוף עליון: 10 סיבובי כתפיים, 10 פתיחות זרועות, 10 שכיבות סמיכה קלות או משיכות גומייה."
        if (first != null) {
            list += if (first.load == LoadType.BODYWEIGHT)
                "סט מדרג ל${first.he}: סט קל אחד של 6–8 חזרות בגרסה קלה יותר."
            else
                "סטים מדרגים ל${first.he}: 8 חזרות ב-50%, 5 ב-70%, ו-2–3 ב-85% ממשקל העבודה."
        }
        if (p.age == AgeRange.OVER_40) list += "בגיל 40+ כדאי להאריך מעט את החימום ולהוסיף סט מדרג נוסף."
        return list
    }

    private fun notes(p: Profile, vol: Map<MuscleGroup, Double>, targets: Map<MuscleGroup, Int>, avail: List<Exercise>): List<String> {
        val n = mutableListOf<String>()
        val under = MuscleGroup.entries.filter { it.major && vol.getValue(it) < targets.getValue(it) * 0.8 && avail.any { e -> e.primary.any { m -> m.group == it } } }
        if (under.isNotEmpty())
            n += "הזמן לאימון מגביל את הנפח עבור: ${under.joinToString(", ") { it.he }}. התוכנית מתמקדת בתרגילים הכי יעילים; תוספת זמן או יום אימון תאפשר נפח אופטימלי."
        val missing = MuscleGroup.entries.filter { g -> avail.none { e -> e.primary.any { it.group == g } } }
        if (missing.isNotEmpty())
            n += "עם הציוד וההגבלות שבחרת אין תרגיל ישיר עבור: ${missing.joinToString(", ") { it.he }}."
        if (Equip.PULLUP_BAR !in p.equipment && Equip.CABLE !in p.equipment && Equip.MACHINE !in p.equipment)
            n += "מוט מתח (גם כזה למשקוף) הוא ההשקעה הכי משתלמת לבניית גב – שקול להוסיף אחד."
        if (p.limitations.isNotEmpty())
            n += "תרגילים שמעמיסים על ${p.limitations.joinToString(", ") { it.he }} הוחלפו בחלופות. אם משהו כואב – עצור והתייעץ עם איש מקצוע."
        if (p.age == AgeRange.UNDER_18)
            n += "מתחת לגיל 18: דגש על טכניקה והתקדמות הדרגתית, בלי בדיקות משקל מקסימלי ובלי סטים עד כשל מוחלט."
        if (p.maxDumbbellKg > 0 && Equip.DUMBBELL in p.equipment && Equip.BARBELL !in p.equipment && Equip.MACHINE !in p.equipment)
            n += "עם משקולות יד בלבד: תרגילים חד-צדדיים, קצב איטי וסטים ארוכים יותר מפצים על משקל מוגבל. כשאתה מגיע לראש טווח החזרות במשקל המקסימלי – שקול משקולות כבדות יותר."
        return n
    }

    private fun reasoning(p: Profile, split: SplitType, targets: Map<MuscleGroup, Int>, deload: Int): List<String> {
        val major = targets.filterKeys { it.major }.values
        return listOf(
            "חלוקה: ${split.he}. ${split.explain}",
            "נפח שבועי: כ-${major.min()}–${major.max()} סטים קשים לכל קבוצת שריר גדולה (סט של שריר משני נספר כחצי). המחקר מראה שזה טווח יעיל לבניית שריר; מתחילים צריכים פחות, מתקדמים יותר.",
            "תדירות: כל שריר מאומן בערך פעמיים בשבוע – מפזר את הנפח ומשפר את איכות הסטים.",
            "סדר: תרגילים מורכבים כבדים בתחילת האימון כשאתה רענן, ואחריהם תרגילי בידוד. העדפנו תרגילים שמעמיסים על השריר במצב מתוח – גירוי חזק במיוחד לצמיחה.",
            "חזרות ומאמץ: 6–12 בתרגילים מורכבים ו-10–20 בבידוד, בערך 1–3 חזרות לפני כשל (RIR). המאמץ חשוב יותר ממספר החזרות המדויק.",
            "מנוחה: 2–3 דקות בתרגילים מורכבים ו-1–2 דקות בבידוד – מנוחה מספקת שומרת על ביצועים ועל הנפח האפקטיבי.",
            "התקדמות כפולה: כשאתה מגיע לראש טווח החזרות בכל הסטים – מעלים משקל (או עוברים לשלב הבא בתרגילי משקל גוף), ומתחילים שוב מתחתית הטווח.",
            "שבוע הורדת עומס (דילואד) כל $deload שבועות, או מוקדם יותר אם הביצועים יורדים: חצי מהסטים, אותו משקל, הרחק מכשל – להתאוששות מלאה.",
        )
    }
}
