package com.me.aliftapp.tests

import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.MuscleGroup
import com.me.aliftapp.data.repository.ExerciseRepository
import com.me.aliftapp.ui.workout.ExerciseFilter
import com.me.aliftapp.ui.workout.ExerciseSearchViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseSearchViewModelTest {
    @Test
    fun searchAndFiltersUpdateResultsAndClearingFiltersPreservesQuery() = runTest {
        val database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .build()
        val dao = database.exerciseDao()
        val viewModel = ExerciseSearchViewModel(ExerciseRepository(dao))
        val chestPress =
            exerciseFixture("Chest Press")
                .copy(
                    equipment = setOf(EquipmentType.DUMBBELL),
                    primaryMuscles = setOf(MuscleGroup.CHEST),
                )
        val shoulderPress =
            exerciseFixture("Shoulder Press")
                .copy(
                    equipment = setOf(EquipmentType.DUMBBELL),
                    primaryMuscles = setOf(MuscleGroup.FRONT_DELTS),
                )
        val legPress =
            exerciseFixture("Leg Press")
                .copy(
                    equipment = setOf(EquipmentType.MACHINE),
                    primaryMuscles = setOf(MuscleGroup.QUADS),
                )
        val fly = chestPress.copy(exerciseName = "Chest Fly")
        val catalog = listOf(fly, chestPress, legPress, shoulderPress)
        val pressResults = listOf(chestPress, legPress, shoulderPress)
        val dumbbellPresses = listOf(chestPress, shoulderPress)

        try {
            dao.insertAllExercises(catalog)
            assertEquals("", viewModel.searchQuery.value)
            assertEquals(ExerciseFilter(), viewModel.filter.value)
            viewModel.exerciseList.first { it == catalog }

            viewModel.updateSearchQuery("press")
            viewModel.exerciseList.first { it == pressResults }

            viewModel.toggleEquipment(EquipmentType.DUMBBELL)
            viewModel.exerciseList.first { it == dumbbellPresses }

            viewModel.toggleMuscle(MuscleGroup.CHEST)
            viewModel.exerciseList.first { it == listOf(chestPress) }
            assertEquals(
                ExerciseFilter(setOf(EquipmentType.DUMBBELL), setOf(MuscleGroup.CHEST)),
                viewModel.filter.value,
            )

            viewModel.updateSearchQuery(" ")
            viewModel.exerciseList.first { it == listOf(fly, chestPress) }

            viewModel.updateSearchQuery("press")
            viewModel.exerciseList.first { it == listOf(chestPress) }

            viewModel.clearAllFilters()
            viewModel.exerciseList.first { it == pressResults }
            assertEquals(ExerciseFilter(), viewModel.filter.value)
            assertEquals("press", viewModel.searchQuery.value)
        } finally {
            viewModel.viewModelScope.cancel()
            database.close()
        }
    }
}
