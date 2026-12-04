package com.jiating.caidan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FridgeFoodLabelsTest {
    @Test
    fun mapsCommonFoodLabels() {
        assertEquals("鸡蛋", FridgeFoodLabels.mapLabel("Egg", 0.9f)?.name)
        assertEquals("番茄", FridgeFoodLabels.mapLabel("tomato", 0.8f)?.name)
        assertEquals("牛奶", FridgeFoodLabels.mapLabel("Milk", 0.7f)?.name)
    }

    @Test
    fun ignoresLowConfidenceAndNonFood() {
        assertNull(FridgeFoodLabels.mapLabel("Egg", 0.2f))
        assertNull(FridgeFoodLabels.mapLabel("Person", 0.95f))
        assertNull(FridgeFoodLabels.mapLabel("Chair", 0.9f))
    }
}
