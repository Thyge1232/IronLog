package com.example.mymenuapp.ui.screens.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.BackupRepository
import com.example.mymenuapp.data.repository.BackupVerificationException
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * BK-Q1 `[AUTO-BESLUTTET]`. Says what happened, what it means, and what to do — the file exists but
 * must not be trusted, which "Backup failed" would not have conveyed.
 */
internal const val BACKUP_NOT_VERIFIED =
    "Backup could not be verified — do not rely on this file. Try again, or pick a new file."

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource
) : ViewModel() {
    data class UiState(val isWorking: Boolean = false, val message: String? = null)
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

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
            backupRepository.importBackup(uri)
                .onSuccess { _uiState.update { it.copy(isWorking = false, message = "Restore complete — restart recommended") } }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, message = "Restore failed: ${e.message}") } }
        }
    }
}