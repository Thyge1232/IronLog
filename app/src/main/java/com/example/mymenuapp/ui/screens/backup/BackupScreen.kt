package com.example.mymenuapp.ui.screens.backup

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.backup.SafAutoBackupHelper.Companion.AUTO_BACKUP_FILE_NAME
import com.example.mymenuapp.data.repository.BackupReminderCadence
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSegmentedControl
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.buttonLabelMinFontSize
import com.example.mymenuapp.ui.screens.training.log.BackupAge
import com.example.mymenuapp.ui.screens.training.log.backupAge
import com.example.mymenuapp.ui.screens.training.log.backupAgeDays
import com.example.mymenuapp.ui.screens.training.log.backupStatusColor
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.DestructiveFill
import com.example.mymenuapp.ui.theme.DialogContainer
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.OnDestructiveFill
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Upload
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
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

/** UX-045: Settings states the age once; the Backup screen carries status and date. */
internal fun backupSummaryLabel(lastBackupAt: Long?, nowMillis: Long): String {
    if (lastBackupAt == null) return "No backup yet"
    val days = backupAgeDays(lastBackupAt, nowMillis)
    return when (days) {
        0L -> "Backed up today"
        1L -> "Backed up 1 day ago"
        else -> "Backed up $days days ago"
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
    val scope = rememberCoroutineScope()
    val clockMillis = nowMillis ?: uiState.nowMillis
    var pendingPreRestoreCopy by rememberSaveable(stateSaver = PreRestoreCopySaver) {
        mutableStateOf<PreRestoreCopy?>(null)
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { viewModel.onBackupUri(it) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> viewModel.onRestoreFilePicked(uri) }
    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> viewModel.onAutoBackupFolderPicked(uri) }

    val onBlockedBack: () -> Unit = {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = "Please wait until backup/restore finishes",
                duration = SnackbarDuration.Short
            )
        }
    }

    BackHandler(enabled = uiState.isWorking) {
        onBlockedBack()
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshNow()
        viewModel.refreshFolderPermission()
        onPauseOrDispose { }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Long)
            viewModel.clearMessage()
        }
    }

    val restoreToConfirm = uiState.pendingRestore
    if (restoreToConfirm != null) {
        RestoreConfirmDialog(
            fileName = restoreToConfirm.fileName,
            exportedAtLabel = restoreToConfirm.exportedAtLabel,
            backupWorkoutCount = restoreToConfirm.backupWorkoutCount,
            backupProgramCount = restoreToConfirm.backupProgramCount,
            phoneWorkoutCount = restoreToConfirm.phoneWorkoutCount,
            backupLatestWorkoutDate = restoreToConfirm.backupLatestWorkoutDate,
            phoneLatestWorkoutDate = restoreToConfirm.phoneLatestWorkoutDate,
            backupExportedAtMillis = restoreToConfirm.backupExportedAtMillis,
            phoneLastBackupAtMillis = uiState.lastBackupAt,
            onConfirm = { viewModel.confirmPendingRestore() },
            onDismiss = { viewModel.dismissPendingRestore() }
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
            IronLogSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalBottomBarPadding.current)
            )
        },
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CompactIndustrialTopBar(
                    title = "Backup & Restore",
                    titleStyle = MaterialTheme.typography.headlineMedium,
                    onBack = {
                        if (uiState.isWorking) onBlockedBack() else onBack()
                    }
                )
                if (uiState.isWorking) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = "Backup or restore in progress"
                            }
                    )
                }
            }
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
            if (uiState.isAutoBackupPermissionMissing && uiState.autoBackupFolderUri != null) {
                ReconnectFolderBanner(
                    folderName = uiState.autoBackupFolderName,
                    enabled = !uiState.isWorking,
                    onReconnect = { folderLauncher.launch(null) }
                )
            }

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
                    onClick = {
                        val freshMillis = nowMillis ?: viewModel.refreshNow().takeIf { it > 0L } ?: clockMillis
                        val now = Instant.ofEpochMilli(freshMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
                        backupLauncher.launch(backupFileName(now))
                    },
                    enabled = !uiState.isWorking,
                    height = PrimaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isWorking && uiState.activeAction == BackupAction.EXPORT) {
                        ButtonSpinner()
                    }
                    Text(
                        text = "Back up now",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            BackupAutomationCard(
                reminderCadence = uiState.backupReminderCadence,
                folderUri = uiState.autoBackupFolderUri,
                folderName = uiState.autoBackupFolderName,
                autoBackupAfterWorkout = uiState.autoBackupAfterWorkout,
                isWorking = uiState.isWorking,
                isFolderExporting = uiState.isWorking && uiState.activeAction == BackupAction.FOLDER_EXPORT,
                onSelectReminderCadence = viewModel::setBackupReminderCadence,
                onChooseFolder = { folderLauncher.launch(null) },
                onToggleAutoBackupAfterWorkout = viewModel::setAutoBackupAfterWorkout,
                onBackUpToFolderNow = viewModel::backUpToFolderNow,
                onDisconnectFolder = viewModel::disconnectAutoBackupFolder
            )

            BackupCard(
                icon = Icons.Default.History,
                iconBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Restore",
                subtitle = "Replaces all data on this phone"
            ) {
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
                    if (uiState.isWorking && uiState.activeAction == BackupAction.RESTORE) {
                        ButtonSpinner()
                    }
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
                        text = "Automatic safety snapshots",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Saved automatically before every restore (keeps the last 3).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    }
}

@Composable
private fun ButtonSpinner() {
    CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        strokeWidth = 2.dp,
        color = LocalContentColor.current
    )
    Spacer(Modifier.width(8.dp))
}

@Composable
private fun ReconnectFolderBanner(
    folderName: String?,
    enabled: Boolean,
    onReconnect: () -> Unit
) {
    val palette = signalPalette(SignalRole.WARNING)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = palette.tint,
        border = palette.border?.let { BorderStroke(1.dp, it) }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Lucide.TriangleAlert,
                    contentDescription = null,
                    tint = palette.onTint,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Reconnect backup folder on this phone",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight(650),
                        color = palette.onTint
                    )
                    Text(
                        text = "Folder write access did not transfer to this phone. Re-select ${folderName?.takeIf { it.isNotBlank() } ?: "your backup folder"} to resume auto-backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onTint
                    )
                }
            }
            IronLogTertiaryButton(
                text = "Reconnect folder",
                onClick = onReconnect,
                enabled = enabled,
                height = SecondaryActionHeight,
                shape = PillShape,
                border = BorderStroke(1.dp, palette.onTint),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = palette.onTint
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

internal fun isOlderOrSmallerBackup(
    backupWorkoutCount: Int?,
    phoneWorkoutCount: Int?,
    backupLatestWorkoutDate: LocalDate?,
    phoneLatestWorkoutDate: LocalDate?,
    backupExportedAtMillis: Long? = null,
    phoneLastBackupAtMillis: Long? = null
): Boolean {
    val hasFewerWorkouts = backupWorkoutCount != null &&
        phoneWorkoutCount != null &&
        backupWorkoutCount < phoneWorkoutCount
    val hasOlderWorkoutDate = backupLatestWorkoutDate != null &&
        phoneLatestWorkoutDate != null &&
        backupLatestWorkoutDate.isBefore(phoneLatestWorkoutDate)
    val isOlderThanLastBackup = backupExportedAtMillis != null &&
        phoneLastBackupAtMillis != null &&
        backupExportedAtMillis < phoneLastBackupAtMillis
    return hasFewerWorkouts || hasOlderWorkoutDate || isOlderThanLastBackup
}

internal fun workoutDeltaLabel(backupWorkoutCount: Int, phoneWorkoutCount: Int): String {
    val delta = backupWorkoutCount - phoneWorkoutCount
    return when {
        delta > 0 -> String.format(Locale.US, "Change: +%s", countLabel(delta, "workout"))
        delta < 0 -> String.format(Locale.US, "Change: -%s", countLabel(-delta, "workout"))
        else -> "Change: Same workout count (0)"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RestoreConfirmDialog(
    fileName: String,
    exportedAtLabel: String?,
    backupWorkoutCount: Int? = null,
    backupProgramCount: Int? = null,
    phoneWorkoutCount: Int? = null,
    backupLatestWorkoutDate: LocalDate? = null,
    phoneLatestWorkoutDate: LocalDate? = null,
    backupExportedAtMillis: Long? = null,
    phoneLastBackupAtMillis: Long? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val source = if (exportedAtLabel != null) {
        "File: $fileName\nExported $exportedAtLabel"
    } else {
        "File: $fileName"
    }
    val deltaLine = if (backupWorkoutCount != null && phoneWorkoutCount != null) {
        workoutDeltaLabel(backupWorkoutCount, phoneWorkoutCount)
    } else null
    val dateDeltaLine = if (backupLatestWorkoutDate != null || phoneLatestWorkoutDate != null) {
        val before = phoneLatestWorkoutDate?.format(BACKUP_DATE_STAMP) ?: "—"
        val after = backupLatestWorkoutDate?.format(BACKUP_DATE_STAMP) ?: "—"
        "Latest workout: $before → $after"
    } else null
    val countsSection = listOfNotNull(
        if (backupWorkoutCount != null && backupProgramCount != null) {
            "Backup: ${countLabel(backupWorkoutCount, "workout")} · ${countLabel(backupProgramCount, "program")}"
        } else null,
        phoneWorkoutCount?.let { "On this phone: ${countLabel(it, "workout")}" },
        deltaLine,
        dateDeltaLine
    ).joinToString("\n").takeIf { it.isNotEmpty() }
    val showOlderWarning = isOlderOrSmallerBackup(
        backupWorkoutCount = backupWorkoutCount,
        phoneWorkoutCount = phoneWorkoutCount,
        backupLatestWorkoutDate = backupLatestWorkoutDate,
        phoneLatestWorkoutDate = phoneLatestWorkoutDate,
        backupExportedAtMillis = backupExportedAtMillis,
        phoneLastBackupAtMillis = phoneLastBackupAtMillis
    )
    val disclaimer = "$RESTORE_REPLACES with the data in the backup file. A copy of the current data is saved first."

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp),
            shape = DialogShape,
            color = DialogContainer,
            border = CardDefaultBorder
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DestructiveFill.copy(alpha = 0.16f))
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.TriangleAlert,
                        contentDescription = null,
                        tint = DestructiveFill,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "Restore from file?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = source,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (countsSection != null) {
                        Text(
                            text = countsSection,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (showOlderWarning) {
                        val warningPalette = signalPalette(SignalRole.WARNING)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = warningPalette.tint
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Lucide.TriangleAlert,
                                    contentDescription = null,
                                    tint = warningPalette.onTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "This backup is older or has fewer workouts than this phone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight(650),
                                    color = warningPalette.onTint
                                )
                            }
                        }
                    }
                    Text(
                        text = disclaimer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    IronLogTertiaryButton(
                        text = "Cancel",
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onDismiss()
                        }
                    )
                    IronLogPrimaryButton(
                        text = "Restore",
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            onConfirm()
                        },
                        height = SecondaryActionHeight,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DestructiveFill,
                            contentColor = OnDestructiveFill
                        )
                    )
                }
            }
        }
    }
}

private fun countLabel(count: Int, singular: String): String =
    if (count == 1) "1 $singular" else "$count ${singular}s"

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
    val valueColor = backupStatusColor(age)
    val stackVertically = LocalDensity.current.fontScale >= 1.5f

    val lastBackupBlock: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m) {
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
    }
    val sizeBlock: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m) {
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

    if (stackVertically) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            lastBackupBlock(Modifier.fillMaxWidth())
            sizeBlock(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            lastBackupBlock(Modifier.weight(1f))
            sizeBlock(Modifier.weight(1f))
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
        color = CardContainer,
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

internal fun backupReminderSegmentLabel(cadence: BackupReminderCadence): String = when (cadence) {
    BackupReminderCadence.OFF -> "Off"
    BackupReminderCadence.EVERY_14_DAYS -> "14 days"
    BackupReminderCadence.EVERY_30_DAYS -> "30 days"
}

internal fun backupReminderDescription(cadence: BackupReminderCadence): String = when (cadence) {
    BackupReminderCadence.OFF -> "No post-workout backup reminder"
    BackupReminderCadence.EVERY_14_DAYS -> "Remind every 14 days"
    BackupReminderCadence.EVERY_30_DAYS -> "Remind every 30 days"
}

@Composable
private fun BackupAutomationCard(
    reminderCadence: BackupReminderCadence,
    folderUri: String?,
    folderName: String?,
    autoBackupAfterWorkout: Boolean,
    isWorking: Boolean,
    isFolderExporting: Boolean,
    onSelectReminderCadence: (BackupReminderCadence) -> Unit,
    onChooseFolder: () -> Unit,
    onToggleAutoBackupAfterWorkout: (Boolean) -> Unit,
    onBackUpToFolderNow: () -> Unit,
    onDisconnectFolder: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val stackVertically = LocalDensity.current.fontScale >= 1.5f

    BackupCard(
        icon = Lucide.SlidersHorizontal,
        iconBackground = MaterialTheme.colorScheme.primaryContainer,
        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        title = "Automatic backup",
        subtitle = "Reminders and synced folder backup"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Backup reminder",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = backupReminderDescription(reminderCadence),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IronLogSegmentedControl(
                items = BackupReminderCadence.entries,
                selected = reminderCadence,
                onSelect = onSelectReminderCadence,
                label = ::backupReminderSegmentLabel,
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth()
            )
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Local folder backup",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (folderUri == null) {
                Text(
                    text = "Tip: pick a local folder synced by Google Drive, Nextcloud, or Syncthing to keep $AUTO_BACKUP_FILE_NAME off this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BackupOutlinedActionButton(
                    text = "Choose folder",
                    onClick = onChooseFolder,
                    enabled = !isWorking,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Selected folder",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = folderName?.takeIf { it.isNotBlank() } ?: "Selected folder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight(650),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IronLogSettingRow(
                    label = "Auto-backup after workout",
                    subtitle = "Overwrites $AUTO_BACKUP_FILE_NAME in this folder",
                    minHeight = SecondaryActionHeight,
                    modifier = Modifier.toggleable(
                        value = autoBackupAfterWorkout,
                        enabled = !isWorking,
                        role = Role.Switch,
                        onValueChange = {
                            haptic.perform(TouchRole.TICK)
                            onToggleAutoBackupAfterWorkout(it)
                        }
                    )
                ) {
                    Switch(
                        checked = autoBackupAfterWorkout,
                        onCheckedChange = null,
                        enabled = !isWorking,
                        thumbContent = if (autoBackupAfterWorkout) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null
                    )
                }
                BackupOutlinedActionButton(
                    text = "Back up to folder now",
                    onClick = onBackUpToFolderNow,
                    enabled = !isWorking,
                    isLoading = isFolderExporting,
                    modifier = Modifier.fillMaxWidth()
                )
                if (stackVertically) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackupOutlinedActionButton(
                            text = "Change folder",
                            onClick = onChooseFolder,
                            enabled = !isWorking,
                            modifier = Modifier.fillMaxWidth()
                        )
                        BackupOutlinedActionButton(
                            text = "Disconnect folder",
                            onClick = onDisconnectFolder,
                            enabled = !isWorking,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackupOutlinedActionButton(
                            text = "Change folder",
                            onClick = onChooseFolder,
                            enabled = !isWorking,
                            modifier = Modifier.weight(1f)
                        )
                        BackupOutlinedActionButton(
                            text = "Disconnect folder",
                            onClick = onDisconnectFolder,
                            enabled = !isWorking,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupOutlinedActionButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    IronLogTertiaryButton(
        onClick = onClick,
        enabled = enabled,
        height = SecondaryActionHeight,
        shape = PillShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
    ) {
        if (isLoading) {
            ButtonSpinner()
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            autoSize = TextAutoSize.StepBased(
                minFontSize = buttonLabelMinFontSize(),
                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
            )
        )
    }
}
