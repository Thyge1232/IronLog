package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * PR-06's step boundaries.
 *
 * Pure functions rather than a composable for the reason `WorkoutPageBuilders` gives: reaching
 * the classification through `PostSessionFlashScreen` would need the whole session summary, and
 * the thing worth pinning is four thresholds and a clock.
 *
 * `now` is a parameter so these do not pass or fail on the calendar — the same reason
 * `OneRmTrendCalculator` takes `today` (rule 12).
 */
class BackupAgeTest {

    private val day = 86_400_000L
    private val now = 1_800_000_000_000L // fixed; the absolute value means nothing

    private fun ageAfter(days: Long) = backupAge(now - days * day, now)

    @Test
    fun `never backed up is its own step, not the oldest one`() {
        // NEVER and CRITICAL render the same colour but not the same sentence: "No backup taken"
        // is a different fact from "Last backup 200 days ago", and only one of them can be fixed
        // by remembering when you last did it.
        assertEquals(BackupAge.NEVER, backupAge(null, now))
    }

    @Test
    fun `a backup taken today is recent and draws nothing`() {
        assertEquals(BackupAge.RECENT, ageAfter(0))
    }

    @Test
    fun `the line stays hidden on the last day before it is due`() {
        assertEquals(BackupAge.RECENT, ageAfter(BACKUP_DUE_DAYS - 1))
    }

    @Test
    fun `the line appears on the day it becomes due`() {
        assertEquals(BackupAge.DUE, ageAfter(BACKUP_DUE_DAYS))
    }

    @Test
    fun `due holds until the overdue boundary`() {
        assertEquals(BackupAge.DUE, ageAfter(BACKUP_OVERDUE_DAYS - 1))
        assertEquals(BackupAge.OVERDUE, ageAfter(BACKUP_OVERDUE_DAYS))
    }

    @Test
    fun `overdue holds until the critical boundary`() {
        assertEquals(BackupAge.OVERDUE, ageAfter(BACKUP_CRITICAL_DAYS - 1))
        assertEquals(BackupAge.CRITICAL, ageAfter(BACKUP_CRITICAL_DAYS))
    }

    @Test
    fun `a timestamp in the future reads as just now rather than as a negative age`() {
        // Wall-clock has to survive a reboot, so it can be moved under the app's feet. Dividing a
        // negative difference would floor toward zero and land on RECENT anyway; the clamp makes
        // that deliberate instead of accidental, and keeps the day count out of the negatives.
        assertEquals(BackupAge.RECENT, backupAge(now + 30 * day, now))
        assertEquals(0L, backupAgeDays(now + 30 * day, now))
    }

    @Test
    fun `the day count floors, so 47 hours is one day`() {
        // A backup taken late yesterday evening must not read as two days old this morning.
        assertEquals(1L, backupAgeDays(now - (2 * day - 3_600_000L), now))
    }
}
