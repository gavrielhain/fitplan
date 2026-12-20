package com.fitplan.app

import com.fitplan.app.engine.ProgramGenerator
import com.fitplan.app.engine.Rules
import com.fitplan.app.engine.TimeModel
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.AgeRange
import com.fitplan.app.model.Equip
import com.fitplan.app.model.Experience
import com.fitplan.app.model.Goal
import com.fitplan.app.model.Joint
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Profile
import com.fitplan.app.model.Program
import com.fitplan.app.model.WeekDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class GeneratorTest {

    private val gym = setOf(Equip.BARBELL, Equip.RACK, Equip.BENCH, Equip.CABLE, Equip.MACHINE, Equip.DUMBBELL, Equip.PULLUP_BAR, Equip.DIP_BARS)
    private val equipmentSets: Map<String, Set<Equip>> = mapOf(
        "gym" to gym,
        "dumbbells" to setOf(Equip.DUMBBELL),
        "dumbbells+bench" to setOf(Equip.DUMBBELL, Equip.BENCH),
        "bodyweight-nothing" to emptySet(),
        "bodyweight-home" to setOf(Equip.DOOR_FRAME, Equip.FURNITURE),
        "bodyweight-bar" to setOf(Equip.PULLUP_BAR, Equip.FURNITURE),
        "park" to setOf(Equip.PULLUP_BAR, Equip.DIP_BARS, Equip.LOW_BAR, Equip.RINGS, Equip.FURNITURE),
        "bands" to setOf(Equip.BAND, Equip.DOOR_FRAME),
        "home-barbell" to setOf(Equip.BARBELL, Equip.RACK, Equip.BENCH, Equip.DUMBBELL, Equip.PULLUP_BAR),
        "kettlebell+bar" to setOf(Equip.KETTLEBELL, Equip.PULLUP_BAR, Equip.BAND),
    )
    private val week = WeekDay.entries

    private fun profiles(): Sequence<Pair<String, Profile>> = sequence {
        val limitationSets = listOf(emptySet(), setOf(Joint.SHOULDER), setOf(Joint.KNEE, Joint.LOWER_BACK), setOf(Joint.WRIST, Joint.ELBOW))
        for ((eqName, eq) in equipmentSets)
            for (days in 2..6)
                for (minutes in listOf(30, 45, 60, 75, 90))
                    for ((i, exp) in Experience.entries.withIndex()) {
                        val lim = limitationSets[(days + minutes / 15 + i) % limitationSets.size]
                        val goal = Goal.entries[(days + i) % Goal.entries.size]
                        val emphasis = if ((minutes + days) % 3 == 0) setOf(MuscleGroup.CHEST, MuscleGroup.BICEPS, MuscleGroup.TRICEPS) else emptySet()
                        val age = AgeRange.entries[(minutes / 15 + i) % AgeRange.entries.size]
                        val p = Profile(
                            equipment = eq,
                            maxDumbbellKg = if (Equip.DUMBBELL in eq) listOf(8.0, 16.0, 30.0)[i] else 0.0,
                            days = week.take(days),
                            minutes = minutes,
                            experience = exp,
                            maxPushUps = listOf(2, 15, 40)[i],
                            maxPullUps = listOf(0, 6, 15)[i],
                            maxSquats = listOf(10, 30, 60)[i],
                            maxDips = listOf(0, 8, 20)[i],
                            goal = goal,
                            emphasis = emphasis,
                            limitations = lim,
                            age = age,
                        )
                        yield("$eqName/${days}d/${minutes}m/$exp/$goal/lim=$lim/emph=$emphasis/$age" to p)
                    }
    }

    private fun check(name: String, p: Profile, prog: Program) {
        val rules = Rules()
        val exercises = prog.days.flatMap { it.exercises }
        // Equipment and limitations
        for (pe in exercises) {
            val ex = ExerciseLibrary[pe.exerciseId] ?: fail("$name: unknown ${pe.exerciseId}").let { return }
            assertTrue("$name: ${ex.id} needs equipment", ex.availableWith(p.equipment))
            assertTrue("$name: ${ex.id} stresses ${ex.stress}", ex.stress.none { it in p.limitations })
            assertTrue("$name: ${ex.id} sets ${pe.sets}", pe.sets in 2..5)
            assertTrue("$name: ${ex.id} reps ${pe.repMin}-${pe.repMax}", pe.repMin in 4..15 && pe.repMax in (pe.repMin + 2)..25)
            assertTrue("$name: ${ex.id} rir", pe.rir in 0..4)
            if (ex.isCompound) assertTrue("$name: rest ${pe.restSec}", pe.restSec in 90..240)
            else assertTrue("$name: rest ${pe.restSec}", pe.restSec in 45..150)
            if (p.age == AgeRange.UNDER_18) assertTrue("$name: no failure under 18", !pe.lastSetToFailure && pe.rir >= 2)
        }
        // Days and split
        assertEquals(name, p.days.size.coerceIn(2, 6), prog.days.size)
        // Time limit
        for (day in prog.days) {
            val sec = TimeModel.daySec(day, rules)
            assertTrue("$name: ${day.type} takes ${sec / 60.0} min > ${p.minutes}", sec <= p.minutes * 60)
            assertTrue("$name: ${day.type} is empty", day.exercises.isNotEmpty())
            // compounds before isolation
            val firstIso = day.exercises.indexOfFirst { !it.pattern.compound }
            if (firstIso >= 0) assertTrue("$name: order", day.exercises.drop(firstIso).none { it.pattern.compound })
            // no duplicate exercise within a day
            assertEquals("$name: dup in day", day.exercises.size, day.exercises.map { it.exerciseId }.toSet().size)
        }
        // Volume ranges
        val avail = ProgramGenerator.available(p)
        for (g in MuscleGroup.entries) {
            val v = prog.weeklyVolume.getValue(g)
            assertTrue("$name: $g volume $v > max", v <= rules.maxWeeklySets + 1e-6)
            val direct = avail.count { e -> e.primary.any { it.group == g } }
            if (!g.major || direct == 0) continue
            val weeklyMinutes = p.minutes * p.days.size
            // With fewer than 3 usable exercises for a muscle, volume is limited by the exercise pool itself.
            val limitedPool = direct < 3
            // Frequency: each major group trained in at least 2 sessions.
            val sessions = prog.days.count { d ->
                d.exercises.any { pe -> ProgramGenerator.contribution(ExerciseLibrary[pe.exerciseId]!!).containsKey(g) }
            }
            // Two 30-minute sessions (60 min/week) cannot hit every muscle twice; everything else must.
            if (weeklyMinutes >= 90 && (!limitedPool || weeklyMinutes >= 120)) assertTrue("$name: $g trained $sessions×/week", sessions >= 2)
            // Minimum effective volume always; full target range when the weekly time budget allows.
            val floor = when {
                weeklyMinutes >= 150 -> 4.0
                weeklyMinutes >= 90 -> 2.0
                else -> 1.0
            }
            assertTrue("$name: $g volume $v < $floor", v >= floor)
            if (weeklyMinutes >= 240 && !limitedPool) {
                val t = prog.volumeTargets.getValue(g)
                assertTrue("$name: $g volume $v below target $t", v >= minOf(10, t) - 0.5)
            }
        }
        // Variety: in a full gym the same exercise appears at most twice a week.
        if (p.equipment == gym) {
            val counts = exercises.groupingBy { it.exerciseId }.eachCount()
            assertTrue("$name: repeats ${counts.filterValues { it > 2 }}", counts.values.all { it <= 2 })
        }
    }

    @Test
    fun allCombinationsRespectConstraints() {
        var n = 0
        val failures = mutableListOf<String>()
        for ((name, p) in profiles()) {
            try {
                check(name, p, ProgramGenerator.generate(p, now = 0))
            } catch (e: AssertionError) {
                failures += e.message.orEmpty()
            }
            n++
        }
        println("Checked $n profiles, ${failures.size} failures")
        failures.take(40).forEach { println("FAIL " + it) }
        assertTrue("${failures.size} failures, first: ${failures.firstOrNull()}", failures.isEmpty())
        assertTrue(n > 500)
    }

    @Test
    fun splitDependsOnDays() {
        val names = (2..6).map { ProgramGenerator.splitFor(it).first.name }
        assertEquals(listOf("FULL_BODY", "FULL_BODY", "UPPER_LOWER", "HYBRID_UL_PPL", "PPL"), names)
    }

    @Test
    fun deterministic() {
        val p = Profile(equipment = gym, days = week.take(4), minutes = 60, experience = Experience.INTERMEDIATE)
        assertEquals(ProgramGenerator.generate(p, now = 1), ProgramGenerator.generate(p, now = 1))
    }

    @Test
    fun bodyweightLadderMatchesAbility() {
        val weak = Profile(equipment = setOf(Equip.PULLUP_BAR), days = week.take(3), maxPushUps = 2, maxPullUps = 0)
        val strong = weak.copy(maxPushUps = 35, maxPullUps = 15, experience = Experience.ADVANCED)
        val weakIds = ProgramGenerator.generate(weak, now = 0).days.flatMap { it.exercises }.map { it.exerciseId }
        val strongIds = ProgramGenerator.generate(strong, now = 0).days.flatMap { it.exercises }.map { it.exerciseId }
        assertTrue(weakIds.toString(), "pullup_negative" in weakIds)
        assertTrue(weakIds.toString(), weakIds.any { it == "pushup_incline" || it == "pushup_knee" })
        assertTrue(strongIds.toString(), "pullup_negative" !in strongIds && "pushup_incline" !in strongIds)
    }

    @Test
    fun printSamples() {
        val samples = listOf(
            Profile(equipment = gym, days = week.take(4), minutes = 60, experience = Experience.INTERMEDIATE),
            Profile(equipment = setOf(Equip.PULLUP_BAR, Equip.DIP_BARS, Equip.LOW_BAR, Equip.FURNITURE), days = week.take(3), minutes = 45, maxPushUps = 20, maxPullUps = 6, maxSquats = 40),
            Profile(equipment = setOf(Equip.DUMBBELL, Equip.BENCH), maxDumbbellKg = 12.0, days = week.take(5), minutes = 45),
        )
        for (p in samples) {
            val prog = ProgramGenerator.generate(p, now = 0)
            println("=== ${prog.split} ${p.minutes}min")
            for (d in prog.days) {
                println("  ${d.type} ~${d.estimatedMinutes}min")
                for (e in d.exercises) println("    ${e.exerciseId} ${e.sets}x${e.repMin}-${e.repMax} RIR${e.rir} rest${e.restSec}${e.tempo?.let { " tempo $it" } ?: ""}")
            }
            println("  volume: ${prog.weeklyVolume}")
        }
    }
}
