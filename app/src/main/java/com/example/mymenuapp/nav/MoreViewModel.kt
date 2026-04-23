package com.example.mymenuapp.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.FitNotesImportUseCase
import com.example.mymenuapp.domain.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MoreViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val fitNotesImportUseCase: FitNotesImportUseCase

) : ViewModel() {

    private val _userPreferences = MutableStateFlow(
        UserPreferences(
            startDate = null,
            nextWorkoutIndex = 0,
            hasSeenAiDisclaimer = false,
            barbellWeight = 20.0,
            isTimerSoundEnabled = true
        )
    )
    val userPreferences: StateFlow<UserPreferences> = _userPreferences.asStateFlow()

    private val _importResult = MutableStateFlow<ImportResult?>(null)
    val importResult: StateFlow<ImportResult?> = _importResult.asStateFlow()

    fun runFitNotesImport() {
        viewModelScope.launch {
            _importResult.value = fitNotesImportUseCase.execute()
        }
    }
    fun runNormalization() {
        viewModelScope.launch {
            fitNotesImportUseCase.normalize()
        }
    }


    init {
        viewModelScope.launch {
            userPreferencesRepository.userPreferencesFlow.collect { prefs ->
                _userPreferences.value = prefs
            }
        }
    }

    fun toggleTimerSound() {
        viewModelScope.launch {
            val current = _userPreferences.value.isTimerSoundEnabled
            userPreferencesRepository.setTimerSoundEnabled(!current)
        }
    }

    fun setTimerSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setTimerSoundEnabled(enabled)
        }
    }
}