package com.example.mymenuapp.nav

import androidx.lifecycle.ViewModel
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Giver rammen adgang til den fælles hviletimer på faner uden for passet (#93.1). */
@HiltViewModel
class ScaffoldTimerViewModel @Inject constructor(
    val timerManager: TimerManager,
    userPrefsRepository: UserPreferencesRepository
) : ViewModel() {
    val restSeconds: Flow<Int> = userPrefsRepository.userPreferencesFlow
        .map { it.restTimerSeconds }
        .distinctUntilChanged()
}
