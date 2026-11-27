package com.example.ui.components.animation

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalogFuelGaugeMathTest {

    @Test
    fun testAngleToPercentageCalculation() {
        val centerX = 200f
        val centerY = 200f

        // Far left (-180 deg) -> 0%
        assertEquals(0, AnalogFuelGaugeMath.calculatePercentage(touchX = 50f, touchY = 200f, centerX = centerX, centerY = centerY))

        // Straight up (-90 deg) -> 50%
        assertEquals(50, AnalogFuelGaugeMath.calculatePercentage(touchX = 200f, touchY = 50f, centerX = centerX, centerY = centerY))

        // Far right (0 deg) -> 100%
        assertEquals(100, AnalogFuelGaugeMath.calculatePercentage(touchX = 350f, touchY = 200f, centerX = centerX, centerY = centerY))

        // Intermediate angles (e.g., -135 deg -> 25%, -45 deg -> 75%)
        assertEquals(25, AnalogFuelGaugeMath.calculatePercentage(touchX = 100f, touchY = 100f, centerX = centerX, centerY = centerY))
        assertEquals(75, AnalogFuelGaugeMath.calculatePercentage(touchX = 300f, touchY = 100f, centerX = centerX, centerY = centerY))
    }

    @Test
    fun testBelowHorizonClamping() {
        val centerX = 200f
        val centerY = 200f

        // Bottom left quadrant (y > centerY, x < centerX) clamps to 0%
        assertEquals(0, AnalogFuelGaugeMath.calculatePercentage(touchX = 100f, touchY = 250f, centerX = centerX, centerY = centerY))

        // Bottom right quadrant (y > centerY, x >= centerX) clamps to 100%
        assertEquals(100, AnalogFuelGaugeMath.calculatePercentage(touchX = 300f, touchY = 250f, centerX = centerX, centerY = centerY))
    }

    @Test
    fun testPercentageToAngleDegrees() {
        assertEquals(-180f, AnalogFuelGaugeMath.percentageToAngleDegrees(0), 0.01f)
        assertEquals(-90f, AnalogFuelGaugeMath.percentageToAngleDegrees(50), 0.01f)
        assertEquals(0f, AnalogFuelGaugeMath.percentageToAngleDegrees(100), 0.01f)
        assertEquals(-135f, AnalogFuelGaugeMath.percentageToAngleDegrees(25), 0.01f)
    }
}
