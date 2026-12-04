package com.me.aliftapp.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.me.aliftapp.data.local.SessionWithSets
import com.me.aliftapp.data.repository.UserRepository
import com.me.aliftapp.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel(
    private val workoutRepository: WorkoutRepository,
    private val userRepository: UserRepository,
) : ViewModel() {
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

    val userStreak: StateFlow<Int> =
        userRepository
            .getUserStreak()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0,
            )

    val userSessions: StateFlow<Int> =
        userRepository
            .getTotalUserSessions()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0,
            )

    val userSets: StateFlow<Int> =
        userRepository
            .getTotalUserSets()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0,
            )

    val userUniqueExercises: StateFlow<Int> =
        userRepository
            .getTotalUniqueExercises()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0,
            )

    fun startNewWorkout(name: String) =
        viewModelScope.launch { workoutRepository.startNewSession(name) }
}
