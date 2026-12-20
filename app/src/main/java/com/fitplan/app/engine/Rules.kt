package com.fitplan.app.engine

import kotlinx.serialization.Serializable

/**
 * Tunable program rules. Defaults follow current hypertrophy research; the remote config
 * may override individual values (validated and clamped in [sanitized]).
 */
@Serializable
data class Rules(
    val volumeBeginner: Int = 10,
    val volumeIntermediate: Int = 13,
    val volumeAdvanced: Int = 16,
    val emphasisBonus: Int = 4,
    val maxWeeklySets: Int = 20,
    val minorTargetBeginner: Int = 6,
    val minorTarget: Int = 8,
    val maxSetsPerExercise: Int = 5,
    val maxSetsPerGroupPerSession: Int = 10,
    val deloadBeginner: Int = 7,
    val deloadIntermediate: Int = 6,
    val deloadAdvanced: Int = 5,
    val restCompoundSec: Int = 150,
    val restIsolationSec: Int = 90,
    val restCompoundShortSec: Int = 120,
    val restIsolationShortSec: Int = 75,
    val warmupMinutes: Int = 5,
) {
    fun sanitized(): Rules = copy(
        volumeBeginner = volumeBeginner.coerceIn(6, 16),
        volumeIntermediate = volumeIntermediate.coerceIn(8, 18),
        volumeAdvanced = volumeAdvanced.coerceIn(10, 20),
        emphasisBonus = emphasisBonus.coerceIn(0, 8),
        maxWeeklySets = maxWeeklySets.coerceIn(12, 24),
        minorTargetBeginner = minorTargetBeginner.coerceIn(2, 12),
        minorTarget = minorTarget.coerceIn(2, 14),
        maxSetsPerExercise = maxSetsPerExercise.coerceIn(3, 6),
        maxSetsPerGroupPerSession = maxSetsPerGroupPerSession.coerceIn(6, 12),
        deloadBeginner = deloadBeginner.coerceIn(4, 10),
        deloadIntermediate = deloadIntermediate.coerceIn(4, 10),
        deloadAdvanced = deloadAdvanced.coerceIn(3, 8),
        restCompoundSec = restCompoundSec.coerceIn(90, 240),
        restIsolationSec = restIsolationSec.coerceIn(45, 150),
        restCompoundShortSec = restCompoundShortSec.coerceIn(75, 180),
        restIsolationShortSec = restIsolationShortSec.coerceIn(45, 120),
        warmupMinutes = warmupMinutes.coerceIn(3, 10),
    )
}
