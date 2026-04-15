package com.example.mymenuapp.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    // Mapper vores UserPreferences til en simpel boolean: "Er startdatoen sat?"
    // initialValue = null betyder at vi stadig tjekker databasen.
    val isOnboardingComplete: StateFlow<Boolean?> = userPreferencesRepository.userPreferencesFlow
        .map { it.startDate != null }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun startProgram() {
        viewModelScope.launch {
            // Sætter startdato = i dag, og next_workout_index = 0
            userPreferencesRepository.startProgram()
        }
    }
}