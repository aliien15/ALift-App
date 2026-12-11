package com.me.aliftapp.ui.workout

import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.local.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseFilterTest {
    private val exercise =
        Exercise(
            exerciseName = "Bench Press",
            equipment = setOf(EquipmentType.BARBELL, EquipmentType.BENCH),
            primaryMuscles = setOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            secondaryMuscles = setOf(MuscleGroup.FRONT_DELTS),
        )

    @Test
    fun emptyFilterAcceptsExercisesWithOrWithoutMetadata() {
        val filter = ExerciseFilter()

        assertEquals(0, filter.activeFilterCount)
        assertTrue(filter.matches(exercise))
        assertTrue(
            filter.matches(exercise.copy(equipment = emptySet(), primaryMuscles = emptySet()))
        )
    }

    @Test
    fun equipmentFilterRequiresEveryPieceButAllowsUnusedSelections() {
        val barbell = ExerciseFilter(equipment = setOf(EquipmentType.BARBELL))

        assertFalse(barbell.matches(exercise))
        assertFalse(barbell.matches(exercise.copy(equipment = emptySet())))
        assertFalse(barbell.matches(exercise.copy(equipment = setOf(EquipmentType.DUMBBELL))))
        assertTrue(
            barbell
                .toggleEquipment(EquipmentType.BENCH)
                .toggleEquipment(EquipmentType.DUMBBELL)
                .matches(exercise)
        )
    }

    @Test
    fun bodyweightDoesNotBlockEquipmentMatchesAndCanBeSelectedExplicitly() {
        val combined =
            exercise.copy(equipment = setOf(EquipmentType.BODYWEIGHT, EquipmentType.BENCH))
        val bodyweightOnly = exercise.copy(equipment = setOf(EquipmentType.BODYWEIGHT))
        val bench = ExerciseFilter(equipment = setOf(EquipmentType.BENCH))
        val bodyweight = ExerciseFilter(equipment = setOf(EquipmentType.BODYWEIGHT))

        assertTrue(bench.matches(combined))
        assertFalse(bench.matches(bodyweightOnly))
        assertTrue(bodyweight.matches(bodyweightOnly))
        assertFalse(bodyweight.matches(combined))
    }

    @Test
    fun muscleFilterMatchesAnySelectedPrimaryMuscleAndCombinesWithEquipment() {
        val muscles = ExerciseFilter(muscles = setOf(MuscleGroup.TRICEPS, MuscleGroup.QUADS))
        val equipment = ExerciseFilter(equipment = exercise.equipment)

        assertTrue(muscles.matches(exercise))
        assertFalse(ExerciseFilter(muscles = exercise.secondaryMuscles).matches(exercise))
        assertTrue(equipment.copy(muscles = muscles.muscles).matches(exercise))
        assertFalse(equipment.copy(muscles = setOf(MuscleGroup.QUADS)).matches(exercise))
        assertFalse(muscles.copy(equipment = setOf(EquipmentType.DUMBBELL)).matches(exercise))
    }

    @Test
    fun togglesAddAndRemoveIndividualSelectionsAndClearResetsBothGroups() {
        val selected =
            ExerciseFilter(
                equipment = setOf(EquipmentType.BARBELL),
                muscles = setOf(MuscleGroup.CHEST),
            )
        val expanded =
            selected.toggleEquipment(EquipmentType.BENCH).toggleMuscle(MuscleGroup.TRICEPS)

        assertEquals(setOf(EquipmentType.BARBELL, EquipmentType.BENCH), expanded.equipment)
        assertEquals(setOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS), expanded.muscles)
        assertEquals(4, expanded.activeFilterCount)
        assertEquals(
            selected,
            expanded.toggleEquipment(EquipmentType.BENCH).toggleMuscle(MuscleGroup.TRICEPS),
        )
        assertEquals(ExerciseFilter(), expanded.clearAll())
    }
}
