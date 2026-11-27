package com.example.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class TimelineCalculationTest {
    @Test
    fun testTimelineEmptyStateHeight() {
        assertEquals(114.dp, TimelineEmptyStateHeight)
    }

    @Test
    fun testTimeFractionCalculation() {
        val time9am = LocalTime.of(9, 0)
        val fraction = TimelineUtils.timeToFraction(time9am, startHour = 8, endHour = 20)
        assertEquals(0.0833f, fraction, 0.01f)

        val time2pm = LocalTime.of(14, 0)
        val fraction2pm = TimelineUtils.timeToFraction(time2pm, startHour = 8, endHour = 20)
        assertEquals(0.5f, fraction2pm, 0.01f)
    }

    @Test
    fun testTimeFractionClamped() {
        val early = LocalTime.of(6, 0)
        val fractionEarly = TimelineUtils.timeToFraction(early, startHour = 8, endHour = 20)
        assertEquals(0f, fractionEarly, 0.001f)

        val late = LocalTime.of(23, 0)
        val fractionLate = TimelineUtils.timeToFraction(late, startHour = 8, endHour = 20)
        assertEquals(1f, fractionLate, 0.001f)
    }
}
