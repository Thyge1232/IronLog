package com.example.mymenuapp.ui.screens.backup

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Lucide
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Rule 28: the pattern is numeric, but ofPattern defaults to the phone's locale for the chronology.
private val BACKUP_FILE_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US)

/** BK-03: datoen alene gentager sig hele dagen, så to eksporter ramte samme fil. */
internal fun backupFileName(now: LocalDateTime): String =
    "ironlog-backup-${now.format(BACKUP_FILE_STAMP)}.json"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { viewModel.onBackupUri(it) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingRestoreUri = uri }

    LaunchedEffect(uiState.message) {
        // P19: Long, not the default Short. This one channel carries both "Backup saved" and
        // a failed restore, and the app's rule for the latter is already written at
        // dbSyncError: a message saying work was NOT saved must outlast a glance.
        uiState.message?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Long)
        }
    }

    if (pendingRestoreUri != null) {
        // P11: this screen sat outside every pattern sweep (it lives in data/backup/).
        // The app's single most destructive confirm was also the last raw AlertDialog of
        // its shape — and the only confirm without the shared component's haptic.
        IronLogConfirmDialog(
            title = "Restore backup?",
            body = "Restore will overwrite current database with backup file. Current data replaced.",
            confirmLabel = "Restore",
            icon = Lucide.Database,
            onConfirm = {
                val uri = pendingRestoreUri
                pendingRestoreUri = null
                viewModel.onRestoreUri(uri)
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(bottom = LocalBottomBarPadding.current)) },
        topBar = { CompactIndustrialTopBar(title = "Backup & Restore", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Back up training data to a JSON file. Restore replaces current database.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IronLogPrimaryButton(
                text = "Backup Data",
                onClick = { backupLauncher.launch(backupFileName(LocalDateTime.now())) },
                enabled = !uiState.isWorking,
                modifier = Modifier.fillMaxWidth()
            )
            IronLogTertiaryButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                enabled = !uiState.isWorking,
                modifier = Modifier.fillMaxWidth(),
                height = SecondaryActionHeight
            ) { Text("Restore from File", fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) }
            if (uiState.isWorking) {
                LoadingArea(modifier = Modifier.fillMaxWidth(), label = "Working")
            }
        }
    }
}