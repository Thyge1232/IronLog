package com.example.mymenuapp.ui.screens.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Upload
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BACKUP_FILE_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US)
private val PRE_RESTORE_TIME_STAMP = DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm", Locale.ENGLISH)

internal fun backupFileName(now: LocalDateTime): String =
    "ironlog-backup-${now.format(BACKUP_FILE_STAMP)}.json"

/** Local wall-clock time for a pre-restore copy, so the list reads in the owner's zone. */
internal fun preRestoreTimeLabel(exportedAtMillis: Long): String =
    Instant.ofEpochMilli(exportedAtMillis).atZone(ZoneId.systemDefault()).format(PRE_RESTORE_TIME_STAMP)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingPreRestoreCopy by remember { mutableStateOf<PreRestoreCopy?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { viewModel.onBackupUri(it) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingRestoreUri = uri }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Long)
        }
    }

    if (pendingRestoreUri != null) {
        RestoreConfirmDialog(
            onConfirm = {
                val uri = pendingRestoreUri
                pendingRestoreUri = null
                viewModel.onRestoreUri(uri)
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }

    val copyToRestore = pendingPreRestoreCopy
    if (copyToRestore != null) {
        PreRestoreConfirmDialog(
            timeLabel = preRestoreTimeLabel(copyToRestore.exportedAtMillis),
            onConfirm = {
                pendingPreRestoreCopy = null
                viewModel.restorePreRestoreCopy(copyToRestore.fileName)
            },
            onDismiss = { pendingPreRestoreCopy = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                Modifier.padding(bottom = LocalBottomBarPadding.current)
            )
        },
        topBar = {
            CompactIndustrialTopBar(
                title = "Backup & Restore",
                titleStyle = MaterialTheme.typography.headlineMedium,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BackupCard(
                icon = Lucide.Upload,
                iconBackground = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                title = "Back up",
                subtitle = "Saves everything to one file"
            ) {
                IronLogPrimaryButton(
                    onClick = { backupLauncher.launch(backupFileName(LocalDateTime.now())) },
                    enabled = !uiState.isWorking,
                    height = PrimaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Back up now",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            BackupCard(
                icon = Lucide.Download,
                iconBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
                iconTint = MaterialTheme.colorScheme.onSurface,
                title = "Restore",
                subtitle = "Replaces all data on this phone"
            ) {
                Text(
                    text = "A copy of the current data is saved before anything is replaced. Settings are restored with your data.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IronLogTertiaryButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                    enabled = !uiState.isWorking,
                    height = PrimaryActionHeight,
                    shape = PillShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Restore from file",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (uiState.preRestoreCopies.isNotEmpty()) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = "Pre-restore copies",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    uiState.preRestoreCopies.forEach { copy ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preRestoreTimeLabel(copy.exportedAtMillis),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IronLogTertiaryButton(
                                text = "Restore",
                                onClick = { pendingPreRestoreCopy = copy },
                                enabled = !uiState.isWorking,
                                height = SecondaryActionHeight,
                                shape = PillShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }

            Text(
                text = "Included: workouts, sets, programs, exercises, muscle targets and your settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            if (uiState.isWorking) {
                LoadingArea(modifier = Modifier.fillMaxWidth(), label = "Working")
            }
        }
    }
}

@Composable
internal fun RestoreConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    IronLogConfirmDialog(
        title = "Restore from file?",
        body = "All workouts, programs and exercises on this phone are replaced by the file. A copy of the current data is saved first.",
        confirmLabel = "Restore",
        icon = Lucide.TriangleAlert,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
internal fun PreRestoreConfirmDialog(
    timeLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronLogConfirmDialog(
        title = "Restore this copy?",
        body = "All workouts, programs and exercises on this phone are replaced by the copy from $timeLabel. A copy of the current data is saved first.",
        confirmLabel = "Restore copy",
        icon = Lucide.TriangleAlert,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun BackupCard(
    icon: ImageVector,
    iconBackground: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (dark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(iconBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}
