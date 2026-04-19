package com.example.mymenuapp.ui.screens.training.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MoreViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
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