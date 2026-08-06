package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.mymenuapp.data.backup.PreferencesSnapshot
import com.example.mymenuapp.data.models.MuscleGroup
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

data class UserPreferences(
    val startDate: LocalDate?,
    val nextWorkoutIndex: Int,
    val hasSeenAiDisclaimer: Boolean,
    val barbellWeight: Double,
    val isTimerSoundEnabled: Boolean = true,
    val hiddenMuscleGroups: Set<MuscleGroup> = emptySet() // 👈 Tilføjet
)



@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val TIMER_SOUND_ENABLED_KEY = booleanPreferencesKey("timer_sound_enabled")
    private val TIMER_DEADLINE_KEY = longPreferencesKey("timer_deadline_ms")
    private val SESSION_START_TIME_KEY = longPreferencesKey("session_start_time_ms")
    private val SESSION_START_DATE_KEY = stringPreferencesKey("session_start_date")
    private val START_DATE_KEY = stringPreferencesKey("program_start_date")
    private val NEXT_WORKOUT_INDEX_KEY = intPreferencesKey("next_workout_index")
    private val HAS_SEEN_AI_DISCLAIMER_KEY = booleanPreferencesKey("has_seen_ai_disclaimer")
    private val BARBELL_WEIGHT_KEY = doublePreferencesKey("barbell_weight")
    private val AI_SELECTED_EXERCISES = stringSetPreferencesKey("ai_selected_exercises")

    private val HIDDEN_MUSCLE_GROUPS_KEY = stringSetPreferencesKey("hidden_muscle_groups")
    private val FAVORITE_EXERCISES_KEY = stringSetPreferencesKey("favorite_exercises")

    private val lastExportDestinationKey = stringPreferencesKey("last_export_destination")

    val lastExportDestination: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[lastExportDestinationKey]
    }

    suspend fun saveLastExportDestination(destination: String?) {
        context.dataStore.edit { prefs ->
            if (destination == null) prefs.remove(lastExportDestinationKey)
            else prefs[lastExportDestinationKey] = destination
        }
    }


    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { preferences ->
        val dateString = preferences[START_DATE_KEY]
        val hiddenSet = preferences[HIDDEN_MUSCLE_GROUPS_KEY] ?: emptySet()
        val hiddenMuscles = hiddenSet.mapNotNull {
            runCatching { MuscleGroup.valueOf(it) }.getOrNull()
        }.toSet()

        UserPreferences(
            startDate = dateString?.let { LocalDate.parse(it) },
            nextWorkoutIndex = preferences[NEXT_WORKOUT_INDEX_KEY] ?: 0,
            hasSeenAiDisclaimer = preferences[HAS_SEEN_AI_DISCLAIMER_KEY] ?: false,
            barbellWeight = preferences[BARBELL_WEIGHT_KEY] ?: 20.0,
            isTimerSoundEnabled = preferences[TIMER_SOUND_ENABLED_KEY] ?: true,
            hiddenMuscleGroups = hiddenMuscles
        )
    }

    suspend fun exportSnapshot(): PreferencesSnapshot =
        context.dataStore.data.first().let { p ->
            PreferencesSnapshot(
                barbellWeight = p[BARBELL_WEIGHT_KEY] ?: 20.0,
                hiddenMuscleGroups = (p[HIDDEN_MUSCLE_GROUPS_KEY] ?: emptySet()).toList(),
                favoriteExerciseIds = (p[FAVORITE_EXERCISES_KEY]
                    ?: emptySet()).mapNotNull { it.toLongOrNull() },
                timerSoundEnabled = p[TIMER_SOUND_ENABLED_KEY] ?: true,
                hasSeenAiDisclaimer = p[HAS_SEEN_AI_DISCLAIMER_KEY] ?: false,
                nextWorkoutIndex = p[NEXT_WORKOUT_INDEX_KEY] ?: 0,
                startDate = p[START_DATE_KEY]
            )
        }

    suspend fun importSnapshot(s: PreferencesSnapshot) {
        context.dataStore.edit { p ->
            p[BARBELL_WEIGHT_KEY] = s.barbellWeight
            p[HIDDEN_MUSCLE_GROUPS_KEY] = s.hiddenMuscleGroups.toSet()
            p[FAVORITE_EXERCISES_KEY] = s.favoriteExerciseIds.map { it.toString() }.toSet()
            p[TIMER_SOUND_ENABLED_KEY] = s.timerSoundEnabled
            p[HAS_SEEN_AI_DISCLAIMER_KEY] = s.hasSeenAiDisclaimer
            p[NEXT_WORKOUT_INDEX_KEY] = s.nextWorkoutIndex
            if (s.startDate != null) p[START_DATE_KEY] = s.startDate else p.remove(START_DATE_KEY)
        }
    }

    suspend fun saveSessionStart(time: Long, date: LocalDate) {
        context.dataStore.edit { prefs ->
            prefs[SESSION_START_TIME_KEY] = time
            prefs[SESSION_START_DATE_KEY] = date.toString()
        }
    }

    fun getSessionStart(): Flow<Pair<Long, LocalDate>?> = context.dataStore.data.map { prefs ->
        val time = prefs[SESSION_START_TIME_KEY]
        val dateString = prefs[SESSION_START_DATE_KEY]
        if (time != null && dateString != null) {
            time to LocalDate.parse(dateString)
        } else null
    }
    suspend fun clearSessionStart() {
        context.dataStore.edit { prefs ->
            prefs.remove(SESSION_START_TIME_KEY)
            prefs.remove(SESSION_START_DATE_KEY)
        }
    }
    suspend fun saveTimerDeadline(deadlineMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[TIMER_DEADLINE_KEY] = deadlineMs
        }
    }

    fun getTimerDeadline(): Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[TIMER_DEADLINE_KEY]
    }

    suspend fun clearTimerDeadline() {
        context.dataStore.edit { prefs ->
            prefs.remove(TIMER_DEADLINE_KEY)
        }
    }
    fun getAiSelectedExercises(): Flow<Set<Long>> = context.dataStore.data.map { prefs ->
        prefs[AI_SELECTED_EXERCISES]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }

    suspend fun toggleMuscleVisibility(muscle: MuscleGroup) {
        context.dataStore.edit { prefs ->
            val current = prefs[HIDDEN_MUSCLE_GROUPS_KEY] ?: emptySet()
            val newSet = if (current.contains(muscle.name)) {
                current - muscle.name
            } else {
                current + muscle.name
            }
            prefs[HIDDEN_MUSCLE_GROUPS_KEY] = newSet
        }
    }

    suspend fun saveAiSelectedExercises(ids: Set<Long>) {
        context.dataStore.edit { prefs ->
            prefs[AI_SELECTED_EXERCISES] = ids.map { it.toString() }.toSet()
        }
    }

    suspend fun setHasSeenAiDisclaimer(seen: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[HAS_SEEN_AI_DISCLAIMER_KEY] = seen
        }
    }













    suspend fun setBarbellWeight(weight: Double) {
        context.dataStore.edit { prefs -> prefs[BARBELL_WEIGHT_KEY] = weight }
    }
    fun getFavoriteExerciseIds(): Flow<Set<Long>> = context.dataStore.data.map { prefs ->
        prefs[FAVORITE_EXERCISES_KEY]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }
    suspend fun toggleFavoriteExercise(id: Long) {
        context.dataStore.edit { prefs ->
            val current = prefs[FAVORITE_EXERCISES_KEY] ?: emptySet()
            val key = id.toString()
            prefs[FAVORITE_EXERCISES_KEY] = if (current.contains(key)) current - key else current + key
        }
    }
}