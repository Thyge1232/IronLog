package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

private const val EXERCISE_REST_PREFIX = "rest_seconds_exercise_"

// AC10: SYSTEM is the default; the override exists for gym lighting.
enum class ThemeMode { SYSTEM, LIGHT, DARK }

// UX-29b: optional backup reminder cadence; EVERY_14_DAYS matches legacy BACKUP_DUE_DAYS.
enum class BackupReminderCadence(val days: Int?) {
    OFF(null),
    EVERY_14_DAYS(14),
    EVERY_30_DAYS(30)
}

data class UserPreferences(
    val startDate: LocalDate?,
    val nextWorkoutIndex: Int,
    val hasSeenAiDisclaimer: Boolean,
    val isTimerSoundEnabled: Boolean = true,
    val restTimerSeconds: Int = 180,
    val isTimerBeepEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hiddenMuscleGroups: Set<MuscleGroup> = emptySet(),
    // Mirrors lastBackupAt so WorkoutSessionViewModel needs no second init{} collector (rule 10).
    val lastBackupAt: Long? = null,
    // Vibrate is on by default (silent tactile cue); keepScreenAwake is opt-in (battery impact).
    val isTimerVibrateEnabled: Boolean = true,
    val keepScreenAwakeDuringWorkout: Boolean = false,
    val backupReminderCadence: BackupReminderCadence = BackupReminderCadence.EVERY_14_DAYS,
    val autoBackupFolderUri: String? = null,
    val autoBackupFolderName: String? = null,
    val autoBackupAfterWorkout: Boolean = false,
    val plate25KgEnabled: Boolean = false,
    val plate125KgEnabled: Boolean = true,
    val postPeakStraightSetsDropPct: Int = 10
)



@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val TIMER_SOUND_ENABLED_KEY = booleanPreferencesKey("timer_sound_enabled")
    private val TIMER_BEEP_ENABLED_KEY = booleanPreferencesKey("timer_beep_enabled")
    private val TIMER_VIBRATE_ENABLED_KEY = booleanPreferencesKey("timer_vibrate_enabled")
    private val KEEP_SCREEN_AWAKE_KEY = booleanPreferencesKey("keep_screen_awake_during_workout")
    private val TIMER_DEADLINE_KEY = longPreferencesKey("timer_deadline_ms")
    private val TIMER_TOTAL_SECONDS_KEY = intPreferencesKey("timer_total_seconds")
    private val TIMER_NEXT_SET_EXERCISE_KEY = stringPreferencesKey("timer_next_set_exercise_name")
    private val TIMER_NEXT_SET_NUMBER_KEY = intPreferencesKey("timer_next_set_number")
    private val TIMER_NEXT_SET_IS_BACKOFF_KEY = booleanPreferencesKey("timer_next_set_is_backoff")
    private val TIMER_NEXT_SET_WEIGHT_KG_KEY = doublePreferencesKey("timer_next_set_weight_kg")
    private val TIMER_NEXT_SET_REPS_KEY = intPreferencesKey("timer_next_set_reps")
    private val TIMER_NEXT_SET_RPE_KEY = floatPreferencesKey("timer_next_set_rpe")
    private val PLATE_25KG_ENABLED_KEY = booleanPreferencesKey("plate_25kg_enabled")
    private val PLATE_125KG_ENABLED_KEY = booleanPreferencesKey("plate_125kg_enabled")
    private val POST_PEAK_STRAIGHT_SETS_DROP_PCT_KEY = intPreferencesKey("post_peak_straight_sets_drop_pct")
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
    private val AI_IMPORT_UNDO_KEY = stringPreferencesKey("ai_import_undo_json")
    private val DATA_SEEDED_KEY = booleanPreferencesKey("data_seeded")
    private val ASKED_NOTIFICATION_PERMISSION_KEY = booleanPreferencesKey("asked_notification_permission")
    private val BACKUP_REMINDER_CADENCE_KEY = stringPreferencesKey("backup_reminder_cadence")
    private val AUTO_BACKUP_FOLDER_URI_KEY = stringPreferencesKey("auto_backup_folder_uri")
    private val AUTO_BACKUP_FOLDER_NAME_KEY = stringPreferencesKey("auto_backup_folder_name")
    private val AUTO_BACKUP_AFTER_WORKOUT_KEY = booleanPreferencesKey("auto_backup_after_workout")

    // IOException falls back to defaults for reads; exportSnapshot must not use this.
    private val prefsData: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val askedNotificationPermission: Flow<Boolean> = prefsData.map { prefs ->
        prefs[ASKED_NOTIFICATION_PERMISSION_KEY] ?: false
    }.distinctUntilChanged()

    suspend fun setAskedNotificationPermission(asked: Boolean) {
        dataStore.edit { prefs ->
            prefs[ASKED_NOTIFICATION_PERMISSION_KEY] = asked
        }
    }

    private val lastBackupAtKey = longPreferencesKey("last_backup_at")

    // B2: wall-clock millis of the last successful JSON backup; null means never.
    val lastBackupAt: Flow<Long?> = prefsData.map { prefs -> prefs[lastBackupAtKey] }.distinctUntilChanged()

    suspend fun setLastBackupAt(epochMillis: Long) {
        dataStore.edit { prefs -> prefs[lastBackupAtKey] = epochMillis }
    }

    private val lastBackupSizeBytesKey = longPreferencesKey("last_backup_size_bytes")

    // B12-05: size of the file the last verified export wrote; 0 when the provider cannot report it.
    val lastBackupSizeBytes: Flow<Long?> =
        prefsData.map { prefs -> prefs[lastBackupSizeBytesKey] }.distinctUntilChanged()

    suspend fun setLastBackupSizeBytes(bytes: Long) {
        dataStore.edit { prefs -> prefs[lastBackupSizeBytesKey] = bytes }
    }

    val backupReminderCadence: Flow<BackupReminderCadence> = prefsData.map { prefs ->
        parseBackupReminderCadence(prefs[BACKUP_REMINDER_CADENCE_KEY])
    }.distinctUntilChanged()

    val autoBackupFolderUri: Flow<String?> =
        prefsData.map { prefs -> prefs[AUTO_BACKUP_FOLDER_URI_KEY] }.distinctUntilChanged()

    val autoBackupFolderName: Flow<String?> =
        prefsData.map { prefs -> prefs[AUTO_BACKUP_FOLDER_NAME_KEY] }.distinctUntilChanged()

    val autoBackupAfterWorkout: Flow<Boolean> =
        prefsData.map { prefs -> prefs[AUTO_BACKUP_AFTER_WORKOUT_KEY] ?: false }.distinctUntilChanged()

    suspend fun setBackupReminderCadence(cadence: BackupReminderCadence) {
        dataStore.edit { prefs -> prefs[BACKUP_REMINDER_CADENCE_KEY] = cadence.name }
    }

    suspend fun setAutoBackupFolder(uri: String, displayName: String) {
        dataStore.edit { prefs ->
            prefs[AUTO_BACKUP_FOLDER_URI_KEY] = uri
            prefs[AUTO_BACKUP_FOLDER_NAME_KEY] = displayName
        }
    }

    suspend fun clearAutoBackupFolder() {
        dataStore.edit { prefs ->
            prefs.remove(AUTO_BACKUP_FOLDER_URI_KEY)
            prefs.remove(AUTO_BACKUP_FOLDER_NAME_KEY)
            prefs[AUTO_BACKUP_AFTER_WORKOUT_KEY] = false
        }
    }

    suspend fun setAutoBackupAfterWorkout(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[AUTO_BACKUP_AFTER_WORKOUT_KEY] = enabled }
    }

    private fun parseBackupReminderCadence(raw: String?): BackupReminderCadence =
        raw?.let { runCatching { BackupReminderCadence.valueOf(it) }.getOrNull() }
            ?: BackupReminderCadence.EVERY_14_DAYS


    val userPreferencesFlow: Flow<UserPreferences> = prefsData.map { preferences ->
        val dateString = preferences[START_DATE_KEY]
        val hiddenSet = preferences[HIDDEN_MUSCLE_GROUPS_KEY] ?: emptySet()
        val hiddenMuscles = hiddenSet.mapNotNull {
            runCatching { MuscleGroup.valueOf(it) }.getOrNull()
        }.toSet()

        UserPreferences(
            startDate = dateString?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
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
            lastBackupAt = preferences[lastBackupAtKey],
            isTimerVibrateEnabled = preferences[TIMER_VIBRATE_ENABLED_KEY] ?: true,
            keepScreenAwakeDuringWorkout = preferences[KEEP_SCREEN_AWAKE_KEY] ?: false,
            backupReminderCadence = parseBackupReminderCadence(preferences[BACKUP_REMINDER_CADENCE_KEY]),
            autoBackupFolderUri = preferences[AUTO_BACKUP_FOLDER_URI_KEY],
            autoBackupFolderName = preferences[AUTO_BACKUP_FOLDER_NAME_KEY],
            autoBackupAfterWorkout = preferences[AUTO_BACKUP_AFTER_WORKOUT_KEY] ?: false,
            plate25KgEnabled = preferences[PLATE_25KG_ENABLED_KEY] ?: false,
            plate125KgEnabled = preferences[PLATE_125KG_ENABLED_KEY] ?: true,
            postPeakStraightSetsDropPct = preferences[POST_PEAK_STRAIGHT_SETS_DROP_PCT_KEY]
                ?.let(::normalizePostPeakDropPct)
                ?: DEFAULT_POST_PEAK_DROP_PCT
        )
    }.distinctUntilChanged()

    suspend fun exportSnapshot(): PreferencesSnapshot =
        dataStore.data.first().let { p ->
            PreferencesSnapshot(
                hiddenMuscleGroups = (p[HIDDEN_MUSCLE_GROUPS_KEY] ?: emptySet()).toList(),
                favoriteExerciseIds = (p[FAVORITE_EXERCISES_KEY]
                    ?: emptySet()).mapNotNull { it.toLongOrNull() },
                timerSoundEnabled = p[TIMER_SOUND_ENABLED_KEY] ?: true,
                hasSeenAiDisclaimer = p[HAS_SEEN_AI_DISCLAIMER_KEY] ?: false,
                nextWorkoutIndex = p[NEXT_WORKOUT_INDEX_KEY] ?: 0,
                startDate = p[START_DATE_KEY],
                pinnedKeyLiftIds = (p[PINNED_KEY_LIFT_IDS] ?: emptySet()).mapNotNull { it.toLongOrNull() },
                restTimerSeconds = p[REST_TIMER_SECONDS_KEY],
                aiSelectedExercises = (p[AI_SELECTED_EXERCISES] ?: emptySet()).mapNotNull { it.toLongOrNull() },
                timerBeepEnabled = p[TIMER_BEEP_ENABLED_KEY],
                themeMode = p[THEME_MODE_KEY],
                volumeCockpitEnabled = null,
                exerciseRestSeconds = p.asMap().entries.mapNotNull { (key, value) ->
                    val name = key.name
                    if (!name.startsWith(EXERCISE_REST_PREFIX) || value !is Int) return@mapNotNull null
                    name.removePrefix(EXERCISE_REST_PREFIX).toLongOrNull()?.let { it to value }
                }.toMap(),
                timerVibrateEnabled = p[TIMER_VIBRATE_ENABLED_KEY],
                keepScreenAwakeDuringWorkout = p[KEEP_SCREEN_AWAKE_KEY],
                backupReminderCadence = p[BACKUP_REMINDER_CADENCE_KEY]
            )
        }

    suspend fun importSnapshot(s: PreferencesSnapshot) {
        dataStore.edit { p ->
            p[HIDDEN_MUSCLE_GROUPS_KEY] = s.hiddenMuscleGroups.toSet()
            p[FAVORITE_EXERCISES_KEY] = s.favoriteExerciseIds.map { it.toString() }.toSet()
            p[TIMER_SOUND_ENABLED_KEY] = s.timerSoundEnabled
            p[HAS_SEEN_AI_DISCLAIMER_KEY] = s.hasSeenAiDisclaimer
            p[NEXT_WORKOUT_INDEX_KEY] = s.nextWorkoutIndex
            val startDate = s.startDate?.takeIf { runCatching { LocalDate.parse(it) }.isSuccess }
            if (startDate != null) p[START_DATE_KEY] = startDate else p.remove(START_DATE_KEY)
            // A null field means the backup predates it; keeping the phone's value would mix two databases.
            if (s.pinnedKeyLiftIds != null) {
                p[PINNED_KEY_LIFT_IDS] = s.pinnedKeyLiftIds.map { id -> id.toString() }.toSet()
            } else {
                p.remove(PINNED_KEY_LIFT_IDS)
            }
            if (s.restTimerSeconds != null) {
                p[REST_TIMER_SECONDS_KEY] = s.restTimerSeconds.coerceIn(30, 600)
            } else {
                p.remove(REST_TIMER_SECONDS_KEY)
            }
            if (s.aiSelectedExercises != null) {
                p[AI_SELECTED_EXERCISES] = s.aiSelectedExercises.map { id -> id.toString() }.toSet()
            } else {
                p.remove(AI_SELECTED_EXERCISES)
            }
            if (s.timerBeepEnabled != null) {
                p[TIMER_BEEP_ENABLED_KEY] = s.timerBeepEnabled
            } else {
                p.remove(TIMER_BEEP_ENABLED_KEY)
            }
            if (s.timerVibrateEnabled != null) {
                p[TIMER_VIBRATE_ENABLED_KEY] = s.timerVibrateEnabled
            } else {
                p.remove(TIMER_VIBRATE_ENABLED_KEY)
            }
            if (s.keepScreenAwakeDuringWorkout != null) {
                p[KEEP_SCREEN_AWAKE_KEY] = s.keepScreenAwakeDuringWorkout
            } else {
                p.remove(KEEP_SCREEN_AWAKE_KEY)
            }
            if (s.themeMode != null) p[THEME_MODE_KEY] = s.themeMode else p.remove(THEME_MODE_KEY)
            val cadence = s.backupReminderCadence
                ?.takeIf { runCatching { BackupReminderCadence.valueOf(it) }.isSuccess }
            if (cadence != null) {
                p[BACKUP_REMINDER_CADENCE_KEY] = cadence
            } else {
                p.remove(BACKUP_REMINDER_CADENCE_KEY)
            }
            p.asMap().keys
                .filter { it.name.startsWith(EXERCISE_REST_PREFIX) }
                .forEach { p.remove(it) }
            s.exerciseRestSeconds.orEmpty().forEach { (exerciseId, seconds) ->
                p[exerciseRestKey(exerciseId)] = seconds.coerceIn(30, 600)
            }
            // A restored timer would count down against a session from the old database.
            p.remove(SESSION_START_TIME_KEY)
            p.remove(SESSION_START_DATE_KEY)
            p.remove(TIMER_DEADLINE_KEY)
            p.remove(TIMER_TOTAL_SECONDS_KEY)
            clearNextSetKeys(p)
            // The undo snapshot points at row ids from the database that was just replaced.
            p.remove(AI_IMPORT_UNDO_KEY)
            p[DATA_SEEDED_KEY] = true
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
        val date = prefs[SESSION_START_DATE_KEY]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (time != null && date != null) time to date else null
    }.distinctUntilChanged()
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
    }.distinctUntilChanged()

    suspend fun clearTimerDeadline() {
        dataStore.edit { prefs ->
            prefs.remove(TIMER_DEADLINE_KEY)
        }
    }

    fun getTimerTotalSeconds(): Flow<Int?> = prefsData.map { prefs ->
        prefs[TIMER_TOTAL_SECONDS_KEY]
    }.distinctUntilChanged()

    suspend fun saveTimerSession(deadlineMs: Long, totalSeconds: Int) {
        dataStore.edit { prefs ->
            prefs[TIMER_DEADLINE_KEY] = deadlineMs
            prefs[TIMER_TOTAL_SECONDS_KEY] = totalSeconds
        }
    }

    suspend fun clearTimerSession() {
        dataStore.edit { prefs ->
            prefs.remove(TIMER_DEADLINE_KEY)
            prefs.remove(TIMER_TOTAL_SECONDS_KEY)
            clearNextSetKeys(prefs)
        }
    }

    suspend fun saveTimerNextSetSnapshot(snapshot: TimerNextSetSnapshot) {
        dataStore.edit { prefs ->
            prefs[TIMER_NEXT_SET_EXERCISE_KEY] = snapshot.exerciseName
            prefs[TIMER_NEXT_SET_NUMBER_KEY] = snapshot.setNumber
            prefs[TIMER_NEXT_SET_IS_BACKOFF_KEY] = snapshot.isBackoff
            prefs[TIMER_NEXT_SET_WEIGHT_KG_KEY] = snapshot.weightKg
            prefs[TIMER_NEXT_SET_REPS_KEY] = snapshot.reps
            val rpe = snapshot.rpe
            if (rpe != null) {
                prefs[TIMER_NEXT_SET_RPE_KEY] = rpe
            } else {
                prefs.remove(TIMER_NEXT_SET_RPE_KEY)
            }
        }
    }

    fun getTimerNextSetSnapshot(): Flow<TimerNextSetSnapshot?> = prefsData.map { prefs ->
        val exerciseName = prefs[TIMER_NEXT_SET_EXERCISE_KEY] ?: return@map null
        val setNumber = prefs[TIMER_NEXT_SET_NUMBER_KEY] ?: return@map null
        val isBackoff = prefs[TIMER_NEXT_SET_IS_BACKOFF_KEY] ?: false
        val weightKg = prefs[TIMER_NEXT_SET_WEIGHT_KG_KEY] ?: return@map null
        val reps = prefs[TIMER_NEXT_SET_REPS_KEY] ?: return@map null
        TimerNextSetSnapshot(
            exerciseName = exerciseName,
            setNumber = setNumber,
            isBackoff = isBackoff,
            weightKg = weightKg,
            reps = reps,
            rpe = prefs[TIMER_NEXT_SET_RPE_KEY]
        )
    }.distinctUntilChanged()

    suspend fun clearTimerNextSetSnapshot() {
        dataStore.edit { prefs ->
            clearNextSetKeys(prefs)
        }
    }

    private fun clearNextSetKeys(prefs: MutablePreferences) {
        prefs.remove(TIMER_NEXT_SET_EXERCISE_KEY)
        prefs.remove(TIMER_NEXT_SET_NUMBER_KEY)
        prefs.remove(TIMER_NEXT_SET_IS_BACKOFF_KEY)
        prefs.remove(TIMER_NEXT_SET_WEIGHT_KG_KEY)
        prefs.remove(TIMER_NEXT_SET_REPS_KEY)
        prefs.remove(TIMER_NEXT_SET_RPE_KEY)
    }

    suspend fun setPlate25KgEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[PLATE_25KG_ENABLED_KEY] = enabled }
    }

    suspend fun setPlate125KgEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[PLATE_125KG_ENABLED_KEY] = enabled }
    }

    suspend fun setPostPeakStraightSetsDropPct(pct: Int) {
        val normalized = normalizePostPeakDropPct(pct)
        dataStore.edit { prefs -> prefs[POST_PEAK_STRAIGHT_SETS_DROP_PCT_KEY] = normalized }
    }

    private fun normalizePostPeakDropPct(pct: Int): Int =
        VALID_POST_PEAK_DROP_PCTS.minBy { abs(it - pct) }

    private companion object {
        const val DEFAULT_POST_PEAK_DROP_PCT = 10
        val VALID_POST_PEAK_DROP_PCTS = listOf(0, 5, 10, 15)
    }
    fun getAiSelectedExercises(): Flow<Set<Long>> = prefsData.map { prefs ->
        prefs[AI_SELECTED_EXERCISES]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }.distinctUntilChanged()

    /** Null means the key was never written; an empty set means the user cleared every lift. */
    fun getPinnedKeyLiftIds(): Flow<Set<Long>?> = prefsData.map { prefs ->
        prefs[PINNED_KEY_LIFT_IDS]?.mapNotNull { it.toLongOrNull() }?.toSet()
    }.distinctUntilChanged()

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

    suspend fun setHiddenMuscleGroups(hidden: Set<MuscleGroup>) {
        dataStore.edit { prefs ->
            prefs[HIDDEN_MUSCLE_GROUPS_KEY] = hidden.map { it.name }.toSet()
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














    /** The last AI import's undo snapshot as JSON; null once undone, dismissed or never made. */
    val aiImportUndoJson: Flow<String?> =
        prefsData.map { prefs -> prefs[AI_IMPORT_UNDO_KEY] }.distinctUntilChanged()

    suspend fun saveAiImportUndoJson(json: String) {
        dataStore.edit { prefs -> prefs[AI_IMPORT_UNDO_KEY] = json }
    }

    suspend fun clearAiImportUndo() {
        dataStore.edit { prefs -> prefs.remove(AI_IMPORT_UNDO_KEY) }
    }

    /** True once the first-run seed has run, so deleting a seeded program does not bring it back. */
    suspend fun isDataSeeded(): Boolean = prefsData.first()[DATA_SEEDED_KEY] ?: false

    suspend fun markDataSeeded() {
        dataStore.edit { prefs -> prefs[DATA_SEEDED_KEY] = true }
    }

    private fun exerciseRestKey(exerciseId: Long) = intPreferencesKey("$EXERCISE_REST_PREFIX$exerciseId")

    /** Rest length chosen for one exercise; null falls back to the global [setRestTimerSeconds]. */
    fun getExerciseRestSeconds(exerciseId: Long): Flow<Int?> =
        prefsData.map { prefs -> prefs[exerciseRestKey(exerciseId)] }.distinctUntilChanged()

    /** All per-exercise rest overrides in one map so callers avoid opening a flow per exercise. */
    fun observeAllExerciseRestSeconds(): Flow<Map<Long, Int>> = prefsData.map { prefs ->
        prefs.asMap().entries.mapNotNull { (key, value) ->
            val name = key.name
            if (!name.startsWith(EXERCISE_REST_PREFIX) || value !is Int) return@mapNotNull null
            name.removePrefix(EXERCISE_REST_PREFIX).toLongOrNull()?.let { it to value }
        }.toMap()
    }.distinctUntilChanged()

    suspend fun setExerciseRestSeconds(exerciseId: Long, seconds: Int) {
        dataStore.edit { prefs -> prefs[exerciseRestKey(exerciseId)] = seconds.coerceIn(30, 600) }
    }

    // AC3/AC4: clamped because a restored backup or an older build can be out of range.
    suspend fun setRestTimerSeconds(seconds: Int) {
        dataStore.edit { prefs -> prefs[REST_TIMER_SECONDS_KEY] = seconds.coerceIn(30, 600) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[THEME_MODE_KEY] = mode.name }
    }

    suspend fun setTimerSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[TIMER_SOUND_ENABLED_KEY] = enabled }
    }

    suspend fun setTimerBeepEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[TIMER_BEEP_ENABLED_KEY] = enabled }
    }

    suspend fun setTimerVibrateEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[TIMER_VIBRATE_ENABLED_KEY] = enabled }
    }

    suspend fun setKeepScreenAwakeDuringWorkout(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEEP_SCREEN_AWAKE_KEY] = enabled }
    }
    fun getFavoriteExerciseIds(): Flow<Set<Long>> = prefsData.map { prefs ->
        prefs[FAVORITE_EXERCISES_KEY]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }.distinctUntilChanged()
    suspend fun toggleFavoriteExercise(id: Long) {
        dataStore.edit { prefs ->
            val current = prefs[FAVORITE_EXERCISES_KEY] ?: emptySet()
            val key = id.toString()
            prefs[FAVORITE_EXERCISES_KEY] = if (current.contains(key)) current - key else current + key
        }
    }

}
