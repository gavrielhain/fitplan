package com.fitplan.app.data

import com.fitplan.app.BuildConfig
import com.fitplan.app.engine.Rules
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Exercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class RemoteMessage(val id: String, val title: String, val body: String)

@Serializable
data class RemoteConfigData(
    val version: Int = 1,
    val message: RemoteMessage? = null,
    val exercises: List<Exercise> = emptyList(),
    val rules: Rules? = null,
)

/**
 * Optional remote/config.json from the repository: a message to users, extra exercises and rule tweaks.
 * Cached locally; invalid content is ignored and safe defaults are used.
 */
class RemoteConfig(private val prefs: AppPrefs) {
    private val _data = MutableStateFlow(RemoteConfigData())
    val data: StateFlow<RemoteConfigData> = _data

    val rules: Rules get() = (_data.value.rules ?: Rules()).sanitized()

    suspend fun loadCached() {
        prefs.remoteConfigJson()?.let { apply(it) }
    }

    suspend fun refresh(force: Boolean = false) {
        if (!force && System.currentTimeMillis() - prefs.remoteConfigFetched() < 6 * 60 * 60 * 1000L) return
        val text = withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://raw.githubusercontent.com/${BuildConfig.GITHUB_REPO}/main/remote/config.json")
                val c = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000; readTimeout = 10000
                    setRequestProperty("User-Agent", "FitPlan-Android")
                }
                try {
                    if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
                } finally { c.disconnect() }
            }.getOrNull()
        } ?: return
        if (apply(text)) prefs.setRemoteConfig(text, System.currentTimeMillis())
    }

    /** Parses and validates; returns false (and keeps the previous config) if invalid. */
    private fun apply(text: String): Boolean {
        val parsed = runCatching { AppJson.decodeFromString(RemoteConfigData.serializer(), text) }.getOrNull() ?: return false
        val validExercises = parsed.exercises.filter(::valid)
        val clean = parsed.copy(
            exercises = validExercises,
            message = parsed.message?.takeIf { it.id.isNotBlank() && it.title.isNotBlank() && it.title.length <= 120 && it.body.length <= 2000 },
            rules = parsed.rules?.sanitized(),
        )
        _data.value = clean
        ExerciseLibrary.setRemoteExercises(validExercises)
        return true
    }

    private fun valid(e: Exercise): Boolean =
        e.id.matches(Regex("[a-z0-9_]{3,40}")) && e.he.isNotBlank() && e.en.isNotBlank() &&
            e.primary.isNotEmpty() && e.req.isNotEmpty() && e.setup.isNotBlank() && e.movement.isNotBlank() &&
            e.score in 1..10 && e.stretch in 0..2
}
