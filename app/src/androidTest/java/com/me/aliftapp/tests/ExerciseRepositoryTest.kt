package com.me.aliftapp.tests

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.MuscleGroup
import com.me.aliftapp.data.repository.ExerciseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: ExerciseRepository

    @Before
    fun setup() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        repository = ExerciseRepository(database.exerciseDao())
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun emptyDatabaseReturnsNoExercises() = runTest {
        assertTrue(repository.getAllExercises().first().isEmpty())
        assertTrue(repository.getSearchedExercises("press").first().isEmpty())
    }

    @Test
    fun allExercisesStreamReflectsInsertedExercises() = runTest {
        val stream = repository.getAllExercises()
        assertTrue(stream.first().isEmpty())
        val exercises = listOf(exerciseFixture("Bench Press"), exerciseFixture("Squat"))
        database.exerciseDao().insertAllExercises(exercises)

        val result = stream.first()
        assertEquals(exercises.toSet(), result.toSet())
    }

    @Test
    fun searchMatchesSubstringIgnoringCase() = runTest {
        database
            .exerciseDao()
            .insertAllExercises(
                listOf(
                    exerciseFixture("Bench Press"),
                    exerciseFixture("Overhead Press"),
                    exerciseFixture("Squat"),
                )
            )

        val result = repository.getSearchedExercises("pReSs").first()

        assertEquals(setOf("Bench Press", "Overhead Press"), result.map { it.exerciseName }.toSet())
    }

    @Test
    fun allAndSearchResultsPreserveExerciseMetadata() = runTest {
        val bench =
            exerciseFixture("Bench Press")
                .copy(
                    equipment = setOf(EquipmentType.BARBELL, EquipmentType.BENCH),
                    primaryMuscles = setOf(MuscleGroup.CHEST),
                    secondaryMuscles = setOf(MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS),
                )
        val pushUps =
            exerciseFixture("Push-Ups")
                .copy(primaryMuscles = setOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS))
        database.exerciseDao().insertAllExercises(listOf(pushUps, bench))

        assertEquals(listOf(bench, pushUps), repository.getAllExercises().first())
        assertEquals(listOf(bench), repository.getSearchedExercises("Bench").first())
        assertEquals(listOf(pushUps), repository.getSearchedExercises("Push-Ups").first())
    }

    @Test
    fun searchWithNoMatchReturnsEmptyList() = runTest {
        database.exerciseDao().insertExercise(exerciseFixture("Squat"))

        assertTrue(repository.getSearchedExercises("deadlift").first().isEmpty())
    }

    @Test
    fun emptySearchReturnsAllExercises() = runTest {
        val exercises = listOf(exerciseFixture("Bench Press"), exerciseFixture("Squat"))
        database.exerciseDao().insertAllExercises(exercises)

        assertEquals(exercises.toSet(), repository.getSearchedExercises("").first().toSet())
    }
}
