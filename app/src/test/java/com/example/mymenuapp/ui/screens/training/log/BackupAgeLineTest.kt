package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BackupAgeLineTest {

    @get:Rule
    val compose = createComposeRule()

    private val day = 86_400_000L
    private val now = 1_800_000_000_000L

    private fun show(lastBackupAt: Long?) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    BackupAgeLine(lastBackupAt = lastBackupAt, onBackup = {}, nowMillis = now)
                }
            }
        }
    }

    @Test
    fun `a backup taken today confirms instead of disappearing`() {
        show(lastBackupAt = now)

        compose.onNodeWithText("Last backup today").assertIsDisplayed()
    }

    @Test
    fun `a backup from yesterday still draws nothing`() {
        show(lastBackupAt = now - day)

        compose.onAllNodesWithText("Last backup", substring = true).assertCountEquals(0)
    }

    @Test
    fun `an overdue backup keeps its day count`() {
        show(lastBackupAt = now - BACKUP_OVERDUE_DAYS * day)

        compose.onNodeWithText("Last backup $BACKUP_OVERDUE_DAYS days ago · overdue")
            .assertIsDisplayed()
    }

    @Test
    fun `a critical backup is named critical, not the same word as overdue`() {
        show(lastBackupAt = now - BACKUP_CRITICAL_DAYS * day)

        compose.onNodeWithText("Last backup $BACKUP_CRITICAL_DAYS days ago · critical")
            .assertIsDisplayed()
        compose.onAllNodesWithText("· overdue", substring = true).assertCountEquals(0)
    }

    @Test
    fun `never backed up reads as a warning, not as a deletion error`() {
        show(lastBackupAt = null)

        compose.onNodeWithText("No backup taken").assertIsDisplayed()
    }
}
