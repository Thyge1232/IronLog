package com.example.mymenuapp.ui.screens.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.example.mymenuapp.ui.screens.training.log.BackupAge
import com.example.mymenuapp.ui.screens.training.log.backupAge
import com.example.mymenuapp.ui.screens.training.log.backupAgeDays
import com.example.mymenuapp.ui.theme.DestructiveFill
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.OnDestructiveFill
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.WarningIndicator
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Upload
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BACKUP_FILE_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US)
private val BACKUP_DATE_STAMP = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val BACKUP_DATE_TIME_STAMP = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale.ENGLISH)

internal fun backupFileName(now: LocalDateTime): String =
    "ironlog-backup-${now.format(BACKUP_FILE_STAMP)}.json"

/** B12-P2-1: one date format for Settings and Backup alike. */
internal fun backupDateLabel(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        .toLocalDate().format(BACKUP_DATE_STAMP)

/** Local wall-clock time for a pre-restore copy, so the list reads in the owner's zone. */
internal fun preRestoreTimeLabel(exportedAtMillis: Long): String =
    Instant.ofEpochMilli(exportedAtMillis).atZone(ZoneId.systemDefault())
        .format(BACKUP_DATE_TIME_STAMP)

private val BACKUP_NAME_STAMP = Regex("""^ironlog-backup-([0-9]{4}-[0-9]{2}-[0-9]{2}-[0-9]{6})\.json$""")

/** IronLog stamps the export time into its own file names; a foreign name carries none. */
internal fun restoreExportedAtLabel(fileName: String): String? {
    val stamp = BACKUP_NAME_STAMP.matchEntire(fileName)?.groupValues?.getOrNull(1) ?: return null
    val exportedAt = runCatching { LocalDateTime.parse(stamp, BACKUP_FILE_STAMP) }.getOrNull()
        ?: return null
    return exportedAt.format(BACKUP_DATE_TIME_STAMP)
}

/** SAF exposes the picked file's real name through DISPLAY_NAME; the Uri path is only a fallback. */
private fun pickedFileName(context: Context, uri: Uri): String =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()
        ?: uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
        ?: uri.toString()

/** Same 24-hour unit as the Today banner: one backup has one age across the app. */
internal fun backupAgeLabel(lastBackupAt: Long?, nowMillis: Long): String {
    if (lastBackupAt == null) return "No backup yet"
    val days = backupAgeDays(lastBackupAt, nowMillis)
    return when (days) {
        0L -> "Today"
        1L -> "1 day ago"
        else -> "$days days ago"
    }
}

internal fun backupStatusLabel(lastBackupAt: Long?, nowMillis: Long): String =
    when (backupAge(lastBackupAt, nowMillis)) {
        BackupAge.RECENT -> "OK"
        BackupAge.DUE -> "Due soon"
        BackupAge.OVERDUE -> "Overdue"
        BackupAge.CRITICAL -> "Critical"
        BackupAge.NEVER -> "No backup"
    }

/** B12-05: honest about an unmeasurable provider rather than inventing a number. */
internal fun backupSizeLabel(bytes: Long?): String = when {
    bytes == null || bytes <= 0L -> "—"
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    else -> String.format(Locale.US, "%.0f KB", (bytes / 1024.0).coerceAtLeast(1.0))
}

private const val BACKUP_COVERAGE =
    "Included: workouts, sets, programs, exercises, muscle targets and your settings."

private const val RESTORE_REPLACES =
    "All workouts, sets, programs, exercises, muscle targets and settings on this phone are replaced"

private data class PendingRestore(
    val uri: Uri,
    val fileName: String,
    val exportedAtLabel: String?
)

/** STATE-09: a recreate must keep the file the owner already picked. */
private val PendingRestoreSaver = Saver<PendingRestore?, ArrayList<String>>(
    save = { pending ->
        pending?.let {
            arrayListOf(it.uri.toString(), it.fileName, it.exportedAtLabel.orEmpty())
        }
    },
    restore = { saved ->
        PendingRestore(
            uri = Uri.parse(saved[0]),
            fileName = saved[1],
            exportedAtLabel = saved[2].ifBlank { null }
        )
    }
)

private val PreRestoreCopySaver = Saver<PreRestoreCopy?, ArrayList<String>>(
    save = { copy -> copy?.let { arrayListOf(it.fileName, it.exportedAtMillis.toString()) } },
    restore = { saved -> PreRestoreCopy(saved[0], saved[1].toLong()) }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel(),
    // Pinned by goldens; production reads the injected TimeSource through the ViewModel.
    nowMillis: Long? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val clockMillis = nowMillis ?: uiState.nowMillis
    var pendingRestore by rememberSaveable(stateSaver = PendingRestoreSaver) {
        mutableStateOf<PendingRestore?>(null)
    }
    var pendingPreRestoreCopy by rememberSaveable(stateSaver = PreRestoreCopySaver) {
        mutableStateOf<PreRestoreCopy?>(null)
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { viewModel.onBackupUri(it) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = pickedFileName(context, uri)
            pendingRestore = PendingRestore(uri, fileName, restoreExportedAtLabel(fileName))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshNow()
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Long)
            viewModel.clearMessage()
        }
    }

    val restoreToConfirm = pendingRestore
    if (restoreToConfirm != null) {
        RestoreConfirmDialog(
            fileName = restoreToConfirm.fileName,
            exportedAtLabel = restoreToConfirm.exportedAtLabel,
            onConfirm = {
                pendingRestore = null
                viewModel.onRestoreUri(restoreToConfirm.uri)
            },
            onDismiss = { pendingRestore = null }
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
                .padding(
                    start = ScreenPadding,
                    end = ScreenPadding,
                    top = 16.dp,
                    bottom = 16.dp + LocalBottomBarPadding.current
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BackupCard(
                icon = Lucide.Upload,
                iconBackground = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                title = "Back up",
                subtitle = "Saves everything to one file"
            ) {
                BackupStatus(
                    lastBackupAt = uiState.lastBackupAt,
                    sizeBytes = uiState.lastBackupSizeBytes,
                    nowMillis = clockMillis
                )
                Text(
                    text = BACKUP_COVERAGE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                icon = Lucide.TriangleAlert,
                iconBackground = DestructiveFill,
                iconTint = OnDestructiveFill,
                title = "Restore",
                subtitle = "Replaces all data on this phone"
            ) {
                Text(
                    text = "Overwrites your current data, including settings and muscle targets",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = WarningIndicator
                )
                Text(
                    text = "A copy of the current data is saved before anything is replaced.",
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
                                text = "Use this copy",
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

            if (uiState.isWorking) {
                LoadingArea(modifier = Modifier.fillMaxWidth(), label = "Working")
            }
        }
    }
}

@Composable
internal fun RestoreConfirmDialog(
    fileName: String,
    exportedAtLabel: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val source = if (exportedAtLabel != null) {
        "File: $fileName\nExported $exportedAtLabel"
    } else {
        "File: $fileName"
    }
    IronLogConfirmDialog(
        title = "Restore from file?",
        body = "$source\n\n$RESTORE_REPLACES with the data in the backup file. A copy of the current data is saved first.",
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
        body = "$RESTORE_REPLACES by the copy from $timeLabel. A copy of the current data is saved first.",
        confirmLabel = "Restore copy",
        icon = Lucide.TriangleAlert,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

/** B12-05: age + status, size and coverage are the three facts this card exists to state. */
@Composable
private fun BackupStatus(lastBackupAt: Long?, sizeBytes: Long?, nowMillis: Long) {
    val age = backupAge(lastBackupAt, nowMillis)
    val valueColor = when (age) {
        BackupAge.RECENT -> MaterialTheme.colorScheme.onSurface
        else -> WarningIndicator
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Last backup",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (lastBackupAt == null) backupAgeLabel(null, nowMillis) else
                    "${backupAgeLabel(lastBackupAt, nowMillis)} · " +
                        backupStatusLabel(lastBackupAt, nowMillis),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (lastBackupAt != null) {
                Text(
                    text = backupDateLabel(lastBackupAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Size",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = backupSizeLabel(sizeBytes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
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
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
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
