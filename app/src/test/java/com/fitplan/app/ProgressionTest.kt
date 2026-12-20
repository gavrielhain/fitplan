package com.fitplan.app

import com.fitplan.app.engine.ProgramGenerator
import com.fitplan.app.engine.Progression
import com.fitplan.app.engine.SetPerf
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Equip
import com.fitplan.app.model.Experience
import com.fitplan.app.model.Profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private val gym = Profile(equipment = setOf(Equip.BARBELL, Equip.RACK, Equip.BENCH, Equip.DUMBBELL, Equip.PULLUP_BAR), experience = Experience.INTERMEDIATE)
    private val bench = ExerciseLibrary["bench_press"]!!
    private val pe = ProgramGenerator.prescribe(bench, 3, 150, true, gym) // 6–10 reps

    @Test
    fun increasesWeightWhenTopOfRangeOnAllSets() {
        val t = Progression.target(pe, bench, List(3) { SetPerf(60.0, pe.repMax) }, gym, deload = false)
        assertEquals(62.5, t.weightKg!!, 0.01)
        assertEquals(pe.repMin, t.repMin)
    }

    @Test
    fun keepsWeightWhileInsideRange() {
        val t = Progression.target(pe, bench, listOf(SetPerf(60.0, 10), SetPerf(60.0, 8), SetPerf(60.0, 7)), gym, deload = false)
        assertEquals(60.0, t.weightKg!!, 0.01)
    }

    @Test
    fun reducesWeightWhenFarBelowRange() {
        val t = Progression.target(pe, bench, List(3) { SetPerf(80.0, 3) }, gym, deload = false)
        assertTrue(t.weightKg!! < 80.0)
    }

    @Test
    fun deloadHalvesSets() {
        val t = Progression.target(pe.copy(sets = 4), bench, List(4) { SetPerf(60.0, 8) }, gym, deload = true)
        assertEquals(2, t.sets)
        assertEquals(4, t.rir)
    }

    @Test
    fun dumbbellCapSuggestsTempoInsteadOfWeight() {
        val p = gym.copy(equipment = setOf(Equip.DUMBBELL), maxDumbbellKg = 20.0)
        val curl = ExerciseLibrary["db_curl"]!!
        val cpe = ProgramGenerator.prescribe(curl, 3, 90, false, p)
        val t = Progression.target(cpe, curl, List(3) { SetPerf(20.0, cpe.repMax) }, p, deload = false)
        assertEquals(20.0, t.weightKg!!, 0.01)
    }

    @Test
    fun bodyweightLevelsUpOnLadder() {
        val p = Profile(equipment = emptySet(), maxPushUps = 10)
        val push = ExerciseLibrary["pushup"]!!
        val ppe = ProgramGenerator.prescribe(push, 3, 120, true, p)
        val t = Progression.target(ppe, push, List(3) { SetPerf(0.0, ppe.repMax) }, p, deload = false)
        assertNotNull(t.levelUpTo)
        assertTrue(ExerciseLibrary[t.levelUpTo!!]!!.level > push.level)
    }

    @Test
    fun e1rmEpley() {
        assertEquals(100.0 * (1 + 10 / 30.0), Progression.e1rm(100.0, 10), 0.001)
    }
}
