package com.fitplan.app.model

import kotlinx.serialization.Serializable

/** Answers collected by the onboarding questionnaire. */
@Serializable
data class Profile(
    val equipment: Set<Equip> = emptySet(),
    /** Highest dumbbell weight available, in kg (0 = unknown/none). */
    val maxDumbbellKg: Double = 0.0,
    val adjustableDumbbells: Boolean = true,
    val days: List<WeekDay> = listOf(WeekDay.SUN, WeekDay.TUE, WeekDay.THU),
    val minutes: Int = 60,
    val experience: Experience = Experience.BEGINNER,
    val maxPushUps: Int = 10,
    val maxPullUps: Int = 0,
    val maxSquats: Int = 20,
    val maxDips: Int = 0,
    val goal: Goal = Goal.MUSCLE,
    val emphasis: Set<MuscleGroup> = emptySet(),
    val limitations: Set<Joint> = emptySet(),
    val age: AgeRange = AgeRange.ADULT,
    val heightCm: Int? = null,
    val weightKg: Double? = null,
    val units: Units = Units.KG,
    /** Equipment-source choices, kept to re-open the questionnaire with the same selections. */
    val equipmentChoices: Set<String> = emptySet(),
) {
    val daysPerWeek: Int get() = days.size
}
