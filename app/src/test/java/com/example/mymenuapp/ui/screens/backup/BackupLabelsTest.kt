package com.example.mymenuapp.ui.screens.backup

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.util.TimeZone

/** B12-01/B12-05/B12-P2-1: one relative age, one status word and one date format. */
class BackupLabelsTest {

    private val originalTimeZone = TimeZone.getDefault()
    private val now = Instant.parse("2026-10-25T12:00:00Z").toEpochMilli()

    private fun daysAgo(days: Long) = now - days * 86_400_000L

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun `age is relative and today is not zero days ago`() {
        assertEquals("Today", backupAgeLabel(daysAgo(0), now))
        assertEquals("1 day ago", backupAgeLabel(daysAgo(1), now))
        assertEquals("2 days ago", backupAgeLabel(daysAgo(2), now))
        assertEquals("No backup yet", backupAgeLabel(null, now))
    }

    @Test
    fun `a backup from yesterday evening is one day old after midnight`() {
        val justAfterMidnight = Instant.parse("2026-10-25T00:30:00Z").toEpochMilli()
        val lateYesterday = Instant.parse("2026-10-24T01:00:00Z").toEpochMilli()

        assertEquals("1 day ago", backupAgeLabel(lateYesterday, justAfterMidnight))
    }

    @Test
    fun `status follows the shared backup-age thresholds`() {
        assertEquals("OK", backupStatusLabel(daysAgo(13), now))
        assertEquals("Due soon", backupStatusLabel(daysAgo(14), now))
        assertEquals("Overdue", backupStatusLabel(daysAgo(30), now))
        assertEquals("Critical", backupStatusLabel(daysAgo(90), now))
        assertEquals("No backup", backupStatusLabel(null, now))
    }

    @Test
    fun `the absolute date uses the same format as Settings`() {
        assertEquals("23 Oct 2026", backupDateLabel(Instant.parse("2026-10-23T12:00:00Z").toEpochMilli()))
    }

    @Test
    fun `size is honest when the provider cannot report it`() {
        assertEquals("—", backupSizeLabel(null))
        assertEquals("—", backupSizeLabel(0L))
        assertEquals("4.2 MB", backupSizeLabel(4_404_019L))
    }
}
