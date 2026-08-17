package com.example.mymenuapp.ui.screens.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDateTime

/** BK-03/AC4. Two exports the same day must not land on one file. */
class BackupFileNameTest {

    @Test
    fun `two exports on the same day suggest two different names`() {
        val morning = backupFileName(LocalDateTime.of(2026, 8, 17, 9, 5, 3))
        val evening = backupFileName(LocalDateTime.of(2026, 8, 17, 21, 40, 12))

        assertEquals("ironlog-backup-2026-08-17-090503.json", morning)
        assertEquals("ironlog-backup-2026-08-17-214012.json", evening)
        assertNotEquals(morning, evening)
    }

    @Test
    fun `two exports a second apart suggest two different names`() {
        assertNotEquals(
            backupFileName(LocalDateTime.of(2026, 8, 17, 9, 5, 3)),
            backupFileName(LocalDateTime.of(2026, 8, 17, 9, 5, 4))
        )
    }
}
