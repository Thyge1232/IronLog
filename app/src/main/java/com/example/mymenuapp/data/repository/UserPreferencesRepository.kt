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
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

/**
 * AC10: what the app should follow when choosing light or dark.
 *
 * SYSTEM is the default and stays it. The override exists because a gym is not a room with one
 * light level — a phone that has decided it is daytime is hard to read under a rack, and
 * Android's own per-app theme setting is buried three levels into Settings and absent before
 * API 33.
 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class UserPreferences(
    val startDate: LocalDate?,
    val nextWorkoutIndex: Int,
    val hasSeenAiDisclaimer: Boolean,
    val isTimerSoundEnabled: Boolean = true,
    /**
     * Seconds the rest timer counts down by default.
     *
     * AC3/AC4: this used to live only in `WorkoutSessionState`, set when a timer started and
     * reset to 180 on every app start — so the preset picked in the timer bar's dropdown was
     * forgotten the moment the process died. It is a setting, so it belongs here.
     */
    val restTimerSeconds: Int = 180,
    /**
     * Whether the rest timer beeps when it ends. Off by default, unlike the ducking beside it:
     * a gym phone that starts making noise on its own after an update is a change nobody asked
     * for, and the lifter may well be on a bench with headphones in.
     */
    val isTimerBeepEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hiddenMuscleGroups: Set<MuscleGroup> = emptySet(), // 👈 Tilføjet
    /**
     * Mirrors [UserPreferencesRepository.lastBackupAt], which stays as its own Flow for Settings.
     *
     * Carried here so the log screen gets it from the collector it already has. A second
     * `init{}` collector would be a Flow every WorkoutSessionViewModel test has to stub, and an
     * unstubbed one throws inside `viewModelScope` and fails a DIFFERENT test file — rule 10.
     */
    val lastBackupAt: Long? = null
)



@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val TIMER_SOUND_ENABLED_KEY = booleanPreferencesKey("timer_sound_enabled")
    private val TIMER_BEEP_ENABLED_KEY = booleanPreferencesKey("timer_beep_enabled")
    private val TIMER_DEADLINE_KEY = longPreferencesKey("timer_deadline_ms")
    private val SESSION_START_TIME_KEY = longPreferencesKey("session_start_time_ms")
    private val SESSION_START_DATE_KEY = stringPreferencesKey("session_start_date")
    private val START_DATE_KEY = stringPreferencesKey("program_start_date")
    private val NEXT_WORKOUT_INDEX_KEY = intPreferencesKey("next_workout_index")
    private val HAS_SEEN_AI_DISCLAIMER_KEY = booleanPreferencesKey("has_seen_ai_disclaimer")
    private val REST_TIMER_SECONDS_KEY = intPreferencesKey("rest_timer_seconds")
    private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
    private val AI_SELECTED_EXERCISES = stringSetPreferencesKey("ai_selected_exercises")
    private val PINNED_KEY_LIFT_IDS = stringSetPreferencesKey("pinned_key_lift_ids")

    private val HIDDEN_MUSCLE_GROUPS_KEY = stringSetPreferencesKey("hidden_muscle_groups")
    private val FAVORITE_EXERCISES_KEY = stringSetPreferencesKey("favorite_exercises")
    private val VOLUME_COCKPIT_ENABLED_KEY = booleanPreferencesKey("volume_cockpit_enabled")

    /**
     * Every read goes through here. A DataStore read IOException otherwise reaches whoever
     * collects: a crash in composition for the theme, a permanently dead `stateIn` for Settings.
     * Falling back to defaults is right for reads — [exportSnapshot] deliberately does NOT use
     * this, because a backup written from empty preferences is worse than one that fails.
     */
    private val prefsData: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    private val lastExportDestinationKey = stringPreferencesKey("last_export_destination")

    val lastExportDestination: Flow<String?> = prefsData.map { prefs ->
        prefs[lastExportDestinationKey]
    }

    suspend fun saveLastExportDestination(destination: String?) {
        dataStore.edit { prefs ->
            if (destination == null) prefs.remove(lastExportDestinationKey)
            else prefs[lastExportDestinationKey] = destination
        }
    }

    private val lastBackupAtKey = longPreferencesKey("last_backup_at")

    /**
     * When a full JSON backup last succeeded, as wall-clock millis. Null means never.
     *
     * B2. The app has no scheduled backup, no reminder and, until this key, no memory that one
     * ever happened — so the only signal a lifter had about the safety of two years of training
     * was whether they happened to remember. On 2026-08-12 an instrumented test run wiped the
     * database and the sole reason 7,799 sets survived was a manual export taken nine minutes
     * earlier, on the owner's own initiative. Nothing in the app suggested it.
     *
     * Deliberately NOT the AI export. That is a text report and cannot restore anything; counting
     * it here would let the Data card reassure someone who has no backup at all.
     *
     * Wall-clock rather than elapsed-realtime, for the reason the rest timer documents: this has
     * to survive a reboot and be rendered as a date. Being wrong by however much the user moves
     * their clock is acceptable for "roughly when"; counting from boot is not.
     */
    val lastBackupAt: Flow<Long?> = prefsData.map { prefs -> prefs[lastBackupAtKey] }

    suspend fun setLastBackupAt(epochMillis: Long) {
        dataStore.edit { prefs -> prefs[lastBackupAtKey] = epochMillis }
    }


    val userPreferencesFlow: Flow<UserPreferences> = prefsData.map { preferences ->
        val dateString = preferences[START_DATE_KEY]
        val hiddenSet = preferences[HIDDEN_MUSCLE_GROUPS_KEY] ?: emptySet()
        val hiddenMuscles = hiddenSet.mapNotNull {
            runCatching { MuscleGroup.valueOf(it) }.getOrNull()
        }.toSet()

        UserPreferences(
            startDate = dateString?.let { LocalDate.parse(it) },
            nextWorkoutIndex = preferences[NEXT_WORKOUT_INDEX_KEY] ?: 0,
            hasSeenAiDisclaimer = preferences[HAS_SEEN_AI_DISCLAIMER_KEY] ?: false,
            isTimerSoundEnabled = preferences[TIMER_SOUND_ENABLED_KEY] ?: true,
            isTimerBeepEnabled = preferences[TIMER_BEEP_ENABLED_KEY] ?: false,
            restTimerSeconds = preferences[REST_TIMER_SECONDS_KEY] ?: 180,
            // An unparseable value means a downgrade or a hand-edited store, not a crash.
            themeMode = preferences[THEME_MODE_KEY]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            hiddenMuscleGroups = hiddenMuscles,
            lastBackupAt = preferences[lastBackupAtKey]
        )
    }

    suspend fun exportSnapshot(): PreferencesSnapshot =
        dataStore.data.first().let { p ->
            PreferencesSnapshot(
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
        dataStore.edit { p ->
            p[HIDDEN_MUSCLE_GROUPS_KEY] = s.hiddenMuscleGroups.toSet()
            p[FAVORITE_EXERCISES_KEY] = s.favoriteExerciseIds.map { it.toString() }.toSet()
            p[TIMER_SOUND_ENABLED_KEY] = s.timerSoundEnabled
            p[HAS_SEEN_AI_DISCLAIMER_KEY] = s.hasSeenAiDisclaimer
            p[NEXT_WORKOUT_INDEX_KEY] = s.nextWorkoutIndex
            if (s.startDate != null) p[START_DATE_KEY] = s.startDate else p.remove(START_DATE_KEY)
        }
    }

    suspend fun saveSessionStart(time: Long, date: LocalDate) {
        dataStore.edit { prefs ->
            prefs[SESSION_START_TIME_KEY] = time
            prefs[SESSION_START_DATE_KEY] = date.toString()
        }
    }

    fun getSessionStart(): Flow<Pair<Long, LocalDate>?> = prefsData.map { prefs ->
        val time = prefs[SESSION_START_TIME_KEY]
        val dateString = prefs[SESSION_START_DATE_KEY]
        if (time != null && dateString != null) {
            time to LocalDate.parse(dateString)
        } else null
    }
    suspend fun clearSessionStart() {
        dataStore.edit { prefs ->
            prefs.remove(SESSION_START_TIME_KEY)
            prefs.remove(SESSION_START_DATE_KEY)
        }
    }
    suspend fun saveTimerDeadline(deadlineMs: Long) {
        dataStore.edit { prefs ->
            prefs[TIMER_DEADLINE_KEY] = deadlineMs
        }
    }

    fun getTimerDeadline(): Flow<Long?> = prefsData.map { prefs ->
        prefs[TIMER_DEADLINE_KEY]
    }

    suspend fun clearTimerDeadline() {
        dataStore.edit { prefs ->
            prefs.remove(TIMER_DEADLINE_KEY)
        }
    }
    fun getAiSelectedExercises(): Flow<Set<Long>> = prefsData.map { prefs ->
        prefs[AI_SELECTED_EXERCISES]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }

    fun getPinnedKeyLiftIds(): Flow<Set<Long>> = prefsData.map { prefs ->
        prefs[PINNED_KEY_LIFT_IDS]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }

    suspend fun savePinnedKeyLiftIds(ids: Set<Long>) {
        dataStore.edit { prefs ->
            prefs[PINNED_KEY_LIFT_IDS] = ids.map { it.toString() }.toSet()
        }
    }

    suspend fun toggleMuscleVisibility(muscle: MuscleGroup) {
        dataStore.edit { prefs ->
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
        dataStore.edit { prefs ->
            prefs[AI_SELECTED_EXERCISES] = ids.map { it.toString() }.toSet()
        }
    }

    suspend fun setHasSeenAiDisclaimer(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[HAS_SEEN_AI_DISCLAIMER_KEY] = seen
        }
    }














    /**
     * The rest timer's default length. Clamped rather than trusted: the settings screen offers
     * a fixed list, but a value read back from a restored backup or an older build is outside
     * this function's control, and a zero-second rest timer is not a setting anyone chose.
     */
    suspend fun setRestTimerSeconds(seconds: Int) {
        dataStore.edit { prefs -> prefs[REST_TIMER_SECONDS_KEY] = seconds.coerceIn(30, 600) }
    }

    /**
     * Whether the rest timer ducks music when it finishes.
     *
     * The preference was already read — `WorkoutTimerService` collects it and uses it to decide
     * whether to take audio focus — but nothing could write it, so it was permanently true.
     * This is the missing half, not a new feature.
     */
    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[THEME_MODE_KEY] = mode.name }
    }

    suspend fun setTimerSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[TIMER_SOUND_ENABLED_KEY] = enabled }
    }

    suspend fun setTimerBeepEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[TIMER_BEEP_ENABLED_KEY] = enabled }
    }
    fun getFavoriteExerciseIds(): Flow<Set<Long>> = prefsData.map { prefs ->
        prefs[FAVORITE_EXERCISES_KEY]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }
    suspend fun toggleFavoriteExercise(id: Long) {
        dataStore.edit { prefs ->
            val current = prefs[FAVORITE_EXERCISES_KEY] ?: emptySet()
            val key = id.toString()
            prefs[FAVORITE_EXERCISES_KEY] = if (current.contains(key)) current - key else current + key
        }
    }

    /**
     * Volume Cockpit feature-flag (planens Fase 2 (4)): default ON — de gamle ark ligger bag
     * flagget én release (N+1-teardown som dateret beslutning), så et problem i cockpittet kan
     * rulles tilbage uden en app-opdatering.
     */
    val volumeCockpitEnabled: Flow<Boolean> = prefsData.map { prefs ->
        prefs[VOLUME_COCKPIT_ENABLED_KEY] ?: true
    }

    suspend fun setVolumeCockpitEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[VOLUME_COCKPIT_ENABLED_KEY] = enabled }
    }
}