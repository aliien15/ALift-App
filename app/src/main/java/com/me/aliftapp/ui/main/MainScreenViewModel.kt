package com.me.aliftapp.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.me.aliftapp.data.local.SessionWithSets
import com.me.aliftapp.data.local.preferences.AppSettings
import com.me.aliftapp.data.local.preferences.AppSettingsStore
import com.me.aliftapp.data.repository.UserRepository
import com.me.aliftapp.data.repository.WorkoutRepository
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainScreenViewModel(
    private val workoutRepository: WorkoutRepository,
    private val userRepository: UserRepository,
    private val settings: AppSettingsStore,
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

    val settingsState: StateFlow<AppSettings> =
        settings.settingsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings(),
        )

    private val _displayedMonth = MutableStateFlow(YearMonth.now())
    val displayedMonth: StateFlow<YearMonth> = _displayedMonth.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val displayedMonthWorkoutDays: StateFlow<Set<Int>> =
        displayedMonth
            .flatMapLatest { month ->
                val zone = ZoneId.systemDefault()
                val startTimeStamp = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val endTimeStamp =
                    month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

                userRepository.getSessionsInTimeInterval(startTimeStamp, endTimeStamp).map {
                    sessions ->
                    sessions
                        .map { session ->
                            Instant.ofEpochMilli(session.startTimestamp).atZone(zone).dayOfMonth
                        }
                        .toSet()
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptySet(),
            )

    fun previousMonth() {
        _displayedMonth.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        _displayedMonth.update { month ->
            if (month < YearMonth.now()) month.plusMonths(1) else month
        }
    }

    fun startNewWorkout(name: String = WorkoutRepository.DEFAULT_WORKOUT_NAME) =
        viewModelScope.launch { workoutRepository.startNewSession(name) }
}
