package com.me.aliftapp.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.me.aliftapp.data.local.Session
import com.me.aliftapp.data.local.SessionWithSets
import com.me.aliftapp.data.local.WorkoutSet
import com.me.aliftapp.data.local.preferences.AppSettings
import com.me.aliftapp.data.local.preferences.AppSettingsStore
import com.me.aliftapp.data.repository.WorkoutRepository
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ActiveWorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val settingsStore: AppSettingsStore,
    private val onRestTimeFinished: () -> Unit =
        {}, // {} defaultly passed as dummy argument for tests
) : ViewModel() {
    val workoutState: StateFlow<SessionWithSets?> =
        workoutRepository
            .getActiveSessionStream()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    val settingsState: StateFlow<AppSettings?> =
        settingsStore.settingsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    // Rest timer state
    private val _isRestTimerActive = MutableStateFlow(false)
    val isRestTimerActive: StateFlow<Boolean> = _isRestTimerActive.asStateFlow()

    private val _restTimeRemaining = MutableStateFlow(0)
    val restTimeRemaining: StateFlow<Int> = _restTimeRemaining.asStateFlow()

    private var restTimerJob: Job? = null

    fun startRestTimer(seconds: Int) {
        stopRestTimer() // Cancel any existing countdown if they tap another set quickly

        if (seconds <= 0) {
            return
        }

        _restTimeRemaining.value = seconds
        _isRestTimerActive.value = true

        restTimerJob =
            viewModelScope.launch {
                while (_restTimeRemaining.value > 0) {
                    delay(1.seconds)
                    _restTimeRemaining.value -= 1
                }
                _isRestTimerActive.value = false

                if (settingsStore.settingsFlow.first().vibrateOnceRestIsOver) {
                    onRestTimeFinished()
                }
            }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        _isRestTimerActive.value = false
        _restTimeRemaining.value = 0
    }

    fun addSetToSession(sessionId: Long, exerciseName: String) {
        viewModelScope.launch { workoutRepository.addSetToSession(sessionId, exerciseName) }
    }

    fun deleteSetById(setId: Long) {
        viewModelScope.launch { workoutRepository.deleteWorkoutSetById(setId) }
    }

    fun removeExerciseFromSession(sessionId: Long, exerciseName: String) {
        viewModelScope.launch {
            workoutRepository.deleteExerciseForSession(sessionId, exerciseName)
        }
    }

    fun updateSet(set: WorkoutSet) {
        viewModelScope.launch { workoutRepository.updateSet(set) }
    }

    fun finishSession(session: Session) {
        // Timer stopped to avoid phone vibrations once a "ghost" rest timer ends
        stopRestTimer()
        viewModelScope.launch { workoutRepository.finishSession(session) }
    }

    fun discardSession(session: Session) {
        // Timer stopped to avoid phone vibrations once a "ghost" rest timer ends
        stopRestTimer()
        viewModelScope.launch { workoutRepository.discardSession(session) }
    }

    fun updateSession(session: Session) {
        viewModelScope.launch { workoutRepository.updateSession(session) }
    }

    fun swapExercise(sessionId: Long, oldExerciseName: String, newExerciseName: String) {
        viewModelScope.launch {
            workoutRepository.swapExercise(sessionId, oldExerciseName, newExerciseName)
        }
    }
}
