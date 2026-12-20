package com.fitplan.app.data

import androidx.room.withTransaction
import com.fitplan.app.data.db.AppDatabase
import com.fitplan.app.data.db.BodyWeightEntity
import com.fitplan.app.data.db.SessionEntity
import com.fitplan.app.data.db.SetEntity
import com.fitplan.app.engine.ProgramGenerator
import com.fitplan.app.engine.Progression
import com.fitplan.app.engine.Rules
import com.fitplan.app.engine.SetPerf
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Profile
import com.fitplan.app.model.Program
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
    coerceInputValues = true
}

@Serializable
data class Backup(
    val app: String = "FitPlan",
    val version: Int = 1,
    val exportedAt: Long,
    val profile: Profile?,
    val program: Program?,
    val sessions: List<SessionEntity>,
    val sets: List<SetEntity>,
    val bodyWeights: List<BodyWeightEntity>,
)

/** Single source of truth for profile, program and workout logs. */
class Repository(private val db: AppDatabase, private val prefs: AppPrefs, private val rules: () -> Rules) {
    val dao = db.dao()

    val profile: Flow<Profile?> = prefs.profileJson.map { s -> s?.let { runCatching { AppJson.decodeFromString(Profile.serializer(), it) }.getOrNull() } }
    val program: Flow<Program?> = prefs.programJson.map { s -> s?.let { runCatching { AppJson.decodeFromString(Program.serializer(), it) }.getOrNull() } }

    suspend fun currentProfile(): Profile? = profile.first()
    suspend fun currentProgram(): Program? = program.first()

    suspend fun saveProfile(p: Profile) = prefs.setProfileJson(AppJson.encodeToString(Profile.serializer(), p))
    suspend fun saveProgram(p: Program) = prefs.setProgramJson(AppJson.encodeToString(Program.serializer(), p))

    /** Generates a new program from the profile. Keeps the mesocycle start date when [keepStart]. */
    suspend fun regenerate(p: Profile, keepStart: Boolean = false): Program {
        val old = currentProgram()
        var prog = ProgramGenerator.generate(p, rules())
        if (keepStart && old != null) prog = prog.copy(startDate = old.startDate)
        saveProfile(p)
        saveProgram(prog)
        return prog
    }

    suspend fun swapExercise(dayIndex: Int, exerciseIndex: Int, newId: String) {
        val prog = currentProgram() ?: return
        val p = currentProfile() ?: return
        val ex = ExerciseLibrary[newId] ?: return
        val days = prog.days.toMutableList()
        val day = days.getOrNull(dayIndex) ?: return
        val list = day.exercises.toMutableList()
        val old = list.getOrNull(exerciseIndex) ?: return
        val main = exerciseIndex == 0 && ex.isCompound
        val fresh = ProgramGenerator.prescribe(ex, old.sets, old.restSec, main, p)
        list[exerciseIndex] = fresh.copy(restSec = if (ex.isCompound == old.pattern.compound) old.restSec else fresh.restSec)
        days[dayIndex] = day.copy(exercises = list)
        saveProgram(prog.copy(days = days))
    }

    suspend fun startDeloadNow() {
        val prog = currentProgram() ?: return
        saveProgram(prog.copy(manualDeloadWeek = Progression.weekIndex(prog, System.currentTimeMillis())))
    }

    /** Index of the next workout in rotation (after the last finished one). */
    suspend fun nextDayIndex(): Int {
        val prog = currentProgram() ?: return 0
        val last = dao.lastFinished() ?: return 0
        return (last.dayIndex + 1) % prog.days.size.coerceAtLeast(1)
    }

    suspend fun startSession(dayIndex: Int): Long {
        val prog = currentProgram() ?: return -1
        val day = prog.days[dayIndex]
        return dao.insertSession(
            SessionEntity(
                dayIndex = dayIndex,
                dayTitle = day.title,
                startedAt = System.currentTimeMillis(),
                isDeload = Progression.deloadWeek(prog, System.currentTimeMillis()),
            )
        )
    }

    /** Logs a set and returns it (with PR flag computed against all previous sessions). */
    suspend fun logSet(sessionId: Long, exerciseId: String, order: Int, setIndex: Int, weightKg: Double, reps: Int, rir: Int?): SetEntity {
        val history = dao.historyFor(exerciseId, excludeSession = sessionId)
        val thisSession = dao.setsForSessionOnce(sessionId).filter { it.exerciseId == exerciseId }
        val prevBest = (history.map { SetPerf(it.set.weightKg, it.set.reps) } + thisSession.map { SetPerf(it.weightKg, it.reps) })
            .maxOfOrNull { Progression.score(it) }
        val score = Progression.score(SetPerf(weightKg, reps))
        val isPr = history.isNotEmpty() && prevBest != null && score > prevBest + 1e-6
        val e = SetEntity(
            sessionId = sessionId, exerciseId = exerciseId, exerciseOrder = order, setIndex = setIndex,
            weightKg = weightKg, reps = reps, rir = rir, isPr = isPr, loggedAt = System.currentTimeMillis(),
        )
        val id = dao.insertSet(e)
        return e.copy(id = id)
    }

    suspend fun deleteSet(s: SetEntity) = dao.deleteSet(s)

    suspend fun finishSession(sessionId: Long): SessionEntity? {
        val s = dao.session(sessionId) ?: return null
        val sets = dao.setsForSessionOnce(sessionId)
        if (sets.isEmpty()) {
            discardSession(sessionId)
            return null
        }
        val done = s.copy(
            finishedAt = System.currentTimeMillis(),
            totalVolumeKg = sets.sumOf { it.weightKg * it.reps },
            prCount = sets.count { it.isPr },
        )
        dao.updateSession(done)
        return done
    }

    suspend fun discardSession(sessionId: Long) {
        dao.deleteSetsOfSession(sessionId)
        dao.deleteSession(sessionId)
    }

    suspend fun deleteFinishedSession(sessionId: Long) = discardSession(sessionId)

    suspend fun lastPerformance(exerciseId: String, excludeSession: Long): List<SetPerf> =
        dao.lastSetsFor(exerciseId, excludeSession).map { SetPerf(it.weightKg, it.reps, it.rir) }

    suspend fun addBodyWeight(kg: Double) = dao.insertBodyWeight(BodyWeightEntity(date = System.currentTimeMillis(), kg = kg))
    suspend fun deleteBodyWeight(b: BodyWeightEntity) = dao.deleteBodyWeight(b)

    /** Deletes everything stored locally (history, profile, program). */
    suspend fun resetAll() {
        db.runInTransactionSuspend {
            dao.clearSets(); dao.clearSessions(); dao.clearBodyWeights()
        }
        prefs.setActiveWorkoutJson(null)
        prefs.setProgramJson(null)
        prefs.setProfileJson(null)
    }

    // ---- Backup ----
    suspend fun exportJson(): String = AppJson.encodeToString(
        Backup.serializer(),
        Backup(
            exportedAt = System.currentTimeMillis(),
            profile = currentProfile(),
            program = currentProgram(),
            sessions = dao.allSessions(),
            sets = dao.allSets(),
            bodyWeights = dao.allBodyWeights(),
        ),
    )

    /** Replaces all data with the backup. Returns false if the file is not a valid FitPlan backup. */
    suspend fun importJson(text: String): Boolean {
        val b = runCatching { AppJson.decodeFromString(Backup.serializer(), text) }.getOrNull() ?: return false
        if (b.app != "FitPlan") return false
        db.runInTransactionSuspend {
            dao.clearSets(); dao.clearSessions(); dao.clearBodyWeights()
            dao.insertSessions(b.sessions); dao.insertSets(b.sets); dao.insertBodyWeights(b.bodyWeights)
        }
        b.profile?.let { saveProfile(it) }
        b.program?.let { saveProgram(it) }
        return true
    }
}

private suspend fun AppDatabase.runInTransactionSuspend(block: suspend () -> Unit) {
    withTransaction { block() }
}
