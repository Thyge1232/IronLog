package com.example.ironlog.ui.screens.analytics

import java.time.LocalDate
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

// Material3 DatePicker reports UTC midnight; the system zone must not shift the day.
class CustomDateRangeSheetDateTest {

    private val originalZone = TimeZone.getDefault()

    @After
    fun restoreZone() {
        TimeZone.setDefault(originalZone)
    }

    private fun assertUtcMidnight(day: LocalDate) {
        assertEquals(day.toEpochDay() * 86_400_000L, dateToPickerMillis(day))
        assertEquals(day, pickerMillisToDate(dateToPickerMillis(day)))
    }

    @Test
    fun `a zone east of utc keeps the day`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))

        assertUtcMidnight(LocalDate.of(2026, 3, 29))
    }

    @Test
    fun `a zone west of utc keeps the day`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Midway"))

        assertUtcMidnight(LocalDate.of(2026, 3, 29))
    }

    @Test
    fun `a dst change in the local zone keeps the day`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Copenhagen"))

        assertUtcMidnight(LocalDate.of(2026, 3, 29))
        assertUtcMidnight(LocalDate.of(2026, 10, 25))
    }

    @Test
    fun `cancel keeps the committed day and only ok moves it`() {
        val committed = dateToPickerMillis(LocalDate.of(2026, 9, 28))
        val draft = dateToPickerMillis(LocalDate.of(2026, 10, 20))

        // Cancel and dismiss do not call commitPickerMillis; only OK does.
        assertEquals(LocalDate.of(2026, 9, 28), pickerMillisToDate(committed))
        assertEquals(LocalDate.of(2026, 10, 20), pickerMillisToDate(commitPickerMillis(draft, committed)))
    }

    @Test
    fun `a draft without a picked day keeps the committed day`() {
        val committed = dateToPickerMillis(LocalDate.of(2026, 10, 28))

        assertEquals(committed, commitPickerMillis(null, committed))
    }
}
