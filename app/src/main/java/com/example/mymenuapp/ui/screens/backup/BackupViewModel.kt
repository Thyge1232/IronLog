package com.example.mymenuapp.ui.screens.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.backup.SafAutoBackupHelper
import com.example.mymenuapp.data.repository.BackupReminderCadence
import com.example.mymenuapp.data.repository.BackupRepository
import com.example.mymenuapp.data.repository.BackupTooNewException
import com.example.mymenuapp.data.repository.BackupVerificationException
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

/** BK-Q1: says what happened, what it means, and what to do — a failed export must not read as saved. */
internal const val BACKUP_NOT_VERIFIED =
    "Backup could not be verified — do not rely on this file. Try again, or pick a new file."

/** BK-Q3: names both schema versions because the owner cannot check "newer" any other way. */
internal fun backupTooNewMessage(fileDbVersion: Int, appDbVersion: Int): String = String.format(
    Locale.US,
    "This backup is from a newer version of IronLog (database %d, this app has %d). " +
        "Update the app, then try again.",
    fileDbVersion,
    appDbVersion
)

enum class BackupAction { EXPORT, FOLDER_EXPORT, RESTORE, PRE_RESTORE }

data class PendingRestore(
    val uri: Uri,
    val fileName: String,
    val exportedAtLabel: String?,
    val backupWorkoutCount: Int? = null,
    val backupProgramCount: Int? = null,
    val phoneWorkoutCount: Int? = null,
    val backupLatestWorkoutDate: LocalDate? = null,
    val phoneLatestWorkoutDate: LocalDate? = null,
    val backupExportedAtMillis: Long? = null
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @ApplicationContext private val context: Context,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val safAutoBackupHelper: SafAutoBackupHelper = SafAutoBackupHelper(context, ioDispatcher)
) : ViewModel() {
    data class UiState(
        val isWorking: Boolean = false,
        val activeAction: BackupAction? = null,
        val message: String? = null,
        val preRestoreCopies: List<PreRestoreCopy> = emptyList(),
        val lastBackupAt: Long? = null,
        val lastBackupSizeBytes: Long? = null,
        val nowMillis: Long = 0L,
        val pendingRestore: PendingRestore? = null,
        val backupReminderCadence: BackupReminderCadence = BackupReminderCadence.EVERY_14_DAYS,
        val autoBackupFolderUri: String? = null,
        val autoBackupFolderName: String? = null,
        val autoBackupAfterWorkout: Boolean = false,
        val isAutoBackupPermissionMissing: Boolean = false
    )
    private val _uiState = MutableStateFlow(
        UiState(
            nowMillis = timeSource.wallClockMs(),
            pendingRestore = restoredPendingRestore()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    private var resolveRestoreFileJob: Job? = null

    init {
        refreshPreRestoreCopies()
        viewModelScope.launch {
            combine(
                userPrefsRepository.lastBackupAt,
                userPrefsRepository.lastBackupSizeBytes
            ) { at, size -> at to size }.collect { (at, size) ->
                _uiState.update { it.copy(lastBackupAt = at, lastBackupSizeBytes = size) }
            }
        }
        viewModelScope.launch {
            combine(
                userPrefsRepository.backupReminderCadence,
                userPrefsRepository.autoBackupFolderUri,
                userPrefsRepository.autoBackupFolderName,
                userPrefsRepository.autoBackupAfterWorkout
            ) { cadence, folderUri, folderName, afterWorkout ->
                AutomationPrefs(cadence, folderUri, folderName, afterWorkout)
            }.collect { prefs ->
                _uiState.update {
                    it.copy(
                        backupReminderCadence = prefs.cadence,
                        autoBackupFolderUri = prefs.folderUri,
                        autoBackupFolderName = prefs.folderName,
                        autoBackupAfterWorkout = prefs.afterWorkout,
                        isAutoBackupPermissionMissing = if (prefs.folderUri == null) false else it.isAutoBackupPermissionMissing
                    )
                }
                checkFolderPermission(prefs.folderUri)
            }
        }
    }

    fun onBackupUri(uri: Uri?) {
        if (uri == null) return
        runExport(actionType = BackupAction.EXPORT, successMessage = "Backup complete") {
            backupRepository.exportBackup(uri).map { writtenSizeBytes(uri) ?: 0L }
        }
    }

    fun setBackupReminderCadence(cadence: BackupReminderCadence) {
        viewModelScope.launch {
            userPrefsRepository.setBackupReminderCadence(cadence)
        }
    }

    fun onAutoBackupFolderPicked(uri: Uri?) {
        if (uri == null || _uiState.value.isWorking) return
        viewModelScope.launch {
            try {
                safAutoBackupHelper.persistFolderPermission(uri).getOrThrow()
                val displayName = safAutoBackupHelper.resolveFolderDisplayName(uri)
                userPrefsRepository.setAutoBackupFolder(uri.toString(), displayName)
                _uiState.update {
                    it.copy(
                        isAutoBackupPermissionMissing = false,
                        message = "Backup folder set: $displayName"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        message = "Could not connect backup folder: ${e.message ?: "permission denied"}"
                    )
                }
            }
        }
    }

    fun setAutoBackupAfterWorkout(enabled: Boolean) {
        if (enabled && _uiState.value.autoBackupFolderUri == null) return
        viewModelScope.launch {
            userPrefsRepository.setAutoBackupAfterWorkout(enabled)
        }
    }

    fun disconnectAutoBackupFolder() {
        val uriString = _uiState.value.autoBackupFolderUri ?: return
        viewModelScope.launch {
            Uri.parse(uriString)?.let { safAutoBackupHelper.releaseFolderPermission(it) }
            userPrefsRepository.clearAutoBackupFolder()
            _uiState.update { it.copy(isAutoBackupPermissionMissing = false) }
        }
    }

    fun backUpToFolderNow() {
        val folderUriString = _uiState.value.autoBackupFolderUri ?: return
        val folderUri = Uri.parse(folderUriString) ?: return
        exportToAutoFolder(folderUri)
    }

    fun runAutoBackupIfEnabled() {
        val state = _uiState.value
        if (!state.autoBackupAfterWorkout) return
        val folderUriString = state.autoBackupFolderUri ?: return
        val folderUri = Uri.parse(folderUriString) ?: return
        exportToAutoFolder(folderUri)
    }

    private fun exportToAutoFolder(folderUri: Uri) {
        runExport(actionType = BackupAction.FOLDER_EXPORT, successMessage = "Folder backup complete") {
            backupRepository.exportBackupToFolder(folderUri, safAutoBackupHelper)
                .map { it.bytesWritten }
        }
    }

    private fun runExport(
        actionType: BackupAction,
        successMessage: String,
        action: suspend () -> Result<Long>
    ) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true, activeAction = actionType, message = null) }
        viewModelScope.launch {
            try {
                action()
                    .onSuccess { sizeBytes ->
                        // B2. Stamped only on success, and only here.
                        val now = timeSource.wallClockMs()
                        userPrefsRepository.setLastBackupAt(now)
                        userPrefsRepository.setLastBackupSizeBytes(sizeBytes)
                        _uiState.update {
                            it.copy(
                                isWorking = false,
                                activeAction = null,
                                nowMillis = now,
                                message = successMessage
                            )
                        }
                    }
                    .onFailure { e ->
                        val message =
                            if (e is BackupVerificationException) BACKUP_NOT_VERIFIED
                            else "Backup failed: ${e.message}"
                        _uiState.update {
                            it.copy(isWorking = false, activeAction = null, message = message)
                        }
                    }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isWorking = false, activeAction = null) }
                throw e
            }
        }
    }

    fun onRestoreFilePicked(uri: Uri?) {
        if (uri == null || _uiState.value.isWorking) return
        resolveRestoreFileJob?.cancel()
        resolveRestoreFileJob = viewModelScope.launch {
            val fileName = pickedFileName(uri).ifBlank {
                uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: uri.toString()
            }
            val preview = backupRepository.previewRestoreCounts(uri)
            val exportedAtLabel = restoreExportedAtLabel(fileName)
                ?: preview?.backupExportedAtMillis?.let { preRestoreTimeLabel(it) }
            val pending = PendingRestore(
                uri = uri,
                fileName = fileName,
                exportedAtLabel = exportedAtLabel,
                backupWorkoutCount = preview?.backup?.workouts,
                backupProgramCount = preview?.backup?.programs,
                phoneWorkoutCount = preview?.onPhone?.workouts,
                backupLatestWorkoutDate = preview?.backup?.latestWorkoutDate,
                phoneLatestWorkoutDate = preview?.onPhone?.latestWorkoutDate,
                backupExportedAtMillis = preview?.backupExportedAtMillis
            )
            persistPendingRestore(pending)
            _uiState.update { it.copy(pendingRestore = pending) }
        }
    }

    fun confirmPendingRestore() {
        val pending = _uiState.value.pendingRestore ?: return
        persistPendingRestore(null)
        _uiState.update { it.copy(pendingRestore = null) }
        onRestoreUri(pending.uri)
    }

    fun dismissPendingRestore() {
        resolveRestoreFileJob?.cancel()
        persistPendingRestore(null)
        _uiState.update { it.copy(pendingRestore = null) }
    }

    fun onRestoreUri(uri: Uri?) {
        if (uri == null || _uiState.value.isWorking) return
        persistPendingRestore(null)
        _uiState.update {
            it.copy(
                isWorking = true,
                activeAction = BackupAction.RESTORE,
                message = null,
                pendingRestore = null
            )
        }
        viewModelScope.launch {
            try {
                applyRestoreResult(backupRepository.importBackup(uri))
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isWorking = false, activeAction = null) }
                throw e
            }
        }
    }

    fun restorePreRestoreCopy(fileName: String) {
        if (_uiState.value.isWorking) return
        _uiState.update {
            it.copy(isWorking = true, activeAction = BackupAction.PRE_RESTORE, message = null)
        }
        viewModelScope.launch {
            try {
                applyRestoreResult(backupRepository.importPreRestoreCopy(fileName))
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isWorking = false, activeAction = null) }
                throw e
            }
        }
    }

    private fun applyRestoreResult(result: Result<Unit>) {
        result
            .onSuccess {
                _uiState.update {
                    it.copy(isWorking = false, activeAction = null, message = "Restore complete")
                }
            }
            .onFailure { e ->
                val message =
                    if (e is BackupTooNewException) backupTooNewMessage(e.fileDbVersion, e.appDbVersion)
                    else "Restore failed: ${e.message}"
                _uiState.update {
                    it.copy(isWorking = false, activeAction = null, message = message)
                }
            }
        refreshPreRestoreCopies()
    }

    /** The snackbar has shown the message; keeping it would replay it on the next entry. */
    fun clearMessage() {
        if (_uiState.value.message != null) _uiState.update { it.copy(message = null) }
    }

    /** Re-reads the injected clock so the age label follows a screen that stays open. */
    fun refreshNow(): Long {
        val now = timeSource.wallClockMs()
        _uiState.update { it.copy(nowMillis = now) }
        return now
    }

    /** Re-checks persisted SAF write permission on resume, e.g. after D2D transfer to a new phone. */
    fun refreshFolderPermission() {
        checkFolderPermission(_uiState.value.autoBackupFolderUri)
    }

    private fun checkFolderPermission(folderUriString: String?) {
        if (folderUriString.isNullOrBlank()) {
            _uiState.update { it.copy(isAutoBackupPermissionMissing = false) }
            return
        }
        viewModelScope.launch {
            val hasWrite = withContext(ioDispatcher) {
                runCatching {
                    val parsed = Uri.parse(folderUriString) ?: return@runCatching false
                    context.contentResolver.persistedUriPermissions.orEmpty().any {
                        it.uri == parsed && it.isReadPermission && it.isWritePermission
                    }
                }.onFailure { if (it is CancellationException) throw it }.getOrDefault(false)
            }
            _uiState.update { current ->
                if (current.autoBackupFolderUri == folderUriString) {
                    current.copy(isAutoBackupPermissionMissing = !hasWrite)
                } else {
                    current
                }
            }
        }
    }

    // The provider can be remote; keep the binder call off Main.
    private suspend fun writtenSizeBytes(uri: Uri): Long? = withContext(ioDispatcher) {
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize }
        }.getOrNull()?.takeIf { it > 0L }
    }

    // SAF exposes the picked file's real name through DISPLAY_NAME; off Main on ioDispatcher.
    suspend fun pickedFileName(uri: Uri): String = withContext(ioDispatcher) {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull()
            ?: uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
            ?: uri.toString()
    }

    private fun refreshPreRestoreCopies() {
        viewModelScope.launch {
            try {
                val copies = backupRepository.listPreRestoreCopies()
                _uiState.update { it.copy(preRestoreCopies = copies) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(message = "Could not read pre-restore copies: ${e.localizedMessage}")
                }
            }
        }
    }

    private fun persistPendingRestore(pending: PendingRestore?) {
        if (pending == null) {
            savedStateHandle.remove<String>(KEY_PENDING_RESTORE_URI)
            savedStateHandle.remove<String>(KEY_PENDING_RESTORE_NAME)
            savedStateHandle.remove<String>(KEY_PENDING_RESTORE_EXPORTED_AT)
            savedStateHandle.remove<Int>(KEY_PENDING_RESTORE_BACKUP_WORKOUTS)
            savedStateHandle.remove<Int>(KEY_PENDING_RESTORE_BACKUP_PROGRAMS)
            savedStateHandle.remove<Int>(KEY_PENDING_RESTORE_PHONE_WORKOUTS)
            savedStateHandle.remove<String>(KEY_PENDING_RESTORE_BACKUP_LATEST_DATE)
            savedStateHandle.remove<String>(KEY_PENDING_RESTORE_PHONE_LATEST_DATE)
            savedStateHandle.remove<Long>(KEY_PENDING_RESTORE_BACKUP_EXPORTED_AT_MILLIS)
        } else {
            savedStateHandle[KEY_PENDING_RESTORE_URI] = pending.uri.toString()
            savedStateHandle[KEY_PENDING_RESTORE_NAME] = pending.fileName
            savedStateHandle[KEY_PENDING_RESTORE_EXPORTED_AT] = pending.exportedAtLabel.orEmpty()
            if (pending.backupWorkoutCount != null) {
                savedStateHandle[KEY_PENDING_RESTORE_BACKUP_WORKOUTS] = pending.backupWorkoutCount
            } else {
                savedStateHandle.remove<Int>(KEY_PENDING_RESTORE_BACKUP_WORKOUTS)
            }
            if (pending.backupProgramCount != null) {
                savedStateHandle[KEY_PENDING_RESTORE_BACKUP_PROGRAMS] = pending.backupProgramCount
            } else {
                savedStateHandle.remove<Int>(KEY_PENDING_RESTORE_BACKUP_PROGRAMS)
            }
            if (pending.phoneWorkoutCount != null) {
                savedStateHandle[KEY_PENDING_RESTORE_PHONE_WORKOUTS] = pending.phoneWorkoutCount
            } else {
                savedStateHandle.remove<Int>(KEY_PENDING_RESTORE_PHONE_WORKOUTS)
            }
            if (pending.backupLatestWorkoutDate != null) {
                savedStateHandle[KEY_PENDING_RESTORE_BACKUP_LATEST_DATE] = pending.backupLatestWorkoutDate.toString()
            } else {
                savedStateHandle.remove<String>(KEY_PENDING_RESTORE_BACKUP_LATEST_DATE)
            }
            if (pending.phoneLatestWorkoutDate != null) {
                savedStateHandle[KEY_PENDING_RESTORE_PHONE_LATEST_DATE] = pending.phoneLatestWorkoutDate.toString()
            } else {
                savedStateHandle.remove<String>(KEY_PENDING_RESTORE_PHONE_LATEST_DATE)
            }
            if (pending.backupExportedAtMillis != null) {
                savedStateHandle[KEY_PENDING_RESTORE_BACKUP_EXPORTED_AT_MILLIS] = pending.backupExportedAtMillis
            } else {
                savedStateHandle.remove<Long>(KEY_PENDING_RESTORE_BACKUP_EXPORTED_AT_MILLIS)
            }
        }
    }

    private fun restoredPendingRestore(): PendingRestore? {
        val uriStr = savedStateHandle.get<String>(KEY_PENDING_RESTORE_URI) ?: return null
        val fileName = savedStateHandle.get<String>(KEY_PENDING_RESTORE_NAME) ?: return null
        val exportedAt = savedStateHandle.get<String>(KEY_PENDING_RESTORE_EXPORTED_AT)?.ifBlank { null }
        val backupDate = savedStateHandle.get<String>(KEY_PENDING_RESTORE_BACKUP_LATEST_DATE)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val phoneDate = savedStateHandle.get<String>(KEY_PENDING_RESTORE_PHONE_LATEST_DATE)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return PendingRestore(
            uri = Uri.parse(uriStr),
            fileName = fileName,
            exportedAtLabel = exportedAt,
            backupWorkoutCount = savedStateHandle.get<Int>(KEY_PENDING_RESTORE_BACKUP_WORKOUTS),
            backupProgramCount = savedStateHandle.get<Int>(KEY_PENDING_RESTORE_BACKUP_PROGRAMS),
            phoneWorkoutCount = savedStateHandle.get<Int>(KEY_PENDING_RESTORE_PHONE_WORKOUTS),
            backupLatestWorkoutDate = backupDate,
            phoneLatestWorkoutDate = phoneDate,
            backupExportedAtMillis = savedStateHandle.get<Long>(KEY_PENDING_RESTORE_BACKUP_EXPORTED_AT_MILLIS)
        )
    }

    private data class AutomationPrefs(
        val cadence: BackupReminderCadence,
        val folderUri: String?,
        val folderName: String?,
        val afterWorkout: Boolean
    )

    private companion object {
        const val KEY_PENDING_RESTORE_URI = "pending_restore_uri"
        const val KEY_PENDING_RESTORE_NAME = "pending_restore_name"
        const val KEY_PENDING_RESTORE_EXPORTED_AT = "pending_restore_exported_at"
        const val KEY_PENDING_RESTORE_BACKUP_WORKOUTS = "pending_restore_backup_workouts"
        const val KEY_PENDING_RESTORE_BACKUP_PROGRAMS = "pending_restore_backup_programs"
        const val KEY_PENDING_RESTORE_PHONE_WORKOUTS = "pending_restore_phone_workouts"
        const val KEY_PENDING_RESTORE_BACKUP_LATEST_DATE = "pending_restore_backup_latest_date"
        const val KEY_PENDING_RESTORE_PHONE_LATEST_DATE = "pending_restore_phone_latest_date"
        const val KEY_PENDING_RESTORE_BACKUP_EXPORTED_AT_MILLIS = "pending_restore_backup_exported_at_millis"
    }
}
