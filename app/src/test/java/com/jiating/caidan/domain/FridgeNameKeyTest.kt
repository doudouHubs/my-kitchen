package com.jiating.caidan.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FridgeNameKeyTest {
    @Test
    fun normalizeTrimsAndLowercases() {
        assertEquals("番茄", normalizeFridgeNameKey("  番茄  "))
        assertEquals("egg", normalizeFridgeNameKey(" Egg "))
        assertEquals("egg", normalizeFridgeNameKey("EGG"))
    }

    @Test
    fun fridgeItemNameKeyMatchesNormalize() {
        val item = FridgeItem(name = "  Tomato ")
        assertEquals("tomato", item.nameKey())
    }
}
