package com.fitplan.app.ui.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fitplan.app.model.AgeRange
import com.fitplan.app.model.Equip
import com.fitplan.app.model.Experience
import com.fitplan.app.model.Goal
import com.fitplan.app.model.Joint
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Profile
import com.fitplan.app.model.Units
import com.fitplan.app.model.WeekDay

enum class Step { WELCOME, EQUIPMENT, DUMBBELLS, BODYWEIGHT, PARK, EXTRAS, DAYS, TIME, EXPERIENCE, ABILITY, GOAL, EMPHASIS, LIMITS, BODY, UNITS, SUMMARY }

/** Emphasis options shown to the user, mapped to volume groups. */
enum class EmphasisOption(val he: String, val icon: String, val groups: Set<MuscleGroup>) {
    CHEST("חזה", "🫁", setOf(MuscleGroup.CHEST)),
    BACK("גב", "🦅", setOf(MuscleGroup.BACK)),
    SHOULDERS("כתפיים", "🏔️", setOf(MuscleGroup.SHOULDERS)),
    ARMS("ידיים", "💪", setOf(MuscleGroup.BICEPS, MuscleGroup.TRICEPS)),
    LEGS("רגליים", "🦵", setOf(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES)),
    GLUTES("ישבן", "🍑", setOf(MuscleGroup.GLUTES)),
    CORE("בטן", "🎯", setOf(MuscleGroup.CORE)),
}

/** Mutable questionnaire answers; converted to a [Profile] at the end. */
class OnboardingState(initial: Profile?) {
    var choices by mutableStateOf(initial?.let { it.equipmentChoices.ifEmpty { inferChoices(it) } } ?: emptySet())
    var maxDb by mutableStateOf(initial?.maxDumbbellKg?.toInt()?.takeIf { it > 0 } ?: 12)
    var days by mutableStateOf(initial?.days ?: listOf(WeekDay.SUN, WeekDay.TUE, WeekDay.THU))
    var minutes by mutableStateOf(initial?.minutes ?: 60)
    var experience by mutableStateOf(initial?.experience ?: Experience.BEGINNER)
    var pushUps by mutableStateOf(initial?.maxPushUps ?: 10)
    var pullUps by mutableStateOf(initial?.maxPullUps ?: 0)
    var squats by mutableStateOf(initial?.maxSquats ?: 20)
    var dips by mutableStateOf(initial?.maxDips ?: 0)
    var goal by mutableStateOf(initial?.goal ?: Goal.MUSCLE)
    var emphasis by mutableStateOf(
        EmphasisOption.entries.filter { o -> initial?.emphasis?.containsAll(o.groups) == true }.toSet()
    )
    var limits by mutableStateOf(initial?.limitations ?: emptySet())
    var age by mutableStateOf(initial?.age ?: AgeRange.ADULT)
    var height by mutableStateOf(initial?.heightCm?.toString() ?: "")
    var weight by mutableStateOf(initial?.weightKg?.let { if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString() } ?: "")
    var units by mutableStateOf(initial?.units ?: Units.KG)

    fun has(c: String) = c in choices
    fun toggle(c: String) { choices = if (c in choices) choices - c else choices + c }

    val steps: List<Step>
        get() = buildList {
            add(Step.WELCOME); add(Step.EQUIPMENT)
            if (has("dumbbells")) add(Step.DUMBBELLS)
            if (has("bodyweight")) add(Step.BODYWEIGHT)
            if (has("park")) add(Step.PARK)
            add(Step.EXTRAS); add(Step.DAYS); add(Step.TIME); add(Step.EXPERIENCE); add(Step.ABILITY)
            add(Step.GOAL); add(Step.EMPHASIS); add(Step.LIMITS); add(Step.BODY); add(Step.UNITS); add(Step.SUMMARY)
        }

    fun equipment(): Set<Equip> = buildSet {
        if (has("gym")) addAll(listOf(Equip.BARBELL, Equip.RACK, Equip.BENCH, Equip.CABLE, Equip.MACHINE, Equip.DUMBBELL, Equip.PULLUP_BAR, Equip.DIP_BARS))
        if (has("dumbbells")) { add(Equip.DUMBBELL); if (has("db_bench")) add(Equip.BENCH) }
        if (has("bodyweight")) {
            if (has("bw_bar")) add(Equip.PULLUP_BAR)
            if (has("bw_door")) add(Equip.DOOR_FRAME)
            if (has("bw_furniture")) add(Equip.FURNITURE)
        }
        if (has("park")) {
            if (has("park_bar") || has("park_monkey")) add(Equip.PULLUP_BAR)
            if (has("park_dips")) add(Equip.DIP_BARS)
            if (has("park_low")) add(Equip.LOW_BAR)
            if (has("park_rings")) add(Equip.RINGS)
            if (has("park_bench")) add(Equip.FURNITURE)
        }
        if (has("x_band")) add(Equip.BAND)
        if (has("x_kb")) add(Equip.KETTLEBELL)
        if (has("x_bar")) add(Equip.PULLUP_BAR)
        if (has("x_rings")) add(Equip.RINGS)
        if (has("x_vest")) add(Equip.WEIGHT_VEST)
        if (has("x_barbell")) add(Equip.BARBELL)
        if (has("x_rack")) { add(Equip.RACK); add(Equip.BENCH) }
    }

    val equipmentValid: Boolean get() = choices.any { it in setOf("gym", "dumbbells", "bodyweight", "park") }

    fun toProfile(): Profile = Profile(
        equipment = equipment(),
        maxDumbbellKg = if (has("gym")) 50.0 else if (has("dumbbells")) maxDb.toDouble() else 0.0,
        adjustableDumbbells = has("db_adjustable"),
        days = days.sortedBy { it.ordinal },
        minutes = minutes,
        experience = experience,
        maxPushUps = pushUps,
        maxPullUps = pullUps,
        maxSquats = squats,
        maxDips = dips,
        goal = goal,
        emphasis = emphasis.flatMap { it.groups }.toSet(),
        limitations = limits,
        age = age,
        heightCm = height.toIntOrNull()?.takeIf { it in 100..250 },
        weightKg = weight.replace(',', '.').toDoubleOrNull()?.takeIf { it in 25.0..300.0 },
        units = units,
        equipmentChoices = choices,
    )

    companion object {
        /** Reconstructs questionnaire choices from an equipment set (for profiles saved without them). */
        fun inferChoices(p: Profile): Set<String> = buildSet {
            val e = p.equipment
            val gymLike = Equip.MACHINE in e || Equip.CABLE in e
            if (gymLike) { add("gym"); return@buildSet }
            if (Equip.DUMBBELL in e) {
                add("dumbbells"); if (p.adjustableDumbbells) add("db_adjustable"); if (Equip.BENCH in e) add("db_bench")
            }
            val park = Equip.DIP_BARS in e || Equip.LOW_BAR in e
            if (park) {
                add("park"); if (Equip.PULLUP_BAR in e) add("park_bar"); if (Equip.DIP_BARS in e) add("park_dips")
                if (Equip.LOW_BAR in e) add("park_low"); if (Equip.RINGS in e) add("park_rings")
            } else {
                add("bodyweight")
                if (Equip.PULLUP_BAR in e) add("bw_bar")
                if (Equip.DOOR_FRAME in e) add("bw_door")
                if (Equip.FURNITURE in e) add("bw_furniture")
            }
            if (Equip.BAND in e) add("x_band")
            if (Equip.KETTLEBELL in e) add("x_kb")
            if (Equip.WEIGHT_VEST in e) add("x_vest")
            if (Equip.BARBELL in e) add("x_barbell")
            if (Equip.RACK in e) add("x_rack")
        }

        /** Spreads N training days across the week so rest days fall between sessions. */
        fun suggestDays(n: Int): List<WeekDay> = when (n) {
            2 -> listOf(WeekDay.SUN, WeekDay.WED)
            3 -> listOf(WeekDay.SUN, WeekDay.TUE, WeekDay.THU)
            4 -> listOf(WeekDay.SUN, WeekDay.MON, WeekDay.WED, WeekDay.THU)
            5 -> listOf(WeekDay.SUN, WeekDay.MON, WeekDay.TUE, WeekDay.THU, WeekDay.FRI)
            else -> listOf(WeekDay.SUN, WeekDay.MON, WeekDay.TUE, WeekDay.WED, WeekDay.THU, WeekDay.FRI)
        }
    }
}
