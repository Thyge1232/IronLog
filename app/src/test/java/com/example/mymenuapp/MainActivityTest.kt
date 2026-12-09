package com.example.mymenuapp

import com.example.mymenuapp.data.local.AppDatabase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class MainActivityTest {

    // K3:PERF-05
    @Test
    fun `MainActivity does not hold the database`() {
        assertTrue(
            "an injected AppDatabase here is unused and forces a second graph at startup",
            MainActivity::class.java.declaredFields.none { field ->
                AppDatabase::class.java.isAssignableFrom(field.type)
            }
        )
    }

    @Test
    fun `keep screen awake is off when preference is disabled even during active session or rest`() {
        val now = 1_792_929_600_000L
        assertFalse(
            shouldKeepScreenAwake(
                preferenceEnabled = false,
                sessionStart = (now - 60_000L) to LocalDate.of(2026, 10, 25),
                isTimerRunning = true,
                nowWallClockMs = now,
                zoneId = ZoneOffset.UTC
            )
        )
    }

    @Test
    fun `keep screen awake stays on while rest timer is running`() {
        val now = 1_792_929_600_000L
        assertTrue(
            shouldKeepScreenAwake(
                preferenceEnabled = true,
                sessionStart = null,
                isTimerRunning = true,
                nowWallClockMs = now,
                zoneId = ZoneOffset.UTC
            )
        )
    }

    @Test
    fun `keep screen awake stays on during active recent session and clears when stale or null`() {
        val now = 1_792_929_600_000L // 2026-10-25T12:00:00Z
        val today = LocalDate.of(2026, 10, 25)
        assertTrue(
            shouldKeepScreenAwake(
                preferenceEnabled = true,
                sessionStart = (now - 30 * 60_000L) to today,
                isTimerRunning = false,
                nowWallClockMs = now,
                zoneId = ZoneOffset.UTC
            )
        )
        assertFalse(
            shouldKeepScreenAwake(
                preferenceEnabled = true,
                sessionStart = null,
                isTimerRunning = false,
                nowWallClockMs = now,
                zoneId = ZoneOffset.UTC
            )
        )
        assertFalse(
            shouldKeepScreenAwake(
                preferenceEnabled = true,
                sessionStart = (now - 7 * 60 * 60_000L) to today,
                isTimerRunning = false,
                nowWallClockMs = now,
                zoneId = ZoneOffset.UTC
            )
        )
        assertFalse(
            shouldKeepScreenAwake(
                preferenceEnabled = true,
                sessionStart = (now - 60_000L) to today.minusDays(2),
                isTimerRunning = false,
                nowWallClockMs = now,
                zoneId = ZoneOffset.UTC
            )
        )
    }
}
