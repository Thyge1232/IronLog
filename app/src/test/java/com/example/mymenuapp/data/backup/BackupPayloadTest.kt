package com.example.mymenuapp.data.backup

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupPayloadTest {

    /** K3:DATA-17: a file written before per-exercise rest lengths existed carries no such key. */
    @Test
    fun `a backup without per-exercise rest lengths decodes with the field null`() {
        val old = """
            {
              "formatVersion": 1,
              "exportedAtMillis": 7,
              "dbVersion": 42,
              "preferences": {
                "restTimerSeconds": 240,
                "themeMode": "DARK"
              }
            }
        """.trimIndent()

        val decoded = Json { ignoreUnknownKeys = true }
            .decodeFromString(BackupPayload.serializer(), old)

        assertNull(decoded.preferences.exerciseRestSeconds)
        assertNull(decoded.preferences.backupReminderCadence)
        assertEquals(240, decoded.preferences.restTimerSeconds)
        assertEquals("DARK", decoded.preferences.themeMode)
    }

    @Test
    fun `a backup carrying backupReminderCadence decodes it unchanged`() {
        val withCadence = """
            {
              "formatVersion": 1,
              "exportedAtMillis": 7,
              "dbVersion": 45,
              "preferences": {
                "backupReminderCadence": "EVERY_30_DAYS"
              }
            }
        """.trimIndent()

        val decoded = Json { ignoreUnknownKeys = true }
            .decodeFromString(BackupPayload.serializer(), withCadence)

        assertEquals("EVERY_30_DAYS", decoded.preferences.backupReminderCadence)
    }
}
