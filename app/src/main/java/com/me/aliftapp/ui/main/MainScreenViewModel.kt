package com.me.aliftapp.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.me.aliftapp.data.local.SessionWithSets
import com.me.aliftapp.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel(private val workoutRepository: WorkoutRepository) : ViewModel() {
    val threeMostRecentWorkouts: StateFlow<List<SessionWithSets>> =
        workoutRepository
            .getThreeMostRecentSessions()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    val activeWorkout: StateFlow<SessionWithSets?> =
        workoutRepository
            .getActiveSessionStream()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    fun startNewWorkout(name: String) =
        viewModelScope.launch { workoutRepository.startNewSession(name) }
}
