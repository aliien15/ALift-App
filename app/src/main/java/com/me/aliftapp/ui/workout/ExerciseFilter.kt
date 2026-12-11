package com.me.aliftapp.ui.workout

import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.local.MuscleGroup

data class ExerciseFilter(
    val equipment: Set<EquipmentType> = emptySet(),
    val muscles: Set<MuscleGroup> = emptySet(),
) {
    val activeFilterCount: Int
        get() = equipment.size + muscles.size

    fun matches(exercise: Exercise): Boolean {
        val matchesEquipment =
            equipment.isEmpty() ||
                (exercise.equipment.all { it == EquipmentType.BODYWEIGHT || it in equipment } &&
                    exercise.equipment.any { it in equipment })
        val matchesMuscle = muscles.isEmpty() || exercise.primaryMuscles.any { it in muscles }

        return matchesEquipment && matchesMuscle
    }

    fun toggleEquipment(type: EquipmentType): ExerciseFilter =
        copy(equipment = if (type in equipment) equipment - type else equipment + type)

    fun toggleMuscle(muscle: MuscleGroup): ExerciseFilter =
        copy(muscles = if (muscle in muscles) muscles - muscle else muscles + muscle)

    fun clearAll(): ExerciseFilter = copy(equipment = emptySet(), muscles = emptySet())
}
