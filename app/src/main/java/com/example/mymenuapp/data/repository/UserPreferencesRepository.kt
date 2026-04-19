package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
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
    val isTimerSoundEnabled: Boolean = true
)



@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val TIMER_SOUND_ENABLED_KEY = booleanPreferencesKey("timer_sound_enabled")


    private val START_DATE_KEY = stringPreferencesKey("program_start_date")
    private val NEXT_WORKOUT_INDEX_KEY = intPreferencesKey("next_workout_index")
    private val HAS_SEEN_AI_DISCLAIMER_KEY = booleanPreferencesKey("has_seen_ai_disclaimer")
    private val BARBELL_WEIGHT_KEY = doublePreferencesKey("barbell_weight")
    private val ANALYTICS_BASELINE_ACTIVE = booleanPreferencesKey("analytics_baseline_active")
    private val ANALYTICS_BASELINE_DATE = longPreferencesKey("analytics_baseline_date") // epoch day

    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { preferences ->
        val dateString = preferences[START_DATE_KEY]
        UserPreferences(
            startDate = dateString?.let { LocalDate.parse(it) },
            nextWorkoutIndex = preferences[NEXT_WORKOUT_INDEX_KEY] ?: 0,
            hasSeenAiDisclaimer = preferences[HAS_SEEN_AI_DISCLAIMER_KEY] ?: false,
            barbellWeight = preferences[BARBELL_WEIGHT_KEY] ?: 20.0,
            isTimerSoundEnabled = preferences[TIMER_SOUND_ENABLED_KEY] ?: true   // <-- tilføj


        )
    }

    suspend fun setTimerSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[TIMER_SOUND_ENABLED_KEY] = enabled
        }
    }


    fun analyticsBaselineActive(): Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[ANALYTICS_BASELINE_ACTIVE] ?: false
    }

    suspend fun setAnalyticsBaselineActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[ANALYTICS_BASELINE_ACTIVE] = active
            if (active) {
                prefs[ANALYTICS_BASELINE_DATE] = LocalDate.now().toEpochDay()
            } else {
                prefs.remove(ANALYTICS_BASELINE_DATE)
            }
        }
    }

    suspend fun startProgram() {
        context.dataStore.edit { prefs ->
            prefs[START_DATE_KEY] = LocalDate.now().toString()
            prefs[NEXT_WORKOUT_INDEX_KEY] = 0
        }
    }




    suspend fun getAnalyticsBaselineDate(): LocalDate? {
        val epochDay = context.dataStore.data.map { it[ANALYTICS_BASELINE_DATE] }.let { flow ->
            var value: Long? = null
            flow.collect { value = it }
            value
        } ?: return null
        return LocalDate.ofEpochDay(epochDay)
    }




    suspend fun setHasSeenAiDisclaimer(hasSeen: Boolean) {
        context.dataStore.edit { prefs -> prefs[HAS_SEEN_AI_DISCLAIMER_KEY] = hasSeen }
    }

    suspend fun setBarbellWeight(weight: Double) {
        context.dataStore.edit { prefs -> prefs[BARBELL_WEIGHT_KEY] = weight }
    }
}