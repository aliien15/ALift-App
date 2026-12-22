package com.me.aliftapp.data.local.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class WeightUnitTest {
    @Test
    fun nextCyclesThroughBothSupportedUnits() {
        assertEquals(WeightUnit.LBS, WeightUnit.KG.next())
        assertEquals(WeightUnit.KG, WeightUnit.LBS.next())
    }

    @Test
    fun conversionsUseKilogramsAsTheStoredUnit() {
        assertEquals(22.5, WeightUnit.KG.toKg(22.5), 0.0)
        assertEquals(22.5, WeightUnit.KG.fromKg(22.5), 0.0)
        assertEquals(45.359237, WeightUnit.LBS.toKg(100.0), 1e-9)
        assertEquals(100.0, WeightUnit.LBS.fromKg(45.359237), 1e-9)
    }

    @Test
    fun formattingLeavesZeroBlankAndRoundsDisplayedWeightsToOneDecimal() {
        assertEquals("", WeightUnit.KG.formatFromKg(0.0))
        assertEquals("", WeightUnit.LBS.formatFromKg(0.0))
        assertEquals("20", WeightUnit.KG.formatFromKg(20.0))
        assertEquals("20.3", WeightUnit.KG.formatFromKg(20.26))
        assertEquals("100", WeightUnit.LBS.formatFromKg(45.359237))
        assertEquals("44.1", WeightUnit.LBS.formatFromKg(20.0))
    }
}
