package com.me.aliftapp.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.local.MuscleGroup
import com.me.aliftapp.data.repository.ExerciseRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class ExerciseSearchViewModel(private val exerciseRepository: ExerciseRepository) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filter = MutableStateFlow(ExerciseFilter())
    val filter: StateFlow<ExerciseFilter> = _filter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchedExercises =
        _searchQuery.flatMapLatest { query ->
            if (query.isBlank()) {
                exerciseRepository.getAllExercises()
            } else {
                exerciseRepository.getSearchedExercises(query)
            }
        }

    val exerciseList: StateFlow<List<Exercise>> =
        combine(searchedExercises, _filter) { exercises, activeFilter ->
                exercises.filter(activeFilter::matches)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    fun updateSearchQuery(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun toggleEquipment(equipment: EquipmentType) {
        _filter.update { it.toggleEquipment(equipment) }
    }

    fun toggleMuscle(muscle: MuscleGroup) {
        _filter.update { it.toggleMuscle(muscle) }
    }

    fun clearAllFilters() {
        _filter.update { it.clearAll() }
    }
}
