package com.example.ui.components.animation

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardFuelGaugeTest {
    @Test
    fun testTaccheThresholdCalculation() {
        // 8 tacche, each tacca = 12.5%
        // 0% -> 0 tacche
        assertEquals(0, DashboardFuelGaugeUtils.calculateActiveSegments(0))
        // 10% -> 1 tacca active
        assertEquals(1, DashboardFuelGaugeUtils.calculateActiveSegments(10))
        // 13% -> 1 tacca (or 2 depending on rounding)
        assertEquals(1, DashboardFuelGaugeUtils.calculateActiveSegments(12))
        assertEquals(2, DashboardFuelGaugeUtils.calculateActiveSegments(25))
        // 50% -> 4 tacche active (half full)
        assertEquals(4, DashboardFuelGaugeUtils.calculateActiveSegments(50))
        // 75% -> 6 tacche active
        assertEquals(6, DashboardFuelGaugeUtils.calculateActiveSegments(75))
        // 96% -> 8 tacche active
        assertEquals(8, DashboardFuelGaugeUtils.calculateActiveSegments(96))
        // 100% -> 8 tacche active
        assertEquals(8, DashboardFuelGaugeUtils.calculateActiveSegments(100))
    }
}
