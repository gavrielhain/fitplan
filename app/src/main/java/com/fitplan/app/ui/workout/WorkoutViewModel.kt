package com.fitplan.app.ui.workout

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitplan.app.FitPlanApp
import com.fitplan.app.data.AppJson
import com.fitplan.app.data.db.SessionEntity
import com.fitplan.app.data.db.SetEntity
import com.fitplan.app.engine.Progression
import com.fitplan.app.engine.SetPerf
import com.fitplan.app.engine.Target
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Exercise
import com.fitplan.app.model.PlannedExercise
import com.fitplan.app.model.Profile
import com.fitplan.app.model.ProgramDay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** In-session tweaks (swaps, skips, current exercise), persisted so the workout survives the app being killed. */
@Serializable
data class WorkoutExtras(
    val sessionId: Long,
    val subs: Map<Int, String> = emptyMap(),
    val skipped: Set<Int> = emptySet(),
    val current: Int = 0,
)

/** One exercise of the running workout. */
data class WorkoutItem(
    val order: Int,
    val planned: PlannedExercise,
    val exercise: Exercise,
    val last: List<SetPerf>,
    val target: Target,
)

data class WorkoutUi(
    val session: SessionEntity,
    val day: ProgramDay,
    val profile: Profile,
    val items: List<WorkoutItem>,
    val extras: WorkoutExtras,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModel(app: Application) : AndroidViewModel(app) {
    private val fit = app as FitPlanApp
    private val repo = fit.repo

    private val _ui = MutableStateFlow<WorkoutUi?>(null)
    val ui: StateFlow<WorkoutUi?> = _ui.asStateFlow()

    /** A PR just logged (exercise name), shown as a celebration. */
    private val _pr = MutableStateFlow<String?>(null)
    val pr: StateFlow<String?> = _pr.asStateFlow()

    private val sessionId = MutableStateFlow<Long?>(null)
    val sets: StateFlow<List<SetEntity>> = sessionId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.dao.setsForSession(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Loads the active session (if any). Call when the screen opens. */
    fun load() = viewModelScope.launch {
        val s = repo.dao.activeSession().first() ?: run { _ui.value = null; return@launch }
        val prog = repo.currentProgram() ?: return@launch
        val profile = repo.currentProfile() ?: return@launch
        val day = prog.days.getOrNull(s.dayIndex) ?: return@launch
        val saved = fit.prefs.activeWorkoutJson.first()
            ?.let { runCatching { AppJson.decodeFromString(WorkoutExtras.serializer(), it) }.getOrNull() }
            ?.takeIf { it.sessionId == s.id } ?: WorkoutExtras(s.id)
        sessionId.value = s.id
        _ui.value = build(s, day, profile, saved)
    }

    private suspend fun build(s: SessionEntity, day: ProgramDay, profile: Profile, extras: WorkoutExtras): WorkoutUi {
        val items = day.exercises.mapIndexedNotNull { i, pe ->
            val id = extras.subs[i] ?: pe.exerciseId
            val ex = ExerciseLibrary[id] ?: ExerciseLibrary[pe.exerciseId] ?: return@mapIndexedNotNull null
            val last = repo.lastPerformance(ex.id, s.id)
            WorkoutItem(i, pe.copy(exerciseId = ex.id), ex, last, Progression.target(pe, ex, last, profile, s.isDeload))
        }
        return WorkoutUi(s, day, profile, items, extras)
    }

    private fun updateExtras(f: (WorkoutExtras) -> WorkoutExtras, rebuild: Boolean = false) = viewModelScope.launch {
        val u = _ui.value ?: return@launch
        val e = f(u.extras)
        fit.prefs.setActiveWorkoutJson(AppJson.encodeToString(WorkoutExtras.serializer(), e))
        _ui.value = if (rebuild) build(u.session, u.day, u.profile, e) else u.copy(extras = e)
    }

    fun select(order: Int) = updateExtras({ it.copy(current = order) })
    fun toggleSkip(order: Int) = updateExtras({ e -> e.copy(skipped = if (order in e.skipped) e.skipped - order else e.skipped + order) })
    fun substitute(order: Int, exerciseId: String) = updateExtras({ it.copy(subs = it.subs + (order to exerciseId)) }, rebuild = true)

    fun logSet(item: WorkoutItem, weightKg: Double, reps: Int, rir: Int?, onLogged: (SetEntity) -> Unit) = viewModelScope.launch {
        val u = _ui.value ?: return@launch
        val done = sets.value.count { it.exerciseOrder == item.order }
        val e = repo.logSet(u.session.id, item.exercise.id, item.order, done, weightKg, reps, rir)
        if (e.isPr) _pr.value = item.exercise.he
        onLogged(e)
    }

    fun deleteSet(s: SetEntity) = viewModelScope.launch { repo.deleteSet(s) }
    fun clearPr() { _pr.value = null }

    fun finish(onDone: (SessionEntity?) -> Unit) = viewModelScope.launch {
        val u = _ui.value ?: return@launch
        val s = repo.finishSession(u.session.id)
        fit.prefs.setActiveWorkoutJson(null)
        onDone(s)
    }

    fun discard(onDone: () -> Unit) = viewModelScope.launch {
        val u = _ui.value ?: return@launch
        repo.discardSession(u.session.id)
        fit.prefs.setActiveWorkoutJson(null)
        onDone()
    }
}
