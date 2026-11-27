package com.example.ui.dialogs

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.roundToInt

class BatteryPercentageTest {
    @Test
    fun testSliderPercentageFormatting() {
        val level = 85.3f
        val formatted = "${level.roundToInt()}%"
        assertEquals("85%", formatted)
    }

    @Test
    fun testPercentageBounds() {
        assertEquals(0, (-5f).roundToInt().coerceIn(0, 100))
        assertEquals(100, (105f).roundToInt().coerceIn(0, 100))
        assertEquals(50, (50f).roundToInt().coerceIn(0, 100))
    }
}
