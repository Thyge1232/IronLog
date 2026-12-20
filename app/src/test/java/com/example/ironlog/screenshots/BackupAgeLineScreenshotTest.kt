package com.example.ironlog.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.ui.screens.training.log.BACKUP_CRITICAL_DAYS
import com.example.ironlog.ui.screens.training.log.BACKUP_DUE_DAYS
import com.example.ironlog.ui.screens.training.log.BACKUP_OVERDUE_DAYS
import com.example.ironlog.ui.screens.training.log.BackupAgeLine
import com.example.ironlog.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Every state of the backup-age footer in both schemes, with fixed nowMillis so the image does not change tomorrow.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BackupAgeLineScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val day = 86_400_000L
    private val now = 1_800_000_000_000L

    // Rendered on `surface`, because that is what the post-session footer bar is.
    @Composable
    private fun AllStates() {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row("RECENT today (confirmation)", now)
                Row("RECENT 7 days (draws nothing)", now - 7 * day)
                Row("DUE", now - BACKUP_DUE_DAYS * day)
                Row("OVERDUE", now - BACKUP_OVERDUE_DAYS * day)
                Row("CRITICAL", now - BACKUP_CRITICAL_DAYS * day)
                Row("NEVER", null)
            }
        }
    }

    @Composable
    private fun Row(label: String, lastBackupAt: Long?) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
        )
        BackupAgeLine(lastBackupAt = lastBackupAt, onBackup = {}, nowMillis = now)
    }

    private fun capture(name: String, dark: Boolean) {
        compose.setContent { IronLogTheme(darkTheme = dark) { AllStates() } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `backup age line light`() = capture("backup-age-line-light", dark = false)

    @Test
    fun `backup age line dark`() = capture("backup-age-line-dark", dark = true)
}
