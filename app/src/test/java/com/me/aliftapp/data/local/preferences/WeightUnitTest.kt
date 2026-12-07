package com.me.aliftapp.data.local.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class WeightUnitTest {
    @Test
    fun nextCyclesThroughBothSupportedUnits() {
        assertEquals(WeightUnit.LBS, WeightUnit.KG.next())
        assertEquals(WeightUnit.KG, WeightUnit.LBS.next())
    }
}
