package com.repunlock.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.repunlock.shared.model.CompletedSessionRecord
import com.repunlock.shared.model.StreakState
import com.repunlock.shared.model.UserPreferences
import com.repunlock.shared.model.WorkoutPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.repUnlockDataStore by preferencesDataStore(name = "repunlock_state")

@Serializable
data class PersistedAppState(
    val streak: StreakState = StreakState(),
    val customWorkouts: List<WorkoutPlan> = emptyList(),
    val sessionHistory: List<CompletedSessionRecord> = emptyList(),
    val favoriteExerciseIds: List<String> = emptyList(),
    val preferences: UserPreferences = UserPreferences()
)

class WorkoutPersistenceStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val stateKey = stringPreferencesKey("persisted_app_state_v1")

    val stateFlow: Flow<PersistedAppState> = context.repUnlockDataStore.data.map { prefs ->
        val raw = prefs[stateKey] ?: return@map PersistedAppState()
        runCatching { json.decodeFromString<PersistedAppState>(raw) }
            .getOrElse { PersistedAppState() }
    }

    suspend fun update(transform: (PersistedAppState) -> PersistedAppState) {
        context.repUnlockDataStore.edit { prefs ->
            val current = prefs[stateKey]?.let { raw ->
                runCatching { json.decodeFromString<PersistedAppState>(raw) }.getOrNull()
            } ?: PersistedAppState()
            val updated = transform(current)
            prefs[stateKey] = json.encodeToString(updated)
        }
    }
}
