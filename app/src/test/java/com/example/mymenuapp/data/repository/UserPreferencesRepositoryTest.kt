package com.example.mymenuapp.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.mymenuapp.data.backup.PreferencesSnapshot
import com.example.mymenuapp.data.models.MuscleGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Exercises the real key names through an in-memory DataStore rather than a mock. */
class UserPreferencesRepositoryTest {

    private class FakeDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences
        ): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private val dataStore = FakeDataStore()
    private val repository = UserPreferencesRepository(dataStore)

    @Test
    fun `an empty store yields the documented defaults, not nulls or zeroes`() = runTest {
        val prefs = repository.userPreferencesFlow.first()

        assertNull(prefs.startDate)
        assertEquals(0, prefs.nextWorkoutIndex)
        assertEquals(false, prefs.hasSeenAiDisclaimer)
        assertEquals(180, prefs.restTimerSeconds)    // three minutes
        assertTrue(prefs.isTimerSoundEnabled)        // sound on unless turned off
        assertFalse(prefs.isTimerBeepEnabled)        // the beep is opt-in, unlike the ducking
        assertTrue(prefs.isTimerVibrateEnabled)      // tactile alert on unless turned off
        assertFalse(prefs.keepScreenAwakeDuringWorkout) // screen wake-lock is opt-in
        assertEquals(BackupReminderCadence.EVERY_14_DAYS, prefs.backupReminderCadence)
        assertNull(prefs.autoBackupFolderUri)
        assertNull(prefs.autoBackupFolderName)
        assertFalse(prefs.autoBackupAfterWorkout)
        assertFalse(prefs.plate25KgEnabled)
        assertTrue(prefs.plate125KgEnabled)
        assertEquals(10, prefs.postPeakStraightSetsDropPct)
        assertTrue(prefs.hiddenMuscleGroups.isEmpty())
    }

    @Test
    fun `askedNotificationPermission defaults to false and round-trips`() = runTest {
        assertEquals(false, repository.askedNotificationPermission.first())

        repository.setAskedNotificationPermission(true)
        assertEquals(true, repository.askedNotificationPermission.first())

        repository.setAskedNotificationPermission(false)
        assertEquals(false, repository.askedNotificationPermission.first())
    }

    @Test
    fun `the rest timer length round-trips`() = runTest {
        repository.setRestTimerSeconds(240)

        assertEquals(240, repository.userPreferencesFlow.first().restTimerSeconds)
    }

    /** AC3/AC4: a restored or older value can be out of range; the setter clamps. */
    @Test
    fun `an out-of-range rest length is clamped at both ends`() = runTest {
        repository.setRestTimerSeconds(5)
        assertEquals(30, repository.userPreferencesFlow.first().restTimerSeconds)

        repository.setRestTimerSeconds(9_999)
        assertEquals(600, repository.userPreferencesFlow.first().restTimerSeconds)
    }

    @Test
    fun `the timer sound flag round-trips, which is what it never could before`() = runTest {
        // The preference was read by WorkoutTimerService from the start; nothing could write
        // it, so it was permanently true. This test guards the half that was missing.
        repository.setTimerSoundEnabled(false)

        assertEquals(false, repository.userPreferencesFlow.first().isTimerSoundEnabled)
    }

    @Test
    fun `the beep flag round-trips and leaves the ducking flag alone`() = runTest {
        // Two adjacent switches on one card, and the names are close enough to swap by
        // accident: isTimerSoundEnabled is the DUCKING, isTimerBeepEnabled is the sound.
        repository.setTimerBeepEnabled(true)

        val prefs = repository.userPreferencesFlow.first()
        assertTrue(prefs.isTimerBeepEnabled)
        assertTrue(prefs.isTimerSoundEnabled)
    }

    @Test
    fun `the vibrate and keep-screen-awake flags round-trip independently`() = runTest {
        repository.setTimerVibrateEnabled(false)
        repository.setKeepScreenAwakeDuringWorkout(true)

        val prefs = repository.userPreferencesFlow.first()
        assertFalse(prefs.isTimerVibrateEnabled)
        assertTrue(prefs.keepScreenAwakeDuringWorkout)
    }

    @Test
    fun `toggling a favorite adds it, toggling again removes it`() = runTest {
        repository.toggleFavoriteExercise(42L)
        assertEquals(setOf(42L), repository.getFavoriteExerciseIds().first())

        repository.toggleFavoriteExercise(42L)

        assertTrue(repository.getFavoriteExerciseIds().first().isEmpty())
    }

    @Test
    fun `favorites persist independently of each other`() = runTest {
        repository.toggleFavoriteExercise(1L)
        repository.toggleFavoriteExercise(2L)

        repository.toggleFavoriteExercise(1L)

        assertEquals(setOf(2L), repository.getFavoriteExerciseIds().first())
    }

    @Test
    fun `toggling muscle visibility hides then unhides the group`() = runTest {
        repository.toggleMuscleVisibility(MuscleGroup.CALVES)
        assertEquals(setOf(MuscleGroup.CALVES), repository.userPreferencesFlow.first().hiddenMuscleGroups)

        repository.toggleMuscleVisibility(MuscleGroup.CALVES)

        assertTrue(repository.userPreferencesFlow.first().hiddenMuscleGroups.isEmpty())
    }

    @Test
    fun `an unrecognised stored muscle group name is dropped rather than crashing the whole flow`() = runTest {
        // Guards against a renamed/removed enum constant in a future version bricking
        // preferences loading for everyone who had it stored.
        repository.importSnapshot(
            PreferencesSnapshot(hiddenMuscleGroups = listOf("CHEST", "NOT_A_REAL_MUSCLE"))
        )

        val hidden = repository.userPreferencesFlow.first().hiddenMuscleGroups

        assertEquals(setOf(MuscleGroup.CHEST), hidden)
    }

    @Test
    fun `session start round-trips and can be cleared`() = runTest {
        val date = LocalDate.of(2026, 3, 14)
        repository.saveSessionStart(time = 1234L, date = date)
        assertEquals(1234L to date, repository.getSessionStart().first())

        repository.clearSessionStart()

        assertNull(repository.getSessionStart().first())
    }

    @Test
    fun `a half-written session start reports as absent rather than a partial pair`() = runTest {
        repository.saveSessionStart(time = 1234L, date = LocalDate.of(2026, 3, 14))
        repository.clearSessionStart()
        // Only the time is present now — the date half is gone.
        repository.saveTimerDeadline(999L) // unrelated write, keeps the store non-empty

        assertNull(repository.getSessionStart().first())
    }

    @Test
    fun `timer deadline round-trips and can be cleared`() = runTest {
        repository.saveTimerDeadline(5000L)
        assertEquals(5000L, repository.getTimerDeadline().first())

        repository.clearTimerDeadline()

        assertNull(repository.getTimerDeadline().first())
    }

    @Test
    fun `export then import restores every field, including a null start date`() = runTest {
        repository.toggleFavoriteExercise(7L)
        repository.toggleMuscleVisibility(MuscleGroup.CALVES)
        repository.setHasSeenAiDisclaimer(true)
        val exported = repository.exportSnapshot()

        val freshRepository = UserPreferencesRepository(FakeDataStore())
        freshRepository.importSnapshot(exported)

        val restored = freshRepository.exportSnapshot()
        assertEquals(exported, restored)
        assertNull(restored.startDate)
    }

    @Test
    fun `an unparseable stored start date reads as absent rather than crashing the flow`() = runTest {
        dataStore.updateData {
            it.toMutablePreferences().apply { this[stringPreferencesKey("program_start_date")] = "2026-02-30" }
        }

        assertNull(repository.userPreferencesFlow.first().startDate)
    }

    @Test
    fun `an unparseable session date reads as no session rather than crashing`() = runTest {
        dataStore.updateData {
            it.toMutablePreferences().apply {
                this[longPreferencesKey("session_start_time_ms")] = 1234L
                this[stringPreferencesKey("session_start_date")] = "not-a-date"
            }
        }

        assertNull(repository.getSessionStart().first())
    }

    @Test
    fun `importing a snapshot with an unreadable start date clears it instead of storing it`() = runTest {
        repository.importSnapshot(PreferencesSnapshot(startDate = "2026-01-15"))

        repository.importSnapshot(PreferencesSnapshot(startDate = "not-a-date"))

        assertNull(repository.userPreferencesFlow.first().startDate)
    }

    @Test
    fun `importing a snapshot clears the session start and timer deadline`() = runTest {
        repository.saveSessionStart(time = 1234L, date = LocalDate.of(2026, 3, 14))
        repository.saveTimerDeadline(999L)

        repository.importSnapshot(PreferencesSnapshot(startDate = "2026-01-15"))

        assertNull(repository.getSessionStart().first())
        assertNull(repository.getTimerDeadline().first())
    }

    @Test
    fun `importing a snapshot with a start date sets it, and a later null import clears it`() = runTest {
        repository.importSnapshot(PreferencesSnapshot(startDate = "2026-01-15"))
        assertEquals(LocalDate.of(2026, 1, 15), repository.userPreferencesFlow.first().startDate)

        repository.importSnapshot(PreferencesSnapshot(startDate = null))

        assertNull(repository.userPreferencesFlow.first().startDate)
    }

    @Test
    fun `ai selected exercises round-trip as a set of ids`() = runTest {
        repository.saveAiSelectedExercises(setOf(3L, 9L))

        assertEquals(setOf(3L, 9L), repository.getAiSelectedExercises().first())
    }

    @Test
    fun `pinned key lift ids round-trip as a set of ids`() = runTest {
        repository.savePinnedKeyLiftIds(setOf(1L, 5L, 12L))

        assertEquals(setOf(1L, 5L, 12L), repository.getPinnedKeyLiftIds().first())
    }

    @Test
    fun `export then import restores the six keys it used to drop`() = runTest {
        repository.savePinnedKeyLiftIds(setOf(1L, 5L))
        repository.setRestTimerSeconds(240)
        repository.saveAiSelectedExercises(setOf(2L, 9L))
        repository.setTimerBeepEnabled(true)
        repository.setTimerVibrateEnabled(false)
        repository.setKeepScreenAwakeDuringWorkout(true)
        repository.setThemeMode(ThemeMode.DARK)
        repository.setBackupReminderCadence(BackupReminderCadence.OFF)
        val exported = repository.exportSnapshot()

        val fresh = UserPreferencesRepository(FakeDataStore())
        fresh.importSnapshot(exported)

        val restored = fresh.exportSnapshot()
        assertEquals(setOf(1L, 5L), restored.pinnedKeyLiftIds?.toSet())
        assertEquals(240, restored.restTimerSeconds)
        assertEquals(setOf(2L, 9L), restored.aiSelectedExercises?.toSet())
        assertEquals(true, restored.timerBeepEnabled)
        assertEquals(false, restored.timerVibrateEnabled)
        assertEquals(true, restored.keepScreenAwakeDuringWorkout)
        assertEquals("DARK", restored.themeMode)
        assertEquals("OFF", restored.backupReminderCadence)
        assertNull(restored.volumeCockpitEnabled)
        assertEquals(setOf(1L, 5L), fresh.getPinnedKeyLiftIds().first())
        assertEquals(setOf(2L, 9L), fresh.getAiSelectedExercises().first())
        assertEquals(ThemeMode.DARK, fresh.userPreferencesFlow.first().themeMode)
        assertFalse(fresh.userPreferencesFlow.first().isTimerVibrateEnabled)
        assertTrue(fresh.userPreferencesFlow.first().keepScreenAwakeDuringWorkout)
        assertEquals(BackupReminderCadence.OFF, fresh.userPreferencesFlow.first().backupReminderCadence)
    }

    // K3:DATA-16 / R8:LOGIC-009
    @Test
    fun `an old-format snapshot clears the nullable values instead of keeping the phone's`() = runTest {
        repository.savePinnedKeyLiftIds(setOf(3L))
        repository.setRestTimerSeconds(240)
        repository.saveAiSelectedExercises(setOf(9L))
        repository.setTimerBeepEnabled(true)
        repository.setTimerVibrateEnabled(false)
        repository.setKeepScreenAwakeDuringWorkout(true)
        repository.setThemeMode(ThemeMode.DARK)
        repository.setBackupReminderCadence(BackupReminderCadence.EVERY_30_DAYS)
        val old = Json.decodeFromString(
            PreferencesSnapshot.serializer(),
            """
            {
              "hiddenMuscleGroups": [],
              "favoriteExerciseIds": [],
              "timerSoundEnabled": true,
              "hasSeenAiDisclaimer": false,
              "nextWorkoutIndex": 0
            }
            """.trimIndent()
        )

        repository.importSnapshot(old)

        assertNull(repository.getPinnedKeyLiftIds().first())
        assertEquals(180, repository.userPreferencesFlow.first().restTimerSeconds)
        assertEquals(emptySet<Long>(), repository.getAiSelectedExercises().first())
        assertFalse(repository.userPreferencesFlow.first().isTimerBeepEnabled)
        assertTrue(repository.userPreferencesFlow.first().isTimerVibrateEnabled)
        assertFalse(repository.userPreferencesFlow.first().keepScreenAwakeDuringWorkout)
        assertEquals(ThemeMode.SYSTEM, repository.userPreferencesFlow.first().themeMode)
        assertEquals(BackupReminderCadence.EVERY_14_DAYS, repository.userPreferencesFlow.first().backupReminderCadence)
    }

    // K3:DATA-16 / R8:LOGIC-009
    @Test
    fun `restoring a backup clears the AI import undo from the old database`() = runTest {
        repository.saveAiImportUndoJson("{\"appliedAtMs\":1}")

        repository.importSnapshot(PreferencesSnapshot())

        assertNull(repository.aiImportUndoJson.first())
    }

    // K3:DATA-16 / R8:LOGIC-009
    @Test
    fun `per-exercise rest lengths survive a backup round trip`() = runTest {
        repository.setExerciseRestSeconds(7L, 120)
        val exported = repository.exportSnapshot()

        val fresh = UserPreferencesRepository(FakeDataStore())
        fresh.importSnapshot(exported)

        assertEquals(mapOf(7L to 120), exported.exerciseRestSeconds)
        assertEquals(120, fresh.getExerciseRestSeconds(7L).first())
    }

    // K3:DATA-16 / R8:LOGIC-009
    @Test
    fun `a restore drops per-exercise rest lengths the backup does not carry`() = runTest {
        repository.setExerciseRestSeconds(7L, 120)
        repository.setExerciseRestSeconds(8L, 90)

        repository.importSnapshot(PreferencesSnapshot(exerciseRestSeconds = mapOf(7L to 120)))

        assertEquals(120, repository.getExerciseRestSeconds(7L).first())
        assertNull(repository.getExerciseRestSeconds(8L).first())
    }

    @Test
    fun `the AI undo snapshot survives and clears`() = runTest {
        assertNull(repository.aiImportUndoJson.first())

        repository.saveAiImportUndoJson("{\"a\":1}")
        assertEquals("{\"a\":1}", repository.aiImportUndoJson.first())

        repository.clearAiImportUndo()
        assertNull(repository.aiImportUndoJson.first())
    }

    @Test
    fun `seeded flag is false until marked`() = runTest {
        assertFalse(repository.isDataSeeded())

        repository.markDataSeeded()

        assertTrue(repository.isDataSeeded())
    }

    @Test
    fun `rest length is stored per exercise and clamped`() = runTest {
        assertNull(repository.getExerciseRestSeconds(7L).first())

        repository.setExerciseRestSeconds(7L, 120)
        repository.setExerciseRestSeconds(8L, 5)

        assertEquals(120, repository.getExerciseRestSeconds(7L).first())
        assertEquals(30, repository.getExerciseRestSeconds(8L).first())
        assertNull(repository.getExerciseRestSeconds(9L).first())
    }

    @Test
    fun `importSnapshot marks database as seeded so restored backups do not re-seed`() = runTest {
        assertFalse(repository.isDataSeeded())

        repository.importSnapshot(PreferencesSnapshot())

        assertTrue(repository.isDataSeeded())
    }

    @Test
    fun `observeAllExerciseRestSeconds returns every stored per-exercise rest override`() = runTest {
        assertTrue(repository.observeAllExerciseRestSeconds().first().isEmpty())

        repository.setExerciseRestSeconds(7L, 120)
        repository.setExerciseRestSeconds(9L, 90)

        assertEquals(mapOf(7L to 120, 9L to 90), repository.observeAllExerciseRestSeconds().first())
    }

    @Test
    fun `setHiddenMuscleGroups replaces hidden set in one write`() = runTest {
        repository.setHiddenMuscleGroups(setOf(MuscleGroup.CALVES, MuscleGroup.BACK))
        assertEquals(
            setOf(MuscleGroup.CALVES, MuscleGroup.BACK),
            repository.userPreferencesFlow.first().hiddenMuscleGroups
        )

        repository.setHiddenMuscleGroups(setOf(MuscleGroup.CHEST))
        assertEquals(
            setOf(MuscleGroup.CHEST),
            repository.userPreferencesFlow.first().hiddenMuscleGroups
        )
    }

    @Test
    fun `backup reminder cadence round-trips and unknown stored value falls back to 14 days`() = runTest {
        assertEquals(BackupReminderCadence.EVERY_14_DAYS, repository.backupReminderCadence.first())

        repository.setBackupReminderCadence(BackupReminderCadence.OFF)
        assertEquals(BackupReminderCadence.OFF, repository.backupReminderCadence.first())

        repository.setBackupReminderCadence(BackupReminderCadence.EVERY_30_DAYS)
        assertEquals(BackupReminderCadence.EVERY_30_DAYS, repository.backupReminderCadence.first())

        dataStore.updateData {
            it.toMutablePreferences().apply {
                this[stringPreferencesKey("backup_reminder_cadence")] = "FUTURE_CADENCE"
            }
        }
        assertEquals(BackupReminderCadence.EVERY_14_DAYS, repository.backupReminderCadence.first())
    }

    @Test
    fun `auto backup folder and toggle persist and disconnect resets all three`() = runTest {
        repository.setAutoBackupFolder("content://tree/ironlog", "IronLog")
        repository.setAutoBackupAfterWorkout(true)

        assertEquals("content://tree/ironlog", repository.autoBackupFolderUri.first())
        assertEquals("IronLog", repository.autoBackupFolderName.first())
        assertTrue(repository.autoBackupAfterWorkout.first())

        repository.clearAutoBackupFolder()

        assertNull(repository.autoBackupFolderUri.first())
        assertNull(repository.autoBackupFolderName.first())
        assertFalse(repository.autoBackupAfterWorkout.first())
    }

    @Test
    fun `plate25KgEnabled and plate125KgEnabled round-trip independently`() = runTest {
        repository.setPlate25KgEnabled(true)
        repository.setPlate125KgEnabled(false)

        val prefs = repository.userPreferencesFlow.first()
        assertTrue(prefs.plate25KgEnabled)
        assertFalse(prefs.plate125KgEnabled)

        repository.setPlate25KgEnabled(false)
        repository.setPlate125KgEnabled(true)

        val reset = repository.userPreferencesFlow.first()
        assertFalse(reset.plate25KgEnabled)
        assertTrue(reset.plate125KgEnabled)
    }

    @Test
    fun `postPeakStraightSetsDropPct round-trips allowed steps and clamps invalid values`() = runTest {
        for (pct in listOf(0, 5, 10, 15)) {
            repository.setPostPeakStraightSetsDropPct(pct)
            assertEquals(pct, repository.userPreferencesFlow.first().postPeakStraightSetsDropPct)
        }

        repository.setPostPeakStraightSetsDropPct(-10)
        assertEquals(0, repository.userPreferencesFlow.first().postPeakStraightSetsDropPct)

        repository.setPostPeakStraightSetsDropPct(7)
        assertEquals(5, repository.userPreferencesFlow.first().postPeakStraightSetsDropPct)

        repository.setPostPeakStraightSetsDropPct(99)
        assertEquals(15, repository.userPreferencesFlow.first().postPeakStraightSetsDropPct)

        dataStore.updateData {
            it.toMutablePreferences().apply {
                this[intPreferencesKey("post_peak_straight_sets_drop_pct")] = 42
            }
        }
        assertEquals(15, repository.userPreferencesFlow.first().postPeakStraightSetsDropPct)
    }

    @Test
    fun `timer session persists deadline and totalSeconds while keeping legacy deadline getter`() = runTest {
        repository.saveTimerSession(deadlineMs = 1_700_000_180_000L, totalSeconds = 180)

        assertEquals(1_700_000_180_000L, repository.getTimerDeadline().first())
        assertEquals(180, repository.getTimerTotalSeconds().first())

        repository.clearTimerSession()

        assertNull(repository.getTimerDeadline().first())
        assertNull(repository.getTimerTotalSeconds().first())
    }

    @Test
    fun `TimerNextSetSnapshot round-trips with and without rpe and clears cleanly`() = runTest {
        assertNull(repository.getTimerNextSetSnapshot().first())

        val withRpe = TimerNextSetSnapshot(
            exerciseName = "Bench Press",
            setNumber = 2,
            isBackoff = true,
            weightKg = 92.5,
            reps = 8,
            rpe = 8.5f
        )
        repository.saveTimerNextSetSnapshot(withRpe)
        assertEquals(withRpe, repository.getTimerNextSetSnapshot().first())

        val withoutRpe = TimerNextSetSnapshot(
            exerciseName = "Squat",
            setNumber = 1,
            isBackoff = false,
            weightKg = 140.0,
            reps = 5,
            rpe = null
        )
        repository.saveTimerNextSetSnapshot(withoutRpe)
        assertEquals(withoutRpe, repository.getTimerNextSetSnapshot().first())

        repository.clearTimerNextSetSnapshot()
        assertNull(repository.getTimerNextSetSnapshot().first())
    }

    @Test
    fun `importing a snapshot clears timer totalSeconds and next set snapshot`() = runTest {
        repository.saveTimerSession(deadlineMs = 999L, totalSeconds = 180)
        repository.saveTimerNextSetSnapshot(
            TimerNextSetSnapshot("Deadlift", 1, false, 180.0, 5, 9.0f)
        )

        repository.importSnapshot(PreferencesSnapshot(startDate = "2026-01-15"))

        assertNull(repository.getTimerDeadline().first())
        assertNull(repository.getTimerTotalSeconds().first())
        assertNull(repository.getTimerNextSetSnapshot().first())
    }
}
