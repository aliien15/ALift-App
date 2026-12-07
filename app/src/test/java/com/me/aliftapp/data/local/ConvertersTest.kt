package com.me.aliftapp.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun equipmentSetsUseEnumNamesAndRoundTrip() {
        val equipment = linkedSetOf(EquipmentType.PULL_UP_BAR, EquipmentType.RESISTANCE_BAND)

        val serialized = converters.fromEquipmentSet(equipment)

        assertEquals("PULL_UP_BAR,RESISTANCE_BAND", serialized)
        assertEquals(equipment, converters.toEquipmentSet(serialized))
    }

    @Test
    fun muscleGroupSetsUseEnumNamesAndRoundTrip() {
        val muscles = linkedSetOf(MuscleGroup.LOWER_BACK, MuscleGroup.GLUTES)

        val serialized = converters.fromMuscleGroupSet(muscles)

        assertEquals("LOWER_BACK,GLUTES", serialized)
        assertEquals(muscles, converters.toMuscleGroupSet(serialized))
    }

    @Test
    fun emptySetsRoundTripThroughEmptyStrings() {
        val equipment = converters.fromEquipmentSet(emptySet())
        val muscles = converters.fromMuscleGroupSet(emptySet())

        assertEquals("", equipment)
        assertEquals("", muscles)
        assertEquals(emptySet<EquipmentType>(), converters.toEquipmentSet(equipment))
        assertEquals(emptySet<MuscleGroup>(), converters.toMuscleGroupSet(muscles))
    }
}
