package com.example.mymenuapp.ui.screens.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.BackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository
) : ViewModel() {
    data class UiState(val isWorking: Boolean = false, val message: String? = null)
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun onBackupUri(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, message = null) }
            backupRepository.exportBackup(uri)
                .onSuccess { _uiState.update { it.copy(isWorking = false, message = "Backup complete") } }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, message = "Backup failed: ${e.message}") } }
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