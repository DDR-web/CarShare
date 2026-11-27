package com.example.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScreenDimensionsTest {
    @Test
    fun testCompactedDimensionsBudget() {
        // Validate compacted CarPlatformCard values
        val carHeight = CarPlatformCarHeight
        val cardTopOffset = CarPlatformCardTopOffset
        val carBottomClearance = CarPlatformBottomClearance
        assertEquals(150.dp, carHeight)
        assertEquals(66.dp, cardTopOffset)
        assertEquals(90.dp, carBottomClearance)
        assertTrue("carBottomClearance should be compacted < 100.dp", carBottomClearance < 100.dp)

        // Validate WeekStripView item height and width are compacted
        val dayItemHeight = WeekStripDayItemHeight
        val dayItemWidth = WeekStripItemWidth
        assertEquals(56.dp, dayItemHeight)
        assertEquals(50.dp, dayItemWidth)
        assertTrue("dayItemHeight should be <= 60.dp", dayItemHeight <= 60.dp)
    }
}
