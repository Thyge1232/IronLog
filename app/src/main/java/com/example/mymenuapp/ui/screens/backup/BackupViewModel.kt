package com.example.mymenuapp.ui.screens.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.BackupRepository
import com.example.mymenuapp.data.repository.BackupTooNewException
import com.example.mymenuapp.data.repository.BackupVerificationException
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @ApplicationContext private val context: Context
) : ViewModel() {
    data class UiState(
        val isWorking: Boolean = false,
        val message: String? = null,
        val preRestoreCopies: List<PreRestoreCopy> = emptyList(),
        val lastBackupAt: Long? = null,
        val lastBackupSizeBytes: Long? = null,
        val nowMillis: Long = 0L
    )
    private val _uiState = MutableStateFlow(UiState(nowMillis = timeSource.wallClockMs()))
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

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
    }

    fun onBackupUri(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, message = null) }
            backupRepository.exportBackup(uri)
                .onSuccess {
                    // B2. Stamped only on success, and only here. A failed export that still
                    // moved the date would be worse than no date at all — the Data card exists
                    // to say when the history was last actually safe.
                    userPrefsRepository.setLastBackupAt(timeSource.wallClockMs())
                    userPrefsRepository.setLastBackupSizeBytes(writtenSizeBytes(uri) ?: 0L)
                    _uiState.update { it.copy(isWorking = false, message = "Backup complete") }
                }
                .onFailure { e ->
                    val message =
                        if (e is BackupVerificationException) BACKUP_NOT_VERIFIED
                        else "Backup failed: ${e.message}"
                    _uiState.update { it.copy(isWorking = false, message = message) }
                }
        }
    }

    fun onRestoreUri(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, message = null) }
            applyRestoreResult(backupRepository.importBackup(uri))
        }
    }

    fun restorePreRestoreCopy(fileName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, message = null) }
            applyRestoreResult(backupRepository.importPreRestoreCopy(fileName))
        }
    }

    private fun applyRestoreResult(result: Result<Unit>) {
        result
            .onSuccess {
                _uiState.update {
                    it.copy(isWorking = false, message = "Restore complete — restart recommended")
                }
            }
            .onFailure { e ->
                val message =
                    if (e is BackupTooNewException) backupTooNewMessage(e.fileDbVersion, e.appDbVersion)
                    else "Restore failed: ${e.message}"
                _uiState.update { it.copy(isWorking = false, message = message) }
            }
        refreshPreRestoreCopies()
    }

    /** The snackbar has shown the message; keeping it would replay it on the next entry. */
    fun clearMessage() {
        if (_uiState.value.message != null) _uiState.update { it.copy(message = null) }
    }

    /** Re-reads the injected clock so the age label follows a screen that stays open. */
    fun refreshNow() {
        _uiState.update { it.copy(nowMillis = timeSource.wallClockMs()) }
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
}
