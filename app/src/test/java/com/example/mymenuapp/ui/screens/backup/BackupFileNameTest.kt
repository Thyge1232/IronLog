package com.example.mymenuapp.ui.screens.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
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

    /** The restore dialog reads the export time back out of the name the owner picked. */
    @Test
    fun `the export time is read from the chosen backup file name`() {
        assertEquals(
            "17 Aug 2026 09:05",
            restoreExportedAtLabel("ironlog-backup-2026-08-17-090503.json")
        )
    }

    @Test
    fun `a file name IronLog did not write carries no export time`() {
        assertNull(restoreExportedAtLabel("my-backup.json"))
    }

    // R8:LOGIC-023
    @Test
    fun `a stamp embedded in a longer file name is not an IronLog export time`() {
        assertNull(
            restoreExportedAtLabel("copy-of-ironlog-backup-2026-08-17-090503.json")
        )
        assertNull(
            restoreExportedAtLabel("ironlog-backup-2026-08-17-090503.json.bak")
        )
    }

    // R8:LOGIC-023
    @Test
    fun `a file name with an out-of-range date is not an export time`() {
        assertNull(restoreExportedAtLabel("ironlog-backup-2026-13-40-090503.json"))
    }
}
