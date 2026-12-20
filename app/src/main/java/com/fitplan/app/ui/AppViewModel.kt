package com.fitplan.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitplan.app.FitPlanApp
import com.fitplan.app.data.db.BodyWeightEntity
import com.fitplan.app.data.db.SessionEntity
import com.fitplan.app.data.db.SetWithDate
import com.fitplan.app.model.Profile
import com.fitplan.app.model.Program
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Loaded(val profile: Profile?, val program: Program?)

/** App-wide state shared by all screens. */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val fit = app as FitPlanApp
    val repo = fit.repo

    /** null while loading from disk. */
    val loaded: StateFlow<Loaded?> = combine(repo.profile, repo.program) { p, prog -> Loaded(p, prog) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val profile: StateFlow<Profile?> = loaded.map { it?.profile }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val program: StateFlow<Program?> = loaded.map { it?.program }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeSession: StateFlow<SessionEntity?> = repo.dao.activeSession().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val sessions: StateFlow<List<SessionEntity>> = repo.dao.finishedSessions().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val allSets: StateFlow<List<SetWithDate>> = repo.dao.allFinishedSets().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val bodyWeights: StateFlow<List<BodyWeightEntity>> = repo.dao.bodyWeights().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val remote = fit.remote.data
    val seenMessageId = fit.prefs.seenMessageId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun dismissMessage(id: String) = viewModelScope.launch { fit.prefs.setSeenMessageId(id) }

    fun finishOnboarding(p: Profile, onDone: () -> Unit) = viewModelScope.launch {
        repo.regenerate(p, keepStart = false)
        onDone()
    }

    /** Saves edited questionnaire answers and rebuilds the program, keeping the week count. */
    fun updateAnswers(p: Profile, onDone: () -> Unit) = viewModelScope.launch {
        repo.regenerate(p, keepStart = true)
        onDone()
    }

    fun startWorkout(dayIndex: Int, onStarted: () -> Unit) = viewModelScope.launch {
        if (repo.dao.activeSession().first() == null) repo.startSession(dayIndex)
        onStarted()
    }

    fun regenerate(onDone: () -> Unit = {}) = viewModelScope.launch {
        val p = repo.currentProfile() ?: return@launch
        repo.regenerate(p, keepStart = true)
        onDone()
    }

    fun setUnits(u: com.fitplan.app.model.Units) = viewModelScope.launch {
        val p = repo.currentProfile() ?: return@launch
        repo.saveProfile(p.copy(units = u))
    }

    fun swap(dayIndex: Int, exerciseIndex: Int, newId: String) = viewModelScope.launch { repo.swapExercise(dayIndex, exerciseIndex, newId) }
    fun deloadNow() = viewModelScope.launch { repo.startDeloadNow() }
    fun addBodyWeight(kg: Double) = viewModelScope.launch { repo.addBodyWeight(kg) }
    fun deleteBodyWeight(b: BodyWeightEntity) = viewModelScope.launch { repo.deleteBodyWeight(b) }
    fun deleteSession(id: Long) = viewModelScope.launch { repo.deleteFinishedSession(id) }

    /** Writes a JSON backup to a user-chosen document. */
    fun exportBackup(uri: android.net.Uri, onResult: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = runCatching {
            val text = repo.exportJson()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                fit.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
            }
        }.isSuccess
        onResult(ok)
    }

    /** Restores a JSON backup (replaces current data). */
    fun importBackup(uri: android.net.Uri, onResult: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = runCatching {
            val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                fit.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            }
            repo.importJson(text)
        }.getOrDefault(false)
        onResult(ok)
    }

    fun resetAll(onDone: () -> Unit) = viewModelScope.launch { repo.resetAll(); onDone() }
}
