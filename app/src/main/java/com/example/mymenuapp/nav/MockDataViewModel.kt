/*package com.example.mymenuapp.ui.screens.training.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.MockDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MockDataViewModel @Inject constructor(
    private val repository: MockDataRepository
) : ViewModel() {
    fun inject6Weeks() {
        viewModelScope.launch {
            repository.inject6Weeks()
        }
    }

    fun inject6Months() {
        viewModelScope.launch {
            repository.inject6Months()
        }
    }
}*/