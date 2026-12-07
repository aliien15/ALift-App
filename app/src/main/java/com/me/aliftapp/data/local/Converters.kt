package com.me.aliftapp.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromEquipmentSet(value: Set<EquipmentType>): String {
        return value.joinToString(",") { it.name }
    }

    @TypeConverter
    fun toEquipmentSet(value: String): Set<EquipmentType> {
        return if (value.isBlank()) {
            emptySet()
        } else {
            value.split(",").map { EquipmentType.valueOf(it) }.toSet()
        }
    }

    @TypeConverter
    fun fromMuscleGroupSet(value: Set<MuscleGroup>): String {
        return value.joinToString(",") { it.name }
    }

    @TypeConverter
    fun toMuscleGroupSet(value: String): Set<MuscleGroup> {
        return if (value.isBlank()) {
            emptySet()
        } else {
            value.split(",").map { MuscleGroup.valueOf(it) }.toSet()
        }
    }
}
