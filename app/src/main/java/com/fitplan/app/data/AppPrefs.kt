package com.fitplan.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fitplan_prefs")

/** Small key/value settings stored with DataStore. Larger structures are stored as JSON strings. */
class AppPrefs(private val context: Context) {
    private val ds get() = context.dataStore

    private object K {
        val lastUpdateCheck = longPreferencesKey("last_update_check")
        val dismissedBuild = intPreferencesKey("dismissed_build")
        val profile = stringPreferencesKey("profile_json")
        val program = stringPreferencesKey("program_json")
        val remoteConfig = stringPreferencesKey("remote_config_json")
        val remoteConfigFetched = longPreferencesKey("remote_config_fetched")
        val seenMessageId = stringPreferencesKey("seen_message_id")
        val activeWorkout = stringPreferencesKey("active_workout_json")
    }

    suspend fun lastUpdateCheck(): Long = ds.data.first()[K.lastUpdateCheck] ?: 0L
    suspend fun setLastUpdateCheck(v: Long) = put(K.lastUpdateCheck, v)
    suspend fun dismissedBuild(): Int = ds.data.first()[K.dismissedBuild] ?: 0
    suspend fun setDismissedBuild(v: Int) = put(K.dismissedBuild, v)

    val profileJson: Flow<String?> = ds.data.map { it[K.profile] }
    suspend fun setProfileJson(v: String?) = putOrRemove(K.profile, v)

    val programJson: Flow<String?> = ds.data.map { it[K.program] }
    suspend fun setProgramJson(v: String?) = putOrRemove(K.program, v)

    val activeWorkoutJson: Flow<String?> = ds.data.map { it[K.activeWorkout] }
    suspend fun setActiveWorkoutJson(v: String?) = putOrRemove(K.activeWorkout, v)

    suspend fun remoteConfigJson(): String? = ds.data.first()[K.remoteConfig]
    suspend fun remoteConfigFetched(): Long = ds.data.first()[K.remoteConfigFetched] ?: 0L
    suspend fun setRemoteConfig(json: String, fetchedAt: Long) = ds.edit {
        it[K.remoteConfig] = json
        it[K.remoteConfigFetched] = fetchedAt
    }

    val seenMessageId: Flow<String?> = ds.data.map { it[K.seenMessageId] }
    suspend fun setSeenMessageId(v: String) = put(K.seenMessageId, v)

    /** Snapshot of all preferences for backup purposes. */
    suspend fun exportAll(): Map<String, String> =
        ds.data.first().asMap().mapKeys { it.key.name }.mapValues { it.value.toString() }

    private suspend fun <T> put(key: Preferences.Key<T>, v: T) {
        ds.edit { it[key] = v }
    }

    private suspend fun putOrRemove(key: Preferences.Key<String>, v: String?) {
        ds.edit { if (v == null) it.remove(key) else it[key] = v }
    }
}
